package com.batteryerp.erp.sales.application;

import com.batteryerp.erp.sales.domain.SalesOrder;
import com.batteryerp.erp.sales.domain.SalesOrderLine;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SalesOrderResponse(
        Long id,
        String orderNo,
        String partnerCode,
        String partnerName,
        LocalDate dueDate,
        String status,
        List<Line> lines) {

    public record Line(Long id, int lineNo, String itemCode, String grade, BigDecimal quantity) {
        static Line from(SalesOrderLine line) {
            return new Line(
                    line.getId(), line.getLineNo(), line.getItem().getCode(), line.getGrade(), line.getQuantity());
        }
    }

    static SalesOrderResponse from(SalesOrder order) {
        return new SalesOrderResponse(
                order.getId(),
                order.getOrderNo(),
                order.getCustomer().getCode(),
                order.getCustomer().getName(),
                order.getDueDate(),
                order.getStatus().name(),
                order.getLines().stream().map(Line::from).toList());
    }
}
