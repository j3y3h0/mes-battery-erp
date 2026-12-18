package com.batteryerp.erp.sales.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {

    @EntityGraph(attributePaths = {"customer", "lines", "lines.item"})
    Optional<SalesOrder> findByOrderNo(String orderNo);
}
