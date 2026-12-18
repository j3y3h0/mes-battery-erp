package com.batteryerp.erp.sales.application;

import com.batteryerp.erp.sales.domain.ShipmentOrder;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ShipmentOrderResponse(
        Long id,
        String shipmentNo,
        Long salesOrderLineId,
        String itemCode,
        String grade,
        BigDecimal quantity,
        BigDecimal shippedQuantity,
        String partnerCode,
        LocalDate shipDate,
        String status,
        Long changeSeq) {

    static ShipmentOrderResponse from(ShipmentOrder order) {
        return new ShipmentOrderResponse(
                order.getId(),
                order.getShipmentNo(),
                order.getSalesOrderLine().getId(),
                order.getItem().getCode(),
                order.getGrade(),
                order.getQuantity(),
                order.getShippedQuantity(),
                order.getCustomer().getCode(),
                order.getShipDate(),
                order.getStatus().name(),
                order.getChangeSeq());
    }
}
