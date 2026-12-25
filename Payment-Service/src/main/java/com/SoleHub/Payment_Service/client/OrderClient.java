package com.SoleHub.Payment_Service.client;

import com.SoleHub.Payment_Service.dto.OrderSnapshot;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "order-service")
public interface OrderClient {
    @GetMapping("/api/v1/orders/{orderId}")
    OrderSnapshot getOrder(@PathVariable UUID orderId, @RequestHeader("Authorization") String authorization);

    @PostMapping("/internal/orders/{orderId}/fulfill")
    OrderSnapshot fulfillAfterPayment(@PathVariable UUID orderId,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader("X-Internal-Service-Token") String internalToken);
}
