package com.batteryerp.erp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.batteryerp.erp.masterdata.item.domain.ItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * local 프로파일(H2 인메모리 + 더미 데이터)로 Docker 없이 실행되는 스모크 테스트.
 */
@SpringBootTest(
        properties =
                "spring.datasource.url=jdbc:h2:mem:erp-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("local")
class ErpApplicationTests {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ItemRepository itemRepository;

    private String adminToken;

    @BeforeEach
    void loginAdmin() throws Exception {
        adminToken = token("admin", "admin123");
    }

    @Test
    @DisplayName("품목 목록을 조회한다")
    void listItems() throws Exception {
        mockMvc.perform(authed(get("/api/items")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].code").value("CELL-P55"))
                .andExpect(jsonPath("$.data.content[0].mesManaged").value(true))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.totalPages").value(1))
                .andExpect(header().exists("X-Request-Id"));
    }

    @Test
    @DisplayName("요청 ID를 그대로 돌려준다")
    void echoesRequestId() throws Exception {
        mockMvc.perform(authed(get("/api/items")).header("X-Request-Id", "req-step1"))
                .andExpect(header().string("X-Request-Id", "req-step1"));
    }

    @Test
    @DisplayName("코드 내림차순 첫 페이지를 조회한다")
    void sortByCodeDesc() throws Exception {
        mockMvc.perform(authed(get("/api/items").param("sort", "code,desc").param("size", "1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.content[0].code").value("CELL-P55"));
    }

    @Test
    @DisplayName("없는 정렬 필드는 400을 반환한다")
    void rejectsUnknownSort() throws Exception {
        mockMvc.perform(authed(get("/api/items").param("sort", "nope,asc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("C001"));
    }

    @Test
    @DisplayName("품목 유형으로 필터링한다")
    void filterByItemType() throws Exception {
        mockMvc.perform(authed(get("/api/items").param("itemType", "FINISHED_GOOD")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @DisplayName("없는 품목은 404를 반환한다")
    void notFoundItem() throws Exception {
        mockMvc.perform(authed(get("/api/items/NOPE")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("I001"));
    }

    @Test
    @DisplayName("토큰 없이 품목을 조회하면 401을 반환한다")
    void rejectsAnonymous() throws Exception {
        mockMvc.perform(get("/api/items"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("A001"));
    }

    @Test
    @DisplayName("잘못된 비밀번호는 401을 반환한다")
    void rejectsBadPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("A003"));
    }

    @Test
    @DisplayName("영업 계정은 감사 로그를 볼 수 없다")
    void forbidsAuditLogForSales() throws Exception {
        mockMvc.perform(get("/api/audit-logs").header("Authorization", "Bearer " + token("sales", "sales123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("A002"));
    }

    @Test
    @DisplayName("품목 변경이 감사 로그에 남는다")
    void recordsItemAudit() throws Exception {
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(
                        "admin", null, java.util.List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        var item = itemRepository.findByCode("CELL-P55").orElseThrow();
        item.changeName("파우치형 NCM 셀 55Ah 변경");
        itemRepository.saveAndFlush(item);
        SecurityContextHolder.clearContext();

        mockMvc.perform(authed(get("/api/audit-logs")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(org.hamcrest.Matchers.greaterThan(0)))
                .andExpect(jsonPath("$.data.content[0].entityName").value("Item"))
                .andExpect(jsonPath("$.data.content[0].changedBy").value("admin"));
        assertThat(itemRepository.findByCode("CELL-P55").orElseThrow().getName())
                .isEqualTo("파우치형 NCM 셀 55Ah 변경");
    }

    private MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + adminToken);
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
