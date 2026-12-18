# 단계별 작업순서 요청서

각 단계는 **그대로 복사해서 작업 요청(이슈, PR, AI 에이전트 프롬프트)으로 쓸 수 있게** 작성했다.
한 단계 = 브랜치 하나 = PR 하나를 원칙으로 한다.

## 공통 규칙 (모든 단계에 적용)

- 브랜치: `feat/step{번호}-{주제}` (예: `feat/step4-inventory`)
- 커밋: `feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `chore:` 접두어
- 완료 조건 공통
  - `cd backend && ./gradlew build` 통과
  - `cd frontend && npm run lint && npm run build` 통과
  - DB 없이 `./gradlew bootRun` 으로 기동되고, 새 기능에 맞는 더미 데이터가 `db/seed`에 추가되어 있음
  - 새 API는 MSW 핸들러도 같이 추가 (`npm run dev:mock` 에서 화면 확인 가능)
  - 스키마 변경은 Flyway 새 버전 파일로만 (기존 파일 수정 금지)
  - `docs/01-development-plan.md`의 해당 항목 상태(✅) 갱신
- 테스트 메서드명은 영문 + `@DisplayName("한글 설명")`
- Windows(`scripts\windows\dev.cmd`)에서도 실행되는지 깨지지 않게 유지 (OS 의존 경로/명령 금지)
- 화면 목록은 공통 `DataGrid` 사용

> 범위: 화성 공장 중심(B-0), 출하는 IF-05 (2026-12-15 결정). 진행 순서(A-1 수직 슬라이스)·인증 시점(A-2)이 결정되면 순서를 다시 조정한다.

---

## 단계 0. 초기 셋팅 ✅ 완료

**한 것**
- Spring Boot 4.2 / Java 21 / Gradle 백엔드, 프로파일 `local`(H2) · `dev`(PostgreSQL) · `test`(Testcontainers) · `prod`
- Flyway `common` / `{vendor}` / `seed` 구조, 품목 테이블 + 이차전지 품목 더미 16건
- 공통 응답 `ApiResponse`, `ErrorCode`, `BusinessException`, `GlobalExceptionHandler`, JPA Auditing
- 샘플 API: `GET /api/items`, `GET /api/items/{code}`
- Vite + React + TS 프론트, React Router, TanStack Query, MSW mock 모드, Vite proxy
- docker-compose(PostgreSQL 17), GitHub Actions CI
- AG Grid Community 공통 `DataGrid` (한국어 locale, 테마, 컬럼 타입), 품목 화면 적용
- Windows 로컬 실행: `scripts/windows/*.cmd`, `backend/.env` 기반 DB 접속 정보, `-Pprofile=` 프로파일 지정, UTF-8/줄바꿈 고정
- 설계 보강 제안: `docs/03-design-review.md`

---

## 단계 1. 개발 규약 · 공통 모듈 보강 ✅ 완료

**목표**: 이후 단계에서 반복될 코드를 먼저 정리한다.

**작업**
- [x] 페이징 응답 `PageResponse<T>` (content, page, size, totalElements, totalPages) + 정렬 파라미터 규약
- [x] `ErrorCode` 도메인별 분리 기준 정리 (공통 `C`, 품목 `I`, 재고 `S` ...)
- [x] 요청 로깅 필터 (요청 ID `X-Request-Id` → MDC)
- [x] `BaseEntity` 확장: `createdBy`, `updatedBy` (단계 2 인증 전까지는 `system`으로 채움, `AuditorAware`)
- [x] 프론트: `openapi-typescript`로 `/v3/api-docs` → `src/api/schema.d.ts` 생성 스크립트 (`npm run gen:api`)
- [x] 프론트: 공통 에러 토스트, 로딩 처리
- [x] 프론트: 라우트 lazy loading (AG Grid 포함 번들 분할)
- [x] 프론트: `DataGrid` 확장 - CSV 내보내기 버튼, 편집 가능 그리드(문서 라인 입력용) 패턴, Infinite Row Model 래퍼
- [x] Spotless(Java) 또는 Checkstyle 중 하나 도입, CI에 포함
- [x] `docs/conventions.md` 작성 (패키지 규칙, 네이밍, API URL 규칙, 커밋 규칙)

**완료 기준**
- 품목 목록 API가 `PageResponse`로 응답, 프론트가 생성된 타입으로 호출
- 공통 완료 조건 충족

**요청 문구**
> 단계 1을 진행해줘. `docs/02-task-requests.md`의 단계 1 작업 항목을 모두 구현하고, 기존 품목 조회 API를 페이징 응답으로 바꿔줘. openapi-typescript로 프론트 타입을 생성해서 품목 화면이 생성 타입을 쓰게 해줘.

---

## 단계 2. 인증/권한 · 감사 로그 · 공통 UI ✅ 완료

**목표**: 로그인과 권한에 따른 메뉴/API 접근 제어, 변경 이력 기록, ERP다운 공통 화면 틀.

**작업**
- [x] `spring-boot-starter-security` 추가, JWT(Access 30분 / Refresh 7일)
- [x] 사용자/역할 테이블: `ADMIN`, `SALES`(수주/출하지시), `PLANNER`(생산계획/생산오더), `WAREHOUSE`(재고 조정), `INTEGRATION`(I/F 모니터)
- [x] seed: 역할별 테스트 계정 5개 (README에 계정 안내)
- [x] `AuditorAware`를 로그인 사용자로 교체
- [x] Hibernate Envers로 주요 엔티티 변경 이력 저장, `GET /api/audit-logs` 조회 API
- [x] local 프로파일에서 `/h2-console`, `/swagger-ui` 접근 허용
- [x] 프론트: 로그인 화면, 토큰 저장/갱신, 권한별 메뉴 노출, 401 시 로그인 이동
- [x] MSW: 로그인/토큰 핸들러

**완료 기준**
- 권한 없는 API 호출 시 403, 테스트로 검증
- 공통 완료 조건 충족

**요청 문구**
> 단계 2를 진행해줘. Spring Security + JWT 인증, 역할 기반 권한, Envers 감사 로그를 구현하고, 프론트에 로그인 화면과 권한별 메뉴를 붙여줘.

---

## 단계 3. 기준정보

**목표**: 화성 공장 ERP의 마스터 데이터와 MES 매핑.

**작업**
- [ ] 품목 CRUD (코드 중복 검증, 사용 중 품목 비활성화만 허용), `mes_managed` 플래그
- [ ] seed 교체: 원자재/반제품 더미 제거, `CELL-P55`(EA, `mes_managed=true`) 중심으로
- [ ] 등급 비율 기준 `grade_yield_standard` (A 85% 등, 적용 시작일) — MES `docs/business/FACTORY.md` 가정값과 맞춤
- [ ] 저장위치: `1100`(투입대기) `1200`(재공) `3100/3200/3300`(등급 A/B/C) `9000`(폐기), 유형/등급 속성
- [ ] MES 위치 매핑 마스터 (`OUTSIDE→EXT`, `F1-IN→1100`, `F1-WIP→1200`, `FG-A/B/C→3100/3200/3300`, `SCRAP→9000`)
- [ ] 거래처: 고객(모듈 공장) `CUST-MOD1` 등, 공급처(조립동)
- [ ] 문서번호 채번 `document_sequence` (행 잠금, 동시 채번 테스트)
- [ ] 프론트: 품목, 등급 비율, 저장위치/매핑, 거래처 화면 (React Hook Form + Zod)

**완료 기준**
- 매핑 표가 MES `ERP_INTERFACE.md` §4와 일치 (테스트로 고정)
- 동시 채번 중복 0건
- 공통 완료 조건 충족

**요청 문구**
> 단계 3을 진행해줘. 품목(mes_managed), 등급 비율 기준, 저장위치, MES 위치 매핑, 거래처, 문서번호 채번을 구현하고 seed를 CELL-P55 중심으로 바꿔줘. 매핑 표는 MES ERP_INTERFACE.md §4와 같아야 해.

---

## 단계 4. 재고 · 동시성 ⭐

**목표**: 저장위치 재고와 원장, 동시성.

**작업**
- [ ] `stock`(품목 × 저장위치, `version`), `stock_transaction`(원장, 부호 있는 수량, 출처 유형/참조, `biz_date`)
- [ ] 재고 변경 서비스 단일 진입점 `StockLedgerService.post(movements)`: 관련 행 (품목, 위치) 순서로 `FOR UPDATE`, 음수 금지
- [ ] ERP 수기 재고 조정 (사유 필수) — MES 대사 `MISMATCH` 시연용
- [ ] 등급별 가용재고 = 재고 − 할당 (할당은 단계 5에서 채움)
- [ ] 동시성 테스트: 재고 100에 동시 차감 200건(각 1) → 성공 100, 최종 0 (Testcontainers). 비관적 락 vs 낙관적 락 비교 → `docs/adr/0001-stock-locking.md`
- [ ] 조회: 저장위치별 현재고, 원장, 등급별 재고 요약
- [ ] 프론트: 현재고(등급별), 원장, 수기 조정 화면

**완료 기준**
- 동시성 테스트 통과, ADR 작성
- 공통 완료 조건 충족

**요청 문구**
> 단계 4를 진행해줘. 저장위치 재고와 원장, 단일 진입점 재고 서비스(정렬 잠금, 음수 금지), 수기 조정을 구현하고 비관적/낙관적 락을 동시 차감 테스트로 비교해서 docs/adr/0001-stock-locking.md에 정리해줘.

---

## 단계 5. 영업 (수주 · 출하지시)

**목표**: 등급별 수요와 출하지시.

**작업**
- [ ] 수주: 고객, 납기, 라인 = 품목 × 등급(A/B/C) × 수량. 상태 `DRAFT → CONFIRMED → PARTIALLY_SHIPPED → SHIPPED / CLOSED`
- [ ] 출하지시: 수주 라인에서 생성, `DRAFT → RELEASED → PARTIALLY_SHIPPED → SHIPPED / CLOSED`
- [ ] 릴리스 시 등급 가용재고 할당 (부족 시 거절), 동시 릴리스 할당 초과 0건 테스트
- [ ] 릴리스/잔량 마감 시 `change_seq` (카운터 `shipment-order-change`, 행 잠금)
- [ ] 결재: 수주 확정 (선택)
- [ ] 프론트: 수주 목록/등록, 출하지시 목록/릴리스/잔량 마감, 등급별 가용재고 표시

**완료 기준**
- 할당/잔량 마감 후 가용재고 정합성 테스트
- 공통 완료 조건 충족

**요청 문구**
> 단계 5를 진행해줘. 등급별 수주와 출하지시를 구현하고, 출하지시 릴리스 시 등급 가용재고 할당(동시 릴리스 초과 0건)과 change_seq 부여까지 해줘. 출하 확정은 단계 8에서 IF-03 Ship으로 처리할 거라 지금은 상태만 만들어줘.

---

## 단계 6. 생산계획 · 생산오더

**목표**: 수주를 MES가 가져갈 생산오더로 연결.

**작업**
- [ ] 등급 수율 기반 생산 수량: 등급별 순수요(수주 − 가용재고) ÷ 예상 등급 비율 → 최댓값, 하위 등급 과생산 예상치 표시
- [ ] 생산계획 → 일 생산오더 (기본 3,200셀/일, 라인 `F1`)
- [ ] 생산오더 `DRAFT → RELEASED → CANCELLED`, 릴리스 후 수량/납기/품목 변경 금지, 실적 있는 오더 취소 금지(409)
- [ ] 오더번호 `PRD{yyMMdd}{seq4}` (MES가 `WO-` 접두어를 붙이므로 짧게)
- [ ] 릴리스 검증: 품목 `mes_managed`, 라인 `F1`
- [ ] `change_seq` 부여: 카운터 `work-order-change` 행 `FOR UPDATE` (커서 누락 방지)
- [ ] 프론트: 생산계획(수요/수율/계획 수량), 생산오더 목록/등록/릴리스/취소

**완료 기준**
- 동시 릴리스 100건 + 커서 조회 반복에서 누락 0건 (Testcontainers)
- 수율 계산 단위 테스트 (재고 있음/없음, 등급 혼합 수요)
- 공통 완료 조건 충족

**요청 문구**
> 단계 6을 진행해줘. 등급 수율 기반 생산 수량 계산과 생산오더(상태, 변경 금지, change_seq 카운터 행 잠금)를 구현하고, 동시 릴리스 중 커서 누락이 없는지 Testcontainers로 검증해줘.

---

## 단계 7. MES 연동 IF-01~04 (`/erp/v1` 계약) ⭐

**목표**: MES 레포의 가상 ERP를 이 ERP로 바꿔 끼워도 MES가 그대로 동작한다.

**작업**
- [ ] `integration.mes.contract`: MES `Mes.Contracts/ErpContracts.cs`와 동일한 record (camelCase JSON)
- [ ] IF-01 `GET /erp/v1/work-orders?cursor=` (최대 100건), `GET /erp/v1/work-orders/{no}`
- [ ] IF-02 `POST /erp/v1/production-reports`: 누적 스냅샷, `STALE`, 오류 코드, 재고 미반영, 이력 테이블
- [ ] IF-03 `POST /erp/v1/inventory-movements`: 위치 매핑 → 단계 4 재고 서비스, `NEGATIVE_STOCK` 등 (`Ship`은 단계 8)
- [ ] IF-04 `GET /erp/v1/stock?item=`: MES 위치 코드로 응답
- [ ] `processed_message`(멱등, 거절 제외) + `integration_log`(전체) 분리
- [ ] 422 + `ErpAck`, 400 ProblemDetails, `/erp/v1`은 `ApiResponse` 래퍼 미사용
- [ ] `X-Api-Key` 검사 (설정 `erp.integration.api-key`, 비우면 off)
- [ ] local/dev 전용 `/erp/v1/_admin/faults` (가상 ERP와 같은 형식)
- [ ] local 전용 `MesSimulator`: 커서 pull → Receive/Issue/ProductionReceipt/Scrap → IF-02
- [ ] 계약 JSON 픽스처 테스트, MES `ErpMockTests` 시나리오 이식, 동시 중복 messageId 테스트
- [ ] I/F 모니터 화면 (수신 로그, 상태, 오류 코드, 메시지 원문), 생산오더 진행 현황(실적, 등급별 입고)

**완료 기준**
- 같은 messageId 동시 2회 → 재고 1회만 반영
- `MesSimulator`로 생산오더 → 등급별 재고 → 실적까지 화면에서 확인
- 공통 완료 조건 충족

**요청 문구**
> 단계 7을 진행해줘. docs/04-mes-integration.md 대로 MES의 /erp/v1 계약(IF-01~04)을 구현해서 Formation MES가 가상 ERP 대신 이 ERP에 붙을 수 있게 해줘. 멱등/거절 미기억/음수 재고/STALE/커서 규칙을 MES ErpMockTests 시나리오로 검증하고, local용 MES 스텁과 I/F 모니터 화면도 만들어줘.

---

## 단계 8. 출하 연동 IF-05 · 실제 MES E2E

**목표**: 출하까지 MES와 재고 원본 흐름을 맞추고, 실제 MES로 전 구간을 확인한다.

**작업**
- [ ] IF-05 `GET /erp/v1/shipment-orders?cursor=`, `GET /erp/v1/shipment-orders/{no}` (04 §7-1 계약)
- [ ] IF-03 `Ship` 처리: `SHIPMENT_REQUIRED` / `UNKNOWN_SHIPMENT` / `SHIPMENT_CANCELLED` / `GRADE_MISMATCH` / `SHIP_EXCEEDS`, 부분 출하 누적, 할당 감소, 자동 출하 완료, `shipment_record`
- [ ] 매출 전표(간이): `Ship` 반영 시 출하 수량 × 단가
- [ ] 잔량 마감 직후 도착한 `Ship` 거절 시나리오, I/F 모니터에 표시
- [ ] `MesSimulator`에 IF-05 pull → `Ship` 전송 추가
- [ ] `docs/e2e-with-mes.md`: 실제 MES를 `Mes__Erp__BaseUrl=http://localhost:8080/`로 붙여 IF-01~04 확인하는 절차 (IF-05는 MES 구현 후)
- [ ] MES 레포 이슈 초안 `docs/mes-change-requests.md` (M-1~M-5, IF-05 MES 구현 범위 04 §7-4)

**완료 기준**
- 출하 시나리오 테스트 (부분/초과/마감 후 도착/등급 불일치)
- 실제 Formation MES 연동으로 생산오더 수신 → 실적/이동 반영 → 대사 `OK` 확인
- 공통 완료 조건 충족

**요청 문구**
> 단계 8을 진행해줘. docs/04-mes-integration.md §7 대로 IF-05 출하지시 API와 IF-03 Ship 처리(검증 코드, 부분 출하, 자동 완료, 매출 전표)를 구현하고 MES 스텁에 출하 흐름을 추가해줘. 실제 MES 연동 절차 문서와 MES 레포 변경 요청서도 써줘.

---

## 단계 9. 마감 배치 · 대시보드

**작업**
- [ ] `spring-boot-starter-batch` 추가
- [ ] 일 마감: 재고 스냅샷 (`stock_snapshot`)
- [ ] 월 마감: 저장위치별 수불부(기초/입고/투입/생산입고/폐기/출하/기말) 집계, `closing_period` 잠금 → 마감 월 전표 수정 시 예외
- [ ] 마감된 월에 MES 메시지가 도착하면: 업무일자를 다음 달로 처리 (규칙 문서화)
- [ ] 대량 데이터(재고 원장 100만 건) 생성 스크립트, 배치 chunk 크기 튜닝 결과 기록
- [ ] 대시보드: 수주 대비 생산/출하, 등급 수율(계획 vs 실적), 등급별 재고, I/F 거절/STALE 건수
- [ ] 프론트: 마감 실행/이력 화면, 대시보드 차트

**완료 기준**
- 마감 후 수정 차단 테스트, 배치 성능 수치 기록
- 공통 완료 조건 충족

**요청 문구**
> 단계 9를 진행해줘. Spring Batch로 일 마감(재고 스냅샷)과 월 마감(수불부, 기간 잠금)을 구현하고, 대량 데이터로 chunk 튜닝 결과를 기록해줘. 대시보드도 만들어줘.

---

## 단계 10. 마무리 · 문서화 · 배포

**작업**
- [ ] 슬로우 쿼리 점검, 인덱스 추가, N+1 제거
- [ ] (선택) k6 부하 테스트
- [ ] 프론트 주요 화면 테스트 (Vitest + Testing Library + MSW)
- [ ] 백엔드/프론트 Dockerfile, `docker compose up` 한 번에 전체 기동
- [ ] 배포 (EC2 또는 Render/Fly.io), 데모 계정
- [ ] README: 시연 GIF, 아키텍처 다이어그램, ERD, 트러블슈팅 3개, ADR 링크
- [ ] MES 레포와 상호 링크, (가능하면) MES 데모에서 이 ERP로 연동하는 시연 영상

**완료 기준**
- 외부에서 접속 가능한 데모, README만 보고 3가지 방식(H2 / PostgreSQL / mock)으로 실행 가능

**요청 문구**
> 단계 10을 진행해줘. 성능 점검, 전체 Docker 구성, 배포 준비, README(시연, 아키텍처, ERD, 트러블슈팅) 정리를 해줘.
