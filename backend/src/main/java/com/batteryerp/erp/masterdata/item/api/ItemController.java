package com.batteryerp.erp.masterdata.item.api;

import com.batteryerp.erp.common.api.ApiResponse;
import com.batteryerp.erp.common.api.PageResponse;
import com.batteryerp.erp.masterdata.item.application.ItemCommandService;
import com.batteryerp.erp.masterdata.item.application.ItemQueryService;
import com.batteryerp.erp.masterdata.item.application.ItemRequest;
import com.batteryerp.erp.masterdata.item.application.ItemResponse;
import com.batteryerp.erp.masterdata.item.domain.ItemType;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "품목", description = "품목 마스터")
@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
public class ItemController {

    private final ItemQueryService itemQueryService;
    private final ItemCommandService itemCommandService;

    @Operation(summary = "품목 목록 조회")
    @GetMapping
    public ApiResponse<PageResponse<ItemResponse>> list(
            @RequestParam(required = false) ItemType itemType,
            @PageableDefault(size = 50, sort = "code", direction = Sort.Direction.ASC) Pageable pageable) {
        return ApiResponse.ok(itemQueryService.findAll(itemType, pageable));
    }

    @Operation(summary = "품목 단건 조회")
    @GetMapping("/{code}")
    public ApiResponse<ItemResponse> get(@PathVariable String code) {
        return ApiResponse.ok(itemQueryService.findByCode(code));
    }

    @Operation(summary = "품목 등록")
    @PostMapping
    public ApiResponse<ItemResponse> create(@Valid @RequestBody ItemRequest request) {
        return ApiResponse.ok(itemCommandService.create(request));
    }

    @Operation(summary = "품목 수정")
    @PutMapping("/{code}")
    public ApiResponse<ItemResponse> update(@PathVariable String code, @Valid @RequestBody ItemRequest request) {
        return ApiResponse.ok(itemCommandService.update(code, request));
    }

    @Operation(summary = "품목 비활성화")
    @PostMapping("/{code}/deactivate")
    public ApiResponse<ItemResponse> deactivate(@PathVariable String code) {
        return ApiResponse.ok(itemCommandService.deactivate(code));
    }
}
