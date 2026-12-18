package com.batteryerp.erp.inventory.application;

import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.inventory.api.StockAdjustmentRequest;
import com.batteryerp.erp.inventory.domain.StockMovement;
import com.batteryerp.erp.masterdata.item.domain.Item;
import com.batteryerp.erp.masterdata.item.domain.ItemRepository;
import com.batteryerp.erp.masterdata.location.domain.StorageLocation;
import com.batteryerp.erp.masterdata.location.domain.StorageLocationRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StockAdjustmentService {

    private final ItemRepository itemRepository;
    private final StorageLocationRepository storageLocationRepository;
    private final StockLedgerService stockLedgerService;

    public void adjust(StockAdjustmentRequest request) {
        if (request.quantity().signum() == 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "조정 수량은 0일 수 없습니다.");
        }
        Item item = itemRepository
                .findByCode(request.itemCode())
                .orElseThrow(
                        () -> new BusinessException(ErrorCode.ITEM_NOT_FOUND, "품목을 찾을 수 없습니다: " + request.itemCode()));
        StorageLocation location = storageLocationRepository
                .findByCode(request.locationCode())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.LOCATION_NOT_FOUND, "저장위치를 찾을 수 없습니다: " + request.locationCode()));
        stockLedgerService.post(List.of(new StockMovement(
                item.getId(),
                location.getId(),
                request.quantity(),
                "ADJUST",
                "MANUAL",
                UUID.randomUUID().toString(),
                request.reason(),
                request.bizDate())));
    }
}
