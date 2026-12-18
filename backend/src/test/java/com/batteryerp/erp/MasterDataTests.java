package com.batteryerp.erp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.batteryerp.erp.common.document.DocumentNumberService;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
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
                "spring.datasource.url=jdbc:h2:mem:erp-master;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=60000")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class MasterDataTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    DocumentNumberService documentNumberService;

    @Test
    @DisplayName("MES 저장위치 매핑이 ERP_INTERFACE §4와 같다")
    void locationMappingMatchesMes() throws Exception {
        mockMvc.perform(get("/api/location-mappings").header("Authorization", "Bearer " + token("sales", "sales123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(7))
                .andExpect(jsonPath("$.data[?(@.externalCode == 'OUTSIDE')].erpCode")
                        .value("EXT"))
                .andExpect(jsonPath("$.data[?(@.externalCode == 'OUTSIDE')].external")
                        .value(true))
                .andExpect(
                        jsonPath("$.data[?(@.externalCode == 'F1-IN')].erpCode").value("1100"))
                .andExpect(jsonPath("$.data[?(@.externalCode == 'F1-WIP')].erpCode")
                        .value("1200"))
                .andExpect(
                        jsonPath("$.data[?(@.externalCode == 'FG-A')].erpCode").value("3100"))
                .andExpect(
                        jsonPath("$.data[?(@.externalCode == 'FG-B')].erpCode").value("3200"))
                .andExpect(
                        jsonPath("$.data[?(@.externalCode == 'FG-C')].erpCode").value("3300"))
                .andExpect(
                        jsonPath("$.data[?(@.externalCode == 'SCRAP')].erpCode").value("9000"));
    }

    @Test
    @DisplayName("영업 계정은 품목을 등록할 수 없다")
    void salesCannotCreateItem() throws Exception {
        mockMvc.perform(
                        post("/api/items")
                                .header("Authorization", "Bearer " + token("sales", "sales123"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"code\":\"CELL-X\",\"name\":\"x\",\"itemType\":\"FINISHED_GOOD\",\"unit\":\"EA\",\"safetyStock\":0,\"lotManaged\":false,\"mesManaged\":true}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("A002"));
    }

    @Test
    @DisplayName("이미 있는 품목 코드는 다시 등록할 수 없다")
    void duplicateItemCode() throws Exception {
        mockMvc.perform(
                        post("/api/items")
                                .header("Authorization", "Bearer " + token("admin", "admin123"))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"code\":\"CELL-P55\",\"name\":\"중복\",\"itemType\":\"FINISHED_GOOD\",\"unit\":\"EA\",\"safetyStock\":0,\"lotManaged\":false,\"mesManaged\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("I002"));
    }

    @Test
    @DisplayName("동시에 채번해도 번호가 겹치지 않는다")
    void concurrentDocumentNumbers() throws Exception {
        int threads = 40;
        var pool = Executors.newFixedThreadPool(threads);
        var start = new CountDownLatch(1);
        var done = new CountDownLatch(threads);
        Set<Integer> numbers = ConcurrentHashMap.newKeySet();
        var failures = new ConcurrentHashMap<Integer, Throwable>();
        for (int i = 0; i < threads; i++) {
            int worker = i;
            pool.submit(() -> {
                try {
                    start.await();
                    numbers.add(documentNumberService.next("SALES_ORDER", "202612"));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    failures.put(worker, e);
                } catch (RuntimeException e) {
                    failures.put(worker, e);
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        done.await();
        pool.shutdown();
        assertThat(failures).isEmpty();
        assertThat(numbers).hasSize(threads);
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
