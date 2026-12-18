package com.batteryerp.erp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.inventory.domain.StockRepository;
import com.batteryerp.erp.sales.api.ShipmentOrderRequest;
import com.batteryerp.erp.sales.application.SalesOrderService;
import com.batteryerp.erp.sales.application.ShipmentOrderService;
import com.batteryerp.erp.sales.domain.ShipmentOrderRepository;
import com.batteryerp.erp.sales.domain.ShipmentStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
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
                "spring.datasource.url=jdbc:h2:mem:erp-sales;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=60000")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class SalesTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    SalesOrderService salesOrderService;

    @Autowired
    ShipmentOrderService shipmentOrderService;

    @Autowired
    ShipmentOrderRepository shipmentOrderRepository;

    @Autowired
    StockRepository stockRepository;

    @Test
    @DisplayName("출하지시를 릴리스하면 가용재고가 줄고 잔량 마감하면 돌아온다")
    void releaseThenCloseRestoresAvailable() throws Exception {
        adjust("3300", "5");
        String orderNo = createOrder("C", "3");
        mockMvc.perform(post("/api/sales-orders/" + orderNo + "/confirm")
                        .header("Authorization", "Bearer " + token("sales", "sales123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));
        long lineId = lineId(orderNo);
        String body = mockMvc.perform(post("/api/shipment-orders")
                        .header("Authorization", "Bearer " + token("sales", "sales123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"salesOrderLineId\":" + lineId + ",\"quantity\":3,\"shipDate\":\"2026-12-18\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String shipmentNo = text(body, "shipmentNo");
        mockMvc.perform(post("/api/shipment-orders/" + shipmentNo + "/release")
                        .header("Authorization", "Bearer " + token("sales", "sales123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RELEASED"))
                .andExpect(jsonPath("$.data.changeSeq").isNumber());
        mockMvc.perform(get("/api/stocks/by-grade").header("Authorization", "Bearer " + token("sales", "sales123")))
                .andExpect(jsonPath("$.data[?(@.grade == 'C')].available").value(2.0));
        mockMvc.perform(post("/api/shipment-orders/" + shipmentNo + "/close")
                        .header("Authorization", "Bearer " + token("sales", "sales123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
        mockMvc.perform(get("/api/stocks/by-grade").header("Authorization", "Bearer " + token("sales", "sales123")))
                .andExpect(jsonPath("$.data[?(@.grade == 'C')].available").value(5.0))
                .andExpect(jsonPath("$.data[?(@.grade == 'C')].quantity").value(5.0));
    }

    @Test
    @DisplayName("창고 계정은 수주를 등록할 수 없다")
    void warehouseCannotCreateSalesOrder() throws Exception {
        mockMvc.perform(
                        post("/api/sales-orders")
                                .header("Authorization", "Bearer " + token("warehouse", "warehouse123"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"partnerCode\":\"CUST-MOD1\",\"dueDate\":\"2026-12-20\",\"lines\":[{\"itemCode\":\"CELL-P55\",\"grade\":\"A\",\"quantity\":1}]}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("A002"));
    }

    @Test
    @DisplayName("동시에 릴리스해도 가용재고보다 많이 할당되지 않는다")
    void concurrentReleaseDoesNotOverAllocate() throws Exception {
        adjust("3200", "10");
        String orderNo = createOrder("B", "20");
        salesOrderService.confirm(orderNo);
        long lineId = salesOrderService.findAll(org.springframework.data.domain.Pageable.unpaged()).content().stream()
                .filter(order -> order.orderNo().equals(orderNo))
                .findFirst()
                .orElseThrow()
                .lines()
                .get(0)
                .id();
        List<String> shipmentNos = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            shipmentNos.add(shipmentOrderService
                    .create(new ShipmentOrderRequest(lineId, BigDecimal.ONE, LocalDate.of(2026, 12, 18)))
                    .shipmentNo());
        }
        int threads = shipmentNos.size();
        var pool = Executors.newFixedThreadPool(threads);
        var start = new CountDownLatch(1);
        var done = new CountDownLatch(threads);
        var success = new AtomicInteger();
        var rejected = new AtomicInteger();
        var other = new AtomicInteger();
        var failure = new java.util.concurrent.atomic.AtomicReference<Throwable>();
        for (String shipmentNo : shipmentNos) {
            pool.submit(() -> {
                try {
                    start.await();
                    shipmentOrderService.release(shipmentNo);
                    success.incrementAndGet();
                } catch (BusinessException e) {
                    if (e.errorCode() == ErrorCode.INSUFFICIENT_AVAILABLE) {
                        rejected.incrementAndGet();
                    } else {
                        other.incrementAndGet();
                        failure.compareAndSet(null, e);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    other.incrementAndGet();
                    failure.compareAndSet(null, e);
                } catch (RuntimeException e) {
                    other.incrementAndGet();
                    failure.compareAndSet(null, e);
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        done.await();
        pool.shutdown();
        Throwable error = failure.get();
        String detail = error == null ? "" : error + " / " + error.getCause();
        assertThat(other).as(detail).hasValue(0);
        assertThat(success).hasValue(10);
        assertThat(rejected).hasValue(10);
        var stock = stockRepository.findAllWithLocation().stream()
                .filter(row -> "3200".equals(row.getStorageLocation().getCode()))
                .findFirst()
                .orElseThrow();
        assertThat(stock.getAllocatedQuantity()).isEqualByComparingTo("10");
        assertThat(stock.available()).isEqualByComparingTo("0");
        shipmentOrderRepository.findAll().stream()
                .filter(order -> order.getStatus() == ShipmentStatus.RELEASED)
                .forEach(order -> shipmentOrderService.closeRemainder(order.getShipmentNo()));
        stock = stockRepository.findById(stock.getId()).orElseThrow();
        assertThat(stock.getAllocatedQuantity()).isEqualByComparingTo("0");
        assertThat(stock.available()).isEqualByComparingTo("10");
    }

    private void adjust(String locationCode, String quantity) throws Exception {
        mockMvc.perform(post("/api/stock-adjustments")
                        .header("Authorization", "Bearer " + token("warehouse", "warehouse123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemCode\":\"CELL-P55\",\"locationCode\":\"" + locationCode + "\",\"quantity\":"
                                + quantity + ",\"reason\":\"기초\",\"bizDate\":\"2026-12-18\"}"))
                .andExpect(status().isOk());
    }

    private String createOrder(String grade, String quantity) throws Exception {
        String body = mockMvc.perform(post("/api/sales-orders")
                        .header("Authorization", "Bearer " + token("sales", "sales123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"partnerCode\":\"CUST-MOD1\",\"dueDate\":\"2026-12-20\",\"lines\":[{\"itemCode\":\"CELL-P55\",\"grade\":\""
                                        + grade + "\",\"quantity\":" + quantity + "}]}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return text(body, "orderNo");
    }

    private long lineId(String orderNo) throws Exception {
        String body = mockMvc.perform(
                        get("/api/sales-orders").header("Authorization", "Bearer " + token("sales", "sales123")))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        int order = body.indexOf(orderNo);
        int id = body.indexOf("\"id\":", order);
        int start = id + "\"id\":".length();
        return Long.parseLong(body.substring(start, body.indexOf(',', start)).trim());
    }

    private String text(String body, String field) {
        String marker = "\"" + field + "\":\"";
        int start = body.indexOf(marker) + marker.length();
        return body.substring(start, body.indexOf('"', start));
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
