package com.SoleHub.Payment_Service.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderSnapshot(UUID id, String customerEmail, String status, BigDecimal totalAmount) { }
