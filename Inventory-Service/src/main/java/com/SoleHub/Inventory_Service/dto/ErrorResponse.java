package com.SoleHub.Inventory_Service.dto;

import java.time.Instant;

public record ErrorResponse(int status, String message, Instant timestamp) {}
