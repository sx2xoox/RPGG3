# RIFT

현대 한국 도시에 이세계의 마력이 겹친 오픈월드 RPG. 마인크래프트 26.4 · Fabric · Java 25.
서버와 클라이언트가 같은 모드를 쓴다. 상자 GUI 는 쓰지 않는다.

![침식 거리](docs/shots/rift.png)

![전투](docs/shots/fight_rifle.png)

![교차로의 거인](docs/shots/boss_signal.png)

![메신저](docs/shots/messenger.png)

![마력 바이크](docs/shots/ride.png)

![상점](docs/shots/shop.png)

![지하철](docs/shots/metro.png)

## 지금 되는 것

- 도시 생성기 `rift:city`: 5,000×5,000 안에 도심, 아파트 단지, 시장 골목, 한강과 다리, 공단, 항만, 외곽 산지
- 커스텀 블록 450종, 전봇대 사이 전선
- 무기 4종(마탄 소총, 마력 블레이드, 전술 드론, 중력 건틀릿), 스킬 6종, 마나 · 과부하 (판정은 전부 서버)
- 몬스터 4종: 결정 사냥개, 떠도는 가로등, 방벽 거인, 보스 교차로의 거인(2페이즈). 모델 · 움직임 · AI 모두 전용
- 침식 거리(시작 지점에서 동남동 약 115m): 갈라진 건물과 도로, 결정. 들어가면 침식체 무리 셋과 보스가 차례로 나오고, 사람 수에 따라 늘어난다. 끝나면 3분 쉰다. 깰 때마다 다음 침식 단계가 열려 적과 장비가 10%씩 강해진다
- 전리품: 장비 칸 6개, 등급 5개, 옵션 12종, 전설 고유 효과 10종. 사람마다 자기 몫이 따로 떨어지고 월드에 저장된다
- 장비 화면: 낀 장비와 비교, 장착(두 번 누르기), 강화, 분해, 잠금(오른쪽 단추), 일반·고급 한꺼번에 분해
- 메신저(Tab): 다섯 사람이 연락해 오고, 답장을 골라 의뢰를 받고 보고한다. 이야기 의뢰 12개, 되풀이되는 부탁 12개. 대본은 `quest/Script.java` 에 있다
- 와이어(C): 52m 안의 벽이나 지붕에 걸어 끌려간다. 옥상 턱에 걸면 위로 올라서고, 점프나 C 로 놓는다. 와이어로 떠 있는 동안에는 떨어져도 다치지 않는다
- 탈것(H 로 부르고 돌려보냄): 마력 바이크, 마력 세단, 야전 SUV. Q 가속, Space 제동, 들이받으면 피해를 준다. 자동차에는 네 명까지 탄다
- 지하철: 1호선과 2호선, 역 16곳. 출입구로 걸어 내려가 스크린도어가 열리면 타고, Shift 를 누르면 다음 역에서 내린다. 열차는 시간표대로 다니고 승강장 화면에 남은 시간이 나온다
- 상점(B): 장비 18점이 30분마다 새로 들어오고, 소모품 · 파편 · 탈것을 판다. 가방의 장비를 되팔 수도 있다. 돈은 침식체와 의뢰에서 번다
- 새 메시지 알림, 의뢰 목표와 방향 표시, 실제 건물 윤곽이 나오는 약도
- 결계 E 를 켜면 왼손에 방패가 펴진다. 켠 직후(0.4초)에 맞으면 피해 없이 받아치고 마나 절반을 돌려받는다
- 전투 소리: 마인크래프트 원본 소리를 겹쳐 쓴다. `tools/assets/sounds.py` 에서 바꾼다
- 전용 HUD 와 전용 키: 질주 Q · 결계 E · 장전 R · 전격탄 F · 과부하 방출 X · 근접 V · 주운 장비 바로 장착 G · 장비 화면 I · 메신저 Tab · 와이어 C · 탈것 H · 상점 B · 응급 키트 5 · 예비 탄창 6 · 마력 전지 7

## 런처

![런처](docs/shots/launcher.png)

`launcher` 폴더의 Electron 앱. 단추 하나로 모드와 패브릭을 받아 공식 마인크래프트 런처에 `RIFT` 프로필로 깔고, 그 런처를 연다. 로그인은 공식 런처가 하므로 마지막 플레이 단추는 거기서 누른다.
게임 파일은 전용 폴더에 따로 두어 원래 쓰던 모드나 월드와 섞이지 않는다. 다음부터는 달라진 파일만 받는다.
설정에서 메모리와 서버 주소를 정한다. 주소를 넣어 두면 게임이 켜지면서 바로 접속한다.

- 배포: `v0.1.0` 같은 태그를 올리면 GitHub Actions 가 모드, 배포 목록, 윈도우 설치 파일을 만들어 릴리스에 올린다. 그 전에는 런처에 받을 것이 없다.
- 공지: `launcher/news.json` 을 main 에서 고치면 런처에 바로 나온다.
- 주소: 모두가 쓸 서버 주소와 커뮤니티 주소는 `launcher/config.json` 에 넣는다. 커뮤니티 단추는 주소가 있어야 보인다.

```bash
cd launcher && npm ci && npm start
```

## 실행

```bash
./gradlew runClient
```

세계 유형에서 도시를 고른다. 서바이벌로 들어가면 무기를 받고, 화면 오른쪽 위 안내를 따라가면 침식 거리가 나온다. 이미 만든 월드에는 거리가 생기지 않으니 새로 만든다.
`/rift train` 을 치면 무기와 표적 셋이 나온다.
`/rift ride bike` (`sedan` `suv`) 는 탈것을, `/rift money 1000000` 은 돈을 준다.
`/rift spawn hound 3` 처럼 치면 몬스터가 나온다 (`hound` `sentinel` `bulwark` `colossus`). 크리에이티브에서는 공격하지 않는다.
전용 서버는 `server.properties` 에 `level-type=rift\:city` 를 넣는다.

## 확인

```bash
./gradlew test
```

```bash
./gradlew runClientGameTest -Pshots=fight,hunt_hound,hunt_sentinel,hunt_bulwark,boss,nest,loot,arms,quest,ride,wire,shop,metro,subway
```

두 번째는 실제 클라이언트를 띄워 키 입력으로 싸우며 상태를 검사하고 `build/run/clientGameTest/screenshots` 에 화면을 남긴다.

## 그림과 모델

`tools/assets` 의 파이썬이 텍스처 · 모델 · 언어 파일을 만든다. 생성된 파일을 직접 고치지 말고 `python3 tools/assets/build.py` 를 다시 돌린다 (Pillow, numpy, fonttools 필요).
글꼴: Galmuri, Pretendard (OFL, `tools/fonts` 에 라이선스).
