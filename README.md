<div align="center">

# DataMe

**카카오톡 대화로 보는 나의 대화 성향**

내보낸 카카오톡 대화를 분석해 관계별 대화 성향 프로필을 만들고,<br />
그 프로필로 나와 닮은 AI, 친구의 AI와 대화하는 서비스입니다.

<sub>SSAFY 15기 공통 프로젝트 · 6인 · 2026.07 ~ 08 · 백엔드</sub>

<br />

[Features](#-features) · [My Role](#-my-role) · [Troubleshooting](#-troubleshooting) · [Tech Stack](#-tech-stack) · [Team](#-team)

</div>

<br />

## <img src="assets/icons/features.svg" width="22" height="22" align="absmiddle" alt="" /> Features

<table>
  <tr>
    <td colspan="2" valign="top">
      <img src="assets/features/dm-01-home.gif" width="100%" alt="분석 완료 카드, 오늘의 발견, AI에게 물어볼 질문, 친구가 공유한 대화가 모인 홈 화면" /><br />
      <b>홈</b><br />
      <sub>분석 결과, AI에게 물어볼 질문, 친구가 공개한 대화를 한 화면에</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="assets/features/dm-02-profile.gif" width="100%" alt="관계 탭별 AI 한마디, 대화 성향 스펙트럼, 단어 습관이 나오는 내 프로필" /><br />
      <b>관계별 대화 성향 프로필</b><br />
      <sub>종합, 친구, 연인 등 관계마다 다른 대화 성향과 말버릇</sub>
    </td>
    <td width="50%" valign="top">
      <img src="assets/features/dm-03-history.gif" width="100%" alt="이전 분석 기록을 골라 그때의 프로필을 지금과 비교하는 화면" /><br />
      <b>이전 기록과 비교</b><br />
      <sub>분석할 때마다 쌓이는 기록에서 그 시점의 프로필 보기</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <img src="assets/features/dm-04-friends.gif" width="100%" alt="팔로우한 친구의 프로필과 친구가 공개한 AI 대화를 보는 화면" /><br />
      <b>친구 프로필과 공개 대화</b><br />
      <sub>상대가 승인한 대화만 공개되고, AI가 제목과 요약을 붙임</sub>
    </td>
    <td width="50%" valign="top">
      <img src="assets/features/dm-05-share-notifications.gif" width="100%" alt="관계별 공개 범위를 바꾸고 알림을 확인하는 화면" /><br />
      <b>관계별 공개 범위와 알림</b><br />
      <sub>친구, 가족, 동료 등 관계마다 보여 줄 프로필을 따로 설정</sub>
    </td>
  </tr>
</table>

<br />

## <img src="assets/icons/role.svg" width="22" height="22" align="absmiddle" alt="" /> My Role

백엔드에서 **프로필, 나와의 AI 대화, 공개 대화, 알림**을 맡았습니다. 나와의 AI 대화는 제가 낸 "거울 자아" 아이디어에서 나온 기능입니다.

| 영역 | 핵심 |
|---|---|
| **프로필 조회** | 종합 · 관계별 프로필, 대화 성향 스펙트럼, 말버릇 상세<br />관계별 비교, 이전 기록과 시점별 조회 |
| **프로필 공유** | 관계별 공유 설정 API, 방문자에게 허용된 관계만 내려 주는 공개 프로필 API |
| **나와의 AI 대화** | Redis 채팅 저장소, Lua로 질문 접수 · 답변 저장<br />대화 목록 · 상세(읽음 처리) · 삭제 API |
| **공개 대화 · 알림** | 승인 후 AI 제목 · 요약 생성 연동<br />새 팔로우 · AI 채팅 · 공개 요청 · 분석 완료 알림 |

<br />

## <img src="assets/icons/troubleshooting.svg" width="22" height="22" align="absmiddle" alt="" /> Troubleshooting

| | 문제 | 해결 | 결과 |
|---|---|---|---|
| [01](#01-동시-32개로-설계한-ai-채팅이-10개에서-막힘) | AI 채팅이 동시 10개에서 막힘 | DB 연결을 붙잡던 OSIV 끄기 | 동시 처리 **10&nbsp;→&nbsp;32개** |
| [02](#02-이력-목록-한-번에-sql-43번) | 이력 목록 한 번에 SQL 43번 | 화면에 필요한 필드만 조회 | SQL **43&nbsp;→&nbsp;1번**<br />응답 **10.9&nbsp;→&nbsp;3.7ms** |
| [03](#03-답변을-기다리는-사이에-들어오는-요청) | 답변 생성 중 온 재요청과 새 질문 | 확인과 저장을 Lua 하나로 | 중복 저장 **차단** |

---

### 01. 동시 32개로 설계한 AI 채팅이 10개에서 막힘

#### 문제 상황
AI 채팅은 동시에 32개까지 답변을 만들고 넘치는 요청은 바로 거절(BUSY)하도록 설계했습니다. 이 상한이 실제로 지켜지는지 k6로 부하를 걸어 보니, 동시 요청을 늘려도 답변이 초당 9개 근처에서 더 늘지 않고 지연만 길어졌습니다. CPU는 여유가 있었고 BUSY는 한 번도 나오지 않았습니다. 앱이 바쁜 게 아니라 어딘가에서 기다리고 있다는 뜻이었습니다.

#### 원인
커넥션 풀 로그를 켜 보니 `active=10, waiting=22`였습니다. Spring Boot는 OSIV(Open Session in View)가 기본으로 켜져 있어서 요청이 끝날 때까지 DB 연결을 놓지 않습니다. AI 답변을 스트리밍(SSE)하는 요청은 답변이 끝날 때까지 열려 있어서 먼저 들어온 10개가 풀 전체를 차지하고 나머지는 연결을 기다리고 있었습니다.

#### 해결
`spring.jpa.open-in-view: false`로 OSIV를 껐습니다. 끄면 트랜잭션 밖에서 지연 로딩하는 코드가 오류를 내기 때문에, 먼저 서비스 코드를 훑어 그런 곳이 없는지 확인했습니다. 연관 엔티티가 필요한 AI 채팅 조회는 이미 fetch join으로 읽고 있었습니다.

#### 결과
- 동시 생성 **10 → 32개**
- 답변 처리량 **초당 8.9 → 27.9개 (약 3.1배)**, 전송 p50 3.2 → 1.0초
- 32개를 넘는 요청은 설계대로 바로 거절(BUSY)

---

### 02. 이력 목록 한 번에 SQL 43번

#### 문제 상황
같은 부하에서 프로필 이력 목록만 유독 느렸습니다. 종합 프로필보다 4배 넘게 걸려서 목록을 한 번 열 때 나가는 SQL을 세어 보니 43번이었습니다. 화면에 보여 주는 값은 날짜, 관계 종류, 대화 유형 같은 다섯 개뿐이었습니다.

#### 원인
프로필에는 점수와 단어 분석 엔티티가 1:1로 붙어 있는데, 이 연관(`@OneToOne(mappedBy)`)에 fetch 설정이 없어 기본값인 EAGER로 동작했습니다. 목록 쿼리는 이 둘을 조인하지 않았기 때문에 Hibernate가 프로필마다 두 번씩 따로 읽었습니다. 다음 페이지가 있는지 보려고 한 건을 더 읽어서 1 + 2 × 21 = 43번이 됐습니다.

#### 해결
목록 조회는 엔티티 대신 화면에 필요한 다섯 필드만 JPQL 생성자 식(DTO 프로젝션)으로 읽게 바꿨습니다. `@EntityGraph`로 두 연관을 함께 조인해도 SQL은 1번이 되지만, 목록에서 쓰지도 않는 엔티티 69개를 만들게 돼서 프로젝션을 골랐습니다.

#### 결과
- 이력 목록 SQL **43 → 1번**
- 응답 시간 p50 **10.9 → 3.7ms (약 3배 빠름)**, 초당 90요청에서 3회 측정한 중앙값

---

### 03. 답변을 기다리는 사이에 들어오는 요청

#### 문제 상황
AI 답변은 만들어지는 데 몇 초가 걸립니다. 채팅 저장소를 만들고 로컬에서 답변 생성 중에 같은 질문을 다시 보내거나 새 질문을 보내 보니, 질문이 두 번 저장되는 경우가 생겼습니다. 제한 시간을 넘겨 이미 무효가 된 작업의 답이 뒤늦게 도착하면 최신 답을 덮어쓸 수 있는 구조이기도 했습니다.

#### 원인
"지금 답변을 만드는 중인지" 확인하는 명령과 저장하는 명령을 Redis에 따로 보내고 있었습니다. 그 사이에 다른 요청이 끼어들면 두 요청이 모두 "생성 중 아님"을 확인하고 둘 다 저장했습니다.

#### 해결
확인할 값과 바꿀 값이 모두 Redis에 있어서 확인과 저장을 Lua 스크립트 하나로 묶어 한 번에 실행되게 했습니다. 질문을 받을 때는 이미 처리한 요청이면 기존 결과를 돌려주고(`REPLAY`), 다른 답변을 만드는 중이면 거절하고(`BUSY`), 둘 다 아닐 때만 질문을 저장합니다(`CREATED`). 답변을 저장할 때는 지금 유효한 작업의 답인지 먼저 확인하고, 아니면 버립니다(`LEASE_LOST`).

<details>
<summary>검토한 다른 방법</summary>
<br />

| 방법 | 판단 |
|---|---|
| `WATCH` · `MULTI/EXEC` | 충돌할 때마다 다시 읽고 재시도하는 처리가 필요 |
| 대화별 분산 락 | 락의 소유권, 만료, 해제를 따로 관리해야 함 |
| **Lua 스크립트** | 조건 분기와 여러 쓰기가 Redis 안에서 끊기지 않고 실행됨 |

</details>

#### 결과
- 같은 요청이 다시 와도 질문은 **한 번만 저장**
- 생성 중에 온 새 질문은 **접수 단계에서 거절**
- 무효가 된 작업의 늦은 답은 **저장되지 않음**

<br />

## <img src="assets/icons/stack.svg" width="22" height="22" align="absmiddle" alt="" /> Tech Stack

| 영역 | 기술 |
|---|---|
| Backend | ![Java](https://img.shields.io/badge/Java%2021-ED8B00?style=flat-square&logo=openjdk&logoColor=white) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot%204.1-6DB33F?style=flat-square&logo=springboot&logoColor=white) ![Spring Security](https://img.shields.io/badge/Spring%20Security-6DB33F?style=flat-square&logo=springsecurity&logoColor=white) ![JPA](https://img.shields.io/badge/Spring%20Data%20JPA-6DB33F?style=flat-square&logo=spring&logoColor=white) ![JWT](https://img.shields.io/badge/JWT-000000?style=flat-square&logo=jsonwebtokens&logoColor=white) |
| Data | ![MySQL](https://img.shields.io/badge/MySQL%208-4479A1?style=flat-square&logo=mysql&logoColor=white) ![Redis](https://img.shields.io/badge/Redis-FF4438?style=flat-square&logo=redis&logoColor=white) ![Qdrant](https://img.shields.io/badge/Qdrant-DC244C?style=flat-square&logo=qdrant&logoColor=white) ![S3](https://img.shields.io/badge/AWS%20S3-569A31?style=flat-square&logo=amazons3&logoColor=white) |
| Frontend | ![Vue.js](https://img.shields.io/badge/Vue%203-4FC08D?style=flat-square&logo=vuedotjs&logoColor=white) ![Vite](https://img.shields.io/badge/Vite-646CFF?style=flat-square&logo=vite&logoColor=white) ![Pinia](https://img.shields.io/badge/Pinia-E2B007?style=flat-square&logo=pinia&logoColor=white) |
| AI | ![Python](https://img.shields.io/badge/Python%203.12-3776AB?style=flat-square&logo=python&logoColor=white) ![FastAPI](https://img.shields.io/badge/FastAPI-009688?style=flat-square&logo=fastapi&logoColor=white) ![OpenAI](https://img.shields.io/badge/OpenAI-412991?style=flat-square&logo=openai&logoColor=white) ![Gemini](https://img.shields.io/badge/Gemini-8E75B2?style=flat-square&logo=googlegemini&logoColor=white) |
| Infra · 외부 API | ![Docker](https://img.shields.io/badge/Docker%20Compose-2496ED?style=flat-square&logo=docker&logoColor=white) ![nginx](https://img.shields.io/badge/nginx-009639?style=flat-square&logo=nginx&logoColor=white) ![EC2](https://img.shields.io/badge/AWS%20EC2-FF9900?style=flat-square&logo=amazonec2&logoColor=white) ![GitLab CI](https://img.shields.io/badge/GitLab%20CI-FC6D26?style=flat-square&logo=gitlab&logoColor=white) ![Kakao](https://img.shields.io/badge/Kakao%20OAuth-FFCD00?style=flat-square&logo=kakaotalk&logoColor=black) |

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/architecture-dark.png" />
  <img src="assets/architecture-light.png" width="100%" alt="DataMe 아키텍처: Vue 3 클라이언트가 nginx를 거쳐 Spring Boot에 요청하고, Spring Boot는 MySQL과 Redis를 쓰며 FastAPI와 SSE로 AI 채팅을 중계한다. FastAPI는 Redis 분석 큐를 소비하고 Qdrant, OpenAI, Gemini를 호출한다. 전체 스택은 EC2의 Docker Compose로 GitLab CI가 배포한다" />
</picture>

<details>
<summary>로컬 실행</summary>
<br />

```bash
# 인프라 (MySQL, Redis, Qdrant)
cd backend/datame && docker compose -f docker-compose-local.yml up -d

# Backend (Java 21)
cd backend/datame && ./gradlew bootRun

# Frontend
cd dm_frontend && npm install && npm run dev

# AI (Python 3.12, uv)
cd ai && uv sync && uv run uvicorn app.main:app --reload --port 8000
```

- 환경 변수: 각 모듈의 `.env.example`
- 배포 절차: [`exec/포팅매뉴얼.md`](exec/포팅매뉴얼.md)
- 외부 서비스 키 발급: [`exec/외부서비스정보.md`](exec/외부서비스정보.md)
- DB 스키마: [`exec/datame_schema.sql`](exec/datame_schema.sql)

</details>

<br />

## <img src="assets/icons/team.svg" width="22" height="22" align="absmiddle" alt="" /> Team

| BE | BE | BE | AI | FE · Infra | FE |
| :---: | :---: | :---: | :---: | :---: | :---: |
| [**고우정**](https://github.com/kwoooj) | 원찬혁 | 양은하 | 김민서 | 김준형 | 홍서준 |
| <sub>프로필 · AI 대화<br />공개 대화 · 알림</sub> | <sub>회원 · 인증<br />공개 요청</sub> | <sub>친구 AI<br />분석 연동 · 관계</sub> | <sub>AI 분석<br />대화 서버</sub> | <sub>웹 화면<br />CI/CD</sub> | <sub>웹 화면</sub> |
