package com.batteryerp.erp.sales.domain;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ShipmentOrderRepository extends JpaRepository<ShipmentOrder, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ShipmentOrder s where s.shipmentNo = :shipmentNo")
    Optional<ShipmentOrder> findForUpdate(String shipmentNo);

    @Query("""
            select coalesce(sum(case when s.status = com.batteryerp.erp.sales.domain.ShipmentStatus.CLOSED then s.shippedQuantity else s.quantity end), 0) from ShipmentOrder s
            where s.salesOrderLine.id = :lineId
            """)
    BigDecimal sumOpenQuantity(long lineId);
}
