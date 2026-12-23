# SKUad 모바일 (Android)

현대 파츠(가상 고객사) 지점 직원이 **부품 도착 확인, 현장 사용 출고, 발주 요청, 재고 조회**를 휴대폰으로 처리하는 재고 관리 ERP 앱입니다.

## 시연 영상 링크
https://drive.google.com/file/d/1wD38DtXKJs9qPh0jhAYIsNVlKfP8wI3U/view

## 화면

### 홈 · 임시 저장

<table>
  <tr>
    <th align="center">홈</th>
    <th align="center">홈 (임시 저장 알림)</th>
    <th align="center">임시 저장</th>
  </tr>
  <tr>
    <td align="center"><img src="https://github.com/user-attachments/assets/e02937c7-67b1-4d98-8cfd-44a018cdf232" width="240" alt="홈" /></td>
    <td align="center"><img src="https://github.com/user-attachments/assets/a8e7f29c-1a7b-42ad-a57f-a04af5fd4ba4" width="240" alt="홈 (임시 저장 알림)" /></td>
    <td align="center"><img src="https://github.com/user-attachments/assets/0399981c-77fd-49c8-b21d-112e420eeca8" width="240" alt="임시 저장" /></td>
  </tr>
</table>

### 발주

<table>
  <tr>
    <th align="center">안전재고 자동 발주</th>
    <th align="center">발주 상세</th>
    <th align="center">도착 확인 스캔</th>
  </tr>
  <tr>
    <td align="center"><img src="https://github.com/user-attachments/assets/86d3dd85-bf2c-4c22-9d83-387d62e62476" width="240" alt="안전재고 자동 발주" /></td>
    <td align="center"><img src="https://github.com/user-attachments/assets/72c5b479-ad0a-4941-a9f9-b7b3d626e317" width="240" alt="발주 상세" /></td>
    <td align="center"><img src="https://github.com/user-attachments/assets/c97aeddf-3546-47c5-81d9-18fd1265b61e" width="240" alt="도착 확인 스캔" /></td>
  </tr>
</table>

### 재고

<table>
  <tr>
    <th align="center">부품별 재고 상세</th>
    <th align="center">현장 사용 스캔</th>
    <th align="center">현장 사용 등록</th>
  </tr>
  <tr>
    <td align="center"><img src="https://github.com/user-attachments/assets/301eed17-3233-493f-8238-ff4f3494ab4f" width="240" alt="부품별 재고 상세" /></td>
    <td align="center"><img src="https://github.com/user-attachments/assets/226c28c1-86d3-4473-9e20-92ce4f3c8af4" width="240" alt="현장 사용 스캔" /></td>
    <td align="center"><img src="https://github.com/user-attachments/assets/905f7113-71c4-4574-a687-f80f05676343" width="240" alt="현장 사용 등록" /></td>
  </tr>
</table>

## 프로젝트 개요
- 기간: 2026.11.25 ~ 2026.12.28
- 팀 구성: 웹 프론트 1 / 모바일 1 / 백엔드 n
- 담당: Android 앱 전체 (기획 협의, 디자인, 개발, CI/CD)
- 사용 대상: 지점 직원(`BRANCH_STAFF`) 전용. 그 외 역할은 웹 사용 안내

## 주요 기능
| 기능 | 설명 |
| --- | --- |
| 로그인 · 비밀번호 | JWT 로그인, 토큰 자동 재발급, 첫 로그인 비밀번호 강제 변경 |
| 홈 | 확인 필요한 발주 건, 재고 부족 건, 도착 확인·현장 사용·발주·재고 조회·이동 이력 빠른 메뉴, 최근 재고 이력, 임시 저장 건수 |
| 도착 확인 (입고) | 출고된 발주 전체를 목록으로 띄우고 바코드 스캔 또는 탭으로 수량 기록 → 발주별 도착 확정 |
| 현장 사용 (출고) | 사용한 부품 스캔 → 수량·사유 입력 → 재고 차감, 안전재고 미만이면 자동 발주 결과 안내 |
| 오프라인 임시 저장 | 연결이 끊기면 도착 기록·현장 사용을 기기에 저장, 연결 후 사용자가 직접 확정·등록 |
| 발주 | 발주 요청 등록, 목록·상세, 승인된 본인 발주 취소 |
| 재고 | 지점 재고 조회·검색·필터, 부품별 상세, 재고 이동 이력(기간·유형 필터) |
| 마이 | 내 정보, 비밀번호 변경, 로그아웃 |

## 기술 스택
| 영역 | 사용 |
| --- | --- |
| 언어 · UI | Kotlin, Jetpack Compose, Material 3 |
| 구조 | MVVM, Hilt |
| 네트워크 | Retrofit, OkHttp(Authenticator), kotlinx.serialization |
| 로컬 저장 | Room(임시 저장 · 응답 캐시 · 도착 발주 캐시), DataStore(토큰) |
| 스캔 | CameraX, ML Kit Barcode Scanning |
| 테스트 | JUnit |
| CI/CD | GitHub Actions, Google Play 내부 테스트 |
| 환경 | minSdk 31, targetSdk 37 |

## 아키텍처

```
ui (Compose Screen ↔ ViewModel, UiState)
 │
domain (도착 수량 배분 등 업무 규칙)
 │
data (Repository)
 ├─ Remote: Retrofit → Gateway → User/Auth · Inventory · Item · Sales
 └─ Local : Room(임시 저장 · 캐시) · DataStore(토큰)
```

### 패키지 구조
```
com.webapp.skuad
├─ core/      common · di · network (공통 응답, 오류 변환, Hilt 모듈)
├─ data/      auth · cache · drafts · item · sales · scan · stock · warehouse
├─ domain/    arrival · model
└─ ui/        auth · common · component · drafts · home · mypage · navigation · order · scan · stock · theme
```

## 연동 API (20개)
| 서비스 | API |
| --- | --- |
| User/Auth | 로그인 · 재발급 · 로그아웃 · 비밀번호 변경, 내 정보 |
| Inventory | 소속 목록, 재고 목록·지표·부품별 상세·단건, 이동 이력, 창고 상세, 현장 사용 |
| Item | 부품 목록·상세 |
| Sales | 발주 제출·목록·집계·상세·취소, 도착 확인 |

## 실행 방법
1. Android Studio에서 프로젝트 열기
2. debug 빌드의 서버 주소는 `http://localhost:3001/` (`app/build.gradle.kts`)
3. 기기를 연결하고 맥의 서버(또는 SSH 터널) 포트로 연결
   ```bash
   adb devices                                   # 기기 시리얼 확인
   adb -s <시리얼> reverse tcp:3001 tcp:<서버 포트>
   ```
4. 서버 없이 실행할 때는 Mockoon에 목 데이터 파일을 열고 3001 포트로 실행

## CI/CD
| 워크플로 | 실행 시점 | 하는 일 |
| --- | --- | --- |
| `android-ci.yml` | PR, main push | 단위 테스트 · 린트 · 디버그 빌드 |
| `android-cd.yml` | `v*` 태그 push | 서명된 AAB 빌드 → Google Play 내부 테스트 업로드 |
| `close-issues-on-dev-merge.yml` | dev 대상 PR 머지 (현재 dev 브랜치가 없어 실행되지 않음) | 연결된 이슈 자동 종료 |

## 테스트
- 단위 테스트: 도착 수량 배분, 임시 저장 변환, 현장 사용 요청, 응답 캐시, 오류 변환 등 (`app/src/test`)
- 시나리오 테스트: 시연 시나리오 + 기능별 항목

## 컨벤션
### 브랜치
- `main`: 배포 가능한 상태 유지
- `feat/기능명`, `fix/버그명`
- 작업 후 PR → CI 통과 → merge

### 커밋 메시지
`[타입] 내용` (feat, fix, refactor, test, docs, chore)

예: `[feat] 도착 확인 수량 입력 추가`

### 코드 스타일
- Kotlin 공식 코딩 컨벤션
- Composable 함수는 PascalCase, 화면별 접미사 `Screen` · `ViewModel` · `UiState`
