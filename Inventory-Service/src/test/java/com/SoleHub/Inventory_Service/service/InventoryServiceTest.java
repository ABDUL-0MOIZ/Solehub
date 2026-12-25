package com.SoleHub.Inventory_Service.service;

import com.SoleHub.Inventory_Service.dto.ReservationRequest;
import com.SoleHub.Inventory_Service.exception.InsufficientStockException;
import com.SoleHub.Inventory_Service.model.InventoryReservation;
import com.SoleHub.Inventory_Service.model.InventoryMovement;
import com.SoleHub.Inventory_Service.model.InventoryOutboxEvent;
import com.SoleHub.Inventory_Service.model.InventoryStock;
import com.SoleHub.Inventory_Service.model.ReservationStatus;
import com.SoleHub.Inventory_Service.repository.InventoryMovementRepository;
import com.SoleHub.Inventory_Service.repository.InventoryOutboxRepository;
import com.SoleHub.Inventory_Service.repository.InventoryReservationRepository;
import com.SoleHub.Inventory_Service.repository.InventoryStockRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {
    @Mock InventoryStockRepository stockRepository;
    @Mock InventoryReservationRepository reservationRepository;
    @Mock InventoryOutboxRepository outboxRepository;
    @Mock InventoryMovementRepository movementRepository;
    @Mock StringRedisTemplate redis;

    InventoryService inventoryService;

    private final UUID variantId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(stockRepository, reservationRepository, outboxRepository,
                movementRepository, redis, new ObjectMapper());
    }

    @Test
    void reserveRejectsWhenRequestedQuantityExceedsAvailableStock() {
        InventoryStock stock = stock(5, 2);
        when(reservationRepository.findByReferenceIdAndVariantIdAndWarehouseCode("order-1", variantId, "DEFAULT"))
                .thenReturn(Optional.empty());
        when(stockRepository.findLocked(variantId, "DEFAULT")).thenReturn(Optional.of(stock));

        assertThrows(InsufficientStockException.class,
                () -> inventoryService.reserve(variantId, new ReservationRequest("order-1", "DEFAULT", 4, null)));

        assertEquals(2, stock.getQuantityReserved());
        verify(reservationRepository, never()).saveAndFlush(any());
        verify(outboxRepository, never()).save(any());
    }

    @Test
    void reservePersistsHoldAndLeavesOnHandQuantityUnchanged() {
        InventoryStock stock = stock(8, 1);
        when(reservationRepository.findByReferenceIdAndVariantIdAndWarehouseCode("order-4", variantId, "DEFAULT"))
                .thenReturn(Optional.empty(), Optional.empty());
        when(stockRepository.findLocked(variantId, "DEFAULT")).thenReturn(Optional.of(stock));
        when(stockRepository.saveAndFlush(stock)).thenReturn(stock);
        when(reservationRepository.saveAndFlush(any(InventoryReservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = inventoryService.reserve(variantId, new ReservationRequest("order-4", "DEFAULT", 3, null));

        assertEquals(8, stock.getQuantityOnHand());
        assertEquals(4, stock.getQuantityReserved());
        assertEquals(ReservationStatus.RESERVED, response.status());
        assertNotNull(response.expiresAt());
        verify(outboxRepository).save(any(InventoryOutboxEvent.class));
        verify(movementRepository).save(any(InventoryMovement.class));
    }

    @Test
    void reserveIsIdempotentForRepeatedOrderReference() {
        InventoryReservation existing = new InventoryReservation();
        existing.setReferenceId("order-2");
        existing.setVariantId(variantId);
        existing.setWarehouseCode("DEFAULT");
        existing.setQuantity(2);
        existing.setStatus(ReservationStatus.RESERVED);
        when(reservationRepository.findByReferenceIdAndVariantIdAndWarehouseCode("order-2", variantId, "DEFAULT"))
                .thenReturn(Optional.of(existing));

        var response = inventoryService.reserve(variantId, new ReservationRequest("order-2", "DEFAULT", 2, null));

        assertEquals("order-2", response.referenceId());
        assertEquals(ReservationStatus.RESERVED, response.status());
        verifyNoInteractions(stockRepository);
        verify(reservationRepository, never()).saveAndFlush(any());
    }

    @Test
    void reservationReferenceCannotBeReusedForDifferentQuantity() {
        InventoryReservation existing = new InventoryReservation();
        existing.setQuantity(1);
        existing.setStatus(ReservationStatus.RESERVED);
        when(reservationRepository.findByReferenceIdAndVariantIdAndWarehouseCode("order-3", variantId, "DEFAULT"))
                .thenReturn(Optional.of(existing));

        assertThrows(IllegalArgumentException.class,
                () -> inventoryService.reserve(variantId, new ReservationRequest("order-3", "DEFAULT", 3, null)));
        verifyNoInteractions(stockRepository);
    }

    private InventoryStock stock(int onHand, int reserved) {
        InventoryStock stock = new InventoryStock();
        stock.setProductId(UUID.randomUUID());
        stock.setVariantId(variantId);
        stock.setSku("TEST-SKU");
        stock.setWarehouseCode("DEFAULT");
        stock.setQuantityOnHand(onHand);
        stock.setQuantityReserved(reserved);
        return stock;
    }
}
