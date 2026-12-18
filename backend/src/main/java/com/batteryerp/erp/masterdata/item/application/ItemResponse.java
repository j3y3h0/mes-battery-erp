package com.batteryerp.erp.masterdata.item.application;

import com.batteryerp.erp.masterdata.item.domain.Item;
import com.batteryerp.erp.masterdata.item.domain.ItemType;
import java.math.BigDecimal;

public record ItemResponse(
        Long id,
        String code,
        String name,
        ItemType itemType,
        String unit,
        BigDecimal safetyStock,
        boolean lotManaged,
        boolean mesManaged,
        boolean active) {
    public static ItemResponse from(Item item) {
        return new ItemResponse(
                item.getId(),
                item.getCode(),
                item.getName(),
                item.getItemType(),
                item.getUnit(),
                item.getSafetyStock(),
                item.isLotManaged(),
                item.isMesManaged(),
                item.isActive());
    }
}
