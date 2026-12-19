# MES 연동 설계 (Formation MES ↔ ERP)

> 구현 현황은 [연동 실행 안내](e2e-with-mes.md)를 참고한다. 아래는 초기 설계다. 실제 IF-05에는 shippedQuantity와 SHIPPED가 추가되었고 MES는 출하 시점에 지시를 재조회한다.

> 대상 MES: [`j3y3h0/mes-battery-formation`](https://github.com/j3y3h0/mes-battery-formation) (develop, 2c24111 기준 분석)
> MES 쪽 명세: `docs/ERP_INTERFACE.md`, 계약: `src/backend/Mes.Contracts/ErpContracts.cs`, 가상 ERP: `src/backend/Mes.Erp.Mock`

## 0. 한 줄 요약

**MES 코드는 건드리지 않고, MES의 가상 ERP(`Mes.Erp.Mock`)를 이 ERP로 바꿔 끼운다.**
MES는 `Mes:Erp:BaseUrl` 설정 하나로 ERP 주소를 바꿀 수 있으므로, 이 ERP가 `/erp/v1` 계약(IF-01~04)을 바이트 단위로 맞추면 MES는 그대로 붙는다.

```
MES 설정: Mes__Erp__BaseUrl=http://localhost:8080/
```

포트폴리오 메시지: "MES 레포에서 가상으로 정의한 ERP 계약을 실제 ERP로 구현했고, 두 시스템이 계약 테스트로 호환을 보장한다."

**결정 사항 (2026-12-15)**: ERP 범위는 화성 공장 중심(수주 → 생산계획 → 연동 → 등급별 재고 → 출하), 출하는 **IF-05 출하지시**(MES pull → IF-03 `Ship` 회신)로 추가한다 (§7).

---

## 1. MES 분석 결과 (설계에 영향을 주는 사실)

| 항목 | 사실 | ERP 설계 영향 |
|---|---|---|
| MES 범위 | **화성(Formation) 공정 전용** 라인 `F1`. 충방전 → 에이징 → 디개싱 → OCV/IR → 그레이딩 | 전극/조립/모듈/팩은 MES 밖. ERP의 원자재·BOM·MRP는 MES와 연결되지 않는다 |
| 제품 | 파우치형 셀 `CELL-P55` 한 품목 | 생산오더 품목은 MES에 등록된 품목만 가능 |
| 등급 | A / B / C / NG. 등급은 **품목이 아니라 저장위치**(`FG-A`, `FG-B`, `FG-C`)로 구분 | ERP 재고는 품목 × 저장위치. 등급별 수주/출하는 저장위치로 할당 |
| 추적 단위 | 셀 ID(`CF1`+YYMMDD+일련번호), 트레이(32셀, 재사용) | **MES 내부 전용**. ERP로 오는 건 수량뿐. ERP는 셀/트레이/LOT을 모른다 |
| 오더 방향 | ERP는 push하지 않는다. **MES가 커서로 pull** (IF-01, 기본 30초 주기) | ERP→MES 아웃박스 불필요. 대신 **커서(변경 순번) 설계가 핵심** |
| 실적 | MES 작업지시 완료 시 **누적 스냅샷** 전송 (IF-02) | 재전송/순서역전에 안전. ERP는 덮어쓰기 + `STALE` 판정 |
| 재고 이동 | 이동 1건 = 메시지 1건 (IF-03), 품목별 순서 보장 | ERP 재고는 **IF-03으로만** 바뀐다 (IF-02로 재고 반영하면 이중 계상) |
| 대사 | MES가 매일 07:30 ERP 재고 조회 (IF-04) | 응답은 MES 저장위치 코드로 |
| 신뢰성 | MES는 트랜잭셔널 아웃박스, 지수 백오프(10초~10분), 24시간 창, 실패 큐 | ERP는 **멱등 서버** 역할만 정확히 하면 된다 |
| 인증 | 가상 ERP는 인증 없음. MES `HttpErpClient`에 인증 헤더 설정 없음 | ERP는 API Key를 **선택 기능**으로 두고 local에서는 끔 (MES 쪽 변경 필요, §8) |
| 포트 | MES API 5100, 웹 5300, Copilot 5810, 가상 PLC 2934~2937 | ERP 8080, 프론트 5173 → 충돌 없음 |

---

## 2. 책임 경계 (System of Record)

MES 명세의 경계를 그대로 따르고, ERP 쪽에서 추가로 정할 것만 보탠다.

| 데이터 | 원본 | 상대 시스템 | 비고 |
|---|---|---|---|
| 생산오더 (품목, 수량, 납기, 라인) | **ERP** | MES는 받아서 실행. MES는 ERP 오더를 취소할 수 없음 | MES 작업지시 번호 = `WO-{ERP 오더번호}` |
| 작업지시 실행 상태, 분할, 셀 이력 | **MES** | ERP는 모름 | |
| 생산 실적 (양품/불량 누적) | **MES** | ERP는 오더별 최신 스냅샷 보관 | |
| 공정 간 재고 이동 | **MES가 발생** | ERP는 이동별로 자기 재고 갱신 | 차이는 일일 대사로 |
| 자재 마스터, 저장위치 | **ERP** | MES 품목은 ERP 품목의 부분집합 | ERP 품목에 `mes_managed` 플래그 |
| 저장위치 매핑 (MES ↔ ERP) | **ERP** | | 가상 ERP는 하드코딩 → 이 ERP는 마스터 테이블로 |
| 수주, 고객(모듈 공장), 출하지시 | **ERP** | MES는 출하지시만 받음 (IF-05) | |
| 출하 실행 (피킹, 셀 출하) | **MES** | ERP는 IF-03 `Ship`으로 출하 확정 | 재고 이동은 언제나 MES가 발생 |
| 셀 ID, 트레이, 등급 판정 기준 | **MES** | ERP는 모름 | Copilot이 MES에서 조회 |

---

## 3. 인터페이스 (ERP가 구현할 서버 API)

경로, JSON 필드명(camelCase), 상태 코드는 **MES 계약과 완전히 동일**해야 한다. 이 경로들은 ERP 공통 응답(`ApiResponse`)으로 감싸지 않는다.

| ID | ERP 엔드포인트 | 요청/응답 | MES 동작 |
|---|---|---|---|
| IF-01 | `GET /erp/v1/work-orders?cursor={n}` | → `{ "orders": [ErpWorkOrderDto], "nextCursor": long }` | 주기 pull, 커서 저장 |
| IF-01b | `GET /erp/v1/work-orders/{no}` | → `ErpWorkOrderDto` / 404 | 단건 조회 |
| IF-02 | `POST /erp/v1/production-reports` | `ErpProductionReportDto` → `ErpAck` (200 / 422) | 아웃박스 전송 |
| IF-02b | `GET /erp/v1/production-reports/{erpOrderNo}` | → 최신 스냅샷 / 404 | |
| IF-03 | `POST /erp/v1/inventory-movements` | `ErpInventoryMovementDto` → `ErpAck` (200 / 422) | 아웃박스 전송 (품목별 순서) |
| IF-04 | `GET /erp/v1/stock?item=` | → `[ErpStockDto]` (MES 위치 코드, 0 제외) | 일일 대사 |
| **IF-05** (신규) | `GET /erp/v1/shipment-orders?cursor={n}` | → `{ "orders": [ErpShipmentOrderDto], "nextCursor": long }` | 주기 pull → 현장 출하 → IF-03 `Ship` |
| IF-05b | `GET /erp/v1/shipment-orders/{no}` | → `ErpShipmentOrderDto` / 404 | 단건 조회 |

### 3-1. JSON 형식

```jsonc
// ErpWorkOrderDto
{ "erpOrderNo": "PRD2612150001", "itemCode": "CELL-P55", "quantity": 3200,
  "dueDate": "2026-12-16", "lineCode": "F1", "status": "RELEASED" }   // status: RELEASED | CANCELLED

// ErpProductionReportDto
{ "messageId": "PRD:WO-PRD2612150001:3104:96:638...", "erpOrderNo": "PRD2612150001",
  "workOrderNo": "WO-PRD2612150001", "itemCode": "CELL-P55", "goodQty": 3104, "defectQty": 96,
  "goodByGrade": {}, "reportedAt": "2026-12-16T11:00:00+00:00" }

// ErpInventoryMovementDto
{ "messageId": "INV:ISS:T0042:CF1261215000123", "movementType": "Issue", "itemCode": "CELL-P55",
  "quantity": 32, "fromLocation": "F1-IN", "toLocation": "F1-WIP",
  "at": "2026-12-16T01:02:03+00:00", "erpOrderNo": "PRD2612150001" }

// ErpAck
{ "messageId": "...", "status": "ACCEPTED", "errorCode": null, "errorMessage": null }
```

- `movementType`: `Receive` | `Issue` | `ProductionReceipt` | `Scrap` | `Ship` | `Adjust` (MES enum 이름 그대로)
- 시각은 offset 포함 ISO-8601 → Java `OffsetDateTime`, 날짜는 `LocalDate`
- 모르는 필드는 무시 (MES가 필드를 추가해도 깨지지 않게)
- 수량은 계약상 정수(`int`)

### 3-2. 응답 규칙

| 결과 | HTTP | `status` | 비고 |
|---|---|---|---|
| 반영 | 200 | `ACCEPTED` | |
| 같은 `messageId` 재수신 | 200 | `DUPLICATE` | 업무 변경 없음 |
| 더 오래된 실적 스냅샷 | 200 | `STALE` | IF-02만 |
| 업무 거절 | **422** | `REJECTED` + `errorCode` | **거절은 멱등 기록하지 않음** → 원인 해결 후 같은 `messageId` 재전송 시 다시 평가 |
| 요청 형식 오류 | 400 | (ProblemDetails) | MES는 계약 위반으로 실패 큐 처리 |
| 일시 장애 | 503 | | MES가 백오프 재시도 |

### 3-3. 오류 코드 (MES 명세와 동일)

| 코드 | IF | 조건 |
|---|---|---|
| `UNKNOWN_ORDER` | 02 | ERP에 없는 오더 |
| `ORDER_CANCELLED` | 02 | 취소된 오더 |
| `QTY_EXCEEDS` | 02 | 양품+불량 > 오더 수량 × 2 |
| `INVALID_QTY` | 02, 03 | 음수 (IF-03은 0 이하) |
| `UNKNOWN_ITEM` | 03 | ERP 품목 마스터에 없음 |
| `UNKNOWN_LOCATION` | 03 | 저장위치 매핑 없음 |
| `NEGATIVE_STOCK` | 03 | 출발 위치 ERP 재고 부족 |
| `MASTER_MISSING` | 03 | (가상 ERP 장애 주입용) 이 ERP에서는 local 장애 주입으로만 |
| `SHIPMENT_REQUIRED` | 03 (`Ship`) | `erpOrderNo`(출하지시번호) 없음 — 신규 |
| `UNKNOWN_SHIPMENT` | 03 (`Ship`) | ERP에 없는 출하지시 — 신규 |
| `SHIPMENT_CANCELLED` | 03 (`Ship`) | 취소/마감된 출하지시 — 신규 |
| `GRADE_MISMATCH` | 03 (`Ship`) | 출발 위치 등급 ≠ 출하지시 등급 — 신규 |
| `SHIP_EXCEEDS` | 03 (`Ship`) | 누적 출하 > 지시 수량 — 신규 |

---

## 4. 처리 규칙 상세

### 4-1. IF-01 생산오더와 커서 ⭐ 가장 중요한 설계 포인트

**규칙**
1. 생산오더 상태: `DRAFT`(MES에 안 보임) → `RELEASED` → (`CANCELLED`)
   - ERP 내부 진행 표시(`IN_PRODUCTION`, `REPORTED`, `CLOSED`)는 실적 기준 파생 상태로 두고, **IF-01 응답의 `status`는 `RELEASED` / `CANCELLED` 두 값만** 보낸다
2. `RELEASED`, `CANCELLED`로 바뀔 때마다 `change_seq`(단조 증가 순번)를 새로 부여
3. `GET work-orders?cursor=n` → `change_seq > n`인 오더를 `change_seq` 순으로 최대 100건, `nextCursor` = 마지막 건의 `change_seq` (없으면 `n` 그대로)
4. **릴리스 후 수량/납기/품목 변경 금지**. MES는 기존 오더 재수신 시 취소만 반영하고 나머지 변경은 무시한다 → 바꾸려면 취소 후 새 오더
5. **실적이 보고된 오더는 취소 불가** (409)
6. 릴리스 시 검증: 품목이 `mes_managed`인지, 라인 코드가 MES 라인(`F1`)인지
   - MES는 모르는 품목을 받으면 감사 로그만 남기고 **커서를 넘겨버린다** → 그 오더는 MES에서 영영 안 보인다. 그래서 ERP 쪽에서 막는다

**커서 누락(gap) 문제**
DB 시퀀스로 `change_seq`를 주면, 순번은 트랜잭션 시작 순서인데 보이는 건 커밋 순서라 다음 상황이 생긴다.
```
T1: seq=10 할당 ........................ commit
T2:        seq=11 할당 → commit
MES:                   cursor=9 조회 → 11만 보임 → cursor=11 저장 → 10은 영원히 누락
```
**해결**: `integration_counter` 행을 `SELECT ... FOR UPDATE`로 잠그고 증가시킨다. 잠금이 커밋까지 유지되므로 순번 순서 = 커밋 순서가 된다. 생산오더는 하루 몇 건이라 직렬화 비용이 없다.
→ Testcontainers(PostgreSQL)로 "동시 릴리스 100건 + 동시 커서 조회에서 누락 0건" 테스트. 블로그 소재로 좋음.

### 4-2. IF-02 생산 실적 (누적 스냅샷)

```
1. processed_message에 messageId 있으면 → DUPLICATE
2. 오더 조회 (FOR UPDATE)
   없음 → REJECTED UNKNOWN_ORDER / 취소됨 → ORDER_CANCELLED
   음수 → INVALID_QTY / 합계 > 수량×2 → QTY_EXCEEDS
3. 저장된 스냅샷의 reportedAt > 요청 reportedAt → STALE (기록은 함, 반영 안 함)
4. 스냅샷 덮어쓰기 + 이력(append-only) 추가 + 오더 진행 상태 갱신
5. processed_message insert (ACCEPTED/STALE) → 같은 트랜잭션 커밋
```
- **재고는 건드리지 않는다.** 완제품 입고는 IF-03 `ProductionReceipt`로 따로 온다
- `goodByGrade`는 현재 MES가 빈 값으로 보낸다 → 저장만 하고 의존하지 않음. 등급별 생산량은 IF-03 `ProductionReceipt`의 도착 위치(`FG-A/B/C`)로 집계

### 4-3. IF-03 재고 이동 (이벤트)

```
1. processed_message에 있으면 → DUPLICATE
2. 품목 확인 → UNKNOWN_ITEM / 수량 ≤ 0 → INVALID_QTY
3. from/to 위치 매핑 → UNKNOWN_LOCATION (외부 위치 EXT는 재고 계산 제외)
4. 관련 stock 행을 (품목, 위치) 정렬 순서로 FOR UPDATE (교착 방지)
5. from 재고 < 수량 → REJECTED NEGATIVE_STOCK
6. from 차감, to 가산, stock_transaction 2줄(부호 있는 수량, source = messageId)
7. processed_message insert → 커밋
```

| movementType | MES from → to | ERP 저장위치 | ERP 의미 |
|---|---|---|---|
| `Receive` | OUTSIDE → F1-IN | EXT → 1100 | 조립동에서 화성 투입대기로 입고 |
| `Issue` | F1-IN → F1-WIP | 1100 → 1200 | 화성 투입 |
| `ProductionReceipt` | F1-WIP → FG-A/B/C | 1200 → 3100/3200/3300 | 등급별 완제품 입고 |
| `Scrap` | F1-WIP → SCRAP | 1200 → 9000 | 폐기 (NG) |
| `Ship` | FG-* → OUTSIDE | 3x00 → EXT | 출하. `erpOrderNo` = 출하지시번호 (§7) |
| `Adjust` | 임의 | | MES 재고 조정 (사유 필수) |

**동시성**: 같은 `messageId`가 동시에 두 번 들어오면 둘 다 1번 검사를 통과할 수 있다. `processed_message.message_id` PK 충돌로 한쪽이 롤백되고, 롤백된 요청은 다시 조회해서 `DUPLICATE`로 응답한다. → 동시 중복 전송 테스트로 "재고 1회만 반영" 검증.

### 4-4. IF-04 재고 조회
- `stock`에서 수량 ≠ 0 인 행을 MES 위치 코드로 역매핑해서 반환, `item` 파라미터로 필터
- `ERP 수기 조정`(화면)도 원장에 남긴다 → MES 대사에서 `MISMATCH`로 잡히는 시나리오를 시연할 수 있음

---

## 5. ERP 데이터 모델 (연동 부분)

```
item                  (+ mes_managed BOOLEAN)
storage_location      code(1100,1200,3100,3200,3300,9000), name, type(INPUT/WIP/FG/SCRAP), grade
location_mapping      system('MES'), external_code('F1-IN'...), storage_location_id NULL, is_external
production_order      order_no, item_id, quantity, due_date(DATE), line_code, status, change_seq UNIQUE NULL, version
integration_counter   name('work-order-change' | 'shipment-order-change'), value   ← FOR UPDATE로 순번 부여
shipment_order        shipment_no, sales_order_line_id, item_id, grade, quantity, shipped_qty, ship_to_partner_id, ship_date, status, change_seq UNIQUE NULL, version
shipment_record       shipment_order_id, message_id, quantity, shipped_at   ← IF-03 Ship 1건당 1줄
production_report     order_id UNIQUE, good_qty, defect_qty, good_by_grade(TEXT, JSON), reported_at, mes_work_order_no, last_message_id
production_report_history  (append-only, STALE 포함)
stock                 item_id, storage_location_id, quantity, version   UNIQUE(item, location)
stock_transaction     item, location, signed qty, movement_type, source_type(MES_IF03/MANUAL/...), source_ref(messageId), biz_date, created_at
processed_message     message_id PK, interface, ack_status, processed_at     ← 거절은 넣지 않음 (멱등 판정용)
integration_log       id, message_id, interface, status, error_code, summary, payload, received_at   ← 전부 기록 (모니터 화면)
```

- `processed_message`(멱등 판정)와 `integration_log`(전체 기록)를 나눈 이유: "거절은 기억하지 않는다"를 부분 인덱스(PostgreSQL 전용) 없이 H2/PostgreSQL 공통으로 구현
- 수량은 계약상 정수지만 ERP 컬럼은 `NUMERIC(18,4)` 유지 (다른 품목/단위 대비). 셀 품목은 단위 `EA`, 소수 0자리 검증

---

## 6. 시나리오 (MES 데모와 맞춘 흐름)

```mermaid
sequenceDiagram
    actor PP as 생산관리(ERP)
    participant ERP
    participant MES as Formation MES
    PP->>ERP: 생산오더 등록 → 릴리스 (change_seq 부여)
    MES->>ERP: IF-01 GET work-orders?cursor
    ERP-->>MES: orders + nextCursor
    Note over MES: WO-{오더번호} 생성 → 트레이 입고/투입/화성/그레이딩
    MES->>ERP: IF-03 Receive / Issue / ProductionReceipt(FG-A/B/C) / Scrap
    ERP-->>MES: ACCEPTED (등급별 재고 반영)
    MES->>ERP: IF-02 실적 누적 스냅샷
    ERP-->>MES: ACCEPTED → MES 작업지시 자동 마감
    MES->>ERP: IF-04 GET stock (07:30 대사)
    ERP-->>MES: 등급별 재고 → OK / IN_FLIGHT / MISMATCH
    PP->>ERP: 수주 등급별 → 출하지시 릴리스 (§7)
    MES->>ERP: IF-05 GET shipment-orders?cursor
    MES->>ERP: IF-03 Ship (FG-x → OUTSIDE)
    ERP-->>MES: ACCEPTED (출하 완료, 매출 전표)
```

---

## 7. IF-05 출하지시 ✅ 결정 (2026-12-15)

MES 도메인에 `Ship`(FG-* → OUTSIDE) 이동은 있지만 호출하는 서비스가 없다. 출하를 ERP 혼자 처리하면 MES FG 재고가 그대로라 매일 대사에서 `MISMATCH`가 난다.
→ **IF-01과 같은 패턴**으로 ERP가 출하지시를 내고, MES가 커서로 가져가 현장 출하 후 IF-03 `Ship`으로 회신한다.

| 검토한 안 | 결과 |
|---|---|
| A. ERP 단독 출하 | 버림: 대사 불일치가 매일 발생 |
| **B. IF-05 출하지시 (MES pull)** | **채택**: IF-01과 같은 패턴, 재고 이동은 언제나 MES가 발생시킨다는 원칙 유지 |
| C. ERP가 MES로 push | 버림: MES가 ERP 호출을 받는 구조 필요 (MES ADR-006과 충돌) |

### 7-1. 계약 (MES `Mes.Contracts`에 추가할 형식)

```csharp
/// ERP → MES 출하지시. IF-05.
public sealed record ErpShipmentOrderDto(string ShipmentNo, string ItemCode, string Grade, int Quantity,
    string ShipToCode, DateOnly ShipDate, string Status);          // Grade: A|B|C, Status: RELEASED|CANCELLED

public sealed record ErpShipmentOrderPage(IReadOnlyList<ErpShipmentOrderDto> Orders, long NextCursor);
```

```jsonc
{ "shipmentNo": "SHP2612160001", "itemCode": "CELL-P55", "grade": "A", "quantity": 1600,
  "shipToCode": "CUST-MOD1", "shipDate": "2026-12-17", "status": "RELEASED" }
```

### 7-2. 흐름

```mermaid
sequenceDiagram
    actor SA as 영업(ERP)
    participant ERP
    participant MES as Formation MES
    actor OP as 현장 출하 담당(MES)
    SA->>ERP: 수주(등급별) → 출하지시 등록
    SA->>ERP: 출하지시 릴리스 (등급 가용재고 할당, change_seq 부여)
    MES->>ERP: IF-05 GET shipment-orders?cursor
    ERP-->>MES: 출하지시 + nextCursor
    OP->>MES: FG-A 셀/트레이 피킹 → 출하 처리 (부분 출하 가능)
    MES->>ERP: IF-03 Ship (FG-A → OUTSIDE, erpOrderNo=SHP...) × n
    ERP-->>MES: ACCEPTED (재고 차감, 누적 출하 수량 갱신, 수량 도달 시 출하 완료)
    SA->>ERP: (필요 시) 잔량 마감 → IF-05에 CANCELLED로 재노출
```

### 7-3. ERP 규칙

**출하지시 상태** (ERP 내부)
```
DRAFT → RELEASED → PARTIALLY_SHIPPED → SHIPPED
             └────────┴──→ CLOSED (잔량 마감 / 출하 전 취소)
```
- IF-05 응답 `status`는 MES가 알아야 할 것만: `RELEASED`(출하 진행 가능) / `CANCELLED`(더 출하하지 말 것 = 취소 또는 잔량 마감)
- `RELEASED`, 잔량 마감/취소 시점에 `change_seq` 부여 (카운터 `shipment-order-change`, §4-1과 같은 행 잠금 방식)
- **릴리스 시 등급 가용재고 할당**: 가용 = 등급 저장위치 재고 − 다른 릴리스된 출하지시 잔량. 부족하면 릴리스 거절
- 릴리스 후 수량/등급/품목 변경 금지 (변경하려면 잔량 마감 후 새 지시)
- 출하 완료(`SHIPPED`)는 누적 출하 = 지시 수량이 되는 순간 자동
- 매출 전표(간이)는 IF-03 `Ship` 반영 시점에 출하 수량 기준으로 생성

**IF-03 `Ship` 수신 시 추가 검증** (§4-3의 1~7 사이에 들어감)
```
- erpOrderNo 없음                    → REJECTED SHIPMENT_REQUIRED
- 출하지시 없음                       → REJECTED UNKNOWN_SHIPMENT
- 출하지시 CLOSED                     → REJECTED SHIPMENT_CANCELLED
- from 위치 등급 ≠ 지시 등급            → REJECTED GRADE_MISMATCH
- 누적 출하 + 이번 수량 > 지시 수량      → REJECTED SHIP_EXCEEDS
- 통과 → 재고 차감 + 누적 출하 갱신 + 할당 잔량 감소 + 상태 전이 (출하지시 행 FOR UPDATE)
```
- 잔량 마감 직후 MES가 이미 보낸 `Ship`이 도착하면 → `SHIPMENT_CANCELLED`로 거절 → MES 실패 큐 → 담당자가 ERP에서 확인 후 MES에서 Resolve(또는 ERP 재고 조정). 이 경합은 I/F 모니터에 따로 표시

### 7-4. MES 쪽 구현 범위 (MES 레포 과제 M-4)
| 항목 | 내용 |
|---|---|
| 계약 | `ErpShipmentOrderDto`, `ErpShipmentOrderPage`, `IErpClient.GetShipmentOrdersAsync(cursor)` |
| 동기화 | `ErpShipmentSync` + 워커 (IF-01 `ErpWorkOrderSync`와 같은 구조, 커서 키 `erp.shipment-orders.cursor`) |
| 도메인 | 출하지시(`ShipmentOrder`) 엔티티, 셀 피킹(등급 FG 위치, 그레이딩 시각 순), 셀 상태 `Shipped` |
| 재고 | 기존 `MovementType.Ship` + 아웃박스 IF-03 (`erpOrderNo` = `shipmentNo`, 순서 그룹 `INV:{품목}` 그대로) |
| 화면 | 웹/단말 출하 화면 (트레이 스캔 → 출하) |
| 취소 | `CANCELLED` 수신 시 피킹 중인 셀 해제, 이후 출하 차단 |

MES 구현 전까지 ERP는 `local` 프로파일 `MesSimulator`가 IF-05를 pull해서 `Ship`을 보내는 것으로 전체 흐름을 검증한다.

---

## 8. MES 쪽에 제안할 변경 (MES 레포 과제)

이 ERP 레포에서는 MES 코드를 바꾸지 않는다. 아래는 MES 레포에 이슈로 낼 후보다.

| # | 제안 | 이유 |
|---|---|---|
| M-1 | IF-02 `goodByGrade` 채우기 | 지금은 항상 빈 값. ERP 등급별 실적 집계에 필요 |
| M-2 | `Mes:Erp:ApiKey` 설정 → `X-Api-Key` 헤더 전송 | ERP 인바운드 인증 (지금은 무인증) |
| M-3 | `scripts/local_demo.py --erp http://localhost:8080/` 옵션 | 지금은 `Mes__Erp__BaseUrl=""`로 고정돼 ERP 연동 데모 불가 |
| M-4 | IF-05 출하지시 수신 + `Ship` 이동 서비스 | §7 (채택). 구현 범위는 §7-4 |
| M-5 | IF-01 수신 실패(모르는 품목 등)를 ERP에 알리는 방법 | 지금은 MES 감사 로그에만 남고 커서가 넘어감 |

---

## 9. 테스트 전략 (계약 호환)

| 레벨 | 내용 |
|---|---|
| 계약 픽스처 | MES DTO 기준 JSON 샘플을 `src/test/resources/contract/`에 두고 직렬화/역직렬화 왕복 테스트 (필드명, 날짜 형식, 숫자 타입) |
| 시나리오 이식 | MES `tests/Mes.Erp.Tests/ErpMockTests.cs`의 시나리오(멱등, STALE, 업무 거절, 음수 재고, 위치 매핑, 실적 있는 오더 취소 금지, 커서)를 ERP MockMvc 테스트로 1:1 이식 |
| 동시성 | 동시 중복 messageId, 동시 릴리스 + 커서 조회 누락 0건 (Testcontainers PostgreSQL) |
| 출하 | 부분 출하 누적, 초과 출하 거절, 잔량 마감 후 도착한 Ship 거절, 등급 불일치, 출하지시 릴리스 시 가용재고 부족 거절 |
| 로컬 MES 스텁 | ERP `local` 프로파일 전용 `MesSimulator`: 커서로 오더를 가져가 Receive → Issue → ProductionReceipt → IF-02까지 자동 전송, IF-05 출하지시를 가져가 `Ship` 전송. MES 없이 화면 시연 가능 |
| 실제 MES E2E | MES `docker compose` 또는 로컬 실행 + `Mes__Erp__BaseUrl=http://localhost:8080/`로 수동/스크립트 검증 (`docs/e2e-with-mes.md`, 단계 8) |
| 장애 주입 | `local`/`dev` 프로파일 전용 `/erp/v1/_admin/faults` (가상 ERP와 같은 형식) → MES 백오프·실패 큐 데모를 실제 ERP로 재현 |

---

## 10. 구현 위치

```
com.batteryerp.erp.integration.mes
├── api/          ErpV1Controller (/erp/v1/**), 전용 예외 처리 (ApiResponse 미사용)
├── contract/     ErpWorkOrderDto, ErpProductionReportDto, ErpInventoryMovementDto, ErpStockDto, ErpAck, ErpWorkOrderPage (record)
├── application/  WorkOrderFeedService(IF-01), ProductionReportReceiver(IF-02), MovementReceiver(IF-03), StockQueryService(IF-04), ShipmentFeedService(IF-05)
├── domain/       ProcessedMessage, IntegrationLog, LocationMapping, IntegrationCounter
└── simulator/    MesSimulator (@Profile("local"))
```
