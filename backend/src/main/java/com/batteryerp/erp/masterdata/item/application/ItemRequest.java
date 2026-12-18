package com.batteryerp.erp.masterdata.item.application;

import com.batteryerp.erp.masterdata.item.domain.ItemType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record ItemRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotNull ItemType itemType,
        @NotBlank String unit,
        @NotNull @PositiveOrZero BigDecimal safetyStock,
        boolean lotManaged,
        boolean mesManaged) {}
