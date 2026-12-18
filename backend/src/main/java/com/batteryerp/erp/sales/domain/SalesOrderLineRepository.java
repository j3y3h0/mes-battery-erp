package com.batteryerp.erp.sales.domain;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SalesOrderLineRepository extends JpaRepository<SalesOrderLine, Long> {

    @EntityGraph(attributePaths = {"salesOrder", "salesOrder.customer", "item"})
    @Query("select l from SalesOrderLine l where l.id = :id")
    Optional<SalesOrderLine> findWithOrderById(Long id);
}
