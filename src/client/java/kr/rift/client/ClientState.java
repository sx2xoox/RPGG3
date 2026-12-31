package kr.rift.client;

import kr.rift.client.hud.Alerts;
import kr.rift.client.hud.Finds;
import kr.rift.combat.Skill;
import kr.rift.gear.Loadout;
import kr.rift.gear.Stats;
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
	public static int hitMark;
	/** 맞은 종류: 음수 처치, 1 명중, 2 약점, 3 막힘, 4 치명타. */
	public static int hitKind;
	public static Purse purse = new Purse();
	/** 화면 아래 한 줄 알림과 남은 틱. */
	public static String tip = "";
	public static int tipLeft;
	/** 폐역 안의 상황. */
	public static Packets.Raid raid = new Packets.Raid(false, 0, 0, false, 0, 0, 0, 0, "");
	/** 나왔을 때의 결과. 화면에 띄울 수 있을 때까지 들고 있는다. */
	public static Packets.Outcome outcome;
	/** 피격 때 화면 가장자리 붉기. */
	public static float hurt;

	/** 서버가 보낸 장비를 받는다. 늘어난 파편은 알림에 띄운다. */
	public static void kit(Loadout l, boolean first) {
		if (!first && l.shards > kit.shards) {
			Finds.shards(l.shards - kit.shards);
		}
		kit = l;
		stats = l.stats();
	}

	public static void tip(String text) {
		tip = text;
		tipLeft = 70;
	}

	/** 새 탈것이 생기면 부르는 법을 알린다. */
	public static void purse(Purse p, boolean first) {
		if (!first && p.rides.size() > purse.rides.size()) {
			tip(p.last.ko + (p.last == Ride.SEDAN ? "이" : "가") + " 생겼습니다 · " + Keys.RIDE.getTranslatedKeyMessage().getString().toUpperCase() + " 키로 부르기");
		}
		if (!first && p.money > purse.money) {
			Finds.money(p.money - purse.money);
		}
		purse = p;
	}

	static void tick() {
		tipLeft = Math.max(0, tipLeft - 1);
		Finds.tick();
		Alerts.tick();
		spread *= 0.72F;
		hurt *= 0.86F;
		hitMark = Math.max(0, hitMark - 1);
	}

	private ClientState() {
	}
}
