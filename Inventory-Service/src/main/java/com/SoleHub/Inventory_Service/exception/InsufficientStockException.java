package com.SoleHub.Inventory_Service.exception;

import java.util.UUID;

public class InsufficientStockException extends RuntimeException {
    private final UUID variantId;
    private final int available;
    private final int requested;
    public InsufficientStockException(UUID variantId, int available, int requested) {
        super("Insufficient stock: " + available + " available, " + requested + " requested");
        this.variantId = variantId;
        this.available = available;
        this.requested = requested;
    }
    public UUID getVariantId() { return variantId; }
    public int getAvailable() { return available; }
    public int getRequested() { return requested; }
}
