# 설계 보강 및 개선 제안

단계 1에 들어가기 전에 정해두면 나중에 갈아엎을 일이 줄어드는 것들을 정리했다.
각 항목에 **제안**과 **결정 필요 여부**를 표시했다. 결정된 내용은 `01-development-plan.md`에 반영한다.

---

## A. 진행 방식

### A-1. 모듈별(수평) 진행 → 얇은 수직 슬라이스 먼저 ⭐ 결정 필요
**문제**: 지금 계획은 기준정보 → 재고 → 구매 → 영업 → 생산 → MES 순서라, 포트폴리오의 핵심인 MES 연동이 8단계(마지막 쯤)에야 붙는다. 중간에 일정이 밀리면 "ERP 화면만 많은 프로젝트"로 끝날 위험이 크다.

**제안**: 기능을 최소로 잘라서 전체 흐름을 먼저 한 번 관통시킨다.
```
MVP 슬라이스 (4~5주차까지)
품목/BOM(seed만) → 발주 → 입고(LOT) → 재고 → 작업지시 → MES 전송 → 실적 수신 → 완제품 입고 → 수주 → 출고
```
그 다음 바퀴에서 결재, 부분입고, MRP, 마감, 화면 고도화를 붙인다.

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

### B-1. ERP ↔ MES 책임 경계 (System of Record) ⭐ 결정 필요
누가 원본을 갖는지 먼저 정해야 연동 설계가 된다. 기존 MES 레포 구조 확인이 필요하다.

| 데이터 | 제안 원본 | 비고 |
|---|---|---|
| 품목, BOM | ERP | MES로 배포 |
| 라우팅/공정, 설비 | MES | ERP는 몰라도 됨 |
| 작업지시 | ERP 생성 → MES 실행 | 상태는 MES가 갱신해서 회신 |
| 구매 LOT (원자재) | ERP 채번 | 입고 시 |
| 생산 LOT (전극, 셀, 모듈, 팩) | **MES 채번** | 실적과 함께 ERP로 |
| LOT 계보 | MES 원본, ERP는 사본 | 추적 조회는 ERP에서도 가능하게 |
| 재고 수량 | ERP | MES 공정 재공(WIP)은 MES |

### B-2. 단위 환산 (UoM) ⭐ 추천
양극재는 KG로 사고, 전극은 M 또는 ROLL로 관리하고, BOM 소요량은 셀 1EA당 g 단위일 수 있다. 단위가 하나라고 가정하면 MRP에서 반드시 꼬인다.
- `item.base_unit` (재고 단위) + `item_unit_conversion` (구매 단위 ↔ 재고 단위 환산)
- BOM 라인 수량은 자품목 재고 단위로 저장
- 단위별 소수 자릿수 (`EA`는 정수, `KG`는 3자리)

### B-3. 재고 상태 (품질) ⭐ 추천
이차전지는 품질 이슈가 크다. 수량만 있으면 "검사 안 끝난 양극재가 출고되는" 상황을 막을 수 없다.
- `stock.status`: `QC_PENDING`(수입검사 대기) / `AVAILABLE` / `HOLD`(보류) / `REJECTED`
- 입고 → `QC_PENDING` → 판정 → `AVAILABLE` 또는 `REJECTED`
- 가용재고 계산과 FIFO 할당은 `AVAILABLE`만 대상

### B-4. 유효기간과 FEFO (선택)
전해액 등은 유효기간이 있다. `lot.expiry_date`를 두고, 유효기간 있는 품목은 FIFO 대신 FEFO(유효기간 빠른 순)로 할당.

### B-5. 업무일자와 처리시각 분리 ⭐ 추천
- `biz_date` (DATE): 어느 달 마감에 들어가는지 결정하는 업무일자
- `created_at` (TIMESTAMP): 실제 처리 시각
- 마감, 수불부, 월 집계는 전부 `biz_date` 기준
- 시각은 UTC 저장(`hibernate.jdbc.time_zone=UTC`), 화면에서 KST 표시. 업무일자는 KST 기준

### B-6. 삭제 대신 취소/역처리 ⭐ 추천
- 확정된 트랜잭션 문서(입고, 출고, 실적)는 삭제/수정 금지 → **취소 시 역전표(reversal) 생성**
- 재고 원장은 append-only
- 마스터는 `active = false`로 비활성
- 이게 있어야 감사 로그, 마감, MES 실적 취소가 다 깔끔해진다

### B-7. 문서번호/LOT 채번 ⭐ 추천
- 형식: `PO-202612-0001`, `GR-...`, `WO-...`, `SO-...`, LOT `RM-CAT-001-261215-001`
- `document_sequence(doc_type, period, last_no)` 테이블 + 비관적 락으로 채번 (동시 채번 테스트 포함)
- DB 시퀀스는 월별 리셋이 어려워서 테이블 방식 추천

### B-8. 재고 금액 평가 (결정 필요)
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
- **Event Publication Registry가 사실상 Transactional Outbox** → MES 연동(단계 8)을 직접 구현하는 대신 이걸 기반으로 만들 수 있음
- 모듈 문서(PlantUML/C4) 자동 생성 → README에 넣기 좋음

### C-3. 인증 방식 (결정 필요)
| 방식 | 장점 | 단점 |
|---|---|---|
| JWT (localStorage) | 흔함, 구현 예시 많음 | XSS에 토큰 노출, 로그아웃/강제만료 어려움 |
| JWT (HttpOnly 쿠키) | 노출 위험 낮음 | CSRF 고려 필요 |
| 서버 세션 + HttpOnly 쿠키 (Spring Session JDBC) | 사내 ERP에 가장 자연스러움, 강제 로그아웃 쉬움 | "JWT 써봤어요" 어필은 없음 |

- 제안: 사용자 로그인은 **세션 + HttpOnly 쿠키**, MES 같은 시스템 간 호출은 **API Key(또는 HMAC 서명)** 로 분리
- 현재 계획에는 **MES → ERP 호출 인증이 빠져 있어서** 반드시 추가해야 함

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
- 버전: 외부(MES)용은 `/api/v1/integration/...`로 버전 명시, 내부 화면용은 버전 없음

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

## D. MES 연동

### D-1. 기존 MES 레포 확인 ⭐ 필요
연동 설계는 MES 쪽 스택, API, 데이터 모델을 봐야 확정할 수 있다. MES 레포 주소가 있으면 B-1 경계와 I/F 명세를 실제 구조에 맞출 수 있다.

### D-2. 메시지 공통 envelope
```json
{
  "messageId": "uuid",          // 멱등키
  "messageType": "PRODUCTION_RESULT",
  "version": 1,
  "source": "MES",
  "occurredAt": "2026-12-15T05:30:00Z",
  "payload": { }
}
```

### D-3. 빠지기 쉬운 시나리오 (명세에 포함)
- 실적이 작업지시 확정보다 먼저 도착 (순서 역전) → 보류 큐 후 재처리
- 부분 실적 여러 번 → 누적, 작업지시 수량 초과 시 처리 기준
- 실적 취소(역실적) → B-6 역처리와 연결
- MES 다운 중 작업지시 변경/취소 → outbox 순서 보장
- 마감된 월의 실적 도착 → 다음 달 업무일자로 처리할지, 거절할지

---

## 결정 필요 항목 요약

| # | 항목 | 제안 |
|---|---|---|
| A-1 | 진행 방식 | 수직 슬라이스 먼저 |
| A-2 | 인증 시점 | MVP 슬라이스 이후 |
| B-1 | ERP/MES 책임 경계 | 위 표 기준 (MES 레포 확인 후 확정) |
| B-8 | 재고 금액 평가 | MVP 제외, 이후 이동평균 |
| C-1 | ID 전략 | SEQUENCE로 지금 변경 |
| C-2 | Spring Modulith | 도입 |
| C-3 | 인증 방식 | 사용자 세션 + MES API Key |
| C-4 | 로컬 DB | H2 유지, 필요 시 embedded PostgreSQL |
