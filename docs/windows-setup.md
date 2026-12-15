# Windows 로컬 개발 환경

Windows에서 clone한 뒤 localhost로 띄우는 방법. 명령은 **명령 프롬프트(cmd)와 PowerShell 둘 다** 그대로 동작한다.

## 1. 설치

| 도구 | 필수 | 설치 (PowerShell, winget) |
|---|---|---|
| Git | O | `winget install Git.Git` |
| JDK 21 | O | `winget install EclipseAdoptium.Temurin.21.JDK` |
| Node.js 22 LTS | O | `winget install OpenJS.NodeJS.LTS` |
| Docker Desktop | dev 모드에서 택 1 | `winget install Docker.DockerDesktop` (WSL2 필요) |
| PostgreSQL 17 | dev 모드에서 택 1 | `winget install PostgreSQL.PostgreSQL.17` |
| IntelliJ IDEA | 권장 | `winget install JetBrains.IntelliJIDEA.Community` |

설치 후 **터미널을 새로 열고** 확인:
```powershell
java -version   # 21.x
node -v         # v22.x
```

`java`가 안 잡히면 시스템 환경 변수 `JAVA_HOME`을 JDK 21 경로로 지정하고 `Path`에 `%JAVA_HOME%\bin` 추가.

## 2. Clone

```powershell
git clone https://github.com/j3y3h0/mes-battery-erp.git
cd mes-battery-erp
git switch develop
```

줄바꿈은 `.gitattributes`로 고정되어 있어서 `core.autocrlf` 설정과 관계없이 `.cmd`는 CRLF, 나머지는 LF로 받아진다.

## 3. 실행 모드

| 모드 | DB | 필요한 것 | 명령 |
|---|---|---|---|
| **local** (기본, 추천) | H2 파일 DB | JDK, Node | `scripts\windows\dev.cmd` |
| **dev** | PostgreSQL (Docker) | + Docker Desktop 실행 중 | `scripts\windows\dev.cmd dev` |
| **devdb** | PostgreSQL (직접 설치) | + PostgreSQL 설치/초기화 | `scripts\windows\dev.cmd devdb` |
| **mock** | 없음 (프론트만) | Node | `scripts\windows\dev.cmd mock` |

`dev.cmd`는 백엔드 창과 프론트 창을 따로 띄운다. 각 창에서 `Ctrl+C`로 종료.

- 프론트: http://localhost:5173
- Swagger: http://localhost:8080/swagger-ui.html
- H2 콘솔 (local): http://localhost:8080/h2-console
  - JDBC URL: `jdbc:h2:file:./.localdb/erp;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;AUTO_SERVER=TRUE`
  - User: `sa`, Password: 비움

### 스크립트 없이 직접 실행
```powershell
# 백엔드
cd backend
.\gradlew.bat bootRun                 # local
.\gradlew.bat bootRun -Pprofile=dev   # dev

# 프론트 (다른 터미널)
cd frontend
npm install
npm run dev        # 또는 npm run dev:mock
```

> PowerShell에서 `--args='--spring.profiles.active=dev'` 형태는 따옴표 처리 때문에 자주 깨진다. 이 프로젝트는 `-Pprofile=dev`를 쓴다.

## 4. PostgreSQL 준비

### A. Docker Desktop
```powershell
scripts\windows\db-up.cmd     # 컨테이너 시작 + healthy 될 때까지 대기
scripts\windows\db-down.cmd   # 중지 (데이터 유지)
docker compose down -v        # 데이터까지 삭제
```

Windows에 PostgreSQL이 이미 설치되어 5432를 쓰고 있으면 포트 충돌이 난다. 루트에 `.env`를 만들어 포트를 바꾼다.
```
# mes-battery-erp\.env
DB_PORT=15432
```
```
# mes-battery-erp\backend\.env
DB_PORT=15432
```

### B. PostgreSQL 직접 설치
1. 설치 시 지정한 `postgres` 계정으로 DB/계정 생성 (1회)
   ```powershell
   psql -U postgres -f scripts\windows\init-native-postgres.sql
   ```
   `psql`이 안 잡히면 `C:\Program Files\PostgreSQL\17\bin`을 Path에 추가하거나 pgAdmin Query Tool에서 같은 SQL 실행
2. 계정/포트를 다르게 쓰려면 `backend\.env.example`을 `backend\.env`로 복사해서 수정
3. `scripts\windows\dev.cmd devdb`

## 5. IntelliJ 설정

1. `backend/build.gradle`을 열어 Gradle 프로젝트로 import
2. `Settings > Build Tools > Gradle > Gradle JVM`: JDK 21
3. `Settings > Editor > File Encodings`: Global/Project/Properties 모두 **UTF-8**
4. `Settings > Build > Compiler > Annotation Processors`: Enable annotation processing (Lombok)
5. 실행 구성: `ErpApplication` 실행 → Active profiles 비우면 local, `dev` 입력하면 dev
6. Docker가 있으면 `src/test/.../TestErpApplication` 실행 시 Testcontainers PostgreSQL로 뜬다

## 6. 문제 해결

| 증상 | 해결 |
|---|---|
| 콘솔 한글 깨짐 | 스크립트는 `chcp 65001` 적용됨. 직접 실행 시 `chcp 65001` 먼저 실행. Windows Terminal 사용 권장 |
| `Port 8080 was already in use` | `netstat -ano \| findstr :8080` → `taskkill /PID {PID} /F` |
| `Connection to localhost:5432 refused` | Docker Desktop 실행 여부 확인, 또는 PostgreSQL 서비스 실행 여부(`services.msc`) 확인 |
| `password authentication failed for user "erp"` | `backend\.env`의 `DB_USERNAME`/`DB_PASSWORD` 확인 |
| H2 `Database may be already in use` | 백엔드가 이미 떠 있는지 확인. 계속되면 백엔드 종료 후 `scripts\windows\reset-localdb.cmd` |
| 더미 데이터를 처음 상태로 | `scripts\windows\reset-localdb.cmd` 후 재실행 |
| `gradlew.bat`이 Java를 못 찾음 | `JAVA_HOME` 설정 후 터미널 재시작 |
| 테스트 실행 시 PostgreSQL 테스트가 skip | 정상. Docker Desktop이 떠 있으면 자동 실행됨 |
| 경로가 너무 길다는 오류 | `git config --global core.longpaths true`, 또는 `C:\dev\` 처럼 짧은 경로에 clone |
| 백신/보안 프로그램 때문에 Gradle이 느림 | 프로젝트 폴더와 `%USERPROFILE%\.gradle`을 검사 예외에 추가 |
