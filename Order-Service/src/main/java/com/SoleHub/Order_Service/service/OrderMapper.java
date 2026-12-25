package com.SoleHub.Order_Service.service;

import com.SoleHub.Order_Service.dto.OrderItemResponse;
import com.SoleHub.Order_Service.dto.OrderResponse;
import com.SoleHub.Order_Service.model.CustomerOrder;

public final class OrderMapper {
    private OrderMapper() { }

    public static OrderResponse toResponse(CustomerOrder order) {
        return new OrderResponse(
                order.getId(), order.getCustomerEmail(), order.getStatus(), order.getTotalAmount(),
                order.getCreatedAt(), order.getUpdatedAt(),
                order.getItems().stream().map(item -> new OrderItemResponse(
                        item.getProductId(), item.getVariantId(), item.getWarehouseCode(), item.getSku(),
                        item.getSize(), item.getColor(), item.getUnitPrice(), item.getQuantity(),
                        item.getLineTotal())).toList());
    }
}
