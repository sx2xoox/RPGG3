package kr.rift.street;

import java.util.ArrayList;
import java.util.List;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
import kr.rift.world.Zones;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

/** 말을 걸면 돌아오는 대답. */
public final class Talk {
	public static final String[] NAMES = {"정하윤", "차명길", "서민재", "오경수", "모자 쓴 청년", "직장인", "직장인", "학생", "시장 상인", "배달 기사", "동네 주민"};

	/** 시민 여섯의 낮 인사. 차례는 사람 번호에서 5를 뺀 값. */
	private static final String[][] DAY = {
		{"회의가 세 시인데 지금 두 시 오십팔 분이에요.", "커피가 식기 전에 도착하는 게 오늘 목표예요.", "재난 문자 오면 재택인 줄 알았는데 아니더라고요.", "그 총 진짜예요? 사진은 안 찍을게요."},
		{"택시 잡는 것보다 걷는 게 빠르네요.", "힐 신은 날은 꼭 뛸 일이 생겨요.", "요즘은 지도 앱에 피해 갈 길이 같이 떠서 편해요.", "저기 횡단보도는 신호가 짧으니까 조심하세요."},
		{"침식 경보 떠도 모의고사는 본대요.", "그 칼 무거워요?", "학원 차가 안 와서 걸어가는 중이에요.", "저희 반에 대응팀 들어가겠다는 애가 넷이에요."},
		{"대파가 좋아요. 한 단 가져가요.", "비닐봉지는 백 원인데 그냥 줄게.", "다리 튼튼할 때 많이 걸어 둬요.", "시장은 아침에 와야 싸요. 저녁엔 내가 피곤해서 비싸."},
		{"죄송해요, 지금 삼 분 늦었어요.", "이 동네는 번지수가 뒤죽박죽이에요.", "엘리베이터 있는 집이 제일 고마워요.", "헬멧은 꼭 쓰세요. 저 이거 덕분에 살았어요."},
		{"비 온다길래 들고 나왔더니 해가 나네.", "저 은행나무가 나보다 오래 살았어.", "자네 같은 사람 있으니 산책을 나오지.", "약국은 이 길 말고 다음 길이 가까워."}};
	private static final String[][] NIGHT = {
		{"막차 몇 시까지인지 아세요?", "야근하고 나왔더니 길이 조용하네요."}, {"이 시간엔 밝은 길로만 다녀요.", "집까지 네 정거장 남았어요."}, {"엄마가 데리러 온댔는데 전화를 안 받아요.", "독서실이 열 시에 닫아요."},
		{"남은 거 떨이로 줄까?", "문 닫고 들어가는 길이에요."}, {"밤에는 야식이 제일 많아요.", "가로등 아래는 꼭 한 번 더 봐요. 진짜인지."}, {"잠이 안 와서 한 바퀴 도는 중이야.", "밤공기가 차네. 일찍 들어가게."}};

	static void say(ServerPlayer p, String who, String text) {
		if (ServerPlayNetworking.canSend(p, Packets.Say.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Say(who, text, -1));
		}
	}

	static void start(Person who, ServerPlayer p) {
		if (who.cast != null) {
			meet(who.cast, p);
			return;
		}
		int k = who.kind() - Person.CITIZEN;
		List<String> can = new ArrayList<>(List.of((Street.night(p.level()) ? NIGHT : DAY)[k]));
		Zones.Zone z = Zones.at(who.getX(), who.getZ());
		if (k == 0 && z == Zones.Zone.DOWNTOWN) {
			can.add("점심시간이라 어디든 줄이에요.");
		} else if (k == 5 && z == Zones.Zone.APT) {
			can.add("관리사무소에서 화단을 또 갈아엎는다네.");
		}
		// 같은 사람은 같은 말을 되풀이하지 않고 차례로 꺼낸다
		say(p, NAMES[who.kind()], can.get(Math.floorMod(who.getId() + who.said++, can.size())));
	}

	private static void meet(Cast c, ServerPlayer p) {
		boolean open = Contracts.meet(p, c.contact);
		String text = switch (c) {
			case HAYUN -> open ? "직접 오셨네요. 이야기한 건 메신저에 남아 있어요." : "지금은 조용해요. 무슨 일 생기면 바로 연락드릴게요.";
			case MINJAE -> open ? "어, 진짜로 오셨네요. 부탁드린 거 여기 적어 놨어요." : "트럭 시동이 안 걸려서 보고 있었어요. 급한 건 아니에요.";
			case PARK -> open ? "왔어요? 거기 서서 읽어요, 다리 아프게 들어오지 말고." : "오늘은 부탁할 게 없네. 이거 하나 먹고 가요.";
			case OH -> open ? "오셨습니까. 말씀드린 건 그대로입니다." : "강은 조용합니다. 이런 날이 좋은 날이죠.";
			case CHA -> open ? "왔나. 물건 얘기는 글로 하지. 듣는 귀가 많아." : "팔 물건 없으면 구경만 하고 가. 구경은 공짜야.";
			case ERRAND -> open ? "저는 말만 전해요. 누가 보냈는지는 저도 몰라요." : "사람 잘못 보신 것 같은데요.";
		};
		if (ServerPlayNetworking.canSend(p, Packets.Say.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Say(c.ko(), text, open ? c.contact.ordinal() : -1));
		}
	}

	private Talk() {
	}
}
