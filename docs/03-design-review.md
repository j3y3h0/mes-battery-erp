# 설계 보강 및 개선 제안

단계 1에 들어가기 전에 정해두면 나중에 갈아엎을 일이 줄어드는 것들을 정리했다.
**Formation MES 분석 결과(2026-12-15)를 반영했다.** 연동 상세는 [`04-mes-integration.md`](./04-mes-integration.md).
각 항목에 **제안**과 **결정 필요 여부**를 표시했다. 결정된 내용은 `01-development-plan.md`에 반영한다.

---

## A. 진행 방식

### A-1. 모듈별(수평) 진행 → 얇은 수직 슬라이스 먼저 ⭐ 결정 필요
**문제**: 지금 계획은 기준정보 → 재고 → 구매 → 영업 → 생산 → MES 순서라, 포트폴리오의 핵심인 MES 연동이 8단계(마지막 쯤)에야 붙는다. 중간에 일정이 밀리면 "ERP 화면만 많은 프로젝트"로 끝날 위험이 크다.

**제안**: 기능을 최소로 잘라서 전체 흐름을 먼저 한 번 관통시킨다. MES 분석 결과 MES 쪽 계약이 이미 완성돼 있어서, **MES 계약 구현을 첫 슬라이스의 중심**에 둔다.
```
MVP 슬라이스 (4~5주차까지)
품목·저장위치·위치매핑(seed) → 생산오더 등록/릴리스 → IF-01 커서 조회
→ IF-03 재고 이동 수신(등급별 재고) → IF-02 실적 수신 → IF-04 재고 조회(대사)
→ 수주(등급별) → 출하
```
MES 없이도 돌도록 `local` 프로파일에 MES 스텁을 둔다. 결재, 인증, 화면 고도화, 구매는 두 번째 바퀴.

### A-2. 인증을 뒤로 미루기 ⭐ 결정 필요
**문제**: 단계 2에 인증/권한이 있어서 업무 기능 시작 전에 시간이 많이 들어간다. 업무 흐름이 정해지기 전이라 권한 설계도 바뀔 가능성이 크다.

**제안**: 지금은 `AuditorAware`가 고정 사용자(`system`) 또는 `X-User-Id` 헤더 값을 쓰게 하고, 인증은 MVP 슬라이스 이후에 붙인다.

### A-3. "단계 0.5 설계" 산출물 추가 ⭐ 추천
코드 전에 아래 문서를 먼저 만든다. (모두 `docs/design/` 아래)

| 산출물 | 내용 |
|---|---|
| 업무 흐름도 | 구매/생산/영업 To-Be 프로세스, ERP ↔ MES 경계 표시 (Mermaid) |
| ERD v1 | MVP 슬라이스 테이블 전체, 컬럼/제약조건까지 |
| 상태 다이어그램 | 발주, 작업지시, 수주, LOT 상태 (Mermaid stateDiagram) |
| API 목록 | 메서드/URL/권한/설명 표 |
| 화면 목록 | 화면 ID, 메뉴, 주요 그리드/폼, 사용 API |
| MES I/F 명세 초안 | 메시지 목록, 필드, 오류 코드, 재전송 규칙 |
| 코드/채번 규칙 | 문서번호, LOT번호, 공통코드 |

---

## B. 도메인 설계

### B-0. ERP 범위 재조정 ✅ 결정: A안 화성 공장 중심 (2026-12-15)
Formation MES는 **화성 라인(F1) 전용**이고 품목은 셀 `CELL-P55` 하나, 투입은 조립동(외부)에서 온다. 처음 계획의 "원자재 구매 → BOM → MRP → 전극/조립"은 **MES와 한 군데도 연결되지 않는다.**

| 안 | 범위 | 판단 |
|---|---|---|
| **A. 화성 공장 중심 ERP (추천)** | 수주(모듈 공장, 등급별) → 생산계획(일 생산오더) → MES 연동 → 등급별 재고 → 출하 → 대사 | MES와 전 구간 연결. 끝까지 완성 가능 |
| B. 전사 ERP 유지 | A + 원자재 구매, BOM, MRP, 조립동 실적(수기) | 범위 2배. MES와 무관한 부분이 절반 |

A안의 도메인 포인트 (MRP 대신):
- **등급 수율 기반 생산계획**: "A등급 3,000셀 필요" → 예상 A등급 비율 85% → 생산오더 3,530셀. 과생산된 B/C등급 재고 소진 계획까지
- **등급별 가용재고 할당**: 수주 등급 = 저장위치(3100/3200/3300) 할당
- 원자재 구매/BOM은 2바퀴째 선택 과제로

### B-1. ERP ↔ MES 책임 경계 ✅ MES 명세 기준으로 확정
MES `docs/ERP_INTERFACE.md`에 이미 정의돼 있고, ERP는 이를 따른다. 상세 표는 [`04-mes-integration.md` §2](./04-mes-integration.md#2-책임-경계-system-of-record).
- 생산오더: ERP 원본, MES는 **커서로 pull** (ERP가 push하지 않음)
- 실적·재고 이동: MES 원본, ERP는 멱등하게 받음
- 셀 ID·트레이·등급 판정: MES 전용, ERP로는 **수량만** 온다 → ERP에 셀/LOT 추적 불필요
- 등급은 품목이 아니라 저장위치(FG-A/B/C → 3100/3200/3300)

### B-2. 단위 환산 (UoM) — 범위 밖 (B-0 A안 결정으로 불필요)
양극재는 KG로 사고, 전극은 M 또는 ROLL로 관리하고, BOM 소요량은 셀 1EA당 g 단위일 수 있다. 단위가 하나라고 가정하면 MRP에서 반드시 꼬인다.
- `item.base_unit` (재고 단위) + `item_unit_conversion` (구매 단위 ↔ 재고 단위 환산)
- BOM 라인 수량은 자품목 재고 단위로 저장
- 단위별 소수 자릿수 (`EA`는 정수, `KG`는 3자리)

### B-3. 재고 상태 (품질) — 보류
MES가 홀드/그레이딩으로 품질을 관리하고 ERP에는 판정 끝난 등급별 수량만 온다. ERP 재고 상태는 MES 범위 밖 품목(구매품)이 생길 때 다시 검토.
이차전지는 품질 이슈가 크다. 수량만 있으면 "검사 안 끝난 양극재가 출고되는" 상황을 막을 수 없다.
- `stock.status`: `QC_PENDING`(수입검사 대기) / `AVAILABLE` / `HOLD`(보류) / `REJECTED`
- 입고 → `QC_PENDING` → 판정 → `AVAILABLE` 또는 `REJECTED`
- 가용재고 계산과 FIFO 할당은 `AVAILABLE`만 대상

### B-4. 유효기간과 FEFO — 보류 (구매품이 생길 때)
전해액 등은 유효기간이 있다. `lot.expiry_date`를 두고, 유효기간 있는 품목은 FIFO 대신 FEFO(유효기간 빠른 순)로 할당.

### B-5. 업무일자와 처리시각 분리 ⭐ 추천
- `biz_date` (DATE): 어느 달 마감에 들어가는지 결정하는 업무일자
- `created_at` (TIMESTAMP): 실제 처리 시각
- 마감, 수불부, 월 집계는 전부 `biz_date` 기준
- MES 계약도 같은 구분을 쓴다: `dueDate`는 날짜(DateOnly), `reportedAt`/`at`은 offset 포함 시각
- 시각은 UTC 저장(`hibernate.jdbc.time_zone=UTC`), 화면에서 KST 표시. 업무일자는 KST 기준

### B-6. 삭제 대신 취소/역처리 ⭐ 추천
- 확정된 트랜잭션 문서(입고, 출고, 실적)는 삭제/수정 금지 → **취소 시 역전표(reversal) 생성**
- 재고 원장은 append-only
- 마스터는 `active = false`로 비활성
- 이게 있어야 감사 로그, 마감, MES 실적 취소가 다 깔끔해진다

### B-7. 문서번호/LOT 채번 ⭐ 추천
- 형식: `PO-202612-0001`, `SO-...`, LOT `RM-CAT-001-261215-001`
- **생산오더 번호는 짧게**: MES가 `WO-{ERP 오더번호}`로 작업지시 번호를 만들고 분할 시 `-S1`을 붙인다. 예) `PRD2612150001`
- `document_sequence(doc_type, period, last_no)` 테이블 + 비관적 락으로 채번 (동시 채번 테스트 포함)
- DB 시퀀스는 월별 리셋이 어려워서 테이블 방식 추천

### B-8. 재고 금액 평가 (결정 필요) — A안에서는 셀 단일 품목이라 출하 매출 전표만 MVP
- 제외: 수량만 관리 (범위 작음)
- 포함: 이동평균 단가로 재고 금액, 출고 시 매출원가 계산 (ERP다움이 확 올라감)
- 제안: **MVP는 제외**, 2바퀴째에 이동평균만 추가

---

## C. 기술 설계

### C-1. ID 전략: IDENTITY → SEQUENCE ⭐ 지금 바꾸는 걸 추천
Hibernate는 `IDENTITY` 전략이면 JDBC 배치 insert를 못 한다. 재고 원장, 마감 배치, MES 실적처럼 대량 insert가 있는 프로젝트에서는 불리하다.
- PostgreSQL/H2 둘 다 시퀀스 지원 → 테이블별 시퀀스 + `allocationSize = 50` (pooled optimizer)
- 지금은 `item` 테이블 하나뿐이라 바꾸는 비용이 가장 작다

### C-2. 모듈 경계: Spring Modulith 도입 ⭐ 추천
- `ApplicationModules.verify()` 테스트로 "다른 모듈 내부 클래스 직접 참조 금지"를 강제
- 모듈 간 연동은 이벤트(`@ApplicationModuleListener`)로: 예) 입고 확정 → 재고 모듈이 반영
- **Event Publication Registry가 사실상 Transactional Outbox** → ERP 내부 모듈 간 이벤트에 사용
- (MES 분석 후 수정) ERP → MES 방향은 MES가 pull하므로 ERP에 MES 송신 아웃박스는 필요 없다. 연동의 핵심은 아웃박스가 아니라 **커서 누락 방지 + 멱등 수신**
- 모듈 문서(PlantUML/C4) 자동 생성 → README에 넣기 좋음

### C-3. 인증 방식 (결정 필요)
| 방식 | 장점 | 단점 |
|---|---|---|
| JWT (localStorage) | 흔함, 구현 예시 많음 | XSS에 토큰 노출, 로그아웃/강제만료 어려움 |
| JWT (HttpOnly 쿠키) | 노출 위험 낮음 | CSRF 고려 필요 |
| 서버 세션 + HttpOnly 쿠키 (Spring Session JDBC) | 사내 ERP에 가장 자연스러움, 강제 로그아웃 쉬움 | "JWT 써봤어요" 어필은 없음 |

- 제안: 사용자 로그인은 **세션 + HttpOnly 쿠키**, MES 같은 시스템 간 호출은 **API Key(또는 HMAC 서명)** 로 분리
- 현재 계획에는 **MES → ERP 호출 인증이 빠져 있어서** 반드시 추가해야 함
- (MES 분석 후) MES `HttpErpClient`는 인증 헤더를 보내지 않는다 → ERP는 `X-Api-Key` 검사를 **설정으로 켜고 끄게** 만들고 local에서는 끈다. MES 쪽 헤더 전송은 MES 레포 과제(M-2)

### C-4. 로컬 DB: H2 유지 vs Embedded PostgreSQL (결정 필요)
H2는 PostgreSQL 모드여도 차이가 있다 (예: Outbox 폴링에 쓰는 `FOR UPDATE SKIP LOCKED`, `JSONB`, 부분 인덱스, 일부 함수).
- 대안: **Zonky embedded-postgres** → Docker 없이 실제 PostgreSQL 바이너리를 띄움, Windows 지원
- 제안: 지금은 H2 유지, Outbox/락 구현 단계(4, 8)에서 H2로 안 되는 게 나오면 local 프로파일을 embedded PostgreSQL로 교체

### C-5. API 규약 ⭐ 추천
- URL: 복수형 명사, `/api/purchase-orders/{id}`
- 상태 전이는 동사 하위 리소스: `POST /api/purchase-orders/{id}/approve`, `/cancel`
- 문서 수정은 낙관적 락: 요청에 `version` 포함, 충돌 시 `409 CONFLICT`
- 목록: 서버 페이징 `?page=0&size=50&sort=code,asc`
- 날짜: `yyyy-MM-dd`, 시각: ISO-8601 (UTC, `Z`)
- 버전: 외부(MES)용은 MES 계약 경로 그대로 `/erp/v1/...` (공통 응답 래퍼 미사용, camelCase 원본 DTO), 내부 화면용은 `/api/...` 버전 없음

### C-6. 그리드 데이터 로딩 기준 ⭐ 추천
AG Grid Community에는 Server-Side Row Model이 없다 (Enterprise 전용).
- 마스터/문서 목록(수천 건 이하): 서버 페이징 + 그리드는 Client-Side
- 재고 원장/I/F 로그처럼 큰 것: Community의 **Infinite Row Model** + 서버 페이징
- 엑셀: Community는 **CSV만** 지원 → 엑셀(xlsx)이 필요하면 서버에서 Apache POI로 생성

### C-7. 마스터-디테일 화면 패턴 통일 ⭐ 추천
ERP 화면 대부분은 "헤더 폼 + 라인 편집 그리드" 구조다 (발주, 입고, 수주, 출고, BOM).
- 공통 `DocumentEditor` 패턴: 헤더(React Hook Form) + 라인(편집 가능 DataGrid) + 저장/확정/취소 버튼 + 상태 배지
- 한 번 잘 만들어두면 이후 화면 개발 속도가 확 올라감

### C-8. 프론트 번들 분할
AG Grid 도입으로 번들이 500KB를 넘었다. 라우트 단위 lazy loading 적용 (단계 1).

### C-9. 테스트 데이터 분리
- `db/seed`: 데모/개발용 (README 시연 시나리오와 일치시키기)
- 테스트: 각 테스트가 필요한 데이터를 직접 만드는 fixture 빌더 (seed에 의존하지 않기)

---

## D. MES 연동 ✅ 분석 완료 → [`04-mes-integration.md`](./04-mes-integration.md)

### D-1. 처음 계획에서 바뀌는 것
| 처음 계획 | 바뀐 설계 | 이유 |
|---|---|---|
| ERP가 작업지시를 Outbox로 MES에 push | **MES가 `GET /erp/v1/work-orders?cursor=`로 pull** | MES ADR-006 |
| MES → ERP 콜백에 `Idempotency-Key` 헤더 | 본문의 `messageId`가 멱등 키 | MES 계약 |
| 자체 메시지 envelope 설계 | MES 계약 DTO 그대로 (`ErpWorkOrderDto` 등) | MES 계약 |
| 실적 수신 시 재고 반영 + LOT 계보 저장 | 실적(IF-02)은 누적 스냅샷 보관만, 재고는 IF-03 이동으로만 | 이중 계상 방지, ERP에는 셀/LOT이 안 옴 |
| ERP 쪽 MES 전송 재시도/실패 처리 | MES가 담당. ERP는 멱등 서버 + 수신 모니터 | MES 아웃박스/실패 큐 |
| 연동 API `/api/integration/mes/...` | `/erp/v1/...` (MES가 부르는 경로 그대로) | MES 설정 한 줄로 교체 가능 |

### D-2. 새로 생긴 핵심 설계 포인트
1. **커서 누락(gap)**: 시퀀스 순서 ≠ 커밋 순서 → 카운터 행 잠금으로 순번 부여 (§4-1)
2. **동시 중복 수신**: `processed_message` PK로 1회 반영 보장 (§4-3)
3. **거절은 기억하지 않음**: 멱등 테이블과 로그 테이블 분리 (§5)
4. **릴리스 후 변경 금지**: MES는 기존 오더의 취소만 반영 (§4-1)
5. **출하 흐름**: ✅ IF-05 출하지시 채택 (§7). 재고 이동은 언제나 MES가 발생시킨다는 원칙 유지

### D-3. 빠지기 쉬운 시나리오 (MES 명세로 정리된 것)
- 순서 역전 → IF-02는 누적 스냅샷 + `STALE`, IF-03은 MES가 품목별 순서 보장
- 재전송 → `DUPLICATE`
- ERP 장애 → MES가 24시간 창 안에서 백오프 재시도
- 실적 있는 오더 취소 → 409
- ERP 수기 재고 조정 → MES 대사에서 `MISMATCH`

## 결정 필요 항목 요약

| # | 항목 | 제안 |
|---|---|---|
| A-1 | 진행 방식 | 수직 슬라이스 먼저 (MES 계약 구현 중심) |
| A-2 | 인증 시점 | MVP 슬라이스 이후 |
| B-0 | ERP 범위 | ✅ 화성 공장 중심 (A안) |
| B-1 | ERP/MES 책임 경계 | ✅ MES 명세 기준 확정 |
| B-8 | 재고 금액 평가 | MVP 제외, 이후 이동평균 |
| C-1 | ID 전략 | SEQUENCE로 지금 변경 |
| C-2 | Spring Modulith | 도입 (내부 모듈 경계/이벤트) |
| C-3 | 인증 방식 | 사용자 세션 + MES API Key(설정으로 on/off) |
| C-4 | 로컬 DB | H2 유지, 필요 시 embedded PostgreSQL |
| 04 §7 | 출하 흐름 | ✅ IF-05 출하지시 (MES pull → IF-03 Ship 회신) |
