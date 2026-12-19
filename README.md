# mes-battery-erp

MES와 연동되는 이차전지 제조용 ERP

[세 프로젝트 연동 데모와 검증 방법](docs/e2e-with-mes.md) · DB 없이 `bash scripts/order-demo.sh`

이차전지 셀 **화성 공장** 기준으로 수주(등급별) → 생산계획(등급 수율) → MES 연동 → 등급별 재고 → 출하지시(IF-05) 흐름을 하나로 연결한다.
[Formation MES](https://github.com/j3y3h0/mes-battery-formation)의 가상 ERP(`Mes.Erp.Mock`)를 대체하는 실제 ERP로, MES의 `/erp/v1` 계약(생산오더·실적·재고 이동·재고 조회)을 구현하고 출하지시와 셀별 출하 확인을 지원한다.

| 구분 | 스택 |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Spring Data JPA, Flyway, springdoc-openapi |
| DB | PostgreSQL 17 (로컬은 H2 PostgreSQL 호환 모드) |
| Frontend | React 19, TypeScript, Vite, React Router, TanStack Query, AG Grid Community, MSW |
| Infra | Docker Compose, GitHub Actions |

## 문서

- [개발계획안](docs/01-development-plan.md)
- [단계별 작업순서 요청서](docs/02-task-requests.md)
- [설계 보강 및 개선 제안](docs/03-design-review.md)
- [MES 연동 설계 (Formation MES ↔ ERP)](docs/04-mes-integration.md)
- [Windows 로컬 개발 환경](docs/windows-setup.md)

## 실행 방법

> **Windows**: `scripts\windows\dev.cmd` 한 번이면 백엔드(H2) + 프론트가 각각 새 창으로 뜬다. 자세한 건 [Windows 가이드](docs/windows-setup.md)

### 1) DB 설치 없이 실행 (기본)

```bash
cd backend
./gradlew bootRun
```

- `local` 프로파일: H2 파일 DB(`backend/.localdb/`) + 더미 데이터 자동 적재
- API: http://localhost:8080/api/items
- Swagger: http://localhost:8080/swagger-ui.html
- H2 콘솔: http://localhost:8080/h2-console (JDBC URL은 `application-local.yml` 참고, user `sa`)
- 로컬 DB 초기화: `backend/.localdb` 폴더 삭제 후 재실행

### 2) PostgreSQL로 실행

```bash
docker compose up -d --wait db
cd backend
./gradlew bootRun -Pprofile=dev
```

접속 정보가 다르면 `backend/.env.example`을 `backend/.env`로 복사해서 수정한다. 5432 포트가 이미 쓰이고 있으면 루트 `.env`에 `DB_PORT`를 지정한다.

### 3) 프론트엔드

```bash
cd frontend
npm install
npm run dev        # 백엔드(8080)에 연결
npm run dev:mock   # 백엔드 없이 MSW 더미 데이터로 실행
npm run gen:api    # 백엔드가 떠 있을 때 OpenAPI로 src/api/schema.d.ts 생성
```

http://localhost:5173

### 테스트 계정

`local` / `dev` 시드에 들어 있다.

| 아이디 | 비밀번호 | 역할 |
|---|---|---|
| admin | admin123 | ADMIN |
| sales | sales123 | SALES |
| planner | planner123 | PLANNER |
| warehouse | warehouse123 | WAREHOUSE |
| integration | integration123 | INTEGRATION |

## 테스트

```bash
cd backend && ./gradlew test
```

- H2 기반 API 테스트는 항상 실행
- PostgreSQL(Testcontainers) 테스트는 Docker가 있을 때만 실행 (CI에서는 항상 실행)

## 프로젝트 구조

```
mes-battery-erp
├── backend/                 Spring Boot
│   └── src/main/resources
│       ├── application*.yml       프로파일: local / dev / test / prod
│       └── db
│           ├── migration/common    공통 DDL
│           ├── migration/{vendor}  postgresql / h2 전용 DDL
│           └── seed                더미 데이터 (local, dev)
├── frontend/                React + Vite
├── docs/                    개발계획안, 작업 요청서, 설계 제안, Windows 가이드
├── scripts/windows/         Windows 실행 스크립트 (dev.cmd 등)
├── docker-compose.yml       PostgreSQL
└── .github/workflows/ci.yml
```
