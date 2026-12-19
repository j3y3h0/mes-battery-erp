# 01단계 · 세 저장소의 통합 데모 재현 기준선

[후속 작업 지시서](05-integration-next-36.md)의 첫 단계에서 확인한 범위는 DEMO01 한 건의 발행부터 Copilot의 네 가지 근거 조회까지다. 이후 변경을 검증할 때 같은 명령과 수량을 사용한다.

## 다시 실행하기

[연동 실행 안내](e2e-with-mes.md)에 따라 같은 상위 디렉터리에 세 저장소를 준비한다. 로컬 전용 셸에서 운영 인증 정보와 DB 설정을 비우고 ERP 루트에서 실행한다.

```bash
python3 scripts/check-order-baseline.py
```

검사기는 각 저장소의 HEAD를 출력하고 기존 `scripts/order-demo.sh`를 memory → memory → spring → spring 순으로 호출한다. 체크아웃을 바꾸지 않으므로 결과를 비교할 때는 미커밋 변경도 확인한다. 아래 ERP SHA는 검사기 추가 직전의 데모 코드다. 해당 SHA를 직접 사용할 경우 이 PR의 검사기를 같은 경로에 복사하거나 기존 데모 명령을 각 두 번 실행한다.

모든 실행 전후에 127.0.0.1의 5188과 5189를 다시 열 수 있어야 한다. 포트를 점유한 다른 프로세스는 종료하지 않는다. 한 회라도 프로세스 종료 코드, 근거 또는 포트 검사에 실패하면 이후 실행을 중단한다. 상세 진단은 해당 모드만 `bash scripts/order-demo.sh memory` 또는 `bash scripts/order-demo.sh spring`으로 실행한다. 원본 로그에는 인증 관련 정보가 포함될 수 있으므로 그대로 공유하지 않는다.

## 검증한 버전

| 저장소 | 기준 develop SHA | 의존성 기준 파일 |
|---|---|---|
| mes-battery-erp | `de468360ce66aa53b78d6d40617fb6517e784b08` | `backend/build.gradle`, `backend/gradle/wrapper/gradle-wrapper.properties` |
| mes-battery-formation | `4baeadf5b698995aec17fd85cf27ac6230a181e6` | `global.json`, `Directory.Packages.props` |
| mes-battery-copilot | `e39a6af417f12c06b3c9f5dec3679d0d8d04f67e` | `pyproject.toml`, `uv.lock` |

| 구분 | 측정 환경 |
|---|---|
| 공통 | Debian 13 x86_64, Bash 5.2.37, curl 8.14.1, Python 3.12.14 |
| ERP Spring 모드 | Corretto 21.0.13.1, Gradle 9.9.4, Spring Boot 4.2.0, H2 2.5.252 |
| MES | .NET SDK 8.0.428, ASP.NET Core 및 .NET 런타임 8.0.34 |
| Copilot | uv 0.13.9, Python 3.12.14, httpx 0.28.1, Pydantic 2.14.4 |

## 실제 실행 범위

| 구성 요소 | memory | spring |
|---|---|---|
| ERP · 5188 | Mes.Erp.Mock 프로세스와 메모리 원장, 데모 관리 API로 발행 | Spring ERP 프로세스, Flyway와 일회용 H2 메모리 DB, 계획 담당자 로그인 후 발행 |
| MES · 5189 | OrderDemo가 실제 HttpErpClient와 WorkOrder 도메인을 사용하고 단건 조회 API를 제공 | 왼쪽과 동일 |
| Copilot | Python 프로세스에서 Agent, OrderTool, DemoRulesLLM을 실행하고 두 HTTP 원본을 조회 | 왼쪽과 동일 |

두 모드 모두 Docker가 필요 없다. MES는 지시 조회와 실적·재고 전송을 직접 호출한다. 실제 MES DB, 주기 동기화 워커, 아웃박스 디스패처, Copilot API 서버·DB, 외부 LLM은 기동하지 않는다. 따라서 워커 장애 복구, PostgreSQL 동시성, 실제 모델 품질은 이 결과로 판정하지 않는다.

## 판정 방법

- 매번 같은 DEMO01을 신규 발행한다. 이전 실행의 오더가 남으면 중복 발행이 거절된다. 첫 투입은 NEGATIVE_STOCK, 입고 후 같은 투입은 ACCEPTED, 재전송은 DUPLICATE여야 한다. 과거 실적은 STALE이어야 한다.
- 인용 번호별로 ERP 계획 10개, MES 마감 양품 9개·불량 1개, ERP 수신 양품 9개·불량 1개, 전체 재고 FG-A 9개·SCRAP 1개를 대조한다. 같은 UTC 시각의 Z와 +00:00 표기를 모두 허용한다.
- 같은 지시·메시지 ID를 다시 사용해도 신규 처리가 가능하고 재고가 누적되지 않는지 확인한다. 이는 데모 거래의 초기화 검사이며 빌드 캐시 삭제는 필요 없다.

## 측정 결과

각 실행의 빌드, 서비스 준비, HTTP 처리, Copilot 응답, 종료와 포트 확인을 포함한 경과 시간이다. 의존성 캐시가 있는 환경에서 측정했으며 성능 합격 기준으로 사용하지 않는다.

| 모드 | 1회 | 2회 | 근거 4건과 초기화 | 실행 전후 포트 |
|---|---:|---:|---|---|
| memory | 20.24초 | 10.57초 | 두 번 모두 통과 | 두 번 모두 반환 |
| spring | 28.40초 | 24.34초 | 두 번 모두 통과 | 두 번 모두 반환 |
