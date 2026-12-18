package com.batteryerp.erp;

import com.batteryerp.erp.inventory.application.StockLedgerService;
import com.batteryerp.erp.inventory.domain.StockRepository;
import com.batteryerp.erp.masterdata.item.domain.Item;
import com.batteryerp.erp.masterdata.item.domain.ItemRepository;
import com.batteryerp.erp.masterdata.item.domain.ItemType;
import com.batteryerp.erp.masterdata.location.domain.LocationType;
import com.batteryerp.erp.masterdata.location.domain.StorageLocation;
import com.batteryerp.erp.masterdata.location.domain.StorageLocationRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.DockerClientFactory;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@EnabledIf("dockerAvailable")
class StockPostgresConcurrencyTests {

    @Autowired
    StockLedgerService stockLedgerService;

    @Autowired
    StockRepository stockRepository;

    @Autowired
    ItemRepository itemRepository;

    @Autowired
    StorageLocationRepository storageLocationRepository;

    static boolean dockerAvailable() {
        return DockerClientFactory.instance().isDockerAvailable();
    }

    @Test
    @DisplayName("PostgreSQL에서 동시 차감 200건 중 100건만 성공하고 최종 0이다")
    void concurrentDeductionOnPostgres() throws Exception {
        Item item = itemRepository.saveAndFlush(
                Item.create("CELL-RACE", "동시성", ItemType.FINISHED_GOOD, "EA", BigDecimal.ZERO, false, true));
        StorageLocation location =
                storageLocationRepository.saveAndFlush(StorageLocation.create("LOC-RACE", "동시성", LocationType.FG, "A"));
        StockRace.run(stockLedgerService, stockRepository, item.getId(), location.getId());
    }
}
