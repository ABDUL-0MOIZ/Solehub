package com.SoleHub.Order_Service.service;

import com.SoleHub.Order_Service.exception.OrderNotFoundException;
import com.SoleHub.Order_Service.exception.OrderConflictException;
import com.SoleHub.Order_Service.model.CustomerOrder;
import com.SoleHub.Order_Service.model.OrderItem;
import com.SoleHub.Order_Service.model.OrderStatus;
import com.SoleHub.Order_Service.repository.CustomerOrderRepository;
import com.SoleHub.Order_Service.dto.OrderResponse;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Keeps each short database write in its own transaction; remote HTTP calls happen elsewhere. */
@Service
public class OrderPersistenceService {
    private final CustomerOrderRepository orders;

    public OrderPersistenceService(CustomerOrderRepository orders) { this.orders = orders; }

    @Transactional(readOnly = true)
    public CustomerOrder findByIdempotencyKey(String email, String key) {
        return orders.findByCustomerEmailAndIdempotencyKey(email, key).orElse(null);
    }

    @Transactional
    public CustomerOrder saveNew(CustomerOrder order) { return orders.saveAndFlush(order); }

    @Transactional(readOnly = true)
    public CustomerOrder get(UUID id) {
        return orders.findWithItemsById(id).orElseThrow(() -> new OrderNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> listForCustomer(String email, Pageable pageable) {
        Page<CustomerOrder> page = orders.findByCustomerEmailOrderByCreatedAtDesc(email, pageable);
        return responsesFor(page);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> listAll(Pageable pageable) {
        Page<CustomerOrder> page = orders.findAllByOrderByCreatedAtDesc(pageable);
        return responsesFor(page);
    }

    private Page<OrderResponse> responsesFor(Page<CustomerOrder> page) {
        if (page.isEmpty()) return page.map(OrderMapper::toResponse);
        var ids = page.getContent().stream().map(CustomerOrder::getId).toList();
        Map<UUID, CustomerOrder> withItems = orders.findWithItemsByIdIn(ids).stream()
                .collect(Collectors.toMap(CustomerOrder::getId, Function.identity()));
        return page.map(order -> OrderMapper.toResponse(withItems.get(order.getId())));
    }

    @Transactional
    public CustomerOrder transitionStatus(UUID id, OrderStatus expected, OrderStatus target) {
        CustomerOrder order = orders.findLockedById(id).orElseThrow(() -> new OrderNotFoundException(id));
        order.getItems().size();
        if (order.getStatus() == target) return order;
        if (order.getStatus() != expected) {
            throw new OrderConflictException("Order state changed; current state is " + order.getStatus());
        }
        order.setStatus(target);
        return orders.saveAndFlush(order);
    }

    @Transactional
    public CustomerOrder recordInventoryReservation(UUID orderId, UUID itemId, UUID reservationId) {
        CustomerOrder order = orders.findLockedById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
        order.getItems().size();
        if (order.getStatus() != OrderStatus.RESERVING) {
            throw new OrderConflictException("Order is no longer accepting inventory reservations");
        }
        OrderItem item = order.getItems().stream().filter(value -> value.getId().equals(itemId))
                .findFirst().orElseThrow(() -> new IllegalStateException("Order item disappeared"));
        item.setInventoryReservationId(reservationId);
        return orders.saveAndFlush(order);
    }

    @Transactional
    public void markReservationExpired(UUID orderId) {
        orders.findLockedById(orderId).ifPresent(order -> {
            if (order.getStatus() == OrderStatus.RESERVED || order.getStatus() == OrderStatus.RESERVING) {
                order.setStatus(OrderStatus.RESERVATION_FAILED);
                orders.saveAndFlush(order);
            }
        });
    }
}
