package com.batteryerp.erp.sales.api;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ShipmentOrderRequest(
        @NotNull Long salesOrderLineId,
        @NotNull BigDecimal quantity,
        @NotNull LocalDate shipDate) {}
