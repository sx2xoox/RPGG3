package kr.rift.client;

import kr.rift.combat.Skill;
import kr.rift.net.Packets;

/** 서버가 보내 준 전투 상태와, 화면 연출에만 쓰는 값. */
public final class ClientState {
	public static Packets.State now = new Packets.State(100, 0, 24, 96, 0, 0, new int[Skill.values().length], 0, 0, 0);
	/** 조준선 벌어짐, 명중 표시(남은 틱), 처치 여부, 반동(도). */
	public static float spread, recoil;
	public static int hitMark;
	/** 맞은 종류: 음수 처치, 1 명중, 2 약점, 3 막힘. */
	public static int hitKind;
	/** 피격 때 화면 가장자리 붉기. */
	public static float hurt;

	static void tick() {
		spread *= 0.72F;
		hurt *= 0.86F;
		hitMark = Math.max(0, hitMark - 1);
	}

	private ClientState() {
	}
}
