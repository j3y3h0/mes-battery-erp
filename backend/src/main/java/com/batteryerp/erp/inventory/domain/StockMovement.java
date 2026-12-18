package com.batteryerp.erp.inventory.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StockMovement(
        long itemId,
        long locationId,
        BigDecimal signedQuantity,
        String movementType,
        String sourceType,
        String sourceRef,
        String reason,
        LocalDate bizDate) {}
