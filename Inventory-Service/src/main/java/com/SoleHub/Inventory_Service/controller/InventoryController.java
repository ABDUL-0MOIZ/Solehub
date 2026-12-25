package com.SoleHub.Inventory_Service.controller;

import com.SoleHub.Inventory_Service.dto.*;
import com.SoleHub.Inventory_Service.config.InternalServiceTokenValidator;
import com.SoleHub.Inventory_Service.service.InventoryService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {
    private final InventoryService inventoryService;
    private final InternalServiceTokenValidator internalTokenValidator;
    public InventoryController(InventoryService inventoryService, InternalServiceTokenValidator internalTokenValidator) {
        this.inventoryService = inventoryService;
        this.internalTokenValidator = internalTokenValidator;
    }

    @PostMapping("/stock")
    public ResponseEntity<StockResponse> createStock(@Valid @RequestBody CreateStockRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.create(request));
    }
    @GetMapping("/stock/{variantId}")
    public StockResponse getStock(@PathVariable UUID variantId,
                                  @RequestParam(defaultValue = "DEFAULT") String warehouseCode) {
        return inventoryService.get(variantId, warehouseCode);
    }
    @GetMapping("/products/{productId}/stock")
    public List<StockResponse> getProductStock(@PathVariable UUID productId) { return inventoryService.byProduct(productId); }
    @GetMapping("/stock/{variantId}/movements")
    public List<MovementResponse> getMovements(@PathVariable UUID variantId) { return inventoryService.movements(variantId); }
    @PatchMapping("/stock/{variantId}/adjustments")
    public StockResponse adjust(@PathVariable UUID variantId,
                                @RequestParam(defaultValue = "DEFAULT") String warehouseCode,
                                @Valid @RequestBody StockAdjustmentRequest request) {
        return inventoryService.adjust(variantId, warehouseCode, request);
    }
    @PostMapping("/stock/{variantId}/reservations")
    public ResponseEntity<ReservationResponse> reserve(@PathVariable UUID variantId,
                                                       @RequestHeader(value = "X-Internal-Service-Token", required = false) String internalToken,
                                                       @Valid @RequestBody ReservationRequest request) {
        internalTokenValidator.requireValid(internalToken);
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.reserve(variantId, request));
    }
    @PostMapping("/reservations/{reservationId}/release")
    public ReservationResponse release(@PathVariable UUID reservationId,
                                       @RequestHeader(value = "X-Internal-Service-Token", required = false) String internalToken) {
        internalTokenValidator.requireValid(internalToken);
        return inventoryService.release(reservationId);
    }
    @PostMapping("/reservations/{reservationId}/commit")
    public ReservationResponse commit(@PathVariable UUID reservationId,
                                      @RequestHeader(value = "X-Internal-Service-Token", required = false) String internalToken) {
        internalTokenValidator.requireValid(internalToken);
        return inventoryService.commit(reservationId);
    }
}
