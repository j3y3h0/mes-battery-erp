package com.batteryerp.erp.inventory.domain;

import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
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
import jakarta.persistence.Version;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "stock")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Stock extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "storage_location_id", nullable = false)
    private StorageLocation storageLocation;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(name = "allocated_quantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal allocatedQuantity;

    @Version
    @Column(nullable = false)
    private Long version;

    public static Stock zero(Item item, StorageLocation storageLocation) {
        Stock stock = new Stock();
        stock.item = item;
        stock.storageLocation = storageLocation;
        stock.quantity = BigDecimal.ZERO;
        stock.allocatedQuantity = BigDecimal.ZERO;
        return stock;
    }

    public void apply(BigDecimal signedQuantity) {
        BigDecimal next = quantity.add(signedQuantity);
        if (next.signum() < 0) {
            throw new BusinessException(ErrorCode.NEGATIVE_STOCK);
        }
        if (next.compareTo(allocatedQuantity) < 0) throw new BusinessException(ErrorCode.INSUFFICIENT_AVAILABLE);
        quantity = next;
    }

    public BigDecimal available() {
        return quantity.subtract(allocatedQuantity);
    }

    public void allocate(BigDecimal amount) {
        if (available().compareTo(amount) < 0) {
            throw new BusinessException(ErrorCode.INSUFFICIENT_AVAILABLE);
        }
        allocatedQuantity = allocatedQuantity.add(amount);
    }

    public void releaseAllocation(BigDecimal amount) {
        if (amount.signum() <= 0 || amount.compareTo(allocatedQuantity) > 0)
            throw new BusinessException(ErrorCode.INSUFFICIENT_AVAILABLE);
        allocatedQuantity = allocatedQuantity.subtract(amount);
    }
}
