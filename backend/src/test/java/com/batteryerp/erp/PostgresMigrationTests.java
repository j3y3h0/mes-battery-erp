package com.batteryerp.erp;

import static org.assertj.core.api.Assertions.assertThat;

import com.batteryerp.erp.masterdata.item.domain.ItemRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.DockerClientFactory;

/**
 * 실제 PostgreSQL(Testcontainers)에서 Flyway 마이그레이션과 JPA 스키마 검증이 통과하는지 확인한다.
 * Docker가 없으면 건너뛴다. CI에서는 항상 실행된다.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@EnabledIf("dockerAvailable")
class PostgresMigrationTests {

    @Autowired
    ItemRepository itemRepository;

    static boolean dockerAvailable() {
        return DockerClientFactory.instance().isDockerAvailable();
    }

    @Test
    @DisplayName("마이그레이션과 스키마 검증이 통과한다")
    void migrateAndValidateSchema() {
        // test 프로파일은 seed를 넣지 않으므로 비어 있어야 한다.
        assertThat(itemRepository.count()).isZero();
    }
}
