# 개발 규약

단계 1에서 이후 화면·API가 반복할 규칙을 고정한다. 도메인 설계는 [개발계획안](01-development-plan.md), MES 계약은 [연동 설계](04-mes-integration.md)를 따른다.

## 패키지

```
com.batteryerp.erp.{모듈}
├── api             Controller, 요청 DTO
├── application     유스케이스, 응답 DTO, 트랜잭션
└── domain          Entity, Repository, 상태 전이
```

모듈은 `common`, `masterdata`, `inventory`, `sales`, `production`, `integration`, `batch`이다. 다른 모듈의 Repository를 직접 쓰지 않고 application 서비스를 호출한다.

엔티티는 `BaseEntity`를 상속한다. `createdAt`/`updatedAt`과 `createdBy`/`updatedBy`를 가진다. 로그인 전 작성자는 `system`이다.

## 이름

- 클래스: 파스칼, 역할이 드러나게 (`ItemQueryService`, `RequestIdFilter`)
- 테이블/컬럼: 스네이크 (`created_by`)
- API JSON: 카멜 (`itemType`, `totalElements`)
- 오류 코드: 도메인 접두어 + 3자리. `C` 공통, `I` 품목, `S` 재고, `P` 거래처, `L` 저장위치, `O` 수주, `H` 출하, `R` 생산, `G` 연동, `A` 인증, `B` 마감. `900`은 충돌, `999`는 예기치 않은 오류
- 테스트 메서드는 영문, 설명은 `@DisplayName("한글")`

## API

화면용 URL은 복수 명사 `/api/...` 이고 버전이 없다. MES가 호출하는 URL은 `/erp/v1/...` 이며 `ApiResponse`로 감싸지 않는다.

화면용 성공 응답:

```json
{ "success": true, "data": {}, "error": null }
```

목록은 `PageResponse`다.

| 필드 | 의미 |
|---|---|
| `content` | 현재 페이지 행 |
| `page` | 0부터 |
| `size` | 페이지 크기. 기본 50, 최대 200 |
| `totalElements` | 전체 건수 |
| `totalPages` | 전체 페이지 수 |

쿼리: `?page=0&size=50&sort=code,asc`. `sort`는 반복할 수 있다. 없는 필드는 `400` / `C001`.

상태 전이는 `POST /api/{리소스}/{id}/{동사}`. 문서 수정은 `version`을 보내고 충돌하면 `409`.

날짜는 `yyyy-MM-dd`, 시각은 UTC ISO-8601.

모든 응답에 `X-Request-Id`를 넣는다. 요청에 있으면 그대로 쓰고, 없으면 UUID를 만든다. 로그 MDC 키는 `requestId`다.

화면 API는 JWT다. Access 30분, Refresh 7일. `Authorization: Bearer` 가 없으면 `401` / `A001`, 역할이 부족하면 `403` / `A002`, 로그인 실패는 `401` / `A003`. 감사 로그는 `ADMIN`만 조회한다. `local` 프로파일에서만 `/h2-console`, `/swagger-ui`, `/v3/api-docs`를 인증 없이 연다.

## 프론트

- 목록 화면은 `components/grid/DataGrid`만 쓴다. `AgGridReact`는 그리드 컴포넌트 안에서만 쓴다
- CSV는 `DataGrid`의 `csvFileName`
- 문서 라인 입력은 `DocumentLineGrid`
- 큰 목록은 `InfiniteDataGrid` (Infinite Row Model, 50건 블록)
- 라우트는 `router.tsx`에서 lazy load 한다. AG Grid는 품목 화면 청크로 나뉜다
- 조회 실패는 공통 토스트, 진행 중에는 상단 로딩 바
- API 타입은 생성 파일을 쓴다. 백엔드를 8080에 띄운 뒤 `npm run gen:api`로 `src/api/schema.d.ts`를 만들고 커밋한다

## 스키마와 커밋

- Flyway는 새 버전 파일만 추가한다. 이미 쓰인 파일은 고치지 않는다
- 금액·수량은 `NUMERIC`, Java는 `BigDecimal`
- enum은 `VARCHAR` + `@Enumerated(STRING)` + `@JdbcTypeCode(SqlTypes.VARCHAR)`
- 커밋 접두어: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`
- Java 포맷은 Spotless(Palantir). `./gradlew build`가 `spotlessCheck`를 포함한다

## 실행

DB 없이 `./gradlew bootRun` (local, H2). PostgreSQL은 `./gradlew bootRun -Pprofile=dev`. 프론트만 보려면 `npm run dev:mock`.
