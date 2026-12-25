package com.SoleHub.Order_Service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.SoleHub.Order_Service.exception.OrderConflictException;
import com.SoleHub.Order_Service.model.CustomerOrder;
import com.SoleHub.Order_Service.model.OrderStatus;
import com.SoleHub.Order_Service.repository.CustomerOrderRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderPersistenceServiceTest {
    @Mock CustomerOrderRepository repository;
    private OrderPersistenceService persistence;

    @BeforeEach
    void setUp() { persistence = new OrderPersistenceService(repository); }

    @Test
    void onlyMovesAnOrderWhenItsCurrentStateMatchesTheExpectedState() {
        UUID id = UUID.randomUUID();
        CustomerOrder order = order(id, OrderStatus.RESERVED);
        when(repository.findLockedById(id)).thenReturn(Optional.of(order));
        when(repository.saveAndFlush(order)).thenReturn(order);

        CustomerOrder updated = persistence.transitionStatus(id, OrderStatus.RESERVED, OrderStatus.CANCELLING);

        assertEquals(OrderStatus.CANCELLING, updated.getStatus());
        verify(repository).saveAndFlush(order);
    }

    @Test
    void refusesAConflictingStateTransitionInsteadOfOverwritingIt() {
        UUID id = UUID.randomUUID();
        CustomerOrder order = order(id, OrderStatus.CANCELLED);
        when(repository.findLockedById(id)).thenReturn(Optional.of(order));

        assertThrows(OrderConflictException.class,
                () -> persistence.transitionStatus(id, OrderStatus.RESERVED, OrderStatus.FULFILLING));

        verify(repository, never()).saveAndFlush(order);
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
    }

    private CustomerOrder order(UUID id, OrderStatus status) {
        CustomerOrder order = CustomerOrder.newOrder(id, "owner@example.test", "key", "hash", BigDecimal.TEN);
        order.setStatus(status);
        return order;
    }
}
