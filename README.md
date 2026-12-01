<div align="center">

<img src="docs/logo.svg" width="96" />

<h1>Halo</h1>

<p>크리에이터와 팬을 잇는 소셜 커머스 Android 앱<br/>피드 · 채팅 · 스토어 · 멤버십</p>

<p>
<img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.4" /> <img src="https://img.shields.io/badge/Jetpack-Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" /> <img src="https://img.shields.io/badge/minSdk-30-3DDC84?style=flat-square&logo=android&logoColor=white" alt="minSdk 30" /> <img src="https://img.shields.io/badge/License-Apache_2.0-0969da?style=flat-square" alt="License Apache 2.0" />
<br/>
<a href="https://github.com/youuungh/halo-app/releases/latest"><img src="docs/buttons/apk.svg" alt="APK 다운로드" /></a>
<a href="https://haloapp.cc"><img src="docs/buttons/site.svg" alt="프로젝트 소개" /></a>
<a href="https://github.com/youuungh/halo-server"><img src="docs/buttons/server.svg" alt="API 서버" /></a>
<a href="https://github.com/youuungh/hub-dashboard"><img src="docs/buttons/dashboard.svg" alt="관리자 대시보드" /></a>
</p>

</div>

## 미리보기

<div align="center">

<table>
<tr>
<td align="center"><img src="docs/gif/feed.gif" width="140" /></td>
<td align="center"><img src="docs/gif/viewer.gif" width="140" /></td>
<td align="center"><img src="docs/gif/post.gif" width="140" /></td>
<td align="center"><img src="docs/gif/chat.gif" width="140" /></td>
<td align="center"><img src="docs/gif/purchase.gif" width="140" /></td>
</tr>
<tr>
<td align="center">피드</td>
<td align="center">미디어 뷰어 · 댓글</td>
<td align="center">포스트 작성</td>
<td align="center">채팅</td>
<td align="center">구매</td>
</tr>
</table>

</div>

## 화면

#### 소셜

| 홈 피드 | 포스트 상세 | 답글 스레드 | 탐색 | 알림 |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screens/feed.jpg" width="150" /> | <img src="docs/screens/post_detail.jpg" width="150" /> | <img src="docs/screens/creator_replies.jpg" width="150" /> | <img src="docs/screens/explore.jpg" width="150" /> | <img src="docs/screens/notifications.jpg" width="150" /> |

#### 프로필 · 멤버십

| 크리에이터 프로필 | 크리에이터 스토어 | 멤버십 가입 | 내 멤버십 | 내 프로필 |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screens/creator_profile.jpg" width="150" /> | <img src="docs/screens/creator_store.jpg" width="150" /> | <img src="docs/screens/membership_sheet.jpg" width="150" /> | <img src="docs/screens/my_subscriptions.jpg" width="150" /> | <img src="docs/screens/my_profile.jpg" width="150" /> |

#### 커머스 · 채팅

| 상품 상세 | 장바구니 | 주문 · 결제 | 주문 상세 | 채팅방 |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screens/product.jpg" width="150" /> | <img src="docs/screens/cart.jpg" width="150" /> | <img src="docs/screens/checkout.jpg" width="150" /> | <img src="docs/screens/order_detail.jpg" width="150" /> | <img src="docs/screens/chat_room.jpg" width="150" /> |

#### 크리에이터 · 다크 모드

| 내 스토어 | 판매 관리 | 멤버십 관리 | 상품 상세 | 채팅방 |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screens/my_store.jpg" width="150" /> | <img src="docs/screens/sales_manage.jpg" width="150" /> | <img src="docs/screens/dark_membership.jpg" width="150" /> | <img src="docs/screens/dark_product.jpg" width="150" /> | <img src="docs/screens/dark_chat.jpg" width="150" /> |

## 기능

<table>
<tr><th>영역</th><th>기능</th></tr>
<tr><td rowspan="3"><b>소셜</b></td><td>홈 피드, 탐색, 검색, 태그</td></tr>
<tr><td>포스트 작성(사진 · 영상), 임시저장, 댓글 · 답글</td></tr>
<tr><td>좋아요, 저장, 팔로우, 숨기기, 차단, 신고</td></tr>
<tr><td rowspan="2"><b>채팅</b></td><td>실시간 메시지, 읽음, 사진 · 영상 · 파일 전송</td></tr>
<tr><td>포스트 · 상품 공유, 보관함, 삭제 전파, 다른 기기 동기화</td></tr>
<tr><td rowspan="2"><b>스토어</b></td><td>상품, 위시리스트, 장바구니, 쿠폰, 포인트, 타임딜</td></tr>
<tr><td>토스페이먼츠 결제, 등록 카드, 주문, 배송 추적, 리뷰</td></tr>
<tr><td><b>멤버십</b></td><td>크리에이터별 구독 등급, 정기 결제, 등급 전용 포스트, 자동 갱신 해제</td></tr>
<tr><td><b>크리에이터</b></td><td>크리에이터 신청, 상품 등록, 판매 관리, 매출 통계, 쿠폰 발행, 멤버십 관리</td></tr>
<tr><td rowspan="2"><b>계정 · 알림</b></td><td>이메일 가입, Google · Kakao · Naver 로그인, 탈퇴</td></tr>
<tr><td>로그인 기기 관리, 알림 → 해당 댓글 이동</td></tr>
</table>

## 기술 스택

| 영역 | 사용 |
|---|---|
| **언어 · 빌드** | Kotlin 2.4, Coroutines 1.11, Flow, AGP 9.3, KSP, minSdk 30, targetSdk 36 |
| **UI** | Compose BOM 2026.09, Material 3, Navigation Compose 2.10, Haze 2.1 |
| **아키텍처** | Orbit 12 (MVI), Hilt 2.60 |
| **네트워크** | Retrofit 3, OkHttp 5, kotlinx.serialization, WebSocket |
| **저장 · 백그라운드** | Room 2.8, DataStore 1.2, WorkManager 2.11 |
| **미디어** | Coil 3, Media3 1.11 |
| **외부 연동** | FCM, 토스페이먼츠, Credential Manager, Kakao, Naver |
| **릴리즈** | R8, Baseline Profile |

## 구성

![앱 구성도](docs/architecture.svg)

## 구조

![레이어](docs/layers.svg)

- 단일 `app` 모듈, 기능별 패키지(feature-first): `core` · `feature/<기능>/{presentation, domain, data, di}` · `navigation`
- 기능 패키지: address, auth, chat, coupon, creator, explore, feed, main, notification, point, profile, settings, share, store, subscription, tag
- presentation → domain 단방향 의존, DTO 변환은 data에서
- MVI(Orbit): 화면마다 `Screen` · `ViewModel` · `Contract`, `onIntent()` → `intent {}` → `reduce {}` / `postSideEffect()`
- UseCase는 여러 규칙을 조합할 때만, 단순 조회는 Repository 직접
- 포스트 공통 동작(좋아요 · 저장 · 팔로우 · 차단 · 숨기기)은 `PostMutationDelegate`로 공유

## 주요 구현

![주요 흐름](docs/flows.svg)

#### 토큰 갱신

- `TokenRefresher` + `Mutex`로 동시에 401을 받아도 갱신 요청은 한 번만 보냄
- 만료 60초 전에 미리 갱신해 요청이 401로 실패하는 경우를 줄임
- 서버가 거부한 경우(400 · 401)만 로그아웃, 네트워크 오류 · 429 · 5xx에서는 세션 유지

#### 실시간

- `RealtimeSocket` 연결 하나를 채팅 · 알림이 함께 써서 기능마다 소켓을 열지 않음
- 포그라운드에서만 연결하고, 백그라운드 알림은 FCM이 맡음
- 재연결은 지수 백오프(1s → 30s) + 지터로 서버 재시작 때 재접속이 몰리지 않게 함

#### 채팅 캐시 · 낙관적 갱신

- 메시지 · 채팅방을 Room에 캐시해 채팅방을 열면 이전 대화를 바로 표시
- 실시간 이벤트는 채팅 화면이 없어도 캐시에 반영해 채팅 목록이 항상 최신
- 보낸 메시지는 `clientTempId`로 먼저 띄우고 서버 응답으로 교체, 재전송해도 중복 없음

#### 전송 대기열

- 포스트 · 댓글 · 채팅 미디어를 Room에 먼저 저장 → WorkManager가 네트워크 연결 시 전송해 앱을 닫아도 유실 없음
- 미디어는 서명 URL로 스토리지에 직접 올려 API 서버를 거치지 않음

#### 커서 페이지네이션

- 홈 피드 · 알림 · 주문 등 19개 목록이 커서 기반이라 새 글이 끼어도 중복 · 누락 없음
- 새로고침 뒤 늦게 도착한 이전 페이지 응답은 `ListGeneration`으로 버려 목록이 섞이지 않음

#### 피드 영상

- ExoPlayer 1개를 앱 전체에서 재사용해 디코더 · 메모리 사용을 묶음
- 화면에 50% 이상 보일 때 재생, 15% 미만이면 정지해 스크롤 중 재생 전환 최소화
- 디스크 캐시 200MB, 다음 영상 앞 2MB를 미리 받아 시작 지연 줄임

## 실행

Android Studio 최신 안정 버전 · Android 11(API 30) 이상

1. [서버](https://github.com/youuungh/halo-server) 실행
2. `app/google-services.json` 추가
3. `local.properties`에 키 입력

| 키 | 용도 |
|---|---|
| `HUB_HOST` | 서버 주소(기본 `10.0.2.2:8080`) |
| `TOSS_CLIENT_KEY` | 토스페이먼츠 |
| `KAKAO_NATIVE_APP_KEY` | 카카오 로그인 |
| `NAVER_CLIENT_ID` · `NAVER_CLIENT_SECRET` | 네이버 로그인 |

```bash
./gradlew :app:installDebug
```

## 라이선스

```
Copyright 2026 youuungh

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    https://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

<sub>폰트 · 토스페이먼츠 로고 등 외부 자산은 각 라이선스를 따릅니다.</sub>
