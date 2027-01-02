package kr.rift.client;

import kr.rift.client.hud.Alerts;
import kr.rift.client.hud.Finds;
import kr.rift.combat.Skill;
import kr.rift.craft.Bench;
import kr.rift.craft.Mat;
import kr.rift.gear.Loadout;
import kr.rift.gear.Stats;
import kr.rift.grow.Growth;
import kr.rift.grow.Training;
import kr.rift.net.Packets;
import kr.rift.quest.Journal;
import kr.rift.ride.Purse;
import kr.rift.ride.Ride;

/** 서버가 보내 준 전투 상태와, 화면 연출에만 쓰는 값. */
public final class ClientState {
	public static Packets.State now = new Packets.State(100, 0, 24, 96, 0, 0, new int[Skill.values().length], 0, 0, 0, 1, 0);
	public static Loadout kit = new Loadout();
	public static Stats stats = Stats.NONE;
	public static Journal mail = new Journal();
	/** 조준선 벌어짐, 명중 표시(남은 틱), 처치 여부, 반동(도). */
	public static float spread, recoil;
	/** 조준경을 눈에 댄 정도 (0~1). */
	public static float scope;
	public static int hitMark;
	/** 맞은 종류: 음수 처치, 1 명중, 2 약점, 3 막힘, 4 치명타. */
	public static int hitKind;
	public static Purse purse = new Purse();
	/** 제작 재료와 설계도. */
	public static Bench bench = new Bench();
	/** 화면 아래 한 줄 알림과 남은 틱. */
	/** 배달 주문판과 지금 나르는 짐. */
	public static kr.rift.parcel.Route route = new kr.rift.parcel.Route();
	public static String tip = "";
	public static int tipLeft;
	/** 거리에서 들은 말과 남은 틱. */
	public static Packets.Say said = new Packets.Say("", "", -1);
	public static int saidLeft;
	/** 레벨이 올랐다는 알림이 남은 틱. */
	public static int levelled;
	/** 폐역 안의 상황. */
	public static Packets.Raid raid = new Packets.Raid(false, 0, 0, 0, 0, false, 0, 0, 0, 0, "");
	/** 마지막으로 들어갔던 곳의 번호. 나온 뒤의 화면에도 이름을 적는다. */
	public static int place;

	public static kr.rift.world.Site site() {
		return kr.rift.world.Site.all().get(place);
	}

	/** 나왔을 때의 결과. 화면에 띄울 수 있을 때까지 들고 있는다. */
	public static Packets.Outcome outcome;
	/** 파티원(나 포함), 나에게 온 요청, 거래 판, 장터. */
	public static java.util.List<Packets.Mate> crew = java.util.List.of();
	public static Packets.Asked asked = new Packets.Asked(-1, "");
	public static Packets.Table table = Packets.Table.NONE;
	public static java.util.List<kr.rift.social.Bazaar.Stall> stalls = java.util.List.of();

	/** 가 본 지하철역. */
	public static kr.rift.home.Den den = new kr.rift.home.Den();
	public static java.util.Set<Integer> stations = java.util.Set.of();
	/** 지도에서 정한 목적지. 없으면 null. */
	public static kr.rift.quest.Goal.Spot pin;

	public static void clearSocial() {
		pin = null;
		crew = java.util.List.of();
		stalls = java.util.List.of();
		asked = new Packets.Asked(-1, "");
		table = Packets.Table.NONE;
	}

	/** 도시 침식 경보의 지금. */
	public static Packets.Alarm alarm = Packets.Alarm.NONE;
	public static Packets.Hunt hunt = Packets.Hunt.NONE;

	/** 피격 때 화면 가장자리 붉기. */
	public static float hurt;

	/** 서버가 보낸 장비를 받는다. 늘어난 파편은 알림에 띄운다. */
	public static void kit(Loadout l, boolean first) {
		if (!first && l.shards > kit.shards) {
			Finds.shards(l.shards - kit.shards);
		}
		kit = l;
		stats = l.stats(Training.mine);
	}

	/** 레벨이 오르면 화면 가운데 위에 알린다. */
	/** 나의 도감. */
	public static kr.rift.codex.Notebook notes = new kr.rift.codex.Notebook();
	/** 이번 주 기록과 그것을 받은 때(벽시계 밀리초). */
	public static kr.rift.week.Sheet week = kr.rift.week.Sheet.EMPTY;
	public static long weekAt;

	public static void grown(Growth g) {
		Training.mine = g;
		stats = kit.stats(g);
	}

	public static void bench(Bench b, boolean first) {
		for (Mat m : Mat.values()) {
			if (!first && b.count(m) > bench.count(m)) {
				Finds.mat(m, b.count(m) - bench.count(m));
			}
		}
		bench = b;
	}

	private static final int TIP = 70, READ = 35;
	private static boolean news;
	/** 읽기 전에 다른 안내에 덮인 소식. 그 안내가 끝나면 다시 보인다. */
	private static final java.util.ArrayDeque<String> missed = new java.util.ArrayDeque<>();

	public static void tip(String text, boolean keep) {
		if (news && tipLeft > TIP - READ && !tip.equals(text) && missed.size() < 3 && !missed.contains(tip)) {
			missed.add(tip);
		}
		missed.remove(text);
		tip = text;
		news = keep;
		tipLeft = TIP;
	}

	/** 새 탈것이 생기면 부르는 법을 알린다. */
	public static void purse(Purse p, boolean first) {
		if (!first && p.rides.size() > purse.rides.size()) {
			Ride r = p.rides.stream().filter(o -> !purse.rides.contains(o)).findFirst().orElse(p.last);
			tip(r.ko + (r == Ride.SEDAN ? "이" : "가") + " 생겼습니다 · " + (r.boat() ? "물가에서 " : "") + Keys.RIDE.getTranslatedKeyMessage().getString().toUpperCase() + " 키로 부르기", true);
		}
		if (!first && p.money > purse.money) {
			Finds.money(p.money - purse.money);
		}
		purse = p;
	}

	static void tick() {
		tipLeft = Math.max(0, tipLeft - 1);
		if (tipLeft == 0 && !missed.isEmpty()) {
			tip(missed.poll(), true);
		}
		saidLeft = Math.max(0, saidLeft - 1);
		levelled = Math.max(0, levelled - 1);
		if (route.now != null && route.loaded) {
			route.left--;      // 서버가 5초마다 다시 맞춰 준다
		}
		Finds.tick();
		Alerts.tick();
		spread *= 0.72F;
		hurt *= 0.86F;
		hitMark = Math.max(0, hitMark - 1);
	}

	private ClientState() {
	}
}
