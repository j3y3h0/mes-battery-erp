package com.batteryerp.erp.common.error;

import org.springframework.http.HttpStatus;

/**
 * 오류 코드. 앞글자가 도메인이다.
 *
 * <ul>
 *   <li>C 공통
 *   <li>I 품목
 *   <li>S 재고
 *   <li>P 거래처
 *   <li>L 저장위치
 *   <li>O 수주
 *   <li>H 출하
 *   <li>R 생산
 *   <li>G MES 연동
 *   <li>A 인증
 *   <li>B 마감
 * </ul>
 *
 * 번호는 도메인 안에서 001부터. 900번은 충돌, 999번은 예기치 않은 오류로 비워 둔다.
 */
public enum ErrorCode {
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "입력값이 올바르지 않습니다."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "C002", "대상을 찾을 수 없습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C999", "서버 오류가 발생했습니다."),

    ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "I001", "품목을 찾을 수 없습니다."),
    DUPLICATE_ITEM(HttpStatus.CONFLICT, "I002", "이미 있는 품목 코드입니다."),

    NEGATIVE_STOCK(HttpStatus.UNPROCESSABLE_CONTENT, "S001", "재고가 부족합니다."),
    LOCATION_NOT_FOUND(HttpStatus.NOT_FOUND, "L001", "저장위치를 찾을 수 없습니다."),

    SALES_ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "O001", "수주를 찾을 수 없습니다."),
    INVALID_SALES_TRANSITION(HttpStatus.CONFLICT, "O002", "수주 상태를 바꿀 수 없습니다."),
    SALES_QUANTITY_EXCEEDED(HttpStatus.UNPROCESSABLE_CONTENT, "O003", "수주 잔량을 넘습니다."),
    NOT_A_CUSTOMER(HttpStatus.UNPROCESSABLE_CONTENT, "P001", "고객 거래처가 아닙니다."),

    INSUFFICIENT_AVAILABLE(HttpStatus.UNPROCESSABLE_CONTENT, "H001", "등급 가용재고가 부족합니다."),
    SHIPMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "H002", "출하지시를 찾을 수 없습니다."),
    INVALID_SHIPMENT_TRANSITION(HttpStatus.CONFLICT, "H003", "출하지시 상태를 바꿀 수 없습니다."),

    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "A001", "인증이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "A002", "권한이 없습니다."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "A003", "아이디 또는 비밀번호가 올바르지 않습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    ErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public String message() {
        return message;
    }
}
