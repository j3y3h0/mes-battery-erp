package com.batteryerp.erp.masterdata.item.application;

import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.masterdata.item.domain.ItemRepository;
import com.batteryerp.erp.masterdata.item.domain.ItemType;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemQueryService {

    private final ItemRepository itemRepository;

    public List<ItemResponse> findAll(ItemType itemType) {
        var items = itemType == null
                ? itemRepository.findAllByOrderByCode()
                : itemRepository.findAllByItemTypeOrderByCode(itemType);
        return items.stream().map(ItemResponse::from).toList();
    }

    public ItemResponse findByCode(String code) {
        return itemRepository.findByCode(code)
                .map(ItemResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.ITEM_NOT_FOUND, "품목을 찾을 수 없습니다: " + code));
    }
}
