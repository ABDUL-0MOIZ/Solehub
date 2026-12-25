package com.SoleHub.Inventory_Service.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationExpiryJob {
    private static final Logger log = LoggerFactory.getLogger(ReservationExpiryJob.class);
    private final InventoryService inventoryService;
    public ReservationExpiryJob(InventoryService inventoryService) { this.inventoryService = inventoryService; }

    @Scheduled(fixedDelayString = "${solehub.inventory.reservation-expiry-poll-ms:30000}")
    public void releaseExpiredReservations() {
        int released = inventoryService.expireReservations();
        if (released > 0) log.info("Released {} expired inventory reservations", released);
    }
}
