package com.batteryerp.erp.inventory.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record StockAdjustmentRequest(
        @NotBlank String itemCode,
        @NotBlank String locationCode,
        @NotNull BigDecimal quantity,
        @NotBlank String reason,
        @NotNull LocalDate bizDate) {}
