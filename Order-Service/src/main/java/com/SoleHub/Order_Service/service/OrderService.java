package com.SoleHub.Order_Service.service;

import com.SoleHub.Order_Service.client.InventoryClient;
import com.SoleHub.Order_Service.client.ProductClient;
import com.SoleHub.Order_Service.dto.CreateOrderItemRequest;
import com.SoleHub.Order_Service.dto.CreateOrderRequest;
import com.SoleHub.Order_Service.dto.InventoryReservationRequest;
import com.SoleHub.Order_Service.dto.InventoryReservationResponse;
import com.SoleHub.Order_Service.dto.OrderResponse;
import com.SoleHub.Order_Service.dto.ProductResponse;
import com.SoleHub.Order_Service.dto.ProductVariantResponse;
import com.SoleHub.Order_Service.exception.DownstreamServiceException;
import com.SoleHub.Order_Service.exception.OrderConflictException;
import com.SoleHub.Order_Service.exception.OrderNotFoundException;
import com.SoleHub.Order_Service.model.CustomerOrder;
import com.SoleHub.Order_Service.model.OrderItem;
import com.SoleHub.Order_Service.model.OrderStatus;
import feign.FeignException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/** Coordinates Product and Inventory APIs. Network calls are intentionally outside DB transactions. */
@Service
public class OrderService {
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final OrderPersistenceService persistence;
    private final String internalServiceToken;
    private final long reservationMinutes;

    public OrderService(ProductClient productClient, InventoryClient inventoryClient,
                        OrderPersistenceService persistence,
                        @Value("${solehub.security.internal-service-token}") String internalServiceToken,
                        @Value("${solehub.order.reservation-minutes:15}") long reservationMinutes) {
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.persistence = persistence;
        this.internalServiceToken = internalServiceToken;
        this.reservationMinutes = reservationMinutes;
    }

    public OrderResponse placeOrder(String customerEmail, String idempotencyKey, CreateOrderRequest request) {
        String key = normalizeIdempotencyKey(idempotencyKey);
        validateDistinctItems(request.items());
        String requestHash = hashRequest(request.items());

        CustomerOrder order = persistence.findByIdempotencyKey(customerEmail, key);
        if (order != null) {
            ensureSameRequest(order, requestHash);
            if (order.getStatus() == OrderStatus.RESERVED) return OrderMapper.toResponse(order);
            if (order.getStatus() != OrderStatus.RESERVING) {
                throw new OrderConflictException("This idempotency key already belongs to an order that cannot be resumed");
            }
        } else {
            order = createPendingOrder(customerEmail, key, requestHash, request.items());
        }

        return reserveOrder(order);
    }

    public OrderResponse getForCustomer(UUID orderId, String email, boolean staff) {
        CustomerOrder order = persistence.get(orderId);
        ensureCanRead(order, email, staff);
        return OrderMapper.toResponse(order);
    }

    public Page<OrderResponse> listForCustomer(String email, Pageable pageable) {
        return persistence.listForCustomer(email, safePage(pageable));
    }

    public Page<OrderResponse> listAll(Pageable pageable) {
        return persistence.listAll(safePage(pageable));
    }

    public OrderResponse cancel(UUID orderId, String email, boolean staff) {
        CustomerOrder order = persistence.get(orderId);
        ensureCanRead(order, email, staff);

        if (order.getStatus() == OrderStatus.CANCELLED) return OrderMapper.toResponse(order);
        if (order.getStatus() == OrderStatus.RESERVED) {
            order = persistence.transitionStatus(orderId, OrderStatus.RESERVED, OrderStatus.CANCELLING);
        } else if (order.getStatus() != OrderStatus.CANCELLING) {
            throw new OrderConflictException("Only a reserved order can be cancelled");
        }

        try {
            for (OrderItem item : order.getItems()) {
                if (item.getInventoryReservationId() != null) {
                    inventoryClient.release(item.getInventoryReservationId(), internalServiceToken);
                }
            }
        } catch (RuntimeException exception) {
            throw downstreamUnavailable("Inventory could not finish releasing the order reservations. Retry this request.", exception);
        }
        return OrderMapper.toResponse(persistence.transitionStatus(orderId, OrderStatus.CANCELLING, OrderStatus.CANCELLED));
    }

    public OrderResponse fulfill(UUID orderId) {
        CustomerOrder order = persistence.get(orderId);
        if (order.getStatus() == OrderStatus.FULFILLED) return OrderMapper.toResponse(order);
        if (order.getStatus() == OrderStatus.RESERVED) {
            order = persistence.transitionStatus(orderId, OrderStatus.RESERVED, OrderStatus.FULFILLING);
        } else if (order.getStatus() != OrderStatus.FULFILLING) {
            throw new OrderConflictException("Only a reserved order can be fulfilled");
        }

        try {
            for (OrderItem item : order.getItems()) {
                if (item.getInventoryReservationId() == null) {
                    throw new IllegalStateException("Order is missing an inventory reservation");
                }
                inventoryClient.commit(item.getInventoryReservationId(), internalServiceToken);
            }
        } catch (RuntimeException exception) {
            throw downstreamUnavailable("Inventory could not finish committing the order. Retry or reconcile this order.", exception);
        }
        return OrderMapper.toResponse(persistence.transitionStatus(orderId, OrderStatus.FULFILLING, OrderStatus.FULFILLED));
    }

    private CustomerOrder createPendingOrder(String email, String key, String requestHash,
                                             List<CreateOrderItemRequest> requestedItems) {
        Map<UUID, ProductResponse> products = new HashMap<>();
        Map<UUID, List<ProductVariantResponse>> variantsByProduct = new HashMap<>();
        try {
            for (CreateOrderItemRequest item : requestedItems) {
                products.computeIfAbsent(item.productId(), productClient::getProduct);
                variantsByProduct.computeIfAbsent(item.productId(), productClient::getVariants);
            }
        } catch (FeignException exception) {
            if (exception.status() == 404) {
                throw new OrderConflictException("The requested product or variant does not exist");
            }
            throw downstreamUnavailable("Product Service could not validate the order items", exception);
        }

        UUID orderId = UUID.randomUUID();
        BigDecimal total = BigDecimal.ZERO;
        CustomerOrder draft = CustomerOrder.newOrder(orderId, email, key, requestHash, total);
        for (CreateOrderItemRequest requested : requestedItems) {
            ProductResponse product = products.get(requested.productId());
            if (!"ACTIVE".equalsIgnoreCase(product.status())) {
                throw new OrderConflictException("Only active products can be ordered");
            }
            ProductVariantResponse variant = variantsByProduct.get(requested.productId()).stream()
                    .filter(value -> value.id().equals(requested.variantId())).findFirst()
                    .orElseThrow(() -> new OrderConflictException("The variant does not belong to the requested product"));
            if (!variant.active() || variant.price() == null || variant.price().signum() <= 0) {
                throw new OrderConflictException("The requested product variant is not available for sale");
            }

            UUID itemId = UUID.randomUUID();
            String warehouse = requested.warehouseCode().trim().toUpperCase(Locale.ROOT);
            String reservationReference = orderId + ":" + itemId;
            OrderItem line = new OrderItem(itemId, requested.productId(), requested.variantId(), warehouse,
                    reservationReference, variant.sku(), variant.size(), variant.color(),
                    variant.price(), requested.quantity());
            draft.addItem(line);
            total = total.add(line.getLineTotal());
        }
        draft.setTotalAmount(total);
        // JPA persists this snapshot before any inventory HTTP request is sent.
        CustomerOrder order = draft;
        try {
            order = persistence.saveNew(draft);
        } catch (DataIntegrityViolationException race) {
            order = persistence.findByIdempotencyKey(email, key);
            if (order == null) throw race;
            ensureSameRequest(order, requestHash);
        }
        return order;
    }

    private OrderResponse reserveOrder(CustomerOrder order) {
        List<UUID> acquiredReservationIds = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            try {
                Instant expiresAt = Instant.now().plus(reservationMinutes, ChronoUnit.MINUTES);
                InventoryReservationResponse reservation = inventoryClient.reserve(item.getVariantId(),
                        new InventoryReservationRequest(item.getReservationReference(), item.getWarehouseCode(),
                                item.getQuantity(), expiresAt), internalServiceToken);
                if (!"RESERVED".equals(reservation.status())) {
                    throw new OrderConflictException("An earlier reservation attempt is no longer active; place a new order with a new idempotency key");
                }
                acquiredReservationIds.add(reservation.id());
                if (!reservation.id().equals(item.getInventoryReservationId())) {
                    order = persistence.recordInventoryReservation(order.getId(), item.getId(), reservation.id());
                }
            } catch (RuntimeException exception) {
                if (isTransientDownstreamFailure(exception)) {
                    throw downstreamUnavailable("Inventory Service is temporarily unavailable. Retry with the same Idempotency-Key.", exception);
                }
                releaseAfterFailedReservation(order, acquiredReservationIds, exception);
                throw new OrderConflictException("Inventory could not reserve every item. The order was not placed.");
            }
        }
        try {
            return OrderMapper.toResponse(persistence.transitionStatus(
                    order.getId(), OrderStatus.RESERVING, OrderStatus.RESERVED));
        } catch (OrderConflictException stateChanged) {
            releaseAfterFailedReservation(order, acquiredReservationIds, stateChanged);
            throw stateChanged;
        }
    }

    private void releaseAfterFailedReservation(CustomerOrder order, List<UUID> acquired, RuntimeException original) {
        Set<UUID> reservationsToRelease = new HashSet<>(acquired);
        order.getItems().stream().map(OrderItem::getInventoryReservationId).filter(id -> id != null)
                .forEach(reservationsToRelease::add);
        try {
            for (UUID reservationId : reservationsToRelease) {
                inventoryClient.release(reservationId, internalServiceToken);
            }
        } catch (RuntimeException releaseFailure) {
            releaseFailure.addSuppressed(original);
            throw downstreamUnavailable("Order reservation failed and cleanup is incomplete. Retry with the same Idempotency-Key.", releaseFailure);
        }
        persistence.transitionStatus(order.getId(), OrderStatus.RESERVING, OrderStatus.RESERVATION_FAILED);
    }

    private void validateDistinctItems(List<CreateOrderItemRequest> items) {
        Set<String> keys = new HashSet<>();
        for (CreateOrderItemRequest item : items) {
            String key = item.variantId() + ":" + item.warehouseCode().trim().toUpperCase(Locale.ROOT);
            if (!keys.add(key)) throw new OrderConflictException("Each variant and warehouse can appear only once in an order");
        }
    }

    private String hashRequest(List<CreateOrderItemRequest> items) {
        String canonical = items.stream()
                .map(item -> item.productId() + ":" + item.variantId() + ":"
                        + item.warehouseCode().trim().toUpperCase(Locale.ROOT) + ":" + item.quantity())
                .sorted(Comparator.naturalOrder())
                .reduce((left, right) -> left + "\n" + right).orElse("");
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte value : hash) result.append(String.format("%02x", value));
            return result.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is not available", impossible);
        }
    }

    private String normalizeIdempotencyKey(String key) {
        if (key == null || key.isBlank() || key.length() > 100) {
            throw new OrderConflictException("Idempotency-Key header is required and must be at most 100 characters");
        }
        return key.trim();
    }

    private void ensureSameRequest(CustomerOrder order, String requestHash) {
        if (!order.getRequestHash().equals(requestHash)) {
            throw new OrderConflictException("Idempotency-Key was already used with a different order request");
        }
    }

    private void ensureCanRead(CustomerOrder order, String email, boolean staff) {
        if (!staff && !order.getCustomerEmail().equalsIgnoreCase(email)) throw new OrderNotFoundException(order.getId());
    }

    private boolean isTransientDownstreamFailure(RuntimeException exception) {
        if (!(exception instanceof FeignException feignException)) return false;
        int status = feignException.status();
        return status < 0 || status == 401 || status == 403 || status == 429 || status >= 500;
    }

    private DownstreamServiceException downstreamUnavailable(String message, RuntimeException cause) {
        return new DownstreamServiceException(message, cause);
    }

    private Pageable safePage(Pageable pageable) {
        return PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 100), pageable.getSort());
    }
}
