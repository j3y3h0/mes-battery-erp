package com.batteryerp.erp.common.api;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * 목록 API의 공통 페이징 응답.
 * page는 0부터 시작한다. 정렬은 {@code sort=필드,asc|desc} 를 반복할 수 있다.
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
