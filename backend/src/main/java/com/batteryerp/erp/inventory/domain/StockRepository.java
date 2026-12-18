package com.batteryerp.erp.inventory.domain;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StockRepository extends JpaRepository<Stock, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.item.id = :itemId and s.storageLocation.id = :locationId")
    Optional<Stock> findForUpdate(long itemId, long locationId);

    @Query("select s from Stock s where s.item.id = :itemId and s.storageLocation.id = :locationId")
    Optional<Stock> findByItemIdAndStorageLocationId(long itemId, long locationId);

    @EntityGraph(attributePaths = {"item", "storageLocation"})
    @Query("select s from Stock s")
    Page<Stock> findPage(Pageable pageable);

    @Query("""
            select l.grade, sum(s.quantity), sum(s.quantity - s.allocatedQuantity)
            from Stock s join s.storageLocation l
            group by l.grade
            order by l.grade
            """)
    List<Object[]> summarizeByGrade();

    @EntityGraph(attributePaths = "storageLocation")
    @Query("select s from Stock s")
    List<Stock> findAllWithLocation();
}
