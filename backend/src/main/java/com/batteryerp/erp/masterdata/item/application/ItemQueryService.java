package com.batteryerp.erp.masterdata.item.application;

import com.batteryerp.erp.common.api.PageResponse;
import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.masterdata.item.domain.ItemRepository;
import com.batteryerp.erp.masterdata.item.domain.ItemType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemQueryService {

    private final ItemRepository itemRepository;

    public PageResponse<ItemResponse> findAll(ItemType itemType, Pageable pageable) {
        var page =
                itemType == null ? itemRepository.findAll(pageable) : itemRepository.findByItemType(itemType, pageable);
        return PageResponse.from(page.map(ItemResponse::from));
    }

    public ItemResponse findByCode(String code) {
        return itemRepository
                .findByCode(code)
                .map(ItemResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.ITEM_NOT_FOUND, "품목을 찾을 수 없습니다: " + code));
    }
}
