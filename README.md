<div align="center">

# DataMe

**카카오톡 대화로 보는 나의 대화 성향**

내보낸 카카오톡 대화를 분석해 관계별 대화 성향 프로필을 만들고,<br />
그 프로필로 나와 닮은 AI, 친구의 AI와 대화하는 서비스입니다.

<sub>SSAFY 15기 공통 프로젝트 · 6인 · 2026.07 ~ 08 · 백엔드 (기획 참여)</sub>

<br />

[주요 기능](#-주요-기능) · [담당 역할](#-담당-역할) · [트러블슈팅](#-트러블슈팅) · [기술](#-기술) · [팀](#-팀)

</div>

## ✨ 주요 기능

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
      <sub>종합 · 친구 · 연인 등 관계마다 다른 대화 성향과 말버릇</sub>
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
      <sub>친구 · 가족 · 동료 등 관계마다 보여 줄 프로필을 따로 설정</sub>
    </td>
  </tr>
</table>

## 🙋 담당 역할

**서비스 기획**에 참여하고, 백엔드에서 **프로필 · 나와의 AI 대화 · 공개 대화 · 알림**을 맡았습니다.

| 영역 | 핵심 |
|---|---|
| **기획** | 거울 자아 아이디어 · 사용자 흐름 · API 명세 초안 · ERD · 와이어프레임 · 발표 자료 |
| **프로필 조회** | 종합 · 관계별 프로필, 대화 성향 스펙트럼, 말버릇 상세, 관계별 비교, 이전 기록과 시점별 조회 |
| **프로필 공유** | 관계별 공유 설정 API, 방문자에게 허용된 관계만 내려 주는 공개 프로필 API |
| **나와의 AI 대화** | Redis 채팅 저장소, Lua로 질문 접수 · 답변 저장, 대화 목록 · 상세(읽음 처리) · 삭제 API |
| **공개 대화 · 알림** | 승인 후 AI 제목 · 요약 생성 연동, 새 팔로우 · AI 채팅 · 공개 요청 · 분석 완료 알림 |
| **협업** | 기능마다 다르던 인증 사용자 조회를 `@AuthenticationPrincipal`로 통일하자고 제안 (구현: 인증 담당 팀원) |

## 🔧 트러블슈팅

| | 문제 | 해결 | 결과 |
|---|---|---|---|
| [01](#01-ai-채팅에서-같은-질문이-두-번-저장되거나-답변이-섞이지-않게) | AI 채팅 재요청 · 동시 요청 · 늦은 답변 | 접수와 완료를 Redis Lua 한 번으로 | 중복 저장 · 겹친 생성 · 늦은 덮어쓰기 **접수 단계에서 차단** |
| [02](#02-공유-설정-화면에-필요한-것은-프로필이-있는지뿐) | 공유 설정에 프로필 이력 전체가 필요 없음 | 관계 ID만 `DISTINCT`로 한 번에 조회 | 관계마다 조회하지 않고 **한 번에 조립** |
| [03](#03-과거-프로필과-비교할-때-기준-시점이-섞이지-않게) | 과거 기록 비교에서 기준 시점이 섞임 | `(createdAt, profileId)` 복합 기준 | 같은 시점의 데이터끼리만 비교 |

### 01. AI 채팅에서 같은 질문이 두 번 저장되거나 답변이 섞이지 않게

**문제** &nbsp; AI 답변은 몇 초씩 걸립니다. 그동안 같은 요청이 재전송되거나, 답변이 나오기 전에 새 질문이 오거나, 시간을 넘겨 작업 권한(임대)을 잃은 작업의 답이 늦게 도착할 수 있습니다. 상태를 확인하는 명령과 저장하는 명령이 나뉘어 있으면 그 사이에 다른 요청이 끼어듭니다.

**선택** &nbsp; 확인할 값과 바꿀 값이 모두 Redis에 있어, 조건 확인과 쓰기를 한 번에 실행하는 **Lua 스크립트**를 골랐습니다.

| 방법 | 판단 |
|---|---|
| 명령을 나눠 실행 | 확인과 저장 사이에 다른 요청이 끼어듦 |
| `WATCH` · `MULTI/EXEC` | 가능하지만 충돌할 때마다 다시 읽고 재시도하는 처리가 필요 |
| 대화별 분산 락 | 락의 소유권 · 만료 · 해제를 따로 관리해야 함 |
| **Lua 스크립트** | 조건 분기와 여러 쓰기가 Redis 안에서 끊기지 않고 실행됨 |

**해결**
1. 질문 접수: 같은 멱등성 키가 있으면 `REPLAY`, 생성 중인 작업이 있으면 `BUSY`, 둘 다 아닐 때만 질문 · 생성 상태 · 임대 · 멱등성 키를 함께 기록하고 `CREATED`
2. 답변 저장: 현재 임대의 작업 ID가 다르면 `LEASE_LOST`로 버리고, 이미 저장된 답변이면 기존 답변 ID를 돌려줌

**결과** &nbsp; 재요청은 메시지가 추가되기 전에 걸러지고, 생성 중인 대화의 새 질문은 접수 단계에서 거절되며, 임대를 잃은 작업의 늦은 답은 저장되지 않습니다.

<details>
<summary>남은 한계</summary>
<br />

- 원자적으로 실행되는 범위는 Redis 안의 명령입니다. AI 호출과 MySQL까지 묶는 트랜잭션은 아닙니다.
- 이전 대화 이력은 접수 스크립트 밖에서 읽습니다. 이전 답변 저장과 새 요청이 겹치는 경우는 따로 검증하지 않았습니다.
- 동시 부하 테스트나 수치 측정은 하지 않았습니다.

</details>

### 02. 공유 설정 화면에 필요한 것은 프로필이 있는지뿐

**문제** &nbsp; 공유 설정 화면은 관계마다 공개 여부와 **프로필이 있는지**를 보여 줍니다. 한 관계에는 분석 이력이 여러 건 쌓이지만, 이 화면에 필요한 것은 프로필 내용이 아니라 존재 여부였습니다.

**해결** &nbsp; 사용자 기준으로 `SELECT DISTINCT profile.relation.id`를 한 번 실행해 프로필이 있는 관계 ID만 가져오고, `Set<Long>`으로 관계별 `hasProfile`을 계산했습니다. 공개 상태는 프로필과 공개 설정이 모두 있을 때만 내려 줍니다. 프로필이 없는 관계도 목록에는 남겨 화면 구성을 유지했습니다.

**결과** &nbsp; 관계 수만큼 존재 여부를 반복 조회하지 않고, 이력이 늘어도 결과는 중복 없는 관계 ID로 제한됩니다.

<details>
<summary>검토한 다른 방법</summary>
<br />

| 방법 | 판단 |
|---|---|
| 관계마다 `EXISTS` | 인덱스를 쓸 수 있지만 관계 수만큼 조회 |
| 관계 목록에 상관 `EXISTS` | 한 번에 가능하지만 기존 응답 조립 구조를 바꿔야 함 |
| **`DISTINCT` 관계 ID + Set** | 기존 구조를 유지하면서 한 번에 조회 |

조회 횟수 비교는 방법 간 구조 비교이며, 운영 환경에서 잰 성능 수치는 아닙니다.

</details>

### 03. 과거 프로필과 비교할 때 기준 시점이 섞이지 않게

**문제** &nbsp; 이전 기록 화면은 고른 시점의 관계 프로필과 종합 프로필을 함께 보여 줍니다. 종합 프로필을 현재 값으로 가져오면 서로 다른 시점의 값을 비교하게 되고, 생성 시각이 같은 기록도 있었습니다.

**해결** &nbsp; 고른 프로필을 기준점으로 두고, 두 조회 모두 `(createdAt, profileId)` 순서로 기준점 이하의 최신 한 건을 가져왔습니다. 시각이 같으면 `profileId`까지 비교하고, 다른 사용자의 기록은 ID와 사용자 조건으로 막았습니다. 기록 목록은 전체 건수가 필요 없는 화면이라 `Slice`로 조회합니다.

**결과** &nbsp; 비교 화면에 다른 시점의 데이터가 섞이지 않습니다.

<details>
<summary><b>그 밖의 설계 (알림)</b></summary>
<br />

| 문제 | 해결 |
|---|---|
| 알림 저장이 실패하면 원래 작업(팔로우, 분석 완료)까지 되돌려짐 | 원래 작업이 커밋된 뒤 이벤트 리스너(`AFTER_COMMIT`)에서 알림을 만들고, 저장은 `REQUIRES_NEW` 트랜잭션으로 분리 |

</details>

## 🧰 기술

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

환경 변수는 각 모듈의 `.env.example`을 참고하세요. 배포 절차는 [`exec/포팅매뉴얼.md`](exec/포팅매뉴얼.md), 외부 서비스 키 발급은 [`exec/외부서비스정보.md`](exec/외부서비스정보.md), DB 스키마는 [`exec/datame_schema.sql`](exec/datame_schema.sql)에 있습니다.

</details>

<details>
<summary>저장소 안내</summary>
<br />

- 팀 GitLab 저장소를 옮겨 왔고, 커밋 이력과 작성자를 그대로 유지했습니다.
- 공개하면서 환경 변수 파일, 로컬 DB 데이터, 실제 사용자 정보가 보이는 시연 스크린샷, 운영 서버 주소, 로컬 도구 설정을 이력에서 지웠습니다.
- 위 화면은 실제 프론트엔드에 가상 데이터를 넣어 다시 촬영했습니다. 실제 사용자 정보는 들어 있지 않습니다.

</details>

## 👥 팀

| BE · 기획 | BE | BE | AI | FE · 배포 | FE |
| :---: | :---: | :---: | :---: | :---: | :---: |
| [**고우정**](https://github.com/kwoooj) | 원찬혁 | 양은하 | 김민서 | 김준형 | 홍서준 |
| <sub>프로필, 나와의 AI 대화, 공개 대화, 알림</sub> | <sub>회원 · 인증, 공개 요청</sub> | <sub>친구 AI, 분석 연동, 관계</sub> | <sub>FastAPI 분석 · 대화 서버</sub> | <sub>웹 화면, CI/CD · 배포</sub> | <sub>웹 화면</sub> |
