# New Generation Theme for 5W

현대 · 기아 국내형 Gen5W 내비게이션을 ccNC 모양으로 바꾸는 테마입니다. **패키지 하나만 설치하면 테마와 순정 내비 화면이 함께 바뀝니다.** 일부 화면은 Pleos 스타일도 고를 수 있습니다.

- **설치 파일**: [릴리스](https://github.com/neev-c5g/new-gen-theme-for-5w/releases/latest)
- **화면 보기**: <https://neev-c5g.github.io/new-gen-theme-for-5w/> (추후 직접 눌러 볼 수 있는 시뮬레이션으로 바꿀 예정입니다)

<a href="https://fairy.hada.io/@new-gen-theme-for-5w"><img src="screenshots/coffee.svg" width="172" height="44" alt="커피 사주기"></a>

![ccNC 홈](screenshots/2.0.0/01-home.jpg)

## 화면

| | |
| --- | --- |
| ![길안내](screenshots/2.0.0/03-guidance.jpg)<br>길안내와 갈림길 그림 | ![회전 안내](screenshots/2.0.0/04-tbt.jpg)<br>회전 안내 펼치기 |
| ![낮 지도](screenshots/2.0.0/05-day.jpg)<br>낮 지도와 공조바 | ![분할 위젯](screenshots/2.0.0/06-widget.jpg)<br>분할 위젯 |
| ![홈 타일](screenshots/2.0.0/02-tiles.jpg)<br>홈 타일 | ![미디어 홈](screenshots/2.0.0/09-media.jpg)<br>미디어 홈 |
| ![공조](screenshots/2.0.0/08-climate.jpg)<br>공조 | ![열선 통풍](screenshots/2.0.0/07-seat.jpg)<br>열선 · 통풍 팝업 |
| ![퀵 컨트롤](screenshots/2.0.0/10-quick.jpg)<br>퀵 컨트롤 | ![목적지 검색](screenshots/2.0.0/11-search.jpg)<br>목적지 검색 |
| ![테마 설정](screenshots/2.0.0/12-settings.jpg)<br>테마 설정 | ![N 화면](screenshots/2.0.0/13-n.jpg)<br>N 화면 |

## 2.0.0에서 바뀐 것

**설치**
- HMG-API 없이 NEMESIS 패키지 하나로 설치합니다. 테마와 순정 내비 ccNC 화면이 함께 들어 있습니다.
- 카플레이 · 안드로이드 오토 연결 기능은 들어 있지 않습니다. 무선 프로젝션은 단풍과 함께 쓰면 됩니다.

**순정 내비**
- 지도, 경로선, 단추, 하단바, 검색 · 목록 · 경로 · 메뉴 화면과 실내 주차장이 ccNC 모양으로 바뀝니다. 차의 지도 파일은 고치지 않습니다.
- 갈림길 그림과 회전 안내가 카드처럼 펼쳐집니다.
- 길안내 중 목적지 칸에 (거리 · 도착 시간), (도착 예상 배터리 · 남은 시간), 번갈아 표시를 고를 수 있고, 번갈아 표시하는 간격을 − / +로 2~15초 사이에서 1초씩 맞춥니다.

**화면**
- ccNC 홈: 지도 · 미디어 · 전화 카드와 아이콘 타일. 타일을 길게 눌러 순서를 바꿀 수 있습니다.
- 미디어 홈, 퀵 컨트롤, ccNC 공조 화면, 온도 · 바람 표시, N 화면(랩 타이머, 제로백 테스트).
- 시작 화면: ccNC 모양의 동의 화면과, 시간 · 날씨 · 기온에 맞춘 인사말.
- 분할 위젯: 지도, 내비 안내, 달력, 날씨, 관심 팀, 에너지, 시계 카드를 ccNC 모양으로 새로 그렸습니다.
- 공조바를 왼쪽 · 오른쪽 · 양쪽에 둘 수 있습니다.
- 알림, 팝업, 볼륨창, 앱 서랍도 ccNC 모양을 고를 수 있습니다.
- 테마가 그리는 화면의 글꼴이 Asta Sans로 바뀝니다. 순정 글꼴로 되돌릴 수 있습니다.

**조작**
- 열선 · 통풍 버튼을 누르면 팝업이 바로 뜨고, 연달아 눌러도 누른 단계로 바로 바뀝니다.
- 테마 설정의 ccNC 스위치 하나로 전체를 ccNC 모양으로 켜고 끕니다.

이전 버전의 변경 내용은 [릴리스 목록](https://github.com/neev-c5g/new-gen-theme-for-5w/releases)에 있습니다.

## 설치

### 설치 필요조건

- NEMESIS 1.17.4 이상 (작동이 확인된 환경: NEEV NEMESIS 1.18.0)
- 다른 NEMESIS 버전에서는 100% 호환을 보장하지 않습니다.
- 국내형 Gen5W (소프트웨어 버전에 `KOR`이 들어 있는 차량)
- 헤드유닛 `/data` 빈 공간 약 340MB (모자라면 내비는 순정 화면으로 나옵니다)
- HMG-API가 없는 상태

NEMESIS에 LivePatch가 켜져 있어야 합니다. 꺼져 있으면 설치할 때 안내가 나옵니다(아래 "설치가 안 될 때").

### 내 차는 어떻게 하면 되나요?

| 지금 상태 | 할 일 |
| --- | --- |
| NEMESIS만 있음 | 바로 테마를 설치합니다. |
| **단풍을 쓰는 중** (HMG-API 없음) | **단풍을 지우지 않고 그대로 테마를 설치합니다.** |
| 단풍도 새로 설치하려 함 | 단풍을 먼저 설치하고 재부팅한 뒤, 테마를 설치합니다. |
| HMG-API로 이 테마의 예전 판을 쓰는 중 | 아래 "HMG-API를 쓰던 경우"를 먼저 합니다. |

폰 프로젝션(무선 카플레이 · 안드로이드 오토)은 이 테마에 들어 있지 않습니다. 필요하면 아래 "폰 프로젝션과 함께 쓰기"를 보세요.

### USB로 설치하기

1. USB 메모리를 **FAT32**로 포맷합니다.
2. [릴리스](https://github.com/neev-c5g/new-gen-theme-for-5w/releases/latest)에서 `neevc5g.theme-2.0.0-usb.zip`을 받아 **압축을 풀고**, 나온 파일을 USB의 맨 위에 넣습니다.

   ```
   USB
   ├─ NEMESIS.data
   ├─ README.txt
   └─ packages
      └─ neevc5g.theme.zip   (이 파일은 풀지 않습니다)
   ```

3. **P단에서 시동을 켠 채** USB를 꽂습니다.
4. `A package named "New Generation Theme" was found on the USB drive. Install it?`가 나오면 **Install**을 누릅니다.
5. 1분쯤 기다립니다. 내비 화면 파일을 차에서 만드는 시간이 들어 있습니다. 시동을 끄지 마세요.
6. `Restarting in … s.`가 나오면 **Restart Now**를 누르거나 그대로 둡니다. 25초 뒤 저절로 재부팅합니다.
7. 재부팅하는 동안 USB를 뺍니다. 꽂아 두면 켜진 뒤 설치를 다시 묻습니다.
8. 켜진 뒤 1분쯤 지나면 내비가 한 번 다시 뜨면서 ccNC 화면으로 바뀝니다.

USB 하나로는 한 번에 한 패키지만 설치됩니다. 단풍과 테마를 같은 USB로 설치하려면, 단풍 설치가 끝난 뒤 USB 안의 파일을 지우고 테마 파일을 넣어 다시 꽂습니다.

### 폰 프로젝션과 함께 쓰기

| 패키지 | 필요한 경우 | 받는 곳 |
| --- | --- | --- |
| 단풍 | 무선 카플레이 · 안드로이드 오토를 쓸 때 | [단풍 릴리스](https://github.com/WSLE816/Danpung/releases/latest) |
| USB Wi-Fi 동글 드라이버 | 헤드유닛에 Wi-Fi가 없어 외장 USB 동글을 쓸 때 | [받기](https://github.com/neev-c5g/usb-wifi-dongle-for-5w/releases/latest) · [저장소](https://github.com/neev-c5g/usb-wifi-dongle-for-5w). RTL8812, RTL8831, RTL8851 포함, RTL8812(BU)에서만 작동 확인 |

1. 단풍을 설치하고 재부팅합니다.
2. 테마를 설치하고 재부팅합니다.
3. 외장 동글을 쓴다면 드라이버를 설치하고, 동글(리얼텍 RTL8812BU / RTL8822BU)을 꽂은 뒤 재부팅합니다. **드라이버는 단풍이나 테마보다 먼저 설치해도 됩니다.**

세 패키지 모두 설치 방법은 위의 "USB로 설치하기"와 같습니다. USB에는 한 번에 한 패키지만 넣습니다. 동글이나 Wi-Fi 없이 테마만 쓰는 것도 됩니다.

### 설치한 뒤

- 처음 설치하면 ccNC 모양으로 켜집니다. 앱 서랍의 **테마 설정**에서 바꿀 수 있습니다.
- 공조바는 지도 가장자리의 손잡이를 눌러 열고 닫습니다.
- 카플레이 · 안드로이드 오토 설정은 단풍 앱에서 합니다.

### HMG-API를 쓰던 경우

HMG-API와 이 패키지는 함께 쓸 수 없습니다. **순서를 꼭 지켜 주세요.**

1. HMG-API가 1.1.0보다 낮으면 **지우기 전에 먼저 1.1.0으로 업데이트합니다.** NEMESIS 1.17 이상이 설치된 차에서 1.1.0-rc.10보다 낮은 HMG-API를 그대로 지우면 헤드유닛이 켜지지 않을 수 있습니다.
2. HMG-API를 지우고 재부팅합니다. HMG-API로 설치한 다른 모드도 함께 멈추고, 예전 테마의 설정은 초기화됩니다.
3. 위의 "USB로 설치하기"를 합니다.

### 설치가 안 될 때

| 나오는 말 | 할 일 |
| --- | --- |
| HMG-API가 설치되어 있습니다 | "HMG-API를 쓰던 경우"를 봅니다. |
| NEMESIS LivePatch가 꺼져 있어 설치하지 않았습니다 | `livepatch-on-usb.zip`을 풀어 USB에 넣고 P단에서 꽂은 뒤, 물으면 실행합니다. 4분까지 걸립니다. 끝나면 테마를 다시 설치합니다. |
| NEMESIS LivePatch 안전 모드가 켜져 있습니다 | NEMESIS Manager에서 안전 모드를 끄고 재부팅한 뒤 다시 설치합니다. |
| USB를 꽂아도 묻지 않음 | FAT32인지, `NEMESIS.data`가 폴더 안이 아니라 USB 맨 위에 있는지 봅니다. |

### 지우기

1. P단에서 NEMESIS Manager › **My Packages** › New Generation Theme › **Uninstall**을 누릅니다.
2. 재부팅하면 순정 화면으로 돌아옵니다. 테마 설정도 함께 지워집니다.

단풍까지 지울 때는 단풍을 먼저 지웁니다.

## 지원 차량

| 차량 | 연식 | 상태 |
| --- | --- | --- |
| 아이오닉 5 (NE) | 2023–2024 | 검증 완료 |

국내형 Gen5W의 다른 차량에도 설치할 수 있지만, 화면 크기와 순정 앱이 달라 일부 기능이 동작하지 않을 수 있습니다.

**설치로 인해 발생되는 모든 문제 및 책임은 사용자에게 있습니다.**

## 분할 위젯 만들기

다른 앱에서 분할화면 위젯을 띄우는 방법은 [위젯 SDK 안내](split/docs/addon-sdk.md)를 참고하세요.

## 고쳐서 기여하기

작동하지 않는 부분을 고쳤다면 포크해서 Pull Request로 보내 주세요. 재사용할 수 없는 부분도 이 저장소에 기여하기 위해 포크하고 고치는 것은 됩니다. 증상만 [이슈](https://github.com/neev-c5g/new-gen-theme-for-5w/issues)에 남겨 주셔도 됩니다. ([기여 방법](CONTRIBUTING.md))

## 라이선스

Copyright © 2026 neev-c5g

| 부분 | 조건 |
| --- | --- |
| 이 저장소의 코드 | [AGPL-3.0](LICENSE). 가져다 쓰면 **원작자 neev-c5g와 이 저장소 링크를 표시**하고, 고친 소스를 공개해야 합니다. ([출처 표시 조건](NOTICE.md)) |
| 앱, 디자인, 그림, 내비 자료 | [재사용 불가](LICENSE-ASSETS.md). 배포된 패키지를 개인 차량에 설치해 쓰는 것은 됩니다. |
| 엔진 | [HMG-API](https://github.com/Open-HMG/HMG-API) 1.1.0을 고친 것. AGPL-3.0. 소스는 패키지 안의 `source` 폴더 |
| Asta Sans 글꼴 | SIL Open Font License 1.1 |
