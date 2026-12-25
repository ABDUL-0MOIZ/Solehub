package com.SoleHub.ProductService.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "Inventory-Service")
public interface InventoryClient {
    @GetMapping("api/v1/inventory")
    String getInventory();
}
