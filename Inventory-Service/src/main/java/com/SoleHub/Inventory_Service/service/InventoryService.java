package com.SoleHub.Inventory_Service.service;

import com.SoleHub.Inventory_Service.dto.*;
import com.SoleHub.Inventory_Service.model.*;
import com.SoleHub.Inventory_Service.repository.*;
import com.SoleHub.Inventory_Service.exception.ResourceNotFoundException;
import com.SoleHub.Inventory_Service.exception.InsufficientStockException;
import com.SoleHub.Inventory_Service.model.InventoryMovement;
import com.SoleHub.Inventory_Service.repository.InventoryMovementRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import com.SoleHub.Inventory_Service.dto.MovementResponse;

@Service
public class InventoryService {
    private static final Duration CACHE_TTL = Duration.ofSeconds(30);
    private final InventoryStockRepository stockRepository;
    private final InventoryReservationRepository reservationRepository;
    private final InventoryOutboxRepository outboxRepository;
    private final InventoryMovementRepository movementRepository;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public InventoryService(InventoryStockRepository stockRepository,
                            InventoryReservationRepository reservationRepository,
                            InventoryOutboxRepository outboxRepository,
                            InventoryMovementRepository movementRepository,
                            StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.stockRepository = stockRepository;
        this.reservationRepository = reservationRepository;
        this.outboxRepository = outboxRepository;
        this.movementRepository = movementRepository;
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public StockResponse create(CreateStockRequest request) {
        String warehouse = normalizeWarehouse(request.warehouseCode());
        if (stockRepository.findByVariantIdAndWarehouseCode(request.variantId(), warehouse).isPresent())
            throw new IllegalArgumentException("Stock already exists for this variant and warehouse");
        InventoryStock stock = new InventoryStock();
        stock.setProductId(request.productId());
        stock.setVariantId(request.variantId());
        stock.setSku(request.sku().trim());
        stock.setWarehouseCode(warehouse);
        stock.setQuantityOnHand(request.quantityOnHand());
        stock.setQuantityReserved(0);
        stock = stockRepository.saveAndFlush(stock);
        StockResponse response = toResponse(stock);
        addEvent("inventory.stock.created", stock, response);
        recordMovement(stock, "INITIAL_STOCK", stock.getQuantityOnHand(), 0, null, "Initial stock setup");
        evictAfterCommit(stock.getVariantId(), stock.getWarehouseCode());
        return response;
    }

    @Transactional(readOnly = true)
    public StockResponse get(UUID variantId, String warehouseCode) {
        String warehouse = normalizeWarehouse(warehouseCode);
        String key = cacheKey(variantId, warehouse);
        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) return objectMapper.readValue(cached, StockResponse.class);
        } catch (DataAccessException | JsonProcessingException ignored) { }
        StockResponse response = toResponse(stockRepository.findByVariantIdAndWarehouseCode(variantId, warehouse)
                .orElseThrow(() -> missing(variantId, warehouse)));
        try { redis.opsForValue().set(key, objectMapper.writeValueAsString(response), CACHE_TTL); }
        catch (DataAccessException | JsonProcessingException ignored) { }
        return response;
    }

    @Transactional(readOnly = true)
    public List<StockResponse> byProduct(UUID productId) {
        return stockRepository.findByProductId(productId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MovementResponse> movements(UUID variantId) {
        return movementRepository.findTop100ByVariantIdOrderByOccurredAtDesc(variantId).stream()
                .map(m -> new MovementResponse(m.getId(), m.getProductId(), m.getVariantId(), m.getWarehouseCode(),
                        m.getMovementType(), m.getQuantityDelta(), m.getQuantityReservedDelta(), m.getQuantityOnHandAfter(),
                        m.getQuantityReservedAfter(), m.getReferenceId(), m.getReason(), m.getOccurredAt()))
                .toList();
    }

    @Transactional
    public StockResponse adjust(UUID variantId, String warehouseCode, StockAdjustmentRequest request) {
        InventoryStock stock = findLocked(variantId, warehouseCode);
        long next = (long) stock.getQuantityOnHand() + request.delta();
        if (next < stock.getQuantityReserved()) throw new IllegalArgumentException("Adjustment would reduce stock below reserved quantity");
        if (next > Integer.MAX_VALUE) throw new IllegalArgumentException("Stock quantity exceeds supported limit");
        stock.setQuantityOnHand((int) next);
        stock = stockRepository.saveAndFlush(stock);
        StockResponse response = toResponse(stock);
        addEvent("inventory.stock.adjusted", stock, response, request.reason(), request.referenceId());
        recordMovement(stock, "ADJUSTMENT", request.delta(), 0, request.referenceId(), request.reason());
        evictAfterCommit(variantId, stock.getWarehouseCode());
        return response;
    }

    @Transactional
    public ReservationResponse reserve(UUID variantId, ReservationRequest request) {
        String warehouse = normalizeWarehouse(request.warehouseCode());
        String referenceId = request.referenceId().trim();
        var existing = reservationRepository.findByReferenceIdAndVariantIdAndWarehouseCode(referenceId, variantId, warehouse);
        if (existing.isPresent()) {
            InventoryReservation reservation = existing.get();
            if (reservation.getQuantity() != request.quantity()) throw new IllegalArgumentException("Reservation reference was already used with a different quantity");
            return toResponse(reservation);
        }
        InventoryStock stock = findLocked(variantId, warehouse);
        existing = reservationRepository.findByReferenceIdAndVariantIdAndWarehouseCode(referenceId, variantId, warehouse);
        if (existing.isPresent()) {
            InventoryReservation reservation = existing.get();
            if (reservation.getQuantity() != request.quantity()) throw new IllegalArgumentException("Reservation reference was already used with a different quantity");
            return toResponse(reservation);
        }
        int available = stock.getQuantityOnHand() - stock.getQuantityReserved();
        if (request.quantity() > available) throw new InsufficientStockException(variantId, available, request.quantity());
        stock.setQuantityReserved(stock.getQuantityReserved() + request.quantity());
        stockRepository.saveAndFlush(stock);
        InventoryReservation reservation = new InventoryReservation();
        reservation.setReferenceId(referenceId);
        reservation.setVariantId(variantId);
        reservation.setWarehouseCode(warehouse);
        reservation.setQuantity(request.quantity());
        reservation.setStatus(ReservationStatus.RESERVED);
        Instant expiresAt = request.expiresAt() == null ? Instant.now().plus(15, ChronoUnit.MINUTES) : request.expiresAt();
        if (!expiresAt.isAfter(Instant.now())) throw new IllegalArgumentException("Reservation expiry must be in the future");
        reservation.setExpiresAt(expiresAt);
        reservation = reservationRepository.saveAndFlush(reservation);
        StockResponse snapshot = toResponse(stock);
        addEvent("inventory.stock.reserved", stock, snapshot, "reservation", reservation.getReferenceId());
        recordMovement(stock, "RESERVATION", 0, request.quantity(), reservation.getReferenceId(), "Stock reserved");
        evictAfterCommit(variantId, warehouse);
        return toResponse(reservation);
    }

    @Transactional
    public ReservationResponse release(UUID reservationId) { return transition(reservationId, ReservationStatus.RELEASED, "Reservation released"); }

    @Transactional
    public ReservationResponse commit(UUID reservationId) { return transition(reservationId, ReservationStatus.COMMITTED, "Reservation fulfilled"); }

    @Transactional
    public int expireReservations() {
        List<InventoryReservation> expired = reservationRepository
                .findTop100ByStatusAndExpiresAtBeforeOrderByExpiresAtAsc(ReservationStatus.RESERVED, Instant.now());
        for (InventoryReservation reservation : expired)
            transition(reservation.getId(), ReservationStatus.RELEASED, "Reservation expired");
        return expired.size();
    }

    private ReservationResponse transition(UUID reservationId, ReservationStatus target, String reason) {
        InventoryReservation reservation = reservationRepository.findLockedById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", reservationId));
        if (reservation.getStatus() == target) return toResponse(reservation);
        if (reservation.getStatus() != ReservationStatus.RESERVED)
            throw new IllegalArgumentException("Only an active reservation can be released or committed");
        InventoryStock stock = findLocked(reservation.getVariantId(), reservation.getWarehouseCode());
        stock.setQuantityReserved(stock.getQuantityReserved() - reservation.getQuantity());
        if (target == ReservationStatus.COMMITTED) stock.setQuantityOnHand(stock.getQuantityOnHand() - reservation.getQuantity());
        stockRepository.saveAndFlush(stock);
        reservation.setStatus(target);
        reservation = reservationRepository.saveAndFlush(reservation);
        addEvent(target == ReservationStatus.COMMITTED ? "inventory.stock.committed" : "inventory.stock.released",
                stock, toResponse(stock), reason, reservation.getReferenceId());
        recordMovement(stock, target.name(), target == ReservationStatus.COMMITTED ? -reservation.getQuantity() : 0,
                -reservation.getQuantity(), reservation.getReferenceId(),
                reason);
        evictAfterCommit(stock.getVariantId(), stock.getWarehouseCode());
        return toResponse(reservation);
    }

    private InventoryStock findLocked(UUID variantId, String warehouseCode) {
        String warehouse = normalizeWarehouse(warehouseCode);
        return stockRepository.findLocked(variantId, warehouse).orElseThrow(() -> missing(variantId, warehouse));
    }
    private ResourceNotFoundException missing(UUID variantId, String warehouse) {
        return new ResourceNotFoundException("Stock for variant " + variantId + " in warehouse " + warehouse);
    }
    private StockResponse toResponse(InventoryStock stock) {
        return new StockResponse(stock.getId(), stock.getProductId(), stock.getVariantId(), stock.getSku(),
                stock.getWarehouseCode(), stock.getQuantityOnHand(), stock.getQuantityReserved(),
                stock.getQuantityOnHand() - stock.getQuantityReserved(), stock.getVersion(), stock.getUpdatedAt());
    }
    private ReservationResponse toResponse(InventoryReservation reservation) {
        return new ReservationResponse(reservation.getId(), reservation.getReferenceId(), reservation.getVariantId(),
                reservation.getWarehouseCode(), reservation.getQuantity(), reservation.getStatus(), reservation.getCreatedAt(), reservation.getExpiresAt());
    }
    private void addEvent(String type, InventoryStock stock, StockResponse snapshot) {
        addEvent(type, stock, snapshot, null, null);
    }
    private void addEvent(String type, InventoryStock stock, StockResponse snapshot, String reason, String reference) {
        try {
            var payload = objectMapper.createObjectNode();
            UUID eventId = UUID.randomUUID();
            payload.put("eventId", eventId.toString());
            payload.put("eventType", type);
            payload.put("occurredAt", Instant.now().toString());
            payload.put("productId", stock.getProductId().toString());
            payload.put("variantId", stock.getVariantId().toString());
            payload.put("sku", stock.getSku());
            payload.put("warehouseCode", stock.getWarehouseCode());
            payload.put("quantityOnHand", snapshot.quantityOnHand());
            payload.put("quantityReserved", snapshot.quantityReserved());
            payload.put("availableQuantity", snapshot.availableQuantity());
            if (reason != null) payload.put("reason", reason);
            if (reference != null) payload.put("referenceId", reference);
            InventoryOutboxEvent event = new InventoryOutboxEvent();
            event.setId(eventId);
            event.setEventType(type);
            event.setAggregateId(stock.getVariantId());
            event.setPayload(objectMapper.writeValueAsString(payload));
            outboxRepository.save(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unable to serialize inventory event", e);
        }
    }
    private void evictAfterCommit(UUID variantId, String warehouse) {
        Runnable eviction = () -> {
            try { redis.delete(cacheKey(variantId, warehouse)); }
            catch (DataAccessException ignored) { }
        };
        if (!TransactionSynchronizationManager.isSynchronizationActive()) { eviction.run(); return; }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { eviction.run(); }
        });
    }
    private void recordMovement(InventoryStock stock, String type, int delta, int reservedDelta, String reference, String reason) {
        InventoryMovement movement = new InventoryMovement();
        movement.setProductId(stock.getProductId());
        movement.setVariantId(stock.getVariantId());
        movement.setWarehouseCode(stock.getWarehouseCode());
        movement.setMovementType(type);
        movement.setQuantityDelta(delta);
        movement.setQuantityReservedDelta(reservedDelta);
        movement.setQuantityOnHandAfter(stock.getQuantityOnHand());
        movement.setQuantityReservedAfter(stock.getQuantityReserved());
        movement.setReferenceId(reference);
        movement.setReason(reason);
        movementRepository.save(movement);
    }
    private String cacheKey(UUID variantId, String warehouse) { return "inventory:stock:" + variantId + ":" + warehouse; }
    private String normalizeWarehouse(String warehouse) { return warehouse == null || warehouse.isBlank() ? "DEFAULT" : warehouse.trim().toUpperCase(); }
}
