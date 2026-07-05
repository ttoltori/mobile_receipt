# mobile_receipt (영수증태그) — Agents.md

## 프로젝트 개요

촬영/갤러리에서 영수증 이미지를 가져와 "태그+금액" 스마트 입력으로 빠르게 분류·기록하는 개인용 영수증 관리 Android 앱.
서버 없이 온디바이스 Room DB로만 동작하는 로컬 전용 앱 (네트워크/백엔드 불필요).

- **앱 패키지**: `com.receipttagger.app`
- **최소 SDK**: minSdk 26 (Android 8.0+), targetSdk 35, compileSdk 35
- **언어**: Java (JDK 17)
- **핵심 가치**: 촬영 → 태그+금액 한 번에 입력 → 월별/태그별/미분류 그룹으로 조회, 중년층도 쉽게 쓸 수 있는 심플·모던 UI

---

## 시스템 아키텍처

```
[MainActivity 홈]
  촬영(FAB) → CaptureSourceBottomSheet(카메라/갤러리)
        │
        ▼
[QuickInputActivity]
  스마트 입력 한 줄(태그+금액) → TagAmountParser로 자동 분리
        │ insert
        ▼
[Room DB (SQLite)]
  receipts / tag_history
        │ LiveData 조회
        ▼
[ReceiptListActivity] (그룹별 그리드) → [ReceiptDetailActivity] (수정/삭제/공유/핀치줌)
```

**핵심 원칙**: 순수 로컬 앱. 이미지는 앱 내부 저장소(`getFilesDir()/receipts`)에 압축·EXIF 보정 후 저장, `FileProvider`로 공유.

---

## 기술 스택

| 항목 | 내용 |
|---|---|
| 언어 | Java 17 |
| 아키텍처 | Repository 패턴 + ViewModel/LiveData, Activity 기반(Fragment 없음) |
| DB | Room (SQLite), `AppDatabase` 싱글톤 (Double-checked locking) |
| UI | ViewBinding, Material Components 1.12, TabLayout, ChipGroup, Snackbar |
| 이미지 | Glide (썸네일/미리보기 로딩), `androidx.exifinterface` (촬영 이미지 회전 보정) |
| 사진 소스 | `ActivityResultContracts.TakePicture` (카메라) / `PickVisualMedia` (Photo Picker, 권한 불필요) |
| 파일 공유 | `FileProvider` (`app/src/main/res/xml/file_paths.xml`) |
| 빌드 | Gradle, `versionCode`/`versionName`은 재설치 시마다 수동 증가 |

---

## 프로젝트 디렉토리 구조

```
mobile_receipt/
├── app/src/main/java/com/receipttagger/app/
│   ├── MainActivity.java                # 홈: 월별/태그별/미분류 탭 + 촬영 FAB
│   ├── data/
│   │   ├── model/Receipt.java           # Room Entity (imagePath, tag, amount, capturedAt, isSubmitted)
│   │   ├── model/TagHistory.java        # Room Entity (자주 쓰는 태그 추천용)
│   │   ├── dao/ReceiptDao.java / TagHistoryDao.java
│   │   ├── AppDatabase.java             # Room 싱글톤
│   │   └── repository/ReceiptRepository.java  # 모든 DB 접근 캡슐화
│   ├── ui/
│   │   ├── home/                        # CaptureSourceBottomSheet, GroupAdapter, GroupItem, HomeViewModel
│   │   ├── quickinput/                  # QuickInputActivity, QuickInputViewModel (스마트 입력)
│   │   ├── list/                        # ReceiptListActivity, ReceiptGridAdapter, ReceiptListViewModel
│   │   ├── detail/                      # ReceiptDetailActivity, ReceiptDetailViewModel
│   │   └── widget/ZoomableImageView.java # 핀치줌+패닝+더블탭줌 커스텀 ImageView
│   └── util/
│       ├── TagAmountParser.java          # "주유비 6월 35000" → 태그/금액 정규식 분리
│       ├── ImageStorage.java             # 촬영/갤러리 이미지 저장·압축·EXIF 보정, FileProvider URI 생성
│       ├── MoneyFormatter.java           # 원화 포맷/숫자만 파싱
│       ├── DateUtils.java                # 월 범위 계산, 날짜 포맷
│       ├── AppExecutors.java             # diskIo/mainThread 스레드 유틸
│       └── InsetsUtils.java              # 엣지투엣지(targetSdk35) 시스템 바 인셋 보정
├── app/src/main/res/
│   ├── layout/                           # activity_main, activity_quick_input, activity_receipt_list,
│   │                                       activity_receipt_detail, item_group, item_receipt_thumb,
│   │                                       bottom_sheet_capture_source
│   ├── xml/file_paths.xml                # FileProvider 경로 (receipts/)
│   └── mipmap-anydpi-v26/                # Adaptive 런처 아이콘
└── docs/
    ├── 1. 앱 기획서.md
    └── 2. 개발 계획서.md
```

---

## DB 스키마 (Room)

| 테이블 | 주요 컬럼 | 설명 |
|---|---|---|
| `receipts` | `id`, `imagePath`, `tag`, `amount`, `capturedAt`, `isSubmitted` | 영수증 1건. `tag=""`는 미분류로 취급 |
| `tag_history` | `id`, `tagName`, `useCount`, `lastUsedAt` | 태그 사용 빈도 → 추천 칩 정렬 |

**그룹 조회 규칙**: 월별(`capturedAt` 범위), 태그별(`tag` 값), 미분류(`tag`가 빈 문자열/공백)로 3분류.

---

## 주요 클래스 책임

| 클래스 | 역할 |
|---|---|
| `ReceiptRepository` | 모든 Room 접근 집중. Activity/ViewModel은 Repository만 의존 |
| `TagAmountParser` | 한 줄 텍스트에서 정규식으로 금액(숫자+원/won 등)과 태그(나머지 텍스트) 분리 |
| `ImageStorage` | 카메라/갤러리 원본을 내부 저장소로 복사, 리사이즈·압축, EXIF 방향 보정, `FileProvider` URI 발급 |
| `InsetsUtils` | `applyBottomPadding`/`applyBottomMargin` — targetSdk 35 엣지투엣지에서 하단 시스템 내비게이션 바에 컨텐츠가 가려지지 않도록 보정 |
| `ZoomableImageView` | `ScaleGestureDetector` + `Matrix`로 핀치줌(1~5배)/패닝, `GestureDetector`로 더블탭 줌 토글(애니메이션 포함) |
| `HomeViewModel` | 이번 달 요약, 월별/태그별/미분류 그룹 LiveData 제공 |
| `QuickInputViewModel` | 태그 추천(Top N), 영수증 저장 |
| `ReceiptListViewModel` | 그룹 타입(월/태그/미분류)별 영수증 목록 LiveData |
| `ReceiptDetailViewModel` | 단건 조회/수정/삭제 |

---

## 화면 흐름

```
MainActivity (홈)
  ├─ [탭: 월별/태그별/미분류] → 그룹 카드 클릭 → ReceiptListActivity (groupType/groupKey 전달)
  │                                                     └─ 썸네일 클릭 → ReceiptDetailActivity
  └─ [촬영 FAB] → CaptureSourceBottomSheet
                    ├─ 카메라 → TakePicture → QuickInputActivity
                    └─ 갤러리 → PickVisualMedia → QuickInputActivity
                                                     └─ 저장 → MainActivity로 복귀
```

---

## 권한 / 매니페스트 특이사항

- `CAMERA` 권한은 런타임 요청 (`ActivityResultContracts.RequestPermission`)
- 갤러리는 Photo Picker(`PickVisualMedia`) 사용 → 저장소 권한 불필요
- `FileProvider` authority: `${applicationId}.fileprovider` (`file_paths.xml`에 `receipts/` 경로 매핑)
- `versionCode`는 실기기 재설치(`installDebug`) 시 다운그레이드 오류(`INSTALL_FAILED_VERSION_DOWNGRADE`) 방지를 위해 매번 수동 증가 필요

---

## 재사용 가능한 기술 요소 (타 서브프로젝트 참조용)

- **`TagAmountParser`**: 자유 형식 텍스트 한 줄에서 정규식으로 금액/키워드를 분리하는 패턴. 빠른 입력 UX가 필요한 다른 앱에도 그대로 적용 가능
- **`ImageStorage`**: 카메라 촬영본 EXIF 회전 보정 + 리사이즈/압축 + 내부 저장소 저장 + `FileProvider` URI 발급까지의 표준 파이프라인
- **`InsetsUtils`**: targetSdk 35(Android 15) 엣지투엣지 강제 환경에서 하단 고정 버튼/FAB/리스트가 시스템 내비게이션 바에 가려지는 문제의 범용 해결 패턴 (`applyBottomPadding`/`applyBottomMargin`)
- **`ZoomableImageView`**: 외부 라이브러리 없이 순수 `Matrix` + `ScaleGestureDetector` + `GestureDetector`로 구현한 핀치줌/패닝/더블탭줌 커스텀 뷰. 이미지 상세보기가 필요한 모든 화면에 재사용 가능
- **RecyclerView 아이템 클릭 버그 패턴**: 아이템 루트가 아닌 내부 자식 View에 `clickable`+`foreground`(리플)를 걸면, 클릭 리스너는 반드시 그 자식 View에 붙여야 함(루트에 붙이면 리플만 보이고 클릭 이벤트가 전달되지 않음)
- **Repository 패턴**: `ReceiptRepository` — Activity/ViewModel이 Room DAO를 직접 호출하지 않고 Repository만 의존
- **로컬 전용 Room 앱 구조**: 서버 없이 Room + LiveData + ViewModel만으로 구성한 최소 아키텍처 (백엔드 불필요한 유틸리티성 앱에 적합)
