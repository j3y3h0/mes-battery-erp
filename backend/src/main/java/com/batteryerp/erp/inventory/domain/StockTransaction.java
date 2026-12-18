package com.batteryerp.erp.inventory.domain;

import com.batteryerp.erp.common.jpa.BaseEntity;
import com.batteryerp.erp.masterdata.item.domain.Item;
import com.batteryerp.erp.masterdata.location.domain.StorageLocation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "stock_transaction")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockTransaction extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "storage_location_id", nullable = false)
    private StorageLocation storageLocation;

    @Column(name = "signed_quantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal signedQuantity;

    @Column(name = "movement_type", nullable = false, length = 30)
    private String movementType;

    @Column(name = "source_type", nullable = false, length = 30)
    private String sourceType;

    @Column(name = "source_ref", nullable = false, length = 100)
    private String sourceRef;

    @Column(length = 200)
    private String reason;

    @Column(name = "biz_date", nullable = false)
    private LocalDate bizDate;

    public static StockTransaction record(Stock stock, StockMovement movement) {
        StockTransaction tx = new StockTransaction();
        tx.item = stock.getItem();
        tx.storageLocation = stock.getStorageLocation();
        tx.signedQuantity = movement.signedQuantity();
        tx.movementType = movement.movementType();
        tx.sourceType = movement.sourceType();
        tx.sourceRef = movement.sourceRef();
        tx.reason = movement.reason();
        tx.bizDate = movement.bizDate();
        return tx;
    }
}
