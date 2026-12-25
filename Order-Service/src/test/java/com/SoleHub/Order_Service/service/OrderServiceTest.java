package com.SoleHub.Order_Service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.SoleHub.Order_Service.client.InventoryClient;
import com.SoleHub.Order_Service.client.ProductClient;
import com.SoleHub.Order_Service.dto.CreateOrderItemRequest;
import com.SoleHub.Order_Service.dto.CreateOrderRequest;
import com.SoleHub.Order_Service.dto.InventoryReservationRequest;
import com.SoleHub.Order_Service.dto.InventoryReservationResponse;
import com.SoleHub.Order_Service.dto.ProductResponse;
import com.SoleHub.Order_Service.dto.ProductVariantResponse;
import com.SoleHub.Order_Service.exception.OrderConflictException;
import com.SoleHub.Order_Service.exception.OrderNotFoundException;
import com.SoleHub.Order_Service.model.CustomerOrder;
import com.SoleHub.Order_Service.model.OrderItem;
import com.SoleHub.Order_Service.model.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock ProductClient productClient;
    @Mock InventoryClient inventoryClient;
    @Mock OrderPersistenceService persistence;

    private OrderService service;
    private final String internalToken = "private-test-token";
    private final UUID productId = UUID.randomUUID();
    private final UUID firstVariantId = UUID.randomUUID();
    private final UUID secondVariantId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new OrderService(productClient, inventoryClient, persistence, internalToken, 15);
    }

    @Test
    void storesCatalogPriceAndReservesInventoryBeforeReturningOrder() {
        UUID reservationId = UUID.randomUUID();
        AtomicReference<CustomerOrder> saved = new AtomicReference<>();
        mockActiveCatalog(firstVariantId, "SOLE-42-BLK", "42", "Black", "79.95");
        when(persistence.findByIdempotencyKey("customer@example.test", "checkout-1")).thenReturn(null);
        when(persistence.saveNew(any())).thenAnswer(invocation -> {
            CustomerOrder order = invocation.getArgument(0);
            saved.set(order);
            return order;
        });
        when(inventoryClient.reserve(eq(firstVariantId), any(InventoryReservationRequest.class), eq(internalToken)))
                .thenAnswer(invocation -> {
                    InventoryReservationRequest request = invocation.getArgument(1);
                    return reservation(reservationId, request.referenceId(), firstVariantId,
                            request.warehouseCode(), request.quantity(), "RESERVED");
                });
        doAnswer(invocation -> {
            CustomerOrder order = saved.get();
            UUID itemId = invocation.getArgument(1);
            UUID inventoryId = invocation.getArgument(2);
            order.getItems().stream().filter(item -> item.getId().equals(itemId)).findFirst().orElseThrow()
                    .setInventoryReservationId(inventoryId);
            return order;
        }).when(persistence).recordInventoryReservation(any(), any(), any());
        when(persistence.transitionStatus(any(), any(), any())).thenAnswer(invocation -> {
            CustomerOrder order = saved.get();
            order.setStatus(invocation.getArgument(2));
            return order;
        });

        var response = service.placeOrder("customer@example.test", "checkout-1",
                new CreateOrderRequest(List.of(new CreateOrderItemRequest(productId, firstVariantId,
                        "khi-01", 2))));

        assertEquals(OrderStatus.RESERVED, response.status());
        assertEquals(new BigDecimal("159.90"), response.totalAmount());
        assertEquals("SOLE-42-BLK", response.items().getFirst().sku());
        assertEquals(reservationId, saved.get().getItems().getFirst().getInventoryReservationId());
        verify(inventoryClient).reserve(eq(firstVariantId), any(InventoryReservationRequest.class), eq(internalToken));
    }

    @Test
    void releasesEarlierHoldsWhenAnotherLineCannotBeReserved() {
        UUID reservationId = UUID.randomUUID();
        AtomicReference<CustomerOrder> saved = new AtomicReference<>();
        mockActiveProduct("79.95");
        when(productClient.getVariants(productId)).thenReturn(List.of(
                variant(firstVariantId, "SOLE-42-BLK", "42", "Black", "79.95"),
                variant(secondVariantId, "SOLE-43-BLK", "43", "Black", "79.95")));
        when(persistence.findByIdempotencyKey("customer@example.test", "checkout-2")).thenReturn(null);
        when(persistence.saveNew(any())).thenAnswer(invocation -> {
            CustomerOrder order = invocation.getArgument(0);
            saved.set(order);
            return order;
        });
        when(inventoryClient.reserve(eq(firstVariantId), any(InventoryReservationRequest.class), eq(internalToken)))
                .thenAnswer(invocation -> {
                    InventoryReservationRequest request = invocation.getArgument(1);
                    return reservation(reservationId, request.referenceId(), firstVariantId,
                            request.warehouseCode(), request.quantity(), "RESERVED");
                });
        when(inventoryClient.reserve(eq(secondVariantId), any(InventoryReservationRequest.class), eq(internalToken)))
                .thenThrow(new OrderConflictException("No stock available"));
        when(inventoryClient.release(reservationId, internalToken))
                .thenReturn(reservation(reservationId, "ref", firstVariantId, "KHI-01", 1, "RELEASED"));
        doAnswer(invocation -> {
            CustomerOrder order = saved.get();
            UUID itemId = invocation.getArgument(1);
            order.getItems().stream().filter(item -> item.getId().equals(itemId)).findFirst().orElseThrow()
                    .setInventoryReservationId(invocation.getArgument(2));
            return order;
        }).when(persistence).recordInventoryReservation(any(), any(), any());
        when(persistence.transitionStatus(any(), any(), any())).thenAnswer(invocation -> {
            CustomerOrder order = saved.get();
            order.setStatus(invocation.getArgument(2));
            return order;
        });

        assertThrows(OrderConflictException.class, () -> service.placeOrder("customer@example.test", "checkout-2",
                new CreateOrderRequest(List.of(
                        new CreateOrderItemRequest(productId, firstVariantId, "KHI-01", 1),
                        new CreateOrderItemRequest(productId, secondVariantId, "KHI-01", 1)))));

        assertEquals(OrderStatus.RESERVATION_FAILED, saved.get().getStatus());
        verify(inventoryClient).release(reservationId, internalToken);
    }

    @Test
    void customerCannotReadAnotherCustomersOrder() {
        CustomerOrder order = CustomerOrder.newOrder(UUID.randomUUID(), "owner@example.test",
                "key", "hash", BigDecimal.TEN);
        when(persistence.get(order.getId())).thenReturn(order);

        assertThrows(OrderNotFoundException.class,
                () -> service.getForCustomer(order.getId(), "someone-else@example.test", false));
    }

    private void mockActiveCatalog(UUID variantId, String sku, String size, String color, String price) {
        mockActiveProduct(price);
        when(productClient.getVariants(productId)).thenReturn(List.of(variant(variantId, sku, size, color, price)));
    }

    private void mockActiveProduct(String price) {
        when(productClient.getProduct(productId)).thenReturn(new ProductResponse(productId, "Runner", "runner",
                "Daily shoe", new BigDecimal(price), UUID.randomUUID(), "Brand", UUID.randomUUID(), "Shoes",
                "ACTIVE", Instant.now(), Instant.now()));
    }

    private ProductVariantResponse variant(UUID id, String sku, String size, String color, String price) {
        return new ProductVariantResponse(id, sku, size, color, "#101010", new BigDecimal(price), true);
    }

    private InventoryReservationResponse reservation(UUID id, String reference, UUID variant,
                                                     String warehouse, int quantity, String status) {
        Instant now = Instant.now();
        return new InventoryReservationResponse(id, reference, variant, warehouse, quantity,
                status, now, now.plusSeconds(900));
    }
}
