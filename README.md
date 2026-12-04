# zeroc.

화면 터치 없이 전면 카메라의 손모양만으로 유튜브 쇼츠와 일반 영상을 제어하는 프라이버시 우선 안드로이드 앱입니다.

`zeroc`은 샤워나 요리처럼 화면을 만지기 어려운 환경에서 온디바이스 AI로 손 관절을 인식해 영상 전환, 재생/일시정지, 볼륨 조절을 수행합니다. 안드로이드 OS 수준에서 **Zero-Network**와 **Zero-Storage** 원칙을 강제하여 카메라 영상이 외부로 전송되거나 기기에 저장될 가능성을 원천 차단합니다.

---

## 보안 및 프라이버시 아키텍처

- **Zero-Network (외부 통신 원천 차단):** `android.permission.INTERNET` 및 `android.permission.ACCESS_NETWORK_STATE` 권한을 선언하지 않으며, MediaPipe 전이 의존성(`datatransport`)이 병합하는 네트워크 권한 및 백그라운드 전송 컴포넌트까지 `AndroidManifest.xml`에서 `tools:node="remove"`로 제거합니다.
- **Zero-Storage (영상·이미지 저장 차단):** 저장소 권한을 일절 요구하지 않습니다. 카메라 입력은 CameraX `ImageAnalysis`만 사용(`ImageCapture`, `VideoCapture` 미사용)하며, 모든 프레임은 RAM 메모리에서 좌표 추출 직후 `imageProxy.close()`로 즉시 폐기됩니다.
- **100% On-Device AI:** 앱 내부에 포함된 MediaPipe `hand_landmarker.task` 모델만으로 오프라인 추론을 수행합니다.
- **최소 접근성 권한:** `canRetrieveWindowContent`를 선언하지 않아 다른 앱의 화면 텍스트, 비밀번호, UI 내용을 읽을 수 없으며, 포그라운드 앱 패키지명 확인과 제스처 실행에만 사용됩니다.
- **백업 차단:** `android:allowBackup="false"` 설정으로 클라우드 및 ADB 자동 백업을 차단합니다.

---

## 주요 기능

- **듀얼 제어 모드 (쇼츠 / 일반 영상)**
  - **쇼츠 모드:** 화면 위/아래 스와이프(다음/이전) 및 중앙 탭(재생/일시정지)으로 유튜브 쇼츠, 릴스 등 숏폼 영상을 제어합니다.
  - **일반 영상 모드:** 안드로이드 표준 미디어 키(`KEYCODE_MEDIA_NEXT`, `KEYCODE_MEDIA_PREVIOUS`, `KEYCODE_MEDIA_PLAY_PAUSE`)로 일반 유튜브(세로·가로 전체화면) 및 미디어 앱을 제어합니다.
  - **손모양 모드 전환:** 지정한 손모양으로 쇼츠 모드와 일반 영상 모드를 즉시 전환하며, 상단 헤드업 알림 배너로 변경된 모드를 안내합니다.
- **한손 및 양손 정적 손모양 인식**
  - 손목 기준 각 손가락 관절의 픽셀 거리 비율을 계산해 손이 기울어져도 안정적으로 인식합니다.
  - 오인식 방지를 위해 유지 시간(`150 ms` ~ `800 ms`)과 재인식 쿨다운(`500 ms` ~ `3000 ms`)을 조절할 수 있습니다.
- **사용자 커스텀 제스처 매핑**
  - 다음 영상, 이전 영상, 재생/일시정지, 볼륨 올리기, 볼륨 내리기, 모드 전환 각각에 원하는 한손 또는 양손 제스처를 자유롭게 지정할 수 있습니다.
- **선택 앱 전용 동작 필터**
  - 사용자가 직접 선택한 앱이 실행 중일 때만 제스처가 동작해 다른 앱에서의 오동작을 방지합니다.
- **상단 알림바 제어 및 안전 자동 종료**
  - 안드로이드 알림바에서 `실행`, `일시정지`, `사용 중지`를 바로 제어할 수 있습니다.
  - `5분` ~ `60분` 또는 `무제한` 타이머를 지원하며, 화면이 꺼지면(`ACTION_SCREEN_OFF`) 카메라와 서비스를 자동으로 종료합니다.
- **모노크롬 에디토리얼 UI**
  - 라이트/다크 모노크롬 테마와 자체 제작 단색 라인 벡터 아이콘팩을 제공합니다.

---

## 지원 손모양 목록

| 구분 | 손모양 |
| --- | --- |
| 한손 제스처 | 검지 1개, 브이 2개, 세 손가락, 손바닥 펴기, 주먹, 엄지 위, 엄지 아래 |
| 양손 제스처 | 양손 펴기, 양손 주먹, 양손 브이, 양손 엄지 위, 양손 엄지 아래 |

---

## 사용 권한

| 권한 | 용도 |
| --- | --- |
| `CAMERA` | 전면 카메라 프레임 RAM 분석을 통한 손모양 인식 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_CAMERA` | 영상 시청 중 백그라운드 제스처 인식 유지 |
| `POST_NOTIFICATIONS` | 상단 알림바 제어 버튼 및 모드 전환 배너 표시 (Android 13+) |
| `BIND_ACCESSIBILITY_SERVICE` | 화면 스와이프·탭 실행 및 선택 앱 포그라운드 여부 확인 |

제외된 권한 (`aapt2 dump permissions` 검증 완료): `INTERNET`, `ACCESS_NETWORK_STATE`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `QUERY_ALL_PACKAGES`.

---

## 설치 및 빌드

### 방법 1. APK 직접 설치

1. **Releases** 페이지에서 최신 `zeroc-v1.0.0.apk` 파일을 다운로드합니다.
2. 안드로이드 기기(Android 8.0 / API 26 이상)에 직접 설치하거나 ADB로 설치합니다.
   ```bash
   adb install -r zeroc-v1.0.0.apk
   ```
3. 앱 실행 후 카메라·알림·접근성 권한을 허용하고, `동작 앱 설정`에서 원하는 앱을 선택한 뒤 제스처 제어를 시작합니다.

### 방법 2. 소스 코드에서 직접 빌드

1. MediaPipe Hand Landmarker 모델 파일(`hand_landmarker.task`)을 다운로드합니다.
   - https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/latest/hand_landmarker.task
2. 다운로드한 모델 파일을 아래 경로에 배치합니다.
   ```text
   app/src/main/assets/hand_landmarker.task
   ```
3. Gradle(JDK 17 필요)로 Release APK를 빌드합니다.
   ```bash
   ./gradlew assembleRelease
   ```
   생성된 APK는 `app/build/outputs/apk/release/app-release.apk`에 위치합니다.

---

## 기술 스택

- **언어:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **카메라:** AndroidX CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`)
- **온디바이스 AI:** Google MediaPipe Tasks Vision (`tasks-vision`)
- **설정 저장:** AndroidX DataStore Preferences
- **SDK:** `minSdk 26` / `targetSdk 34` / `compileSdk 34`

---

## 개발자

- GitHub: [SourceH0325](https://github.com/SourceH0325)

## 라이선스

권장: MIT License
