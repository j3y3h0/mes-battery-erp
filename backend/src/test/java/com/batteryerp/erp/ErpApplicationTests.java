package com.batteryerp.erp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * local 프로파일(H2 인메모리 + 더미 데이터)로 Docker 없이 실행되는 스모크 테스트.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:erp-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class ErpApplicationTests {

    @Autowired
    MockMvc mockMvc;

    @Test
    @DisplayName("품목 목록을 조회한다")
    void listItems() throws Exception {
        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(16));
    }

    @Test
    @DisplayName("품목 유형으로 필터링한다")
    void filterByItemType() throws Exception {
        mockMvc.perform(get("/api/items").param("itemType", "FINISHED_GOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3));
    }

    @Test
    @DisplayName("없는 품목은 404를 반환한다")
    void notFoundItem() throws Exception {
        mockMvc.perform(get("/api/items/NOPE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("I001"));
    }
}
