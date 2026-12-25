package com.SoleHub.Order_Service.dto;

import java.time.Instant;

public record InventoryReservationRequest(String referenceId, String warehouseCode,
                                          int quantity, Instant expiresAt) { }
