package com.batteryerp.erp.inventory.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StockTransactionRepository extends JpaRepository<StockTransaction, Long> {

    @EntityGraph(attributePaths = {"item", "storageLocation"})
    @Query("select t from StockTransaction t")
    Page<StockTransaction> findPage(Pageable pageable);
}
