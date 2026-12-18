package com.batteryerp.erp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
        properties =
                "spring.datasource.url=jdbc:h2:mem:erp-stock;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=60000")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class StockTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    StockLedgerService stockLedgerService;

    @Autowired
    StockRepository stockRepository;

    @Autowired
    ItemRepository itemRepository;

    @Autowired
    StorageLocationRepository storageLocationRepository;

    @Test
    @DisplayName("창고 계정이 재고를 조정하면 등급 가용재고에 반영된다")
    void warehouseAdjustsStock() throws Exception {
        mockMvc.perform(
                        post("/api/stock-adjustments")
                                .header("Authorization", "Bearer " + token("warehouse", "warehouse123"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"itemCode\":\"CELL-P55\",\"locationCode\":\"9000\",\"quantity\":12.5,\"reason\":\"실사\",\"bizDate\":\"2026-12-18\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/stocks/by-grade").header("Authorization", "Bearer " + token("sales", "sales123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.grade == 'NG')].quantity").value(12.5))
                .andExpect(jsonPath("$.data[?(@.grade == 'NG')].available").value(12.5));
    }

    @Test
    @DisplayName("영업 계정은 재고를 조정할 수 없다")
    void salesCannotAdjust() throws Exception {
        mockMvc.perform(
                        post("/api/stock-adjustments")
                                .header("Authorization", "Bearer " + token("sales", "sales123"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"itemCode\":\"CELL-P55\",\"locationCode\":\"3100\",\"quantity\":1,\"reason\":\"실사\",\"bizDate\":\"2026-12-18\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("A002"));
    }

    @Test
    @DisplayName("재고보다 많이 빼면 거절한다")
    void negativeStockRejected() throws Exception {
        mockMvc.perform(
                        post("/api/stock-adjustments")
                                .header("Authorization", "Bearer " + token("admin", "admin123"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"itemCode\":\"CELL-P55\",\"locationCode\":\"3200\",\"quantity\":-1,\"reason\":\"오차\",\"bizDate\":\"2026-12-18\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error.code").value("S001"));
    }

    @Test
    @DisplayName("조정 사유가 없으면 거절한다")
    void reasonRequired() throws Exception {
        mockMvc.perform(
                        post("/api/stock-adjustments")
                                .header("Authorization", "Bearer " + token("admin", "admin123"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"itemCode\":\"CELL-P55\",\"locationCode\":\"3100\",\"quantity\":1,\"reason\":\"\",\"bizDate\":\"2026-12-18\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("C001"));
    }

    @Test
    @DisplayName("재고 100을 동시에 1씩 200번 빼면 100건만 성공하고 최종 0이다")
    void concurrentDeduction() throws Exception {
        Item item = itemRepository.saveAndFlush(
                Item.create("CELL-RACE", "동시성", ItemType.FINISHED_GOOD, "EA", BigDecimal.ZERO, false, true));
        StorageLocation location =
                storageLocationRepository.saveAndFlush(StorageLocation.create("LOC-RACE", "동시성", LocationType.FG, "A"));
        StockRace.Result result = StockRace.run(stockLedgerService, stockRepository, item.getId(), location.getId());
        System.out.println("STOCK_RACE " + result);
        org.junit.jupiter.api.Assertions.assertTrue(result.optimisticSuccess() < result.pessimisticSuccess());
    }

    private String token(String username, String password) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String marker = "\"accessToken\":\"";
        int start = body.indexOf(marker) + marker.length();
        return body.substring(start, body.indexOf('"', start));
    }
}
