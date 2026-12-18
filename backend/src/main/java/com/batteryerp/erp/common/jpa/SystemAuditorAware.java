package com.batteryerp.erp.common.jpa;

import java.util.Optional;
import org.springframework.data.domain.AuditorAware;

/**
 * 로그인 사용자가 생기기 전까지 감사 컬럼을 {@code system}으로 채운다.
 * 단계 2에서 인증 사용자로 교체한다.
 */
public class SystemAuditorAware implements AuditorAware<String> {

    public static final String SYSTEM = "system";

    @Override
    public Optional<String> getCurrentAuditor() {
        return Optional.of(SYSTEM);
    }
}
