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

> 단계 순서는 `03-design-review.md`의 결정 결과에 따라 바뀔 수 있다. 특히 MES 분석 결과 **B-0(범위 재조정)·A-1(수직 슬라이스)** 이 결정되면 단계 3~8을 다시 짠다.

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

## 단계 1. 개발 규약 · 공통 모듈 보강

**목표**: 이후 단계에서 반복될 코드를 먼저 정리한다.

**작업**
- [ ] 페이징 응답 `PageResponse<T>` (content, page, size, totalElements, totalPages) + 정렬 파라미터 규약
- [ ] `ErrorCode` 도메인별 분리 기준 정리 (공통 `C`, 품목 `I`, 재고 `S` ...)
- [ ] 요청 로깅 필터 (요청 ID `X-Request-Id` → MDC)
- [ ] `BaseEntity` 확장: `createdBy`, `updatedBy` (단계 2 인증 전까지는 `system`으로 채움, `AuditorAware`)
- [ ] 프론트: `openapi-typescript`로 `/v3/api-docs` → `src/api/schema.d.ts` 생성 스크립트 (`npm run gen:api`)
- [ ] 프론트: 공통 에러 토스트, 로딩 처리
- [ ] 프론트: 라우트 lazy loading (AG Grid 포함 번들 분할)
- [ ] 프론트: `DataGrid` 확장 - CSV 내보내기 버튼, 편집 가능 그리드(문서 라인 입력용) 패턴, Infinite Row Model 래퍼
- [ ] Spotless(Java) 또는 Checkstyle 중 하나 도입, CI에 포함
- [ ] `docs/conventions.md` 작성 (패키지 규칙, 네이밍, API URL 규칙, 커밋 규칙)

**완료 기준**
- 품목 목록 API가 `PageResponse`로 응답, 프론트가 생성된 타입으로 호출
- 공통 완료 조건 충족

**요청 문구**
> 단계 1을 진행해줘. `docs/02-task-requests.md`의 단계 1 작업 항목을 모두 구현하고, 기존 품목 조회 API를 페이징 응답으로 바꿔줘. openapi-typescript로 프론트 타입을 생성해서 품목 화면이 생성 타입을 쓰게 해줘.

---

## 단계 2. 인증/권한 · 감사 로그 · 공통 UI

**목표**: 로그인과 권한에 따른 메뉴/API 접근 제어, 변경 이력 기록, ERP다운 공통 화면 틀.

**작업**
- [ ] `spring-boot-starter-security` 추가, JWT(Access 30분 / Refresh 7일)
- [ ] 사용자/역할 테이블: `ADMIN`, `PURCHASE`, `SALES`, `PRODUCTION`, `WAREHOUSE`
- [ ] seed: 역할별 테스트 계정 5개 (README에 계정 안내)
- [ ] `AuditorAware`를 로그인 사용자로 교체
- [ ] Hibernate Envers로 주요 엔티티 변경 이력 저장, `GET /api/audit-logs` 조회 API
- [ ] local 프로파일에서 `/h2-console`, `/swagger-ui` 접근 허용
- [ ] 프론트: 로그인 화면, 토큰 저장/갱신, 권한별 메뉴 노출, 401 시 로그인 이동
- [ ] MSW: 로그인/토큰 핸들러

**완료 기준**
- 권한 없는 API 호출 시 403, 테스트로 검증
- 공통 완료 조건 충족

**요청 문구**
> 단계 2를 진행해줘. Spring Security + JWT 인증, 역할 기반 권한, Envers 감사 로그를 구현하고, 프론트에 로그인 화면과 권한별 메뉴를 붙여줘.

---

## 단계 3. 기준정보

**목표**: 이후 모든 트랜잭션의 기반이 되는 마스터 데이터.

**작업**
- [ ] 품목 등록/수정/비활성화 (코드 중복 검증, 사용 중인 품목 삭제 불가)
- [ ] BOM: 헤더(완제품/반제품) + 라인(자품목, 소요량, 로스율), 다단계 전개 조회 API (`GET /api/boms/{itemCode}/explode?qty=`)
- [ ] BOM 순환 참조 검증
- [ ] 거래처: 공급사/고객사, 사업자번호 검증
- [ ] 저장위치: `1100`(투입대기) `1200`(재공) `3100/3200/3300`(등급 A/B/C) `9000`(폐기) + 구매품 창고
- [ ] MES 위치 매핑 마스터 (`OUTSIDE→EXT`, `F1-IN→1100` ...) — 가상 ERP의 하드코딩 표를 테이블로
- [ ] 품목 `mes_managed` 플래그, `CELL-P55` seed
- [ ] seed: 셀 → 모듈 → 팩 BOM, 공급사 5 · 고객사 5, 창고 3
- [ ] 프론트: 각 마스터 화면 (React Hook Form + Zod 폼), BOM 트리 조회 화면

**완료 기준**
- 팩 1개 BOM 전개 시 원자재 소요량이 정확히 계산됨 (단위 테스트)
- 공통 완료 조건 충족

**요청 문구**
> 단계 3을 진행해줘. 품목 CRUD, 다단계 BOM(순환 참조 검증, 전개 API), 거래처, 창고/로케이션을 구현하고 이차전지 셀-모듈-팩 BOM 더미 데이터를 넣어줘.

---

## 단계 4. 재고 · LOT · 동시성 제어 ⭐

**목표**: 포트폴리오 핵심. 재고 정합성과 동시성.

**작업**
- [ ] `stock`(품목 × 저장위치 [× LOT], `version`), `stock_transaction`(원장) 테이블. 셀(`CELL-P55`)은 LOT 없이 수량, LOT은 구매품만 (B-0 결정에 따름)
- [ ] 입고/출고/이동/조정 서비스, 모든 변동은 원장 기록
- [ ] 출고 시 FIFO LOT 자동 할당
- [ ] 동시성: 비관적 락(`@Lock(PESSIMISTIC_WRITE)`) 구현 + 낙관적 락(`@Version` + 재시도) 구현, 설정으로 전환 가능하게
- [ ] 동시성 테스트: 재고 100에 동시 출고 요청 200건(각 1) → 성공 100, 실패 100, 최종 재고 0 (Testcontainers PostgreSQL)
- [ ] 두 방식 처리 시간/실패율 비교 결과를 `docs/adr/0001-stock-locking.md`에 기록
- [ ] 현재고 조회(품목/창고/LOT별), 재고 이력 조회, 안전재고 미달 목록
- [ ] 프론트: 현재고, 재고 이력, 재고 조정 화면

**완료 기준**
- 동시성 테스트 통과, ADR 작성
- 공통 완료 조건 충족

**요청 문구**
> 단계 4를 진행해줘. LOT 단위 재고와 재고 원장, FIFO 출고를 구현하고, 비관적 락/낙관적 락 두 방식을 모두 구현해서 동시 출고 테스트(Testcontainers)로 비교해줘. 결과는 docs/adr/0001-stock-locking.md에 정리해줘.

---

## 단계 5. 구매 · 결재

**목표**: 원자재가 들어오는 흐름.

**작업**
- [ ] 구매요청 → 발주 → 입고 → 매입 전표(간이)
- [ ] 발주 상태 전이 `DRAFT → APPROVED → PARTIALLY_RECEIVED → RECEIVED → CLOSED` (도메인 메서드로, 잘못된 전이는 예외)
- [ ] 부분 입고, 입고 시 LOT 채번 (`{품목코드}-{yyMMdd}-{seq}`), 공급사 LOT 번호 저장
- [ ] 입고 → 단계 4 재고 서비스 호출 (같은 트랜잭션)
- [ ] 결재: 기안/승인/반려, 발주에 적용
- [ ] 프론트: 발주 목록/등록, 입고 처리, 결재함

**완료 기준**
- 상태 전이 단위 테스트, 부분 입고 후 재고/원장 정합성 통합 테스트
- 공통 완료 조건 충족

**요청 문구**
> 단계 5를 진행해줘. 구매요청-발주-입고 흐름과 발주 상태 전이, 부분 입고와 LOT 채번, 결재(발주 승인)를 구현해줘. 입고는 재고 서비스와 같은 트랜잭션으로 처리해줘.

---

## 단계 6. 영업

**목표**: 완제품이 나가는 흐름.

**작업**
- [ ] 수주(고객 = 모듈 공장, **등급별** 수량) → 등급 저장위치 재고 할당 → 출고 → 매출 전표(간이)
- [ ] 출하 처리 방식은 `04-mes-integration.md` §7 결정에 따름 (IF-05 시 MES의 `Ship` 이동 수신으로 출하 확정)
- [ ] 가용재고 = 현재고 − 할당재고, 수주 등록 시 체크
- [ ] 수주 취소 시 할당 해제
- [ ] 출고 시 할당된 LOT 차감 (단계 4 재사용)
- [ ] 프론트: 수주 목록/등록, 출고 처리

**완료 기준**
- 할당/해제/출고 후 가용재고 정합성 테스트
- 공통 완료 조건 충족

**요청 문구**
> 단계 6을 진행해줘. 수주-할당-출고 흐름을 구현하고, 가용재고(현재고-할당) 계산과 수주 취소 시 할당 해제까지 테스트로 검증해줘.

---

## 단계 7. 생산계획 · 생산오더

**목표**: 수주를 MES가 가져갈 생산오더로 연결.

**작업**
- [ ] 생산오더: `DRAFT → RELEASED → CANCELLED`, 릴리스 후 수량/납기/품목 변경 금지, 실적 있는 오더 취소 금지(409)
- [ ] 오더번호 채번 `PRD{yyMMdd}{seq4}` (MES가 `WO-` 접두어를 붙이므로 짧게)
- [ ] 릴리스 검증: 품목 `mes_managed`, 라인 `F1`
- [ ] `change_seq` 부여: `integration_counter` 행 `FOR UPDATE` (커서 누락 방지)
- [ ] 등급 수율 기반 생산 수량 계산 (수주 등급별 수요 ÷ 예상 등급 비율, 기존 등급 재고 차감)
- [ ] (B-0에서 B안이면) BOM 전개 MRP → 구매요청
- [ ] 프론트: 생산계획, 생산오더 목록/등록/릴리스/취소

**완료 기준**
- 동시 릴리스 100건 + 커서 조회 반복에서 누락 0건 (Testcontainers)
- 수율 계산 단위 테스트
- 공통 완료 조건 충족

**요청 문구**
> 단계 7을 진행해줘. docs/04-mes-integration.md §4-1 규칙대로 생산오더 상태와 change_seq(카운터 행 잠금) 부여를 구현하고, 동시 릴리스 중 커서 누락이 없는지 Testcontainers로 검증해줘. 등급 수율 기반 생산 수량 계산도 넣어줘.

---

## 단계 8. MES 연동 (`/erp/v1` 계약 구현) ⭐

**목표**: MES 레포의 가상 ERP를 이 ERP로 교체해도 MES가 그대로 동작한다.

**작업**
- [ ] `integration.mes.contract`: MES `Mes.Contracts/ErpContracts.cs`와 동일한 record (camelCase JSON)
- [ ] IF-01 `GET /erp/v1/work-orders?cursor=` (최대 100건), `GET /erp/v1/work-orders/{no}`
- [ ] IF-02 `POST /erp/v1/production-reports`: 누적 스냅샷, `STALE`, 오류 코드, 재고 미반영, 이력 테이블
- [ ] IF-03 `POST /erp/v1/inventory-movements`: 위치 매핑, 재고 행 정렬 잠금, `NEGATIVE_STOCK`, 원장 기록
- [ ] IF-04 `GET /erp/v1/stock?item=`: MES 위치 코드로 응답
- [ ] `processed_message`(멱등, 거절 제외) + `integration_log`(전체) 분리
- [ ] 422 + `ErpAck`, 400 ProblemDetails, `/erp/v1`은 `ApiResponse` 래퍼 미사용
- [ ] `X-Api-Key` 검사 (설정 `erp.integration.api-key`, 비우면 off)
- [ ] local/dev 전용 `/erp/v1/_admin/faults` (가상 ERP와 같은 형식), ERP 수기 재고 조정 화면
- [ ] local 전용 `MesSimulator`: 커서 pull → Receive/Issue/ProductionReceipt/Scrap → IF-02
- [ ] 계약 JSON 픽스처 테스트, MES `ErpMockTests` 시나리오 이식, 동시 중복 messageId 테스트
- [ ] I/F 모니터 화면 (수신 로그, 상태, 오류 코드, 메시지 원문)
- [ ] `docs/e2e-with-mes.md`: 실제 MES를 `Mes__Erp__BaseUrl=http://localhost:8080/`로 붙여 확인하는 절차
- [ ] (출하 결정 시) IF-05 출하지시 API

**완료 기준**
- 실제 Formation MES를 이 ERP에 붙여서 오더 수신 → 실적/이동 반영 → 대사 `OK` 확인
- 같은 messageId 동시 2회 → 재고 1회만 반영
- 공통 완료 조건 충족

**요청 문구**
> 단계 8을 진행해줘. docs/04-mes-integration.md 대로 MES의 /erp/v1 계약(IF-01~04)을 구현해서 Formation MES가 가상 ERP 대신 이 ERP에 붙을 수 있게 해줘. 멱등/거절 미기억/음수 재고/STALE/커서 규칙을 MES ErpMockTests 시나리오로 검증하고, local용 MES 스텁과 I/F 모니터 화면도 만들어줘.

---

## 단계 9. 마감 배치 · 대시보드

**작업**
- [ ] `spring-boot-starter-batch` 추가
- [ ] 일 마감: 재고 스냅샷 (`stock_snapshot`)
- [ ] 월 마감: 수불부(기초/입고/출고/기말) 집계, `closing_period` 잠금 → 마감 월 전표 수정 시 예외
- [ ] 대량 데이터(재고 원장 100만 건) 생성 스크립트, 배치 chunk 크기 튜닝 결과 기록
- [ ] 대시보드: 수주 현황, 안전재고 미달, 작업지시 진척률, I/F 실패 건수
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
- [ ] MES 레포와 상호 링크

**완료 기준**
- 외부에서 접속 가능한 데모, README만 보고 3가지 방식(H2 / PostgreSQL / mock)으로 실행 가능

**요청 문구**
> 단계 10을 진행해줘. 성능 점검, 전체 Docker 구성, 배포 준비, README(시연, 아키텍처, ERD, 트러블슈팅) 정리를 해줘.
