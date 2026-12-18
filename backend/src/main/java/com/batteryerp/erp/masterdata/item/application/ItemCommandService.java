package com.batteryerp.erp.masterdata.item.application;

import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.masterdata.item.domain.Item;
import com.batteryerp.erp.masterdata.item.domain.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ItemCommandService {

    private final ItemRepository itemRepository;

    @Transactional
    public ItemResponse create(ItemRequest request) {
        if (itemRepository.existsByCode(request.code())) {
            throw new BusinessException(ErrorCode.DUPLICATE_ITEM);
        }
        Item item = itemRepository.save(Item.create(
                request.code(),
                request.name(),
                request.itemType(),
                request.unit(),
                request.safetyStock(),
                request.lotManaged(),
                request.mesManaged()));
        return ItemResponse.from(item);
    }

    @Transactional
    public ItemResponse update(String code, ItemRequest request) {
        Item item = itemRepository
                .findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.ITEM_NOT_FOUND, "품목을 찾을 수 없습니다: " + code));
        item.change(
                request.name(),
                request.itemType(),
                request.unit(),
                request.safetyStock(),
                request.lotManaged(),
                request.mesManaged());
        return ItemResponse.from(item);
    }

    @Transactional
    public ItemResponse deactivate(String code) {
        Item item = itemRepository
                .findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.ITEM_NOT_FOUND, "품목을 찾을 수 없습니다: " + code));
        item.deactivate();
        return ItemResponse.from(item);
    }
}
