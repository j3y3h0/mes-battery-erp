package com.batteryerp.erp;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
        properties =
                "spring.datasource.url=jdbc:h2:mem:erp-mes;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=60000")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class MesTests {
    @Autowired
    MockMvc mockMvc;

    private String auth() throws Exception {
        return "Bearer " + token("planner", "planner123");
    }

    private void release(String no) throws Exception {
        mockMvc.perform(post("/api/production-orders")
                        .header("Authorization", auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
{"erpOrderNo":"%s","itemCode":"CELL-P55","quantity":10,"dueDate":"2027-10-12"}
""".formatted(no)))
                .andExpect(status().isOk());
    }

    @Test
    void orderFeed() throws Exception {
        release("O1");
        String cursor = mockMvc.perform(get("/erp/v1/work-orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders[?(@.erpOrderNo=='O1')].status")
                        .value(org.hamcrest.Matchers.hasItem("RELEASED")))
                .andReturn()
                .getResponse()
                .getContentAsString()
                .split("nextCursor\":")[1]
                .split("}")[0];
        mockMvc.perform(post("/api/production-orders/O1/cancel").header("Authorization", auth()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/erp/v1/work-orders").param("cursor", cursor))
                .andExpect(jsonPath("$.orders[0].status").value("CANCELLED"));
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

    private void send(String path, String body, String expected) throws Exception {
        mockMvc.perform(post("/erp/v1/" + path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expected.equals("REJECTED") ? 422 : 200))
                .andExpect(jsonPath("$.status").value(expected));
    }

    @Test
    void reports() throws Exception {
        release("O2");
        String body = """
 {"messageId":"P1","workOrderNo":"WO-O2","erpOrderNo":"O2","itemCode":"CELL-P55","goodQty":8,"defectQty":2,"goodByGrade":{},"reportedAt":"2027-10-12T10:00:00Z"}
 """;
        send("production-reports", body, "ACCEPTED");
        send("production-reports", body, "DUPLICATE");
        send("production-reports", body.replace("P1", "P2").replace("T10", "T09"), "STALE");
        mockMvc.perform(get("/erp/v1/production-reports/O2"))
                .andExpect(jsonPath("$.messageId").value("P1"));
        mockMvc.perform(post("/api/production-orders/O2/cancel").header("Authorization", auth()))
                .andExpect(status().isConflict());
    }
}
