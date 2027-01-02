package kr.rift.quest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import kr.rift.gear.Grade;
import kr.rift.world.CityPlan;
import kr.rift.world.Dock;
import kr.rift.world.Nest;
import kr.rift.world.Places;
import kr.rift.world.Ruin;
import kr.rift.world.Ferry;
import kr.rift.world.Mall;
import kr.rift.world.Park;
import kr.rift.world.Sky;
import kr.rift.world.Tunnel;
import kr.rift.world.Site;
import kr.rift.world.Places.Kind;
import kr.rift.world.Places.Place;

/** 모든 연락의 대본. */
public final class Script {
	private static final Map<String, Chapter> ALL = new LinkedHashMap<>();
	private static final int Y = CityPlan.GROUND + 1;
	private static final String[] DOGS = {"hound"}, MIXED = {"hound", "hound", "sentinel"}, LAMPS = {"sentinel", "sentinel", "hound"}, HEAVY = {"bulwark", "hound", "sentinel", "hound"};

	public static Chapter get(String id) {
		return ALL.get(id);
	}

	public static List<Chapter> all() {
		return List.copyOf(ALL.values());
	}

	static {
		// ------------------------------------------------------------ 이야기
		Place north = named("북쪽 교차로", 0, -2), market = named("성수 골목시장 입구", -8, 0), port = new Place("항만 컨테이너 부두", -2190, Y, 60);
		Place nest = new Place("침식 거리", (int) Nest.CENTER.x, Y, (int) Nest.CENTER.z);

		Place yard = new Place("항만 야적장", (int) Dock.CENTER.x, Y, (int) Dock.CENTER.z), bank = new Place("한강 둔치", 0, Y, 640);
		Place station = new Place("돈암역 폐역", (int) Ruin.MOUTH.x, Y, (int) Ruin.MOUTH.z);

		new Draft("hq1", Contact.HQ, "첫 순찰", north)
			.say("균열대응 3팀 상황실 정하윤입니다. 오늘부터 현장 나가시는 거 맞죠?", "북쪽 교차로에 결정 사냥개 몇 마리가 돌아다닌다는 신고가 들어왔어요. 주민 대피는 끝났습니다.", "몸 푼다고 생각하고 한 바퀴 돌아 주세요.")
			.accept("네, 지금 가겠습니다.", "확인했습니다. 지도에 위치 찍어 드렸어요.")
			.ask("사냥개는 어떻게 상대하나요?", "달려들기 직전에 몸을 낮춥니다. 그때 옆으로 피하고 쏘세요.", "세 마리가 한꺼번에 붙으면 전격탄이 편해요.")
			.ask("위험하면 어떡하죠?", "빠지셔도 됩니다. 멀리까지는 안 쫓아와요.")
			.report("다 정리했습니다.", "고생하셨어요. 신고하신 분이 고맙다고 전해 달래요.")
			.report("생각보다 많던데요.", "다섯 마리면 적은 편이에요. 며칠 지나면 무슨 말인지 아실 거예요.")
			.thanks("보상은 바로 넣었습니다. 장비 한번 확인해 보세요.")
			.pay(30, Grade.FINE).plan(p -> List.of(go(p), kill(p, "사냥개 처치", 5, DOGS), talk("상황실에 알리기")));

		new Draft("hq2", Contact.HQ, "침식 거리", nest).after("hq1", "mj1")
			.say("이번엔 조금 큰 건이에요.", "동쪽 사거리 옆에 땅이 갈라진 데가 있어요. 저희는 거기를 침식 거리라고 부릅니다.", "무리를 정리하다 보면 안쪽에서 큰 게 하나 나와요. 신호등을 어깨에 얹고 다니는 놈입니다.")
			.accept("정리하고 오겠습니다.", "신호등이 빨간불이면 움직이지 마세요. 농담 아니에요.")
			.ask("빨간불에 움직이면요?", "움직이는 사람부터 때립니다. 가만히 있으면 그냥 지나가요.")
			.ask("혼자 가도 되나요?", "됩니다. 여럿이 가셔도 되고요. 사람이 늘면 나오는 수도 늘어요.")
			.report("거인까지 쓰러뜨렸습니다.", "영상 봤어요. 빨간불에 진짜 가만히 서 계시더라고요. 저 같으면 못 그래요.")
			.report("저게 끝이 아니죠?", "네. 닫아도 다시 열려요. 한 단계 깊어진 채로요.")
			.thanks("앞으로도 자주 부탁드리게 될 것 같습니다. 오늘은 쉬세요.")
			.pay(60, Grade.RARE).plan(p -> List.of(new Goal(Goal.Type.NEST, "침식 거리 정리", List.of(spot(p)), 1, List.of()), talk("상황실에 알리기")));

		new Draft("hq_ruin", Contact.HQ, "불 꺼진 돈암역", station).after("hq2")
			.say("작년에 닫은 돈암역 아시죠. 어제부터 셔터 안쪽에서 열차 소리가 난대요.", "안에 저희 장비가 꽤 남아 있어요. 챙겨 오시는 건 전부 가지셔도 됩니다.", "대신 오래는 못 있어요. 십이 분이 지나면 환기가 끊겨서 저희가 셔터를 다시 내려야 합니다.")
			.accept("들어갔다 오겠습니다.", "나오는 문은 그때그때 달라요. 들어가시면 어느 출구가 열려 있는지 바로 알려 드릴게요.")
			.ask("못 나오면 어떻게 되나요?", "저희가 끌어내 드리긴 하는데, 짐까지는 못 챙겨요. 품에 넣을 만한 두 개 정도만요.")
			.ask("열차 소리는 뭔가요?", "막차가 있었어요. 문 닫던 날 안 돌아온 거요.", "마주치면 배기구가 식을 때를 노리세요. 등 쪽이에요.")
			.report("살아서 나왔습니다.", "셔터 내렸습니다. 손 떨려서 버튼을 두 번 눌렀어요.")
			.report("막차, 아직 운행하던데요.", "그 기관사분 원래 결근이 없으셨어요.")
			.thanks("역은 며칠 지나면 또 열릴 거예요. 필요한 게 생기면 들르세요. 시간만 꼭 지켜 주시고요.")
			.pay(70, Grade.RARE).plan(p -> List.of(go(p), escape(p), talk("상황실에 알리기")));

		new Draft("hq3", Contact.HQ, "대답 없는 계측기", named("아파트 단지 앞", 9, 2)).after("hq2")
			.say("아파트 단지 쪽 계측기 세 대가 어젯밤부터 응답이 없어요.", "고장이면 차라리 낫고, 누가 건드린 거면 좀 골치 아픕니다.", "직접 가서 상태만 봐 주시겠어요?")
			.accept("가서 확인할게요.", "가까이 서 계시면 단말기가 알아서 읽습니다. 십 초도 안 걸려요.")
			.ask("계측기가 뭘 재는 건데요?", "균열에서 새는 마력이요. 수치가 튀면 저희한테 알림이 옵니다.")
			.report("전원선이 잘려 있었어요.", "잘려요? 물어뜯긴 게 아니고요?", "일단 보고서에는 적지 말아 주세요. 제가 따로 알아보겠습니다.")
			.report("세 대 다 꺼져 있습니다.", "세 대가 한꺼번에요. 고장은 아니네요.", "이 얘기는 당분간 저한테만 해 주세요.")
			.thanks("교체할 계측기는 제가 신청해 둘게요.")
			.pay(55, Grade.RARE).plan(p -> List.of(go(p), scan(p, "계측기 확인", 3, "ticket_post"), kill(p, "모여든 침식체 처치", 8, MIXED), talk("상황실에 알리기")));

		new Draft("hq4", Contact.HQ, "새 계측기 스무 대", port).after("un1", "rv1").stage(3)
			.say("신형 계측기 스무 대가 항만으로 들어왔어요. 원래 다섯 대만 신청했거든요.", "윗선에서 수를 늘렸다는데 이유는 안 알려 주네요.", "하역장에 침식체가 몰려서 사람들이 못 들어가고 있습니다. 먼저 길을 터 주세요.")
			.accept("항만으로 가겠습니다.", "멀어서 죄송해요. 가는 길에 무리하지 마시고요.")
			.ask("윗선이 누군데요?", "본부 장비과요. 전화하면 담당자가 매번 자리에 없대요.")
			.report("하역장 비웠습니다. 상자는 다 켜져 있던데요.", "포장도 안 뜯었는데요?", "잠시만요. 이건 제가 생각을 좀 해 봐야겠어요.")
			.thanks("혹시 다른 사람한테서 연락 오면, 무슨 말을 했는지 저한테도 알려 주세요.")
			.pay(90, Grade.EPIC).plan(p -> List.of(go(p), kill(p, "하역장 침식체 처치", 14, HEAVY), talk("상황실에 알리기")));

		new Draft("hq5", Contact.HQ, "작년 겨울 무전기", nest).after("un2").stage(4)
			.say("정하윤입니다. 이 번호는 녹음이 안 돼요.", "항만 계측기 끄신 거 압니다. 잘하셨어요.", "번호 없이 연락하는 사람 말투가 제 사수였던 분이랑 똑같아요. 윤서진이라고, 작년 겨울에 침식 거리에서 연락이 끊겼습니다.", "어제부터 거기서 그분 무전기 신호가 잡혀요. 같이 확인해 주실래요?")
			.accept("같이 확인해요.", "고맙습니다. 저는 여기서 신호 보고 있을게요.")
			.ask("왜 이제야 말하세요?", "저도 확신이 없었어요. 괜한 희망일까 봐요.")
			.report("무전기 찾았어요. 배터리가 새 거예요.", "새 거라고요.", "살아 있네요. 진짜로.")
			.thanks("선배한테 연락 오면 전해 주세요. 라면 끓여 놓고 기다린다고요.")
			.pay(120, Grade.EPIC).plan(p -> List.of(new Goal(Goal.Type.NEST, "침식 거리에서 무전기 찾기", List.of(spot(p)), 1, List.of()), talk("정하윤에게 알리기")));

		new Draft("mj1", Contact.MINJAE, "시장 앞에 두고 온 물자", market).after("hq1")
			.say("안녕하세요, 보급 맡은 서민재예요.", "성수 골목시장 입구에 물자 세 상자를 내려놨는데, 사냥개가 와서 기사님이 그냥 두고 가셨거든요.", "그것 좀 챙겨 주실 수 있어요?")
			.accept("챙겨 올게요.", "감사합니다! 상자는 길가에 흩어져 있을 거예요.")
			.ask("상자에 뭐가 들었어요?", "마력 파편이랑 조끼 같은 거요.", "아, 제 컵라면도 한 박스 있어요. 그건 꼭 부탁드려요.")
			.report("라면까지 챙겼어요.", "와, 진짜 은인이세요. 다음에 하나 끓여 드릴게요.")
			.report("상자 하나가 찢어져 있던데요.", "제발 라면만 아니면 됩니다.", "라면이네요.")
			.thanks("파편은 넣어 드렸어요. 그리고 저희 창고에 노는 바이크가 한 대 있거든요. 이제 그거 타고 다니세요.")
			.pay(35, Grade.FINE).plan(p -> List.of(go(p), scan(p, "물자 챙기기", 3, "boxes"), kill(p, "뒤쫓아온 사냥개 처치", 4, DOGS), talk("서민재에게 알리기")));

		new Draft("mj2", Contact.MINJAE, "공단 창고 정리", Places.junction(-22, 0)).after("mj1", "hq2").stage(2)
			.say("공단 창고 한 곳이 문을 닫는데, 공장장님이 조끼 원단을 그냥 가져가래요.", "근데 방패 든 놈이 창고 앞을 지키고 있대요. 월급도 안 받으면서.")
			.accept("원단 가지러 갈게요.", "좀 멀어요. 물 챙겨 가세요!")
			.ask("방패 든 놈은 어떻게 잡아요?", "뒤로 돌아가서 등에 빛나는 데를 쏘래요. 저는 해 본 적 없지만요.")
			.report("원단 실어 보냈어요.", "방금 도착했어요. 색이 좀 형광이긴 한데 튼튼하네요.")
			.report("방패가 월급 받을 만하던데요.", "그 정도였어요? 스카우트할 걸 그랬나.")
			.thanks("이걸로 조끼 수선 밀린 거 다 할 수 있겠어요.")
			.pay(65, Grade.RARE).plan(p -> List.of(go(p), kill(p, "창고 앞 침식체 처치", 9, HEAVY), scan(p, "원단 싣기", 3, "boxes_tall"), talk("서민재에게 알리기")));

		new Draft("mk1", Contact.MARKET, "셔터 긁는 소리", named("시장 뒷길", -7, 1)).after("mj1")
			.say("민재 학생한테 번호 받았어요. 시장 상인회장 박순자예요.", "밤마다 뭐가 셔터를 긁어요. 어제는 생선가게 좌판이 다 엎어졌고요.", "젊은 사람한테 이런 부탁 해서 미안한데, 한 번만 봐 줄 수 있어요?")
			.accept("오늘 밤에 가 볼게요.", "고마워요. 뒷길 가로등이 어두우니까 발밑 조심하고.")
			.ask("다친 분은 없으세요?", "사람은 괜찮아요. 고등어만 못 팔게 됐지.")
			.ask("장사는 계속하시는 거예요?", "그럼요. 문 닫으면 월세는 누가 내 준대요?")
			.report("이제 조용할 거예요.", "아이고, 고생했어요. 떡 좀 싸 둘 테니까 지나갈 때 들러요.")
			.report("좌판 값은 받으셨어요?", "개한테 어떻게 받아요. 그래도 말이라도 고맙네.")
			.thanks("또 무슨 일 있으면 연락할게요. 없는 게 제일 좋지만.")
			.pay(40, Grade.FINE).plan(p -> List.of(go(p), kill(p, "뒷길 침식체 처치", 8, MIXED), talk("박순자 회장에게 알리기")));

		new Draft("mk2", Contact.MARKET, "하나 늘어난 가로등", named("방앗간 앞길", -9, 1)).after("mk1", "hq2")
			.say("방앗간 앞에 가로등이 하나 늘었어요.", "구청에 전화했더니 자기들이 단 게 아니래요.", "어제는 분명히 길 건너에 있었거든요.")
			.accept("구청 대신 가 볼게요.", "그래요. 불빛 바로 아래 서지 말고.")
			.ask("혹시 움직이는 거 보셨어요?", "보고 있으면 안 움직여요. 고개 돌리면 가까워져 있고.")
			.report("늘어난 거 치웠습니다. 네 개였어요.", "네 개요? 난 하나만 봤는데.")
			.report("남은 가로등은 진짜예요.", "그럼 됐네. 전기세 더 나올까 봐 걱정했지.")
			.thanks("참기름 한 병 놔둘게요. 사양하지 말고 가져가요.")
			.pay(50, Grade.RARE).plan(p -> List.of(go(p), kill(p, "떠도는 가로등 처치", 7, LAMPS), talk("박순자 회장에게 알리기")));

		new Draft("rv1", Contact.RIVER, "막힌 자전거길", named("강변도로", 0, 10)).after("hq2")
			.say("한강 순찰대 오경수입니다. 상황실 정 주임이 소개해 줬습니다.", "강변도로에 덩치 큰 놈이 버티고 있어서 자전거길까지 이틀째 막아 놨어요.", "콘크리트 방패를 들었는데 앞에서는 총알이 안 먹힙니다.")
			.accept("길 열어 드리겠습니다.", "든든하네요. 둔치 쪽은 저희가 막고 있겠습니다.")
			.ask("뒤로 돌면 되나요?", "맞습니다. 등에 빛나는 데가 있어요. 느리니까 크게 도시면 됩니다.")
			.report("이제 지나가도 됩니다.", "벌써요? 동호회 사람들이 좋아하겠네요. 이틀 동안 저한테 전화만 서른 통 왔습니다.")
			.report("방패가 많이 단단하던데요.", "저희 순찰차 문짝이 그걸로 찌그러졌습니다. 수리비 청구할 데가 없어요.")
			.thanks("덕분에 오늘은 제시간에 퇴근합니다.")
			.pay(55, Grade.RARE).plan(p -> List.of(go(p), kill(p, "강변도로 침식체 처치", 8, HEAVY), talk("오경수 반장에게 알리기")));

		new Draft("un1", Contact.UNKNOWN, "켜진 계측기", named("단지 뒤 교차로", 10, 0)).after("hq3")
			.say("계측기 고치지 마세요.", "켜 두면 걔네가 와요.")
			.accept("직접 확인해 볼게요.", "하나만 켜 보세요. 오래 걸리지 않아요.")
			.ask("누구세요?", "지금은 말할 수 없어요.")
			.ask("걔네가 온다니요?", "저는 다섯 명이 다치고 나서 알았어요. 당신은 한 명도 안 다쳤으면 해서요.")
			.report("정말로 몰려왔어요.", "이제 믿으시겠죠.", "정하윤 씨는 몰라요. 그 위에서 알아요.")
			.report("왜 저한테 말해 주는 거죠?", "계측기 앞에서 도망 안 간 사람이 오랜만이라서요.")
			.thanks("또 연락할게요. 이 번호로 전화는 걸지 마세요.")
			.pay(40, Grade.EPIC).plan(p -> List.of(go(p), scan(p, "계측기 켜기", 1, "ticket_post"), kill(p, "몰려든 침식체 처치", 10, MIXED), talk("답장하기")));

		new Draft("un2", Contact.UNKNOWN, "스무 대 모두", port).after("hq4").stage(3)
			.say("항만에 있는 거, 전부 켜진 채로 들어왔죠.", "스무 대가 도시에 깔리면 침식 거리가 스무 군데 생겨요.", "오늘 밤이 지나면 트럭이 가져가요.")
			.accept("오늘 끄겠습니다.", "차단기는 네 군데예요. 끄는 순간 다 몰려올 거예요.")
			.ask("정하윤 씨한테 말해도 되나요?", "그 애는 말 안 해도 알 거예요. 눈치가 빨라서.")
			.report("네 군데 다 껐습니다.", "고마워요.", "작년에 저도 그렇게 했어야 했는데.")
			.report("그 애라고 하셨죠.", "실수예요. 못 본 걸로 해 주세요.")
			.thanks("당분간 연락 못 할 거예요. 몸조심하세요.")
			.pay(90, Grade.EPIC).plan(p -> List.of(go(p), new Goal(Goal.Type.SCAN, "차단기 내리기", List.of(new Goal.Spot(p.x() + .5, Y, p.z() - 32.5), new Goal.Spot(p.x() + .5, Y, p.z() - 14.5), new Goal.Spot(p.x() + .5, Y, p.z() + 10.5), new Goal.Spot(p.x() + .5, Y, p.z() + 28.5)), 4, List.of(), "ticket_post"),
				kill(p, "몰려든 침식체 처치", 16, HEAVY), talk("답장하기")));

		new Draft("mk3", Contact.MARKET, "비어 있던 모루", named("시장 공방 거리", -8, 0)).after("mk1")
			.say("시장 골목에 공방 하나 있잖아요. 주인 양반이 시골 내려가면서 열쇠를 나한테 맡겼어요.", "모루도 그대로고 화로도 살아 있어요. 놀리면 녹만 슬지.", "모아 둔 재료 있으면 가서 뭐라도 하나 만들어 봐요.")
			.accept("하나 만들어 볼게요.", "불 조심하고요. 물통은 문 옆에 있어요.")
			.ask("재료는 어디서 구해요?", "침식체한테서 나와요. 폐역에서 들고 나온 것도 쓸 만하다던데.")
			.report("하나 만들었어요.", "망치 소리가 여기까지 들리더라. 오랜만이라 반갑네.")
			.report("화로 불이 잘 안 붙던데요.", "두 번 차야 붙어요. 그 얘기를 안 했네.")
			.thanks("열쇠는 그냥 둘 테니 아무 때나 써요.")
			.pay(34, Grade.FINE).plan(p -> List.of(new Goal(Goal.Type.CRAFT, "공방에서 하나 만들기", List.of(), 1, List.of()), talk("박순자 회장에게 알리기")));

		new Draft("rv2", Contact.RIVER, "주인 없는 낚싯대", bank).after("rv1")
			.say("둔치에 낚시 도구함 하나가 며칠째 그대로 있습니다.", "주인을 찾아보니 이사 가면서 두고 가셨답니다. 쓰실 분 있으면 쓰라고 하시네요.", "요즘 물고기가 이상하게 늘었습니다. 어떤 게 사는지 몇 마리만 낚아서 알려 주시겠습니까?")
			.accept("낚시는 오랜만이네요.", "찌가 쑥 들어갈 때 당기시면 됩니다. 급하게 감으면 줄이 끊어집니다.")
			.ask("먹어도 되는 건가요?", "그걸 알아보려고 부탁드리는 겁니다.")
			.ask("밤에 가도 되나요?", "밤에 더 잘 뭅니다. 다리 밑에는 사람만 한 메기가 산다는 말도 있고요.")
			.report("세 마리 낚았습니다.", "사진 잘 받았습니다. 구청에서 검사해 본다고 합니다.")
			.report("장화도 한 짝 낚았어요.", "왼쪽입니까? 오른쪽은 저희가 갖고 있습니다.")
			.thanks("도구함은 계속 쓰셔도 됩니다. 자리는 아침보다 저녁이 좋습니다.")
			.pay(40, Grade.FINE).plan(p -> List.of(new Goal(Goal.Type.FISH, "한강에서 낚시하기", List.of(), 3, List.of()), talk("오경수 반장에게 알리기")));

		Ferry.Pier far = Ferry.PIERS.getLast();
		new Draft("rv3", Contact.RIVER, "다시 다니는 유람선", new Place(far.name(), far.x(), 62, far.edge() - 4)).after("rv2")
			.say("유람선이 이번 주부터 다시 다닙니다. 선착장 여섯 곳에 섭니다.", "그런데 물안개 선착장 쪽 안내판 시간이 맞는지 확인한 사람이 없습니다. 저는 뱃멀미가 있어서요.", "배를 타고 끝까지 한번 가 봐 주시겠습니까? 걸어가셔도 되긴 합니다.")
			.accept("바람도 쐴 겸 다녀올게요.", "배다리에 서 계시면 됩니다. 뱃삯은 2천 원입니다.")
			.ask("자리는 어디가 좋아요?", "위층 앞자리입니다. 해 질 때 타시면 더 좋고요. 사진으로만 봤습니다.")
			.ask("더 빠른 건 없어요?", "상점에 제트스키가 들어왔답니다. 물가에서만 부를 수 있습니다. 과속은 모른 척하겠습니다.")
			.report("시간표가 딱 맞던데요.", "다행입니다. 민원이 하나 줄었습니다.")
			.report("경치가 좋았어요.", "그렇습니까. 멀미약을 사 둘 걸 그랬습니다.")
			.thanks("선착장에서 낚시하시면 안 됩니다. 이건 꼭 말씀드려야 해서요.")
			.pay(38, Grade.FINE).plan(p -> List.of(go(p), talk("오경수 반장에게 알리기")));

		new Draft("mj3", Contact.MINJAE, "배달이 밀렸어요", market).after("mj2")
			.say("큰일이에요. 배달 기사님 세 분이 한꺼번에 쉬신대요.", "앱에 주문이 쌓여서 별점이 떨어지고 있어요. 지금 삼 점 팔이에요.", "메신저 옆에 배달 칸 열어 드렸어요. 하나만 맡아 주시면 안 될까요?")
			.accept("하나 가져다줄게요.", "짐 싣고 부딪히면 상해요. 케이크는 진짜 조심해 주세요.")
			.ask("바이크가 없으면요?", "걸어가셔도 되긴 해요. 국은 식겠지만요.")
			.ask("마력이 샌다는 짐은 뭐예요?", "침식체가 냄새를 맡고 따라와요. 보수가 센 데는 이유가 있어요.")
			.report("무사히 가져다줬어요.", "오, 별 다섯 개 들어왔어요. 친절하시대요.")
			.report("가는 길에 좀 흔들렸어요.", "받으신 분은 모르시던데요? 우리끼리만 알아요.")
			.thanks("주문은 계속 들어오니까 심심하실 때 받아 가세요.")
			.pay(36, Grade.FINE).plan(p -> List.of(new Goal(Goal.Type.DELIVER, "배달 한 건 마치기", List.of(), 1, List.of()), talk("서민재에게 알리기")));

		new Draft("hq6", Contact.HQ, "떠나지 못한 배", yard).after("un2").stage(4)
			.say("항만 야적장 바닥에서 진동이 잡혀요. 지진이면 좋겠는데, 박자가 있어요.", "계측기 상자를 싣고 왔던 배가 그날 밤 부두에 걸린 채 가라앉았거든요.", "크레인이랑 컨테이너까지 전부 끌고 내려갔어요. 그게 일어서려는 것 같아요.")
			.accept("제가 깨워 보겠습니다.", "야적장에 경적기가 있어요. 울리면 대답할 거예요.", "이번엔 혼자 가지 마시라고 하고 싶네요.")
			.ask("어떻게 싸우면 되죠?", "사슬은 땅을 쓸고 지나가요. 뛰어넘거나 컨테이너 뒤로 가세요.", "숨어만 계시면 크레인이 머리 위로 집게를 떨어뜨려요.")
			.ask("약한 데는 있어요?", "등에 박힌 결정이요. 불을 뿜을 때는 가슴 화로가 열려요.")
			.report("배가 멈췄습니다.", "진동 사라졌어요. 부두 직원분들이 박수 치시는 소리 들려요?")
			.report("컨테이너가 꽤 부서졌는데요.", "보험사에는 태풍이라고 할게요. 대충 비슷하잖아요.")
			.thanks("다시 떠오를 수도 있대요. 그때도 경적부터 울려 주세요.")
			.pay(150, Grade.EPIC).plan(p -> List.of(go(p), new Goal(Goal.Type.WRECK, "좌초선 쓰러뜨리기", List.of(spot(p)), 1, List.of()), talk("상황실에 알리기")));

		// ------------------------------------------------------------ 되풀이되는 부탁
		new Draft("rv_fish", Contact.RIVER, "이번 주 어종 조사", Kind.RIVERSIDE)
			.say("어종 조사를 한 번 더 해야 합니다.", "지난주에 못 보던 비늘이 둔치에 널려 있었습니다. 다섯 마리만 부탁드립니다.")
			.accept("낚싯대 챙겨 가겠습니다.", "떡밥은 도구함에 채워 뒀습니다.")
			.ask("꼭 다섯 마리여야 하나요?", "서류에 칸이 다섯 개입니다.")
			.report("다섯 마리 채웠어요.", "칸이 딱 맞네요. 고맙습니다.").report("작은 놈들뿐이던데요.", "작은 게 많으면 물이 살아난다는 뜻입니다. 좋은 소식이에요.")
			.pay(30, Grade.COMMON).plan(p -> List.of(new Goal(Goal.Type.FISH, "한강에서 낚시하기", List.of(), 5, List.of()), talk("오경수 반장에게 알리기")));
		new Draft("mj_run", Contact.MINJAE, "주문 두 건만요", Kind.CITY)
			.say("저녁 시간이라 주문이 또 밀렸어요.", "두 건만 도와주시면 오늘은 안 부를게요. 아마도요.")
			.accept("두 건만이야.", "네! 화면 켜 두고 기다릴게요.")
			.ask("기사님들은 아직 쉬셔?", "한 분은 돌아오셨는데 길을 잃으셨대요.")
			.report("두 건 다 끝냈어.", "별점 사 점 이 됐어요. 캡처해 놨어요.").report("다음엔 네가 해.", "저 면허 없어요. 내년에 딸 거예요.")
			.pay(32, Grade.COMMON).plan(p -> List.of(new Goal(Goal.Type.DELIVER, "배달 두 건 마치기", List.of(), 2, List.of()), talk("서민재에게 알리기")));
		new Draft("hq_patrol", Contact.HQ, "{곳} 순찰", Kind.CITY)
			.say("{곳} 근처에서 신고가 세 건 들어왔어요.", "순찰 한 번 부탁드려도 될까요?")
			.accept("바로 가겠습니다.", "위치 보냈습니다.")
			.ask("어떤 신고예요?", "두 건은 사냥개고, 한 건은 무서워서 끊으셨대요.")
			.report("이상 없습니다.", "감사합니다. 신고하신 분들께 문자 돌릴게요.").report("이상이 많았는데 이제 없습니다.", "보고서에 그대로 적어도 되죠?")
			.pay(24, Grade.COMMON).plan(p -> List.of(go(p), kill(p, "침식체 처치", 7, MIXED), talk("상황실에 알리기")));
		new Draft("hq_gauge", Contact.HQ, "{곳} 계측기 점검", Kind.CITY)
			.say("{곳} 계측기 수치가 들쭉날쭉해요.", "세 대만 가까이서 읽어 주시면 됩니다.")
			.accept("읽고 올게요.", "감사합니다. 근처에 사냥개가 있을 수 있어요.")
			.ask("원격으로는 안 되나요?", "되면 제가 이렇게 부탁을 안 드리죠.")
			.report("세 대 다 읽었어요.", "수치 들어왔습니다. 정상이네요.").report("한 대는 새똥이 묻어 있던데요.", "그것도 적어 둘게요. 진짜로 고장 원인 3위예요.")
			.pay(26, Grade.COMMON).plan(p -> List.of(go(p), scan(p, "계측기 읽기", 3, "ticket_post"), kill(p, "모여든 사냥개 처치", 4, DOGS), talk("상황실에 알리기")));
		new Draft("hq_road", Contact.HQ, "{곳} 통행 재개", Kind.CITY)
			.say("{곳}로 내일 아침 첫차가 지나가야 해요.", "방패 든 놈이 섞여 있어서 순찰차로는 안 되네요. 오늘 안에만 비워 주세요.")
			.accept("첫차 전에 끝내겠습니다.", "버스 회사에 그렇게 전하겠습니다.")
			.ask("버스는 우회하면 안 돼요?", "거기 사는 분들이 이십 분을 걸어야 해서요.")
			.report("버스 다녀도 됩니다.", "첫차 기사님이 경적 한 번 울리겠대요.").report("정류장은 무사해요.", "다행이다. 그거 지난달에 새로 세운 거거든요.")
			.pay(38, Grade.FINE).plan(p -> List.of(go(p), kill(p, "길 막은 침식체 처치", 9, HEAVY), talk("상황실에 알리기")));

		new Draft("mj_box", Contact.MINJAE, "{곳} 물자 회수", Kind.CITY)
			.say("또 저예요. {곳}에 상자 세 개요.", "이번엔 라면 없어요. 진짜로요.")
			.accept("상자만 챙겨 올게요.", "네! 무거우면 두 번에 나눠 드세요.")
			.ask("왜 자꾸 두고 오는 거예요?", "기사님들이 겁이 많으세요. 저도 그 자리면 뛰었을 거예요.")
			.report("세 개 다 챙겼어요.", "숫자 맞네요. 감사합니다!").report("라면 있던데요.", "어, 그건 제 게 아니에요. 드셔도 돼요.")
			.pay(24, Grade.COMMON).plan(p -> List.of(go(p), scan(p, "상자 챙기기", 3, "boxes"), kill(p, "뒤쫓아온 침식체 처치", 4, MIXED), talk("서민재에게 알리기")));
		new Draft("mj_drone", Contact.MINJAE, "{곳}에 떨어진 드론", Kind.CITY)
			.say("정찰 드론 두 대가 {곳}에서 떨어졌어요.", "부서진 건 괜찮은데 배터리가 비싸서요. 회수 좀 부탁드려요.")
			.accept("배터리만 빼 올까요?", "날개도 있으면 좋고요. 욕심이죠?")
			.ask("왜 떨어졌어요?", "떠도는 가로등이랑 부딪혔어요. 드론이 불빛을 따라가더라고요.")
			.report("두 대 다 찾았어요.", "살릴 수 있을 것 같아요. 하나는 이름도 있어요, 초코.").report("한 대는 반으로 갈라졌어요.", "초코만 아니면 돼요.", "초코네요.")
			.pay(28, Grade.COMMON).plan(p -> List.of(go(p), scan(p, "드론 줍기", 2, "drone"), kill(p, "떠도는 가로등 처치", 5, LAMPS), talk("서민재에게 알리기")));
		new Draft("mj_medicine", Contact.MINJAE, "{곳} 약 배달", Kind.CITY)
			.say("{곳}에 혼자 사시는 할머니가 혈압약이 떨어지셨대요.", "약은 근처 약국에 맡겨 놨고, 문 앞에만 두고 오시면 돼요.")
			.accept("금방 다녀올게요.", "감사해요. 초인종은 누르지 마세요. 놀라세요.")
			.ask("직접 뵙고 드리면 안 돼요?", "밖에 나오시면 위험해서요. 창문으로 보고 계실 거예요.")
			.report("문 앞에 뒀어요.", "방금 전화 왔어요. 귤 두 개 내놨는데 왜 안 가져갔냐고 하시네요.").report("창문에서 손 흔들어 주셨어요.", "그 할머니 원래 안 그러시는데. 좋으셨나 봐요.")
			.pay(26, Grade.FINE).plan(p -> List.of(go(p), kill(p, "골목 비우기", 5, DOGS), scan(p, "약 두고 오기", 1, ""), talk("서민재에게 알리기")));

		new Draft("mj_ruin", Contact.MINJAE, "돈암역 부품 구하기", station).again().after("hq_ruin")
			.say("돈암역에 한 번 더 가실 일 있으세요?", "계전기 재고가 바닥났는데 새 거는 석 달 걸린대요. 거기 있는 게 더 멀쩡해요.")
			.accept("나가는 김에 챙겨 볼게요.", "무리하지 마시고요, 문 닫히기 전에만 나오세요!")
			.ask("돈은 되는 거예요?", "나오시면 고물상 사장님이 바로 사 가세요. 현금으로요.")
			.report("무사히 나왔어요.", "다행이다. 저 시계만 보고 있었어요.").report("그 역, 갈 때마다 좀 다르던데요.", "출구가 매번 바뀐다면서요. 길치는 못 가겠네요.")
			.pay(44, Grade.FINE).plan(p -> List.of(go(p), escape(p), talk("서민재에게 알리기")));

		new Draft("mk_truck", Contact.MARKET, "새벽 배달길", Kind.ALLEY)
			.say("{곳}에서 새벽 배달 트럭이 못 들어온대요.", "배추가 오늘 안 오면 김칫집이 난리예요. 길만 좀 터 줘요.")
			.accept("배추 오게 해 드릴게요.", "역시 말이 통하네.")
			.ask("몇 마리나 있대요?", "기사 양반 말로는 백 마리래요. 반만 믿어요. 반의반만.")
			.report("트럭 들어가도 돼요.", "방금 지나갔어요. 배추가 실하네.").report("백 마리는 아니던데요.", "내 그럴 줄 알았어.")
			.pay(26, Grade.COMMON).plan(p -> List.of(go(p), kill(p, "길 막은 침식체 처치", 7, MIXED), talk("박순자 회장에게 알리기")));
		new Draft("mk_cart", Contact.MARKET, "두고 온 손수레", Kind.ALLEY)
			.say("떡집 김 씨가 {곳}에 손수레를 두고 뛰어왔대요.", "삼십 년 끌던 거라 새로 사 준대도 싫다네. 좀 찾아봐 줄래요?")
			.accept("찾아서 끌고 갈게요.", "바퀴 하나가 삐걱거려요. 그게 표시예요.")
			.ask("김 씨는 괜찮으세요?", "무릎만 까졌어요. 손수레 걱정만 하고 앉았어.")
			.report("손수레 찾았습니다.", "김 씨가 운다, 울어. 떡 한 판 뽑는대요.").report("바퀴에 기름칠도 했어요.", "그 소리 안 나면 김 씨 온 줄 모르는데. 그래도 고마워요.")
			.pay(24, Grade.COMMON).plan(p -> List.of(go(p), scan(p, "손수레 찾기", 1, "cart"), kill(p, "냄새 맡고 온 사냥개 처치", 5, DOGS), talk("박순자 회장에게 알리기")));
		new Draft("mk_lamp", Contact.MARKET, "{곳} 가로등", Kind.ALLEY)
			.say("{곳}에 또 가로등이 늘었어요.", "이제는 나도 세 봐요. 어제 여섯, 오늘 아홉.")
			.accept("여섯 개로 맞춰 놓을게요.", "그래요. 진짜는 부수지 말고.")
			.ask("진짜랑 어떻게 구분하세요?", "진짜는 벌레가 꼬여요.")
			.report("다시 여섯 개예요.", "세 봤어요. 맞네.").report("하나는 저를 따라오던데요.", "인기가 많네. 좋은 거 아니에요.")
			.pay(30, Grade.FINE).plan(p -> List.of(go(p), kill(p, "떠도는 가로등 처치", 6, LAMPS), talk("박순자 회장에게 알리기")));

		Place mall = new Place("새마루백화점", (int) Mall.MOUTH.x, Y, (int) Mall.MOUTH.z);
		new Draft("sc1", Contact.SCRAP, "문 닫은 백화점", mall).after("mj1", "hq2")
			.say("용두동에서 고물상 하는 차명길이오. 보급소 서 군이 번호를 주더군.", "새마루백화점이라고 아나. 재작년에 영업종료 현수막 걸고 그대로야. 직원들이 금고도 못 비우고 나왔어.", "들고 나오는 건 전부 자네 거요. 나는 값만 쳐 주겠소.")
			.accept("들어가 보겠습니다.", "정문으로 들어가면 셔터가 내려와. 나오는 문은 따로 찾아야 해.")
			.ask("안에는 뭐가 있나요?", "마네킹. 그리고 마네킹 아닌 거.", "불 꺼진 매장은 셔터부터 봐. 안쪽에서 민 자국이 있으면 지나가고.")
			.ask("4층까지 올라가도 됩니까?", "에스컬레이터는 멈췄어도 계단이지. 비싼 건 원래 위층에 있는 법이고.")
			.report("멀쩡히 나왔습니다.", "그게 제일 비싼 물건이야. 물건부터 봅시다.")
			.report("정말 그대로 있더군요.", "그날 점심시간이었거든. 식품관에 국밥이 그대로였다지.")
			.thanks("자주 봅시다. 값은 늘 후하게 치겠소.")
			.pay(70, Grade.RARE).plan(p -> List.of(go(p), escape(p, Mall.SITE), talk("차명길 사장에게 알리기")));

		new Draft("sc2", Contact.SCRAP, "승강기가 서는 층", mall).after("sc1").stage(2)
			.say("백화점 얘기 하나 더 합시다.", "화물 승강기가 4층에 서 있어. 배전반 세 개를 올리면 행사장에 불이 들어오는데, 그때 깨어나는 게 하나 있다고 하더군. 거기 시설과에 있던 친구 말이야.", "배전반은 지하, 2층, 4층. 다들 그놈을 지배인이라고 부르오. 그게 승강기를 붙들고 있어.")
			.accept("세 개 다 올려 보죠.", "가슴에 불이 켜질 때가 있소. 쏠 거면 그때 쏘시오.")
			.ask("승강기에 뭐가 있습니까?", "마지막 날 내리려던 짐. 송장은 내가 갖고 있소.")
			.ask("그 시설과 분은요?", "잘 있어. 계단은 절대 안 탄다더군.")
			.report("승강기 타고 내려왔습니다.", "그 소리가 여기까지 들렸소. 이 년 만에.")
			.report("다른 문으로 나왔습니다.", "살아 나온 사람한테 따질 건 없지. 승강기는 어디 안 가.")
			.thanks("송장에 적힌 건 다 맞았소. 자네 몫은 따로 떼어 놨고.")
			.pay(110, Grade.EPIC).plan(p -> List.of(go(p), escape(p, Mall.SITE), talk("차명길 사장에게 알리기")));

		new Draft("sc_mall", Contact.SCRAP, "백화점 한 바퀴", mall).again().after("sc1")
			.say("단골이 시계를 찾소. 백화점 것만 고집해.", "가는 김에 챙길 만한 거 있으면 챙겨 오시오.")
			.accept("한 바퀴 돌고 올게요.", "시간은 십이 분이야. 시계 보러 갔다가 시간을 놓치면 안 되지.")
			.ask("직접 가시지 그래요?", "무릎이 둘 다 파업 중이야.")
			.report("다녀왔습니다.", "어디 봅시다. 흠, 나쁘지 않아.").report("시계는 못 찾았어요.", "그럼 단골이 또 오겠군. 나쁘지 않아.")
			.pay(44, Grade.FINE).plan(p -> List.of(go(p), escape(p, Mall.SITE), talk("차명길 사장에게 알리기")));
		Place park = new Place("무지개동산", (int) Park.MOUTH.x, Y, (int) Park.MOUTH.z);
		new Draft("mk4", Contact.MARKET, "밤마다 나오는 폐장 방송", park).after("mk3", "sc1").stage(2)
			.say("북쪽에 무지개동산이라고 있었잖아요. 놀이공원 문 닫은 지 삼 년 됐지.", "요 며칠 밤마다 거기서 폐장 방송이 나온대요. 전기도 끊긴 데서.", "우리 조합에 거기서 솜사탕 팔던 양반이 있는데, 무서워서 짐을 못 찾으러 가요.")
			.accept("제가 가 볼게요.", "표 끊으라는 소리가 들려도 끊지 마요. 창구에 사람이 있을 리가 없으니까.")
			.ask("짐이 뭔데요?", "솜사탕 기계. 이십 년을 돌렸다는데 그걸 어떻게 버려요.")
			.ask("안은 어떻대요?", "광장 땅이 갈라졌대요. 관람차 쪽은 금이 좁은 데로 돌아가고.")
			.report("방송은 녹음이더라고요.", "그럼 그걸 누가 틀어요? 아니다, 말하지 마요. 나 오늘 혼자 자야 돼.")
			.report("기계는 못 들고 나왔어요.", "그 큰 걸 어떻게 들고 와요. 사람이 나왔으면 됐지.")
			.thanks("그 양반이 설탕은 아직 넉넉하대요. 언제 한번 들르래요.")
			.pay(84, Grade.RARE).plan(p -> List.of(go(p), escape(p, Park.SITE), talk("박순자 회장에게 알리기")));

		new Draft("hq_park", Contact.HQ, "표 받는 사람", park).after("mk4").stage(3)
			.say("무지개동산 광장 계측기가 밤 열 시마다 끝까지 올라가요. 딱 폐장 시간에요.", "안에 비상 배전반이 세 개 있어요. 다 올리면 직원 통로 문이 열리는데, 그때 광장에서 뭐가 일어서요.", "예전 직원분께 여쭤보니까 매표원 자리 쪽이래요.")
			.accept("배전반부터 올리겠습니다.", "관람차가 돌기 시작하면 광장 가운데는 비우세요.")
			.ask("어떻게 상대하면 됩니까?", "말이 달려 나올 길은 바닥에 먼저 보여요. 비켜서고 나서 쏘세요.", "관람차가 도는 동안은 등이 비어요.")
			.ask("배전반은 어디 있어요?", "관람차 기계실, 청룡열차 승강장, 동쪽 매점 골목이에요.")
			.report("광장이 조용해졌습니다.", "방금 열 시였는데 방송이 안 나왔어요. 이 시간에 퇴근하는 거 처음이에요.")
			.report("표를 한 장 받아 왔습니다.", "뒷면에 날짜가 오늘이네요. 이건 안 본 걸로 할게요.")
			.thanks("입장료는 청구하셔도 돼요. 처리해 드릴게요.")
			.pay(130, Grade.EPIC).plan(p -> List.of(go(p), escape(p, Park.SITE), talk("상황실에 알리기")));

		new Draft("sc_park", Contact.SCRAP, "놀이공원 부품", park).again().after("mk4")
			.say("회전목마 말 한 마리에 얼마 하는지 아시오. 상태 좋으면 차 한 대 값이야.", "말은 무거우니 두고, 기계실 쪽 부품이나 챙겨 오시오.")
			.accept("기계실부터 보고 올게요.", "관람차 밑으로는 다니지 마시오. 볼트가 삼 년째 안 조여졌으니까.")
			.ask("말은 정말 안 사세요?", "들고 나올 수 있으면 사지. 자네 말고 말한테 하는 얘기요.")
			.report("부품 챙겨 왔습니다.", "베어링이 살아 있네. 이런 건 이제 안 나와.").report("말이 쳐다보던데요.", "그럼 그 말은 안 사겠소.")
			.pay(50, Grade.FINE).plan(p -> List.of(go(p), escape(p, Park.SITE), talk("차명길 사장에게 알리기")));
		Place tunnel = new Place("갈마재터널", (int) Tunnel.MOUTH.x, Y, (int) Tunnel.MOUTH.z);
		new Draft("hq_tunnel", Contact.HQ, "1,240미터", tunnel).after("sc1")
			.say("동쪽 끝 갈마재터널 아시죠. 천장이 내려앉고 나서 이 년째 막혀 있어요.", "그런데 어젯밤 안쪽 비상전화가 울렸어요. 받으니까 바람 소리만 나고요.", "들어가서 전화기 상태만 보고 나와 주세요. 입구 철망 옆으로 사람 하나는 지나가요.")
			.accept("다녀오겠습니다.", "가운데쯤 길이 꺼져 있어요. 남쪽 차로만 남았으니까 벽에 붙어서 걸으세요.")
			.ask("차는 왜 그대로 있어요?", "그날 다들 걸어서 나왔거든요. 지금도 견인차를 못 넣어요.")
			.ask("나오는 길은요?", "옆에 피난통로가 나란히 있어요. 초록색 표지판만 따라가세요.")
			.report("전화기는 선이 끊겨 있던데요.", "그러면 어제는 누가 건 거예요. 아니다, 보고서에는 바람이라고 쓸게요.")
			.report("아래에 동굴이 있습니다.", "도면에는 없는데. 도면을 고치는 게 빠르겠네요.")
			.pay(80, Grade.RARE).plan(p -> List.of(go(p), escape(p, Tunnel.SITE), talk("정하윤에게 알리기")));

		new Draft("sc_tunnel", Contact.SCRAP, "터널에 남은 짐", tunnel).again().after("hq_tunnel")
			.say("갈마재에 탑차가 두 대 서 있다며. 문이 열린 쪽은 벌써 털렸을 거고.", "안쪽 것은 아직일 거요. 거기까지 간 사람이 몇 없으니까.")
			.accept("안쪽까지 가 보죠.", "배전반 셋을 올리면 환기탑 승강기가 움직이오. 짐 들고 걸어 나올 생각은 마시오.")
			.ask("차를 통째로 끌고 오면요?", "그럴 수 있으면 자네가 고물상을 해야지.")
			.report("챙길 만한 건 챙겼습니다.", "산바람 쐬고 온 얼굴이군. 어디 봅시다.").report("동굴 쪽은 깊던데요.", "깊은 데 것은 값을 더 치지. 젖은 것만 빼고.")
			.pay(48, Grade.FINE).plan(p -> List.of(go(p), escape(p, Tunnel.SITE), talk("차명길 사장에게 알리기")));
		Place corner = new Place("산지 아래 길모퉁이", (int) Sky.MOUTH.x, Y, (int) Sky.MOUTH.z);
		new Draft("hq_sky", Contact.HQ, "지도에서 빠진 네거리", corner).after("hq5", "hq_tunnel").stage(Sky.STAGE)
			.say("오래된 지도랑 지금 지도를 겹쳐 봤어요. 북서쪽에 네거리 하나가 비어요.", "없어진 게 아니라 올라가 있더라고요. 산 위로 백오십 미터.", "그날부터 도시에 열린 균열이 전부 거기로 이어져요. 이제 가 볼 때가 된 것 같아요.")
			.accept("올라가 보겠습니다.", "산지 아래 길모퉁이에 석판이 하나 떠 있어요. 위에 서 계시면 알아서 올라가요.", "떨어져도 교차로가 다시 끌어당긴대요. 그래도 아프긴 해요.")
			.ask("거기 뭐가 있어요?", "저희는 군주라고 적어 놨어요. 이름을 붙이면 좀 덜 무서울 줄 알았거든요.")
			.ask("어떻게 상대하죠?", "갑옷에는 잘 안 들어가요. 바닥에 빛을 그을 때 가슴이 열리니까 그때 앞에서 쏘세요.", "날개를 접으면 곧 내려와요. 바닥에 표시된 길에서 비키시고요.")
			.report("군주가 쓰러졌습니다.", "계측기가 전부 조용해졌어요. 이 년 만에 처음이에요.", "저 잠깐만 밖에 나갔다 올게요. 하늘 좀 보려고요.")
			.report("네거리는 아직 떠 있던데요.", "도로과에서 내릴 방법을 찾아보겠대요. 신호등부터 꺼 달라고 했어요.")
			.thanks("고생하셨어요. 진심으로요.", "내일도 순찰 일정은 있어요. 그래도 내일은 늦게 오셔도 돼요.")
			.pay(300, Grade.LEGEND).plan(p -> List.of(go(p), escape(p, Sky.SITE), talk("정하윤에게 알리기")));

		new Draft("hq_sky2", Contact.HQ, "다시 내려온 그림자", corner).again().after("hq_sky")
			.say("교차로 위에 그림자가 또 생겼어요. 모양이 그때랑 같아요.", "한 번 이긴 분한테 또 부탁드려서 죄송해요.")
			.accept("다녀올게요.", "이번에는 도시락도 챙기세요. 위에는 편의점이 없어요.")
			.ask("왜 자꾸 돌아와요?", "틈이 다 닫힌 게 아니라서요. 매번 조금씩 작아지고는 있어요.")
			.report("정리했습니다.", "틈이 지난번보다 사십 센티 줄었어요. 자로 잰 건 아니고요.").report("전망은 좋던데요.", "사진 찍으셨으면 보내 주세요. 벽에 붙일게요.")
			.pay(120, Grade.EPIC).plan(p -> List.of(go(p), escape(p, Sky.SITE), talk("정하윤에게 알리기")));
		new Draft("sc_copper", Contact.SCRAP, "{곳} 구리선", Kind.CITY)
			.say("{곳} 공사장에 구리선 묶음이 세 개 남았소.", "현장 소장하고는 얘기가 끝났고, 남은 건 거기 죽치고 있는 놈들이야.")
			.accept("묶음만 들고 오면 되죠?", "그래. 무게 속일 생각은 말고. 나는 들어만 봐도 알아.")
			.ask("구리가 그렇게 비싸요?", "자네 총 안에도 들었어. 반 근쯤.")
			.report("세 묶음 다 있습니다.", "저울이 그렇다는군. 내 손도 그렇고.").report("무거워서 혼났습니다.", "비싼 건 원래 무거워.")
			.pay(28, Grade.COMMON).plan(p -> List.of(go(p), kill(p, "공사장 비우기", 6, MIXED), scan(p, "구리선 챙기기", 3, "pallet"), talk("차명길 사장에게 알리기")));
		new Draft("sc_core", Contact.SCRAP, "{곳} 깨진 핵", Kind.PLANT)
			.say("방패 든 놈들 등에 박힌 거 있지. 깨진 것도 사는 사람이 있소.", "{곳}에 몇 마리 모여 있다는군.")
			.accept("깨뜨려서 가져오겠습니다.", "살살 깨뜨려. 조각이 크면 더 쳐 주지.")
			.ask("누가 그런 걸 사요?", "손님 얘기는 안 하는 게 내 장사 밑천이야.")
			.report("핵 조각입니다.", "아직 따뜻하군. 장갑 끼고 만지길 잘했어.").report("조각이 좀 작습니다.", "작은 건 작은 대로 임자가 있소.")
			.pay(42, Grade.FINE).plan(p -> List.of(go(p), kill(p, "침식체 처치", 9, HEAVY), talk("차명길 사장에게 알리기")));

		new Draft("rv_round", Contact.RIVER, "{곳} 강변 순찰", Kind.RIVERSIDE)
			.say("{곳} 쪽 강변도로에 또 올라왔습니다.", "저희 인원이 다리 쪽에 묶여 있어서요. 부탁 좀 드립니다.")
			.accept("제가 보겠습니다.", "고맙습니다. 둔치로는 못 내려가게만 해 주세요.")
			.ask("물에서 올라오는 건가요?", "그건 아닌 것 같습니다. 물은 싫어하더라고요. 비 오는 날은 조용해요.")
			.report("강변 정리했습니다.", "확인했습니다. 산책하시는 분들 다시 들여보내겠습니다.").report("야경이 좋던데요.", "그 맛에 이 일 합니다.")
			.pay(28, Grade.COMMON).plan(p -> List.of(go(p), kill(p, "강변 침식체 처치", 8, MIXED), talk("오경수 반장에게 알리기")));
		new Draft("rv_buoy", Contact.RIVER, "{곳} 구명함 점검", Kind.RIVERSIDE)
			.say("{곳} 근처 구명함 세 개를 점검해야 하는데 접근이 안 됩니다.", "장마 전에는 꼭 봐 둬야 하거든요.")
			.accept("하나씩 열어 볼게요.", "튜브랑 줄만 들어 있으면 됩니다.")
			.ask("없으면 어떡하죠?", "적어만 주세요. 가끔 튜브를 가져가시는 분이 계십니다. 여름에요.")
			.report("세 개 다 들어 있어요.", "다행입니다. 작년엔 두 개가 비어 있었어요.").report("한 군데에 고양이가 살아요.", "압니다. 그 녀석이 저희 막내예요.")
			.pay(28, Grade.COMMON).plan(p -> List.of(go(p), scan(p, "구명함 점검", 3, "ticket_post"), kill(p, "다가온 침식체 처치", 5, MIXED), talk("오경수 반장에게 알리기")));
		new Draft("rv_wall", Contact.RIVER, "{곳} 큰 놈", Kind.RIVERSIDE)
			.say("{곳}에 방패 든 놈이 또 섰습니다.", "이번엔 졸개도 데리고 왔네요.")
			.accept("제가 상대하겠습니다.", "등 뒤가 답입니다. 아시죠?")
			.ask("왜 자꾸 거기 서 있을까요?", "다리를 건너고 싶은가 봅니다. 통행료는 못 받았습니다.")
			.report("쓰러뜨렸습니다.", "소리가 여기까지 들렸습니다. 수고하셨어요.").report("다리는 무사합니다.", "안전 점검은 구청이 하겠지만, 그 말이 더 믿음이 가네요.")
			.pay(40, Grade.FINE).plan(p -> List.of(go(p), kill(p, "강변 침식체 처치", 9, HEAVY), talk("오경수 반장에게 알리기")));
	}

	private static Place named(String name, int i, int j) {
		Place p = Places.junction(i, j);
		return new Place(name, p.x(), p.y(), p.z());
	}

	private static Goal.Spot spot(Place p) {
		return new Goal.Spot(p.x() + 0.5, p.y(), p.z() + 0.5);
	}

	private static Goal escape(Place p) {
		return escape(p, Ruin.SITE);
	}

	private static Goal escape(Place p, Site s) {
		return new Goal(Goal.Type.RUIN, s.ko() + "에서 살아 나오기", List.of(spot(p)), 1, List.of(), s.id());
	}

	private static Goal go(Place p) {
		return new Goal(Goal.Type.GO, p.name() + (endsClosed(p.name()) ? "으로 이동" : "로 이동"), List.of(spot(p)), 1, List.of());
	}

	/** '으로' 를 붙여야 하는 이름인가. 받침이 없거나 ㄹ 받침이면 '로'. */
	static boolean endsClosed(String s) {
		char c = s.charAt(s.length() - 1);
		int last = c < '가' || c > '힣' ? 0 : (c - '가') % 28;
		return last != 0 && last != 8;
	}

	private static Goal kill(Place p, String text, int count, String[] mobs) {
		return new Goal(Goal.Type.KILL, text, List.of(spot(p)), count, List.of(mobs));
	}

	private static Goal scan(Place p, String text, int n, String look) {
		List<Goal.Spot> at = Places.along(p.x(), p.z(), n).stream().map(a -> new Goal.Spot(a[0], p.y(), a[1])).toList();
		return new Goal(Goal.Type.SCAN, text, at, at.size(), List.of(), look);
	}

	private static Goal talk(String text) {
		return new Goal(Goal.Type.TALK, text, List.of(), 1, List.of());
	}

	/** 대본을 순서대로 적어 내려가기 위한 도구. plan 으로 끝맺는다. */
	private static final class Draft {
		private final String id, title;
		private final Contact from;
		private final Kind kind;
		private final Place fixed;
		private List<String> after = List.of(), lines, accepted, thanks = List.of();
		private String accept;
		private final List<Chapter.Talk> questions = new ArrayList<>(), reports = new ArrayList<>();
		private int stage = 1, shards;
		private boolean errand;
		private Grade crate;

		Draft(String id, Contact from, String title, Place fixed) {
			this(id, from, title, null, fixed);
		}

		Draft(String id, Contact from, String title, Kind kind) {
			this(id, from, title, kind, null);
		}

		private Draft(String id, Contact from, String title, Kind kind, Place fixed) {
			this.id = id;
			this.from = from;
			this.title = title;
			this.kind = kind;
			this.fixed = fixed;
			errand = kind != null;
		}

		/** 늘 같은 곳이지만 되풀이해서 온다. */
		Draft again() {
			errand = true;
			return this;
		}

		Draft after(String... ids) {
			after = List.of(ids);
			return this;
		}

		Draft stage(int n) {
			stage = n;
			return this;
		}

		Draft say(String... t) {
			lines = List.of(t);
			return this;
		}

		Draft accept(String me, String... them) {
			accept = me;
			accepted = List.of(them);
			return this;
		}

		Draft ask(String me, String... them) {
			questions.add(new Chapter.Talk(me, List.of(them)));
			return this;
		}

		Draft report(String me, String... them) {
			reports.add(new Chapter.Talk(me, List.of(them)));
			return this;
		}

		Draft thanks(String... t) {
			thanks = List.of(t);
			return this;
		}

		Draft pay(int shards, Grade crate) {
			this.shards = shards;
			this.crate = crate;
			return this;
		}

		void plan(Function<Place, List<Goal>> plan) {
			ALL.put(id, new Chapter(id, from, after, stage, errand, lines, accept, accepted, List.copyOf(questions), List.copyOf(reports), thanks, title, plan, kind, fixed, shards, crate));
		}
	}

	private Script() {
	}
}
