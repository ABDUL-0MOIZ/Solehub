package com.SoleHub.Order_Service.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderItemResponse(UUID productId, UUID variantId, String warehouseCode,
                                String sku, String size, String color, BigDecimal unitPrice,
                                int quantity, BigDecimal lineTotal) { }
