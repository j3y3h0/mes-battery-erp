package com.batteryerp.erp.sales.api;

import com.batteryerp.erp.common.api.ApiResponse;
import com.batteryerp.erp.common.api.PageResponse;
import com.batteryerp.erp.sales.application.SalesOrderResponse;
import com.batteryerp.erp.sales.application.SalesOrderService;
import com.batteryerp.erp.sales.application.ShipmentOrderResponse;
import com.batteryerp.erp.sales.application.ShipmentOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SalesController {

    private final SalesOrderService salesOrderService;
    private final ShipmentOrderService shipmentOrderService;

    @GetMapping("/sales-orders")
    public ApiResponse<PageResponse<SalesOrderResponse>> salesOrders(
            @PageableDefault(size = 50, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok(salesOrderService.findAll(pageable));
    }

    @PostMapping("/sales-orders")
    public ApiResponse<SalesOrderResponse> createSalesOrder(@Valid @RequestBody SalesOrderRequest request) {
        return ApiResponse.ok(salesOrderService.create(request));
    }

    @PostMapping("/sales-orders/{orderNo}/confirm")
    public ApiResponse<SalesOrderResponse> confirm(@PathVariable String orderNo) {
        return ApiResponse.ok(salesOrderService.confirm(orderNo));
    }

    @GetMapping("/shipment-orders")
    public ApiResponse<PageResponse<ShipmentOrderResponse>> shipmentOrders(
            @PageableDefault(size = 50, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok(shipmentOrderService.findAll(pageable));
    }

    @PostMapping("/shipment-orders")
    public ApiResponse<ShipmentOrderResponse> createShipment(@Valid @RequestBody ShipmentOrderRequest request) {
        return ApiResponse.ok(shipmentOrderService.create(request));
    }

    @PostMapping("/shipment-orders/{shipmentNo}/release")
    public ApiResponse<ShipmentOrderResponse> release(@PathVariable String shipmentNo) {
        return ApiResponse.ok(shipmentOrderService.release(shipmentNo));
    }

    @PostMapping("/shipment-orders/{shipmentNo}/close")
    public ApiResponse<ShipmentOrderResponse> close(@PathVariable String shipmentNo) {
        return ApiResponse.ok(shipmentOrderService.closeRemainder(shipmentNo));
    }
}
