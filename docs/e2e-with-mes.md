# ERP · Formation MES · Copilot 연동 실행

두 모드를 각각 두 번 실행하려면 ERP 루트에서 `python3 scripts/check-order-baseline.py`를 사용한다. [01단계 측정 환경과 실행 결과](order-demo-baseline.md)에 버전과 검증 범위를 기록했다.

세 저장소의 develop을 같은 디렉터리 아래에 저장소 이름 그대로 둔다.
ERP 루트에서 Bash, curl 7.82 이상, Python 3, uv, .NET 8 SDK를 사용한다.
최초 빌드에는 패키지 다운로드가 필요하다.

```bash
bash scripts/order-demo.sh
bash scripts/order-demo.sh spring
```

첫 명령은 가상 ERP와 메모리에서 실행하는 MES 작업지시, Copilot 규칙 모델로 동작한다.
DB, Docker, 모델 키가 필요 없다. 두 번째는 JDK 21로 실제 Spring ERP를 빌드해
일회용 H2 메모리 DB를 사용한다. 두 명령 모두 로컬 포트 5188과 5189를 사용하고 종료 시 서비스를 내린다.
데모 전용 셸에서는 운영 인증 키와 DB 환경변수를 설정하지 않는다.

두 경로에서 DEMO01을 발행한 뒤 MES의 HttpErpClient와 WorkOrder를 사용한다.
입고 전 투입 거절 → 입고 → 같은 키로 투입 재처리 → 중복 투입 무시 → A등급 입고와 폐기 →
누적 실적 수신 → 과거 실적 무시 순으로 확인한다. Copilot에 “생산오더 DEMO01 실적과 재고”를 요청한다.
계획 10개, MES와 ERP 각각 양품 9개·불량 1개, FG-A 9개·SCRAP 1개가 네 인용과 함께 나오면 성공한다.
데모 MES는 이 오더의 조회만 제공한다. 실제 아웃박스와 출하는 아래 별도 테스트가 검증한다.

## 서비스 연결

| 서비스 | 설정과 역할 |
|---|---|
| ERP | `MES_API_KEY`는 MES 연동용, `MES_READ_KEY`는 조회 전용으로 각각 다른 값을 설정한다. local 프로필은 연동 키가 비어 있으면 무인증이므로 루프백에만 바인딩한다. |
| MES | `Mes__Erp__BaseUrl`에 끝이 /인 ERP 루트 URL, `Mes__Erp__ApiKey`에 연동 키를 설정한다. 워커가 변경분을 가져오고 아웃박스를 전송한다. |
| Copilot | `COPILOT_ERP_URL`, `COPILOT_MES_URL`에 서비스 루트 URL을 설정한다. `COPILOT_ERP_API_KEY`에는 조회 키, `COPILOT_MES_READ_TOKEN`에는 ViewDashboard 권한의 MES 액세스 토큰을 넣는다. 토큰 만료 시 교체 후 재시작한다. |

운영에서는 TLS를 사용한다. ERP의 ADMIN 또는 PLANNER로 로그인하고 Bearer 토큰으로
`POST /api/production-orders`에 다음 JSON을 보낸다. 번호는 영문, 숫자, 하이픈, 밑줄로 최대 32자다.

```json
{"erpOrderNo":"PO-1001","itemCode":"CELL-P55","quantity":32,"dueDate":"2027-01-03"}
```

발행과 동시에 RELEASED가 된다. `POST /api/production-orders/PO-1001/cancel`은 실적 수신 전만 가능하다.
MES 최초 조회 전 취소되어도 실행할 수 없다. 오더 번호별 최신 실적을 보관하며 재고는 이동 메시지로만 바뀐다.
MES에서 품목 누락으로 수신에 실패하면 마스터를 수정한 뒤 `POST /api/production-orders/PO-1001/republish`로 다시 발행한다. 기존 번호와 수량은 유지하며 새 커서에 노출한다.
분할 자식의 실적 합산은 지원하지 않는다. MES 재고는 정수 단위이므로 소수 수량 수동 조정은 피한다.
IF-01과 IF-05는 한 페이지에 최대 200건이다. 빈 페이지까지 nextCursor를 넘겨 조회한다.

메시지 ID와 본문을 함께 확인한다. 같은 ID에 다른 내용이 오면 ID_CONFLICT로 거절한다.
거절된 이동은 처리 이력을 롤백하므로 원인 해소 후 같은 메시지를 재전송할 수 있다.
수신부는 소규모 공장 기준으로 카운터 행 잠금으로 직렬화한다.
재처리는 Formation 저장소의 [ERP 인터페이스](https://github.com/j3y3h0/mes-battery-formation/blob/develop/docs/ERP_INTERFACE.md)를 따른다.

## WMS 출하

ERP에서 확정 수주의 출하지시를 릴리스하면 해당 등급 가용재고를 할당한다.
MES의 `GET /api/v1/erp/shipment-orders?cursor=0`으로 목록을 조회하고
`POST /api/v1/erp/shipment-orders/{shipmentNo}/ship`에 cellId를 전달한다.
IF-05의 shippedQuantity는 누적 출하량이다. 부분 출하는 RELEASED, 잔량 마감은 CANCELLED,
전량 출하는 SHIPPED로 구분한다. Ship 이동의 erpOrderNo는 출하지시 번호다.
재고 차감, 할당 해제, 누적량과 상태 갱신은 ERP에서 한 트랜잭션으로 처리한다.
같은 지시의 다음 셀은 앞선 전송이 반영된 뒤 스캔한다.

## 검증 명령

- ERP backend에서 `bash gradlew check`. PostgreSQL 동시성 및 마이그레이션 테스트에는 Docker가 필요하다.
- Formation에서 `dotnet test tests/Mes.Erp.Tests`와 `dotnet build src/backend/Mes.Api`.
- Copilot에서 `uv run pytest -m "not integration"`. pgvector 전용 테스트 DB를 COPILOT_TEST_DATABASE_URL로 지정하면 `uv run pytest -m integration`도 실행할 수 있다.
