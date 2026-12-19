package com.batteryerp.erp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.DockerClientFactory;

@SpringBootTest(
        properties = {
            "mes.api-key=test-writer",
            "mes.read-key=test-reader",
            "spring.flyway.locations=classpath:db/migration/common,classpath:db/migration/{vendor},classpath:db/seed"
        })
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@EnabledIf("dockerAvailable")
class MesPostgresTests {
    @Autowired
    MockMvc mvc;

    static boolean dockerAvailable() {
        return DockerClientFactory.instance().isDockerAvailable();
    }

    @Test
    void concurrentReplay() throws Exception {
        String body = """
        {"messageId":"INV:pg","movementType":"Receive","itemCode":"CELL-P55","quantity":5,"fromLocation":"OUTSIDE","toLocation":"F1-IN","at":"2027-01-01T00:00:00Z"}
        """;
        String path = "/erp/v1/inventory-movements";
        mvc.perform(post(path)
                        .header("X-Api-Key", "test-reader")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is4xxClientError());
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(4)) {
            Callable<String> writer = () -> {
                start.await();
                return mvc.perform(post(path)
                                .header("X-Api-Key", "test-writer")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
            };
            var replies = new java.util.ArrayList<Future<String>>();
            for (int i = 0; i < 4; i++) replies.add(pool.submit(writer));
            start.countDown();
            int accepted = 0;
            for (var future : replies) {
                var reply = future.get(30, TimeUnit.SECONDS);
                if (reply.contains("ACCEPTED")) accepted++;
                else assertThat(reply).contains("DUPLICATE");
            }
            assertThat(accepted).isOne();
        }
        mvc.perform(get("/erp/v1/stock").header("X-Api-Key", "test-reader"))
                .andExpect(jsonPath("$[0].quantity").value(5));
    }
}
