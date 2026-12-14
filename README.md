# Fillsa API

Fillsa API는 필사(Fillsa) 서비스의 백엔드입니다. Kotlin + Spring Boot 기반 멀티모듈 프로젝트로,
모바일 앱용 API(`bff:app`)와 어드민 콘솔용 API(`bff:admin`)를 각각의 애플리케이션(BFF)으로 제공합니다.

## 기술 스택

- **Language**: Kotlin 1.9.25 (JDK 17)
- **Framework**: Spring Boot 3.4.4, Spring Data JPA, Spring Security
- **Database**: MySQL (OCI MySQL HeatWave), Redis
- **Schema Migration**: Flyway
- **Authentication**: JWT, OAuth 2.0 (Google · Kakao · Apple)
- **Push**: Firebase Cloud Messaging
- **Storage**: Cloudflare R2 (S3 호환)
- **Infra**: OCI VM + Docker, nginx, Cloudflare (DNS · Workers · R2)
- **CI/CD**: GitHub Actions
- **Documentation**: Swagger/OpenAPI (springdoc)

## 서버 아키텍처

<img width="1100" alt="필사 서버 아키텍처 (2026-12)" src="docs/images/architecture.png" />

- **모바일 앱**은 `api.fillsa.com` 으로 OCI VM 의 nginx 에 바로 연결됩니다(Let's Encrypt 인증서).
- **브라우저**(어드민 콘솔·홈페이지)는 Cloudflare 를 거칩니다. 어드민 콘솔·홈페이지는 Cloudflare Workers, 이미지는 R2(`cdn.fillsa.com`)에서 제공합니다.
- **nginx** 가 도메인별로 `app-api`·`admin-api`·`dozzle`(로그 뷰어)로 분기합니다.
- **DB** 는 VM 과 같은 VCN 의 매니지드 MySQL(사설 IP 전용)이고, **Redis** 는 VM 안 컨테이너입니다.

> 그림 원본: [`docs/images/architecture.svg`](docs/images/architecture.svg)

## 주요 기능

- JWT 기반 인증 및 OAuth 로그인 (Google · Kakao · Apple)
- 오늘의 명언 · 필사 기록 · 연속 필사 · 캘린더 API (앱)
- 명언 배정 · 회원 · 공지 · 팝업 · 앱 버전 · 캐시 관리 API (어드민)
- 일별 명언 푸시 알림 (FCM)
- Cloudflare R2 를 통한 이미지 저장
- Redis 를 활용한 명언 캐시 및 리프레시 토큰 관리
- Flyway 기반 스키마 관리 (`bff:app` 이 소유)
- Swagger/OpenAPI 문서 제공

## 프로젝트 구조 (멀티모듈 BFF)

```
fillsa_api/                  # 루트(애그리게이터) — settings.gradle.kts / build.gradle.kts
├── util/                    # 전 모듈 공통 (BaseEntity, 공통 예외 등)
├── service/                 # 도메인 코어 — Entity + JpaRepository (앱·어드민 공유)
│   ├── member/
│   ├── quote/               # 명언(필사 콘텐츠)
│   ├── notice/
│   ├── popup/
│   ├── appVersion/
│   └── admin/               # 어드민 계정(별도 admins 테이블)
├── bff/                     # 프론트별 BFF (각각 부팅 가능한 Spring Boot 앱)
│   ├── app/                 # 모바일 앱 API (:8080)
│   └── admin/               # 어드민 콘솔 API (:8081)
├── infra/                   # nginx 설정, VM 초기 셋업 스크립트
└── docs/                    # admin-api.yaml(OpenAPI 계약), 설계·마이그레이션 문서
```

> 의존 방향: `bff:*` → `service:*` → `util` (단방향). 코드 컨벤션과 레이어 규칙은 [`AGENTS.md`](AGENTS.md) 참고.

## 시작하기

### 전제 조건

- JDK 17 이상
- Docker (테스트용 Redis 실행)
- 앱 로컬 설정 파일 `bff/app/src/main/resources/application-local.yml` — git 에 올리지 않으므로(gitignore) 별도로 받아서 배치합니다.
  - 어드민은 `application.yml` 안의 `local` 프로필(H2 인메모리)로 별도 파일 없이 뜹니다.

### 빌드 및 실행

```bash
./gradlew build -x test                                        # 전체 모듈 빌드
./gradlew :bff:app:bootRun --args='--spring.profiles.active=local'    # 앱 API (8080)
./gradlew :bff:admin:bootRun --args='--spring.profiles.active=local'  # 어드민 API (8081, H2)
```

### 테스트

테스트 프로필(`application-test.yml`)은 H2 인메모리 DB 와 **Redis `localhost:6380`** 을 사용합니다. 테스트 전에 Redis 를 띄워 주세요.

```bash
docker run -d --rm --name fillsa-test-redis -p 6380:6379 redis:7-alpine
./gradlew :bff:app:test
docker stop fillsa-test-redis
```

> `JwtTokenProviderTest` 는 `local` 프로필이라 로컬 MySQL 이 필요합니다. 로컬 MySQL 이 없으면 이 테스트 1건은 실패합니다.

## API 문서

| 대상 | 로컬 |
|------|------|
| 어드민 API | `http://localhost:8081/swagger-ui.html` |
| 어드민 API 계약 (OpenAPI) | [`docs/admin-api.yaml`](docs/admin-api.yaml) |
| 앱 API | 프로필의 `springdoc.swagger-ui.path` 설정을 따릅니다 |

## 배포

`main` 브랜치에 머지되면 GitHub Actions(`.github/workflows/deploy.yml`)가 배포합니다.

1. Gradle 빌드 → Docker 이미지(`fillsa-app`, `fillsa-admin`, amd64/arm64) 빌드·푸시
2. nginx 설정 전송 → OCI VM 에서 컨테이너 재기동
3. Let's Encrypt 인증서 확인(없으면 발급, 매일 자동 갱신)
4. 헬스체크(app·admin 모두 200)

운영 설정(`application-prod.yml`)은 GitHub Secrets(`PROD_YML_APP`, `PROD_YML_ADMIN`, base64)로 관리하며 배포 시 서버에 배치됩니다.

## 라이선스

이 프로젝트는 Fillsa 내부 사용을 목적으로 합니다.
