package com.batteryerp.erp.masterdata.item.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemRepository extends JpaRepository<Item, Long> {

    Optional<Item> findByCode(String code);

    List<Item> findAllByItemTypeOrderByCode(ItemType itemType);

    List<Item> findAllByOrderByCode();
}
