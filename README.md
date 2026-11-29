# DataMe

> 카카오톡 대화를 올리면 나의 대화 성향을 분석해 프로필로 만들고, 그 프로필로 대화하는 AI를 제공하는 서비스

SSAFY 15기 공통 프로젝트 (B204팀) · 2026.07 ~ 2026.08 · 6인 팀

![홈 화면](exec/images/01-home.png)

> 이 저장소는 팀 GitLab 저장소를 개인 GitHub로 이전한 것입니다. 커밋 히스토리와 작성자 정보는 그대로 유지했고, 이전 과정에서 히스토리에 포함돼 있던 환경 변수 파일과 로컬 DB 데이터만 제거했습니다.

## 주요 기능

| 기능 | 설명 |
|---|---|
| 대화 업로드 · 분석 | 카카오톡에서 내보낸 `.txt`(PC·모바일 형식)를 업로드하면 백그라운드에서 분석. 대화 원문은 브라우저에서 암호화되어 전송되고 복호화 키는 AI 서버만 보유 |
| 대화 성향 프로필 | 종합 / 관계별 프로필, 대화 성향 스펙트럼, 말습관, 관계별 비교, 시점별 프로필 기록 |
| 나와의 AI 대화 (Mirror) | 내 프로필을 학습한 AI와 대화. SSE 스트리밍 응답 |
| 페르소나 채팅 | 친구의 공개 프로필 기반 AI와 대화 |
| 친구 · 공개 프로필 | 팔로우, 관계별 공유 범위 설정, 방문자용 공개 프로필 |
| 공개 대화 | 상대 승인 후 대화를 공개하고 AI가 제목·요약 생성 |
| 알림 | 분석 완료, 새 팔로우, AI 채팅, 공개 대화 요청 알림 |

## 기술 스택

| 영역 | 스택 |
|---|---|
| Backend | Java 21, Spring Boot 4.1, Spring Security (OAuth2 카카오 로그인 + JWT), Spring Data JPA, Redis, AWS S3, springdoc-openapi |
| Frontend | Vue 3, Vite, Pinia, Vue Router |
| AI | Python 3.12, FastAPI, OpenAI / Google GenAI, Qdrant (벡터 DB), kiwipiepy (형태소 분석) |
| Infra | AWS EC2, Docker Compose, nginx, Let's Encrypt, GitLab CI (셀프호스트 러너) |
| DB | MySQL 8.0, Redis, Qdrant |

## 아키텍처

모노레포 구조이며, 운영 환경은 EC2 단일 서버에서 Docker Compose로 전체 스택을 구동합니다. 구성도 원본은 [`deploy/dataMe.drawio`](deploy/dataMe.drawio)에 있습니다.

```
nginx (HTTPS, 리버스 프록시)
 ├─ /      → frontend (Vue, nginx:alpine)
 └─ /api   → backend (Spring Boot :8080) ──┬─ MySQL
                                           ├─ Redis (캐시 · 채팅 저장소 · 생성 큐)
                                           ├─ AWS S3 (프로필 이미지)
                                           └─ ai (FastAPI :8000, 내부 네트워크) ── Qdrant, OpenAI/Gemini
```

## 디렉터리 구조

```
.
├── backend/datame   # Spring Boot API 서버
├── dm_frontend      # Vue 3 웹 클라이언트
├── ai               # FastAPI AI 서버 (분석 · 페르소나 · 요약)
├── deploy           # nginx 설정, 아키텍처 다이어그램
├── exec             # 포팅 매뉴얼, 외부 서비스 정보, 시연 시나리오, DB 스키마
└── docker-compose.prod.yml
```

## 내 담당 (고우정)

백엔드 · 프로필 / Mirror(나와의 AI 대화) / 알림 도메인

- **프로필 조회 API**: 종합 · 관계별 프로필, 대화 성향 스펙트럼, 말습관 상세, 관계별 종합 비교, 프로필 이전 기록 목록과 시점별 상세 조회
- **나와의 AI 대화 (Mirror)**: Redis 기반 채팅 저장소와 비동기 응답 생성 큐, 새 대화 · 메시지 전송, 목록 · 상세(읽음 처리) · 삭제 API
- **프로필 공유**: 관계별 공유 설정 API, 방문자용 공개 프로필 조회 API
- **알림**: 알림 설정 개편, 새 팔로우 · AI 채팅 · 공개 대화 요청 알림, 분석 완료 알림의 프로필 링크 연결
- **공개 대화**: 승인 후 AI 제목 · 요약 생성 연동

## 실행 방법

로컬 실행, 환경 변수, 배포 절차는 [`exec/포팅매뉴얼.md`](exec/포팅매뉴얼.md)에, 외부 서비스(카카오, OpenAI, S3, 네이버 메일) 키 발급 방법은 [`exec/외부서비스정보.md`](exec/외부서비스정보.md)에 정리되어 있습니다. 환경 변수 템플릿은 각 모듈의 `.env.example`을 참고하세요.

```bash
# 인프라 (MySQL, Redis, Qdrant)
cd backend/datame && docker compose -f docker-compose-local.yml up -d

# Backend
cd backend/datame && ./gradlew bootRun

# Frontend
cd dm_frontend && npm install && npm run dev

# AI
cd ai && uv sync && uv run uvicorn app.main:app --reload --port 8000
```

> 운영 서버(`datame.example.com`)는 프로젝트 종료와 함께 내려갔습니다. 화면은 [`exec/시연시나리오.md`](exec/시연시나리오.md)의 스크린샷으로 확인할 수 있습니다.

## 팀원

고우정 · 김민서 · 김준형 · 양은하 · 원찬혁 · 홍서준
