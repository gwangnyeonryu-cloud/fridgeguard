# 냉장고 지킴이 (Android)

구매한 식품의 바코드를 찍어 구입일·유통기한을 기록하고, 기한이 다가오면 휴대폰 알림을 보내는 앱입니다.

## 앱 구성
- `app/src/main/assets/index.html` — 화면과 기능 전부(웹앱). 화면을 고치려면 이 파일만 바꾸면 됩니다.
- `MainActivity.kt` — 웹앱을 띄우고, 구글 바코드 스캐너(ML Kit)를 연결합니다.
- `ProductLookup.kt` — 바코드 번호로 제품 이름 찾기 (식품안전나라 → Open Food Facts).
- `ExpiryWorker.kt` — 6시간마다 확인해서, 임박·만료 품목이 있으면 하루 한 번 알림.

## APK 만들기 — 방법 1: GitHub (PC 없이 가능)
1. GitHub에서 새 저장소를 만들고 이 폴더의 파일을 전부 올립니다 (`.github` 폴더 포함).
2. 저장소의 **Actions** 탭에서 "Build APK"가 끝날 때까지 기다립니다 (약 5분).
3. **Releases**에서 `FridgeGuard.apk`를 휴대폰으로 내려받아 설치합니다.
   (처음 설치할 때 "출처를 알 수 없는 앱 설치"를 허용해야 해요.)

## APK 만들기 — 방법 2: Android Studio
1. Android Studio에서 이 폴더를 엽니다 (File › Open).
2. 동기화가 끝나면 Build › Build App Bundle(s)/APK(s) › Build APK(s).
3. `app/build/outputs/apk/` 아래에 APK가 생깁니다.

## 참고
- 서명 키(`app/fridgeguard.keystore`)를 고정해 두어서, 새 버전을 지우지 않고 덮어 설치할 수 있습니다.
  Play 스토어에 올릴 계획이라면 새 키를 만들어 비밀번호와 함께 따로 보관하세요.
- 식품안전나라 API 키는 https://www.foodsafetykorea.go.kr 의 Open API 메뉴에서 무료로 발급받아 앱 설정에 넣으면 됩니다.
- 데이터는 휴대폰 안에만 저장됩니다. 앱을 지우기 전에 설정 › 데이터 백업에서 복사해 두세요.
