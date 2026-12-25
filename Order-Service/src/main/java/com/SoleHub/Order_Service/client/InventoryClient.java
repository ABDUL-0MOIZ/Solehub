package com.SoleHub.Order_Service.client;

import com.SoleHub.Order_Service.dto.InventoryReservationRequest;
import com.SoleHub.Order_Service.dto.InventoryReservationResponse;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "inventory-service")
public interface InventoryClient {
    String INTERNAL_TOKEN_HEADER = "X-Internal-Service-Token";

    @PostMapping("/api/v1/inventory/stock/{variantId}/reservations")
    InventoryReservationResponse reserve(@PathVariable UUID variantId,
                                         @RequestBody InventoryReservationRequest request,
                                         @RequestHeader(INTERNAL_TOKEN_HEADER) String internalToken);

    @PostMapping("/api/v1/inventory/reservations/{reservationId}/release")
    InventoryReservationResponse release(@PathVariable UUID reservationId,
                                         @RequestHeader(INTERNAL_TOKEN_HEADER) String internalToken);

    @PostMapping("/api/v1/inventory/reservations/{reservationId}/commit")
    InventoryReservationResponse commit(@PathVariable UUID reservationId,
                                        @RequestHeader(INTERNAL_TOKEN_HEADER) String internalToken);
}
