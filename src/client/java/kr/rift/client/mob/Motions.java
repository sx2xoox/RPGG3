package kr.rift.client.mob;

import kr.rift.client.mob.RiftMobRenderer.State;
import kr.rift.mob.Bulwark;
import kr.rift.mob.Colossus;
import kr.rift.mob.Crawler;
import kr.rift.mob.Dozer;
import kr.rift.mob.Dynamo;
import kr.rift.mob.Alpha;
import kr.rift.mob.Archon;
import kr.rift.mob.Boss;
import kr.rift.mob.Golem;
import kr.rift.mob.Hound;
import kr.rift.mob.Jelly;
import kr.rift.mob.Lamppost;
import kr.rift.mob.LastTrain;
import kr.rift.mob.Manager;
import kr.rift.mob.Wreck;
import kr.rift.mob.RiftMob;
import kr.rift.mob.Sentinel;
import kr.rift.mob.Teller;
import kr.rift.mob.Titan;
import net.minecraft.util.Mth;

/**
 * 몬스터의 움직임. 공격은 모두 '천천히 끌어모으기 → 한순간에 치기 → 늘어지기' 로 그린다.
 * 판정이 나는 틱은 서버 쪽 상수를 그대로 써서 그림과 어긋나지 않는다.
 */
public final class Motions {
	/** a 에서 b 까지 부드럽게 0→1. */
	private static float ease(float t, float a, float b) {
		float x = Math.clamp((t - a) / (b - a), 0F, 1F);
		return x * x * (3 - 2 * x);
	}

	/** 준비 자세의 세기: hit 직전까지 차오르고 hit 에서 사라진다. */
	private static float windup(float t, float hit) {
		return ease(t, 0, hit - 4) * (1 - ease(t, hit - 3, hit));
	}

	/** 치는 자세의 세기: hit 에서 꽂히고 end 까지 풀린다. */
	private static float blow(float t, float hit, float end) {
		return ease(t, hit - 3, hit) * (1 - ease(t, hit + 6, end));
	}

	private static float sin(float a) {
		return Mth.sin(a);
	}

	public static void hound(Rig.Pose p, State s) {
		float g = s.step * 0.75F, w = s.pace, breath = sin(s.age * 0.13F);
		// 네 발 교차 걸음. 앞다리와 반대쪽 뒷다리가 함께 나간다
		for (int i = 0; i < 2; i++) {
			String n = i == 0 ? "r" : "l";
			float a = g + i * Mth.PI, b = a + Mth.PI * 0.9F;
			p.turn("fu_" + n, sin(a) * 34 * w, 0, 0).turn("fl_" + n, Math.max(0, sin(a + 1.2F)) * -38 * w, 0, 0).turn("fp_" + n, Math.max(0, sin(a + 1.2F)) * -20 * w, 0, 0);
			p.turn("hu_" + n, sin(b) * 32 * w, 0, 0).turn("hl_" + n, Math.max(0, sin(b + 1)) * 26 * w, 0, 0).turn("hp_" + n, Math.max(0, sin(b + 1)) * -30 * w, 0, 0);
		}
		p.move("body", 0, Math.abs(sin(g)) * 1.6F * w + breath * 0.15F, 0).turn("body", sin(g * 2) * 2.5F * w, 0, 0).turn("chest", breath * 0.8F, sin(g) * 4 * w, 0);
		p.turn("neck", breath, -s.look * 0.45F, 0).turn("head", -s.pitch * 0.6F, -s.look * 0.45F, 0);
		for (int i = 0; i < 5; i++) {
			p.turn("t" + i, 2 * breath, sin(s.age * 0.11F - i * 0.6F) * (5 + 6 * w), 0);
		}
		float t = s.at;
		if (s.action == RiftMob.WINDUP) {
			float k = ease(t, 0, 9);
			// 몸을 낮추고 뒤로 당긴다. 턱이 벌어진다
			p.move("body", 0, -4.6F * k, 3.4F * k).turn("body", -9 * k, 0, 0).turn("neck", 16 * k, 0, 0).turn("jaw", -20 * k, 0, 0);
			for (String n : new String[] {"r", "l"}) {
				p.turn("fu_" + n, 38 * k, 0, 0).turn("fl_" + n, -26 * k, 0, 0).turn("hu_" + n, 26 * k, 0, 0).turn("hl_" + n, -14 * k, 0, 0).turn("hp_" + n, -12 * k, 0, 0);
			}
			for (int i = 0; i < 5; i++) {
				p.turn("t" + i, 9 * k, 0, 0);
			}
			p.move("body", sin(s.age * 2.4F) * 0.25F * k, 0, 0);
		} else if (s.action == RiftMob.STRIKE) {
			float k = ease(t, 0, 3), bite = ease(t, 6, 9);
			p.turn("body", 12 * k - 16 * bite, 0, 0).turn("neck", 14 * k, 0, 0).turn("jaw", -34 * k + 34 * bite, 0, 0);
			for (String n : new String[] {"r", "l"}) {
				p.turn("fu_" + n, 62 * k, 0, 0).turn("fl_" + n, 24 * k, 0, 0).turn("hu_" + n, -46 * k, 0, 0).turn("hl_" + n, -18 * k, 0, 0);
			}
		} else if (s.action == RiftMob.RECOVER) {
			float k = 1 - ease(t, 4, Hound.STAGGER);
			p.move("body", 0, -2.6F * k, 0).turn("body", -6 * k, 0, 4 * k).turn("neck", -14 * k, sin(t * 0.9F) * 12 * k, 0);
			for (String n : new String[] {"r", "l"}) {
				p.turn("fu_" + n, 26 * k, 0, 0).turn("fl_" + n, -14 * k, 0, 0);
			}
		}
	}

	public static void sentinel(Rig.Pose p, State s) {
		float bob = sin(s.age * 0.08F);
		p.move("root", 0, 1.5F + bob * 1.4F, 0).turn("pole", sin(s.age * 0.05F) * 2.5F, 0, sin(s.age * 0.067F) * 2.5F).turn("arm", 0, sin(s.age * 0.04F) * 7, 0).turn("core", -s.pitch, 0, 0);
		float open = 0, squeeze = 0, kick = 0;
		if (s.action == RiftMob.WINDUP) {
			open = ease(s.at, 0, Sentinel.LOCK);
			squeeze = ease(s.at, Sentinel.LOCK, Sentinel.CHARGE);
		} else if (s.action == RiftMob.RECOVER) {
			kick = 1 - ease(s.at, 0, 9);
			open = -0.7F * (1 - ease(s.at, 12, Sentinel.COOL));      // 식는 동안 꽃잎이 처진다
		}
		p.turn("gem", 0, 0, s.age * 2 + (open > 0 ? s.at * s.at * 0.5F : 0)).move("gem", 0, 0, 2 * open - 4 * squeeze + 5 * kick).move("core", 0, 0, 3 * kick).turn("root", -14 * kick, 0, 0);
		for (int i = 0; i < 8; i++) {
			float a = i * Mth.HALF_PI / 2, k = 34 * open - 58 * squeeze * Math.max(0, open);
			p.turn("petal" + i, Mth.cos(a) * k, sin(a) * k, 0);
			// 돌조각은 핵 둘레를 떠돌다가 힘을 모을 때 바짝 끌려온다
			float d = Mth.TWO_PI * i / 8, r = sin(s.age * 0.06F + i) * 1.1F - 3 * Math.max(0, open) + 5 * kick;
			p.move("shard" + i, Mth.cos(d) * r, sin(d) * r, sin(s.age * 0.05F + i * 2) * 1.2F).turn("shard" + i, sin(s.age * 0.03F + i) * 14, s.age * (i % 2 == 0 ? 0.6F : -0.5F), 0);
		}
		for (int i = 0; i < 6; i++) {
			float a = s.age * 0.05F + i * 1.05F;
			p.move("mote" + i, Mth.cos(a) * 5, sin(a * 1.3F) * 5, sin(a) * 5).turn("mote" + i, s.age * 3, s.age * 2, 0);
		}
	}

	/** 두 발로 걷는 거구의 걸음. 디딜 때마다 몸이 가라앉고 좌우로 실린다. */
	private static void stomp(Rig.Pose p, float g, float w, float leg, float drop) {
		for (int i = 0; i < 2; i++) {
			String n = i == 0 ? "r" : "l";
			float a = g + i * Mth.PI;
			p.turn("lu_" + n, sin(a) * leg * w, 0, 0).turn("ll_" + n, -Math.max(0, sin(a + 1.3F)) * leg * 1.15F * w, 0, 0).turn("au_" + n, -sin(a) * leg * 0.55F * w, 0, 0);
		}
		p.move("hips", 0, -Math.abs(Mth.cos(g)) * drop * w, 0).turn("hips", 0, sin(g) * 5 * w, sin(g) * 3 * w).turn("torso", 3 * w, -sin(g) * 9 * w, 0);
	}

	public static void bulwark(Rig.Pose p, State s) {
		float breath = sin(s.age * 0.07F);
		stomp(p, s.step * 0.5F, s.pace, 26, 1.6F);
		p.turn("torso", breath, 0, 0).turn("head", -s.pitch * 0.4F - breath, -s.look * 0.6F, 0).turn("al_r", 8 + breath * 2, 0, 0);
		// 평소에는 방패를 앞으로 세운다
		float guard = 1, t = s.at;
		if (s.action == Bulwark.BASH) {
			float a = windup(t, Bulwark.BASH_HIT), b = blow(t, Bulwark.BASH_HIT, Bulwark.BASH_END);
			p.turn("torso", 4 * a - 12 * b, 34 * a - 40 * b, 0).turn("hips", 0, 10 * a - 12 * b, 0).move("hips", 0, -2 * a - 3 * b, 4 * a - 5 * b);
			p.turn("au_l", -26 * a + 34 * b, 0, 0).turn("lu_r", -12 * a - 22 * b, 0, 0).turn("lu_l", 14 * a + 26 * b, 0, 0).turn("ll_l", -8 * a - 24 * b, 0, 0);
		} else if (s.action == Bulwark.SLAM) {
			float a = windup(t, Bulwark.SLAM_HIT), b = blow(t, Bulwark.SLAM_HIT, Bulwark.SLAM_END);
			guard = 1 - Math.max(a, b);
			p.turn("torso", 20 * a - 44 * b, 0, 0).turn("head", -10 * a + 24 * b, 0, 0).move("hips", 0, 1.5F * a - 6 * b, 0);
			p.turn("au_r", 158 * a + 74 * b, 0, -8 * a).turn("al_r", 26 * a + 4 * b, 0, 0).turn("au_l", 146 * a + 66 * b, 0, 8 * a).turn("al_l", 20 * a, 0, 0);
			for (String n : new String[] {"r", "l"}) {
				p.turn("lu_" + n, 40 * b, 0, 0).turn("ll_" + n, -46 * b, 0, 0);
			}
		}
		p.turn("au_l", 24 * guard, -26 * guard, 0).turn("al_l", 30 * guard, 0, 6 * guard);
	}

	public static void colossus(Rig.Pose p, State s) {
		float breath = sin(s.age * 0.05F), t = s.at;
		stomp(p, s.step * 0.27F, s.pace, 24, 4);
		p.turn("torso", breath, 0, 0).turn("head", -s.pitch * 0.4F - breath, -s.look * 0.6F, 0).turn("au_r", 2, 0, 4 + breath).turn("au_l", 4, 0, -5 - breath).turn("al_r", 12, 0, 0).turn("al_l", 14, 0, 0);
		float out = s.phase == 2 ? 1 : 0;
		switch (s.action) {
			case Colossus.PUNCH -> {
				float a = windup(t, Colossus.PUNCH_HIT), b = blow(t, Colossus.PUNCH_HIT, 48);
				p.turn("torso", 12 * a - 34 * b, -34 * a + 30 * b, 0).turn("head", -6 * a + 20 * b, 22 * a - 20 * b, 0).move("hips", 0, 2 * a - 12 * b, 6 * a - 12 * b);
				p.turn("au_r", 150 * a + 78 * b, 0, 14 * a).turn("al_r", 60 * a - 8 * b, 0, 0).turn("au_l", -20 * a - 34 * b, 0, -14 * b);
				p.turn("lu_l", 14 * a + 44 * b, 0, 0).turn("ll_l", -10 * a - 40 * b, 0, 0).turn("lu_r", -8 * a - 16 * b, 0, 0).turn("ll_r", -26 * b, 0, 0);
			}
			case Colossus.CLAW -> {
				float a = windup(t, Colossus.CLAW_HIT), b = blow(t, Colossus.CLAW_HIT, 40);
				p.turn("torso", -6 * a - 14 * b, 48 * a - 62 * b, 0).turn("hips", 0, 14 * a - 16 * b, 0).move("hips", 0, -4 * a - 7 * b, 0);
				p.turn("au_l", 48 * a + 70 * b, 0, -64 * a - 18 * b).turn("al_l", 34 * a + 6 * b, 0, 0).turn("au_r", -18 * b, 0, 12 * b);
				p.turn("lu_r", 16 * a - 12 * b, 0, 0).turn("lu_l", -10 * a + 22 * b, 0, 0).turn("ll_l", -20 * b, 0, 0);
			}
			case Colossus.STOMP -> {
				float a = windup(t, Colossus.STOMP_HIT), b = blow(t, Colossus.STOMP_HIT, 58);
				p.turn("lu_r", 84 * a + 6 * b, 0, 0).turn("ll_r", -78 * a - 8 * b, 0, 0).turn("torso", 14 * a - 26 * b, 0, -7 * a).turn("hips", 0, 0, -5 * a).move("hips", -5 * a, 2 * a - 9 * b, 0);
				p.turn("au_r", 40 * a - 26 * b, 0, 42 * a + 22 * b).turn("au_l", 40 * a - 26 * b, 0, -42 * a - 22 * b).turn("ll_l", -14 * b, 0, 0).turn("lu_l", 12 * b, 0, 0);
			}
			case Colossus.SIGNAL -> {
				// 신호등이 박힌 팔을 높이 들어 보인다
				float a = ease(t, 0, 24) * (1 - ease(t, Colossus.RED_END, Colossus.RED_END + 13));
				p.turn("au_r", 34 * a, 0, 118 * a).turn("al_r", 4 * a, 0, 26 * a).turn("torso", 6 * a, 0, -7 * a).turn("head", 6 * a, -14 * a, 0).turn("au_l", 0, 0, -16 * a);
			}
			case Colossus.SPIKES -> {
				float a = windup(t, Colossus.SPIKES_HIT), b = blow(t, Colossus.SPIKES_HIT, 62);
				p.turn("torso", 18 * a - 52 * b, 20 * a, 0).turn("head", -8 * a + 30 * b, 0, 0).move("hips", 0, 3 * a - 22 * b, 4 * a);
				p.turn("au_l", 152 * a + 62 * b, 0, -10 * a).turn("al_l", 24 * a - 10 * b, 0, 0).turn("au_r", -24 * a + 40 * b, 0, 10 * a);
				for (String n : new String[] {"r", "l"}) {
					p.turn("lu_" + n, 58 * b, 0, 0).turn("ll_" + n, -74 * b, 0, 0).turn("lf_" + n, 16 * b, 0, 0);
				}
			}
			case Colossus.BREAK -> {
				float a = ease(t, 0, 24) * (1 - ease(t, 28, 31)), b = ease(t, 28, 31) * (1 - ease(t, 44, Colossus.BREAK_END));
				float shake = sin(t * 2.7F) * a * 1.4F;
				// 웅크려 떨다가 가슴을 열어젖힌다
				p.turn("torso", -36 * a + 24 * b, shake, 0).turn("head", -24 * a + 30 * b, 0, shake).move("hips", shake, -9 * a - 2 * b, 0);
				p.turn("au_r", 70 * a - 30 * b, 0, -14 * a + 66 * b).turn("al_r", 70 * a + 10 * b, 0, 0).turn("au_l", 70 * a - 30 * b, 0, 14 * a - 66 * b).turn("al_l", 66 * a + 10 * b, 0, 0);
				for (String n : new String[] {"r", "l"}) {
					p.turn("lu_" + n, 28 * a, 0, 0).turn("ll_" + n, -36 * a, 0, 0);
				}
				out = t < 28 ? 0 : 1 + 1.5F * b;
			}
			default -> { }
		}
		if (out > 0) {
			p.turn("plate_r", 0, 38 * out, 0).move("plate_r", 9 * out, 0, -3 * out).turn("plate_l", 0, -38 * out, 0).move("plate_l", -9 * out, 0, -3 * out);
			p.turn("mask_r", 0, 12 * out, 0).move("mask_r", 2.5F * out, 0, -out).turn("mask_l", 0, -12 * out, 0).move("mask_l", -2.5F * out, 0, -out);
			float[] dx = {1, -0.6F, -1, 0.6F, 1, -1, 1, -1, 1, -1};
			for (int i = 0; i < 10; i++) {
				float f = sin(s.age * 0.07F + i * 1.7F);
				p.move("shard" + i, dx[i] * (9 + f * 2) * out, f * 3 * out, -5 * out).turn("shard" + i, 16 * f * out, (18 + 10 * f) * dx[i] * out, 0);
			}
		}
	}

	public static void crawler(Rig.Pose p, State s) {
		float t = s.at, rear = 0, snap = 0, curl = 0, drum = 0;
		if (s.action == Crawler.BITE) {
			rear = windup(t, Crawler.BITE_HIT);
			snap = blow(t, Crawler.BITE_HIT, Crawler.BITE_END);
		} else if (s.action == Crawler.WHIP) {
			float a = windup(t, Crawler.WHIP_HIT), b = blow(t, Crawler.WHIP_HIT, Crawler.WHIP_END);
			curl = 17 * a - 34 * b;
		} else if (s.action == Crawler.RUSH) {
			drum = ease(t, 0, 6) * (1 - ease(t, Crawler.RUSH_END, Crawler.RUSH_REST));
		}
		float run = drum > 0 ? s.age * 1.5F : s.step * 1.5F, pace = Math.max(s.pace, drum), breath = sin(s.age * 0.1F);
		p.move("body", 0, breath * 0.3F - 2 * drum, 0).turn("body", 26 * rear - 6 * snap, 0, 0).move("body", 0, 3 * rear, 11 * rear - 5 * snap);
		p.turn("head", 16 * rear - 18 * snap - s.pitch * 0.3F, -s.look * 0.6F, 0);
		float jaw = 6 + 5 * breath + 30 * rear + 14 * drum - 16 * snap;
		p.turn("jaw_r", 0, -jaw, 0).turn("jaw_l", 0, jaw, 0).turn("claw_r", 30 * rear, -20 * rear + 10 * snap, 0).turn("claw_l", 30 * rear, 20 * rear - 10 * snap, 0);
		for (int i = 1; i < Crawler.SEGMENTS; i++) {
			// 몸을 세우면 앞 세 마디만 들리고 나머지는 땅에 남는다
			float lift = i == 2 ? -16 * rear : i == 3 ? -10 * rear : 0;
			p.turn("s" + i, lift, -(s.bend.length > i ? s.bend[i] : 0) + sin(s.age * 0.09F - i * 0.7F) * 1.6F + sin(run * 0.5F - i * 0.8F) * 4 * pace + curl, 0);
		}
		for (int i = 0; i < Crawler.SEGMENTS; i++) {
			for (int k = 0; k < 2; k++) {
				String n = i + (k == 0 ? "_r" : "_l");
				float g = run - i * 0.95F + k * Mth.PI, side = k == 0 ? 1 : -1, up = Math.max(0, sin(g + 1.4F));
				float air = i < 2 ? rear : 0;
				p.turn("u" + n, 0, sin(g) * 24 * pace + 14 * air * side, up * 20 * pace * side + 22 * air * side).turn("v" + n, 0, 0, -up * 12 * pace * side - 18 * air * side);
			}
		}
		p.turn("tail_r", 4 * breath, 8 * sin(s.age * 0.12F), 0).turn("tail_l", -4 * breath, 8 * sin(s.age * 0.12F + 1), 0);
	}

	public static void dynamo(Rig.Pose p, State s) {
		float t = s.at, charge = 0, open = 0, flash = 0;
		if (s.action == Dynamo.BOLTS) {
			charge = ease(t, 0, Dynamo.FIRST);
			for (int i = 0; i < Dynamo.SHOTS; i++) {
				flash += blow(t, Dynamo.FIRST + Dynamo.GAP * i + Dynamo.FALL, Dynamo.FIRST + Dynamo.GAP * i + Dynamo.FALL + 10);
			}
		} else if (s.action == Dynamo.NOVA) {
			charge = ease(t, 0, Dynamo.NOVA_HIT - 3) * (1 - ease(t, Dynamo.NOVA_HIT - 2, Dynamo.NOVA_HIT));
			flash = blow(t, Dynamo.NOVA_HIT, Dynamo.NOVA_END);
		} else if (s.action == Dynamo.OPEN) {
			open = ease(t, 0, 8) * (1 - ease(t, Dynamo.OPEN_END - 10, Dynamo.OPEN_END));
		}
		float bob = sin(s.age * 0.07F), squeeze = s.action == Dynamo.NOVA ? charge : 0;
		p.move("root", 0, 4 + bob * 2 - 7 * open, 0).turn("root", sin(s.age * 0.05F) * 3 + 9 * open, 0, sin(s.age * 0.06F) * 3 + 7 * open);
		p.turn("core", 0, s.age * 0.8F, 0);
		// 힘을 모을수록 고리가 빨리 돈다. 방전하면 거의 멈춘다
		float slow = 1 - 0.85F * open;
		p.turn("ring", 10 * sin(s.age * 0.04F) + 22 * charge, s.age * 2.4F * slow + charge * t * t * 0.35F, 6).turn("hoop", -8 * sin(s.age * 0.05F) - 14 * open, -s.age * 1.5F * slow - charge * t * t * 0.2F, -5 - 10 * open);
		for (int k = 0; k < 2; k++) {
			for (int i = 0; i < 6; i++) {
				float a = Mth.TWO_PI * (i + 0.5F) / 6, out = 9 * open + 3 * flash - 1.4F * squeeze + (charge > 0 ? sin(s.age * 1.9F + i) * 0.4F * charge : 0), y = k == 0 ? 1 : -1;
				String n = (k == 0 ? "up" : "dn") + i;
				p.move(n, Mth.sin(a) * out, y * open * 3, Mth.cos(a) * out).turn(n, Mth.cos(a) * -13 * open * y, 0, Mth.sin(a) * 13 * open * y);
			}
		}
		for (int i = 0; i < 4; i++) {
			float a = s.age * 0.03F + i * 1.57F;
			p.move("panel" + i, Mth.cos(a) * 2 * slow, sin(a * 1.4F) * 3 - 5 * open, sin(a) * 2).turn("panel" + i, sin(a) * 10, 12 * sin(a * 0.7F), 0);
		}
		for (int i = 0; i < 6; i++) {
			float a = s.age * 0.045F + i;
			p.move("bit" + i, Mth.cos(a) * 4, sin(a * 1.2F) * 4 - 6 * open, sin(a) * 4).turn("bit" + i, s.age * 2, s.age * 1.4F, 0);
		}
	}

	public static void dozer(Rig.Pose p, State s) {
		float t = s.at, shake = sin(s.age * 1.7F) * 0.25F, back = 0, push = 0, dead = 0, roll = s.step * 26 * s.pace;
		switch (s.action) {
			case Dozer.CHARGE -> {
				back = ease(t, 0, Dozer.CHARGE_GO - 4) * (1 - ease(t, Dozer.CHARGE_GO - 2, Dozer.CHARGE_GO + 2));
				push = ease(t, Dozer.CHARGE_GO - 2, Dozer.CHARGE_GO + 2) * (1 - ease(t, Dozer.CHARGE_END, Dozer.CHARGE_REST));
				shake *= 1 + 4 * back;
				roll = -s.age * (30 * back + 45 * push);
			}
			case Dozer.PLOW -> {
				back = windup(t, Dozer.PLOW_HIT);
				push = blow(t, Dozer.PLOW_HIT, Dozer.PLOW_END);
				p.turn("blade", -16 * back + 34 * push, 0, 0).move("blade", 0, -2 * back + 8 * push, 0);
			}
			case Dozer.STUN -> {
				dead = ease(t, 0, 4) * (1 - ease(t, Dozer.STUN_END - 12, Dozer.STUN_END));
				p.turn("blade", -14 * dead, 0, 5 * dead);
				shake *= 1 - dead;
			}
			case Dozer.SPIN -> roll = s.age * 40;
			default -> { }
		}
		p.move("body", 0, shake + 0.2F, 5 * back - 3 * push).turn("body", 5 * back - 4 * push - 5 * dead, 0, sin(s.age * 0.9F) * 0.4F + 4 * dead);
		for (String n : new String[] {"r", "l"}) {
			for (int i = 0; i < 4; i++) {
				p.turn("w" + i + "_" + n, -roll * (i == 0 || i == 3 ? 1 : 1.3F), 0, 0);
			}
			p.turn("pipe_" + n, sin(s.age * 1.3F) * (1 + 3 * back) - 10 * dead, 0, 0);
		}
	}

	public static void lastTrain(Rig.Pose p, State s) {
		float breath = sin(s.age * 0.05F), t = s.at, jaw = 3 + 2 * breath, spin = s.age * 9;
		stomp(p, s.step * 0.26F, s.pace, 24, 4);
		p.turn("torso", -4 + breath, 0, 0).turn("head", 4 - s.pitch * 0.4F - breath, -s.look * 0.5F, 0).turn("au_r", 10, 0, 3 + breath).turn("au_l", 10, 0, -3 - breath).turn("al_r", 16, 0, 0).turn("al_l", 16, 0, 0);
		String[] sides = {"r", "l"};
		switch (s.action) {
			case LastTrain.PUNCH -> {
				float a = windup(t, LastTrain.PUNCH_HIT), b = blow(t, LastTrain.PUNCH_HIT, LastTrain.PUNCH_END);
				p.turn("torso", 16 * a - 40 * b, 0, 0).turn("head", -8 * a + 26 * b, 0, 0).move("hips", 0, 3 * a - 12 * b, 5 * a - 6 * b);
				for (int i = 0; i < 2; i++) {
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + sides[i], 142 * a + 58 * b, 0, -10 * a * k).turn("al_" + sides[i], 34 * a - 6 * b, 0, 0).turn("lu_" + sides[i], 38 * b, 0, 0).turn("ll_" + sides[i], -48 * b, 0, 0).turn("lf_" + sides[i], 10 * b, 0, 0);
				}
				jaw += 16 * a;
			}
			case LastTrain.SWEEP -> {
				float a = windup(t, LastTrain.SWEEP_HIT), b = blow(t, LastTrain.SWEEP_HIT, LastTrain.SWEEP_END);
				p.turn("torso", -5 * a - 12 * b, -46 * a + 58 * b, 0).turn("hips", 0, -12 * a + 14 * b, 0).move("hips", 0, -4 * a - 7 * b, 0).turn("head", 0, 24 * a - 30 * b, 0);
				p.turn("au_r", 40 * a + 62 * b, 0, 66 * a + 16 * b).turn("al_r", 20 * a, 0, 0).turn("au_l", -16 * b, 0, -14 * b).turn("lu_l", 14 * a - 10 * b, 0, 0).turn("lu_r", -10 * a + 20 * b, 0, 0).turn("ll_r", -20 * b, 0, 0);
			}
			case LastTrain.THROW -> {
				float a = windup(t, LastTrain.THROW_HIT), b = blow(t, LastTrain.THROW_HIT, LastTrain.THROW_END);
				p.turn("torso", 16 * a - 26 * b, -30 * a + 26 * b, 0).turn("head", -6 * a + 14 * b, 20 * a - 16 * b, 0);
				p.turn("au_r", 164 * a + 82 * b, 0, 10 * a).turn("al_r", 44 * a - 12 * b, 0, 0).turn("lu_l", 16 * a + 24 * b, 0, 0).turn("ll_l", -14 * a - 24 * b, 0, 0);
				float gone = ease(t, LastTrain.THROW_HIT - 1, LastTrain.THROW_HIT) * (1 - ease(t, LastTrain.THROW_END - 8, LastTrain.THROW_END));
				p.move("rock_r", 0, -400 * (gone > 0.5F ? 1 : 0), 0);
			}
			case LastTrain.CHARGE -> {
				float a = ease(t, 0, 20) * (1 - ease(t, LastTrain.CHARGE_GO - 2, LastTrain.CHARGE_GO + 2)), b = ease(t, LastTrain.CHARGE_GO - 2, LastTrain.CHARGE_GO + 2) * (1 - ease(t, LastTrain.CHARGE_END, LastTrain.CHARGE_REST));
				float g = s.age * 0.75F;
				spin += t * t * 0.4F;
				// 몸을 숙여 앞칸을 곧장 앞으로 겨누고 뛴다
				p.turn("torso", -34 * a - 40 * b, 0, sin(s.age * 1.9F) * 0.8F * a).turn("head", 32 * a + 38 * b, 0, 0).move("hips", 0, -9 * a - 7 * b + Math.abs(sin(g)) * 3 * b, 8 * a);
				for (int i = 0; i < 2; i++) {
					float k = i == 0 ? 1 : -1, w = sin(g + i * Mth.PI);
					p.turn("au_" + sides[i], -34 * a - 48 * b, 0, 16 * k * a + 12 * k * b).turn("al_" + sides[i], 40 * a, 0, 0);
					p.turn("lu_" + sides[i], (i == 0 ? 26 : -8) * a + w * 40 * b + 14 * b, 0, 0).turn("ll_" + sides[i], -24 * a - Math.max(0, sin(g + i * Mth.PI + 1.3F)) * 52 * b, 0, 0);
				}
				jaw += 8 * b;
			}
			case LastTrain.BREATH -> {
				float a = ease(t, 0, LastTrain.BREATH_ON - 4) * (1 - ease(t, LastTrain.BREATH_ON - 3, LastTrain.BREATH_ON)), b = ease(t, LastTrain.BREATH_ON - 3, LastTrain.BREATH_ON) * (1 - ease(t, LastTrain.BREATH_OFF, LastTrain.BREATH_END));
				p.turn("torso", 14 * a - 18 * b, 0, 0).turn("head", 10 * a - 4 * b + sin(s.age * 1.8F) * 0.7F * b, 0, 0).move("hips", 0, -3 * a - 7 * b, 3 * a);
				for (int i = 0; i < 2; i++) {
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + sides[i], -20 * a - 26 * b, 0, 20 * k * a + 30 * k * b).turn("lu_" + sides[i], 22 * b, 0, 0).turn("ll_" + sides[i], -28 * b, 0, 0);
				}
				jaw += 20 * a + 34 * b;
				spin += t * 20;
			}
			case LastTrain.STEAM -> {
				float a = windup(t, LastTrain.STEAM_HIT), b = blow(t, LastTrain.STEAM_HIT, LastTrain.STEAM_END);
				p.turn("torso", -26 * a + 20 * b, 0, 0).turn("head", -10 * a + 10 * b, 0, 0).move("hips", 0, -7 * a, 0);
				for (int i = 0; i < 2; i++) {
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + sides[i], 30 * a - 20 * b, 0, -6 * k * a + 52 * k * b).turn("lu_" + sides[i], 24 * a, 0, 0).turn("ll_" + sides[i], -30 * a, 0, 0).turn("fan_" + sides[i], 22 * a - 12 * b, 0, 0);
				}
				spin += t * t;
			}
			case LastTrain.STAGGER -> {
				float k = ease(t, 0, 5) * (1 - ease(t, LastTrain.STAGGER_END - 16, LastTrain.STAGGER_END)), w = sin(t * 0.32F) * k;
				p.turn("torso", -22 * k, 7 * w, 9 * w).turn("head", -16 * k, 10 * w, -8 * w).move("hips", 4 * w, -15 * k, 5 * k).turn("au_r", 34 * k, 0, 8 * k).turn("au_l", 20 * k, 0, -14 * k);
				p.turn("lu_r", 52 * k, 0, 0).turn("ll_r", -70 * k, 0, 0).turn("lu_l", 18 * k, 0, 0).turn("ll_l", -46 * k, 0, 0);
				jaw += 16 * k;
				spin *= 1 - 0.8F * k;
			}
			case LastTrain.BREAK -> {
				float a = ease(t, 0, 24) * (1 - ease(t, LastTrain.BREAK_HIT - 4, LastTrain.BREAK_HIT)), b = ease(t, LastTrain.BREAK_HIT - 4, LastTrain.BREAK_HIT) * (1 - ease(t, 50, LastTrain.BREAK_END)), w = sin(t * 2.7F) * (a + 0.4F * b);
				p.turn("torso", -34 * a + 22 * b, w * 1.4F, 0).turn("head", -14 * a + 24 * b, 0, w).move("hips", w, -11 * a - 2 * b, 0);
				for (int i = 0; i < 2; i++) {
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + sides[i], 56 * a - 24 * b, 0, -8 * k * a + 58 * k * b).turn("al_" + sides[i], 50 * a + 12 * b, 0, 0).turn("lu_" + sides[i], 30 * a, 0, 0).turn("ll_" + sides[i], -40 * a, 0, 0);
				}
				jaw += 40 * b;
				spin += t * 26;
			}
			default -> { }
		}
		p.turn("jaw", -jaw, 0, 0).turn("spin_r", 0, 0, spin).turn("spin_l", 0, 0, -spin);
	}

	/** 지배인. 무릎을 굽히고 긴 팔을 늘어뜨린 채 걷는다. 손톱은 치기 직전에만 자란다. */
	/** 군주. 떠 있는 몸은 늘 천천히 흔들리고, 날개와 고리는 몸보다 조금 늦게 따라온다. */
	public static void archon(Rig.Pose p, State s) {
		float t = s.at, slow = s.age * 0.05F, bob = sin(slow), beat = sin(s.age * 0.09F), spin = s.age * 1.1F, flap = 5 * beat, fold = 0, spread = 0, sun = 1 + 0.04F * sin(s.age * 0.3F), ring = 0, drop = 0;
		p.move("hips", 0, 3 * bob, 0).turn("torso", -4 + bob, 0, 0).turn("head", 4 - s.pitch * 0.4F, -s.look * 0.6F, 0).turn("tail", 5 * sin(slow - 0.8F), 0, 2 * sin(slow * 0.7F));
		for (int i = 0; i < 2; i++) {
			String n = i == 0 ? "r" : "l";
			float k = i == 0 ? 1 : -1;
			p.turn("au_" + n, 6 + 2 * sin(slow - 0.5F), 0, (6 + 2 * bob) * k).turn("al_" + n, 14 + 3 * sin(slow - 0.9F), 0, 0).turn("hand_" + n, -6 + 5 * sin(slow - 1.3F), 0, 0);
		}
		switch (s.action) {
			case Archon.RISE -> {
				// 날개로 몸을 감싼 채 틈에서 내려와 한 번에 펼친다
				float fall = 1 - ease(t, 0, Archon.RISE_HIT - 4), wide = ease(t, Archon.RISE_HIT - 6, Archon.RISE_HIT + 3) * (1 - ease(t, 88, Archon.RISE_END));
				fold = 1 - ease(t, Archon.RISE_HIT - 8, Archon.RISE_HIT);
				spread = wide;
				p.move("hips", 0, 420 * fall * fall, 0).turn("torso", -22 * fold + 18 * wide, 0, 0).turn("head", -26 * fold + 14 * wide, 0, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 44 * fold - 14 * wide, 0, (-8 * fold + 46 * wide) * k).turn("al_" + n, 58 * fold, 0, 0);
				}
				spin += 260 * ease(t, Archon.RISE_HIT - 6, Archon.RISE_END);
			}
			case Archon.PALM -> {
				float a = windup(t, Archon.PALM_HIT), b = blow(t, Archon.PALM_HIT, s.phase == 2 ? Archon.PALM_AGAIN + 2 : Archon.PALM_END - 8), c = 0, d = 0;
				if (s.phase == 2) {
					c = ease(t, Archon.PALM_HIT + 4, Archon.PALM_AGAIN - 4) * (1 - ease(t, Archon.PALM_AGAIN - 3, Archon.PALM_AGAIN));
					d = blow(t, Archon.PALM_AGAIN, Archon.PALM_END + 8);
				}
				p.turn("torso", 12 * (a + c) - 34 * (b + d), -26 * a + 30 * b + 26 * c - 30 * d, 0).turn("head", 10 * (b + d), 14 * a - 16 * b - 14 * c + 16 * d, 0).move("hips", 0, 7 * (a + c) - 20 * (b + d), -10 * (b + d));
				p.turn("au_r", 128 * a + 72 * b, 0, 26 * a - 14 * b).turn("al_r", 34 * a - 10 * b, 0, 0).turn("hand_r", 46 * a + 30 * b, 0, 0).turn("au_l", 128 * c + 72 * d - 16 * b, 0, -26 * c + 14 * d - 16 * b).turn("al_l", 34 * c - 10 * d, 0, 0).turn("hand_l", 46 * c + 30 * d, 0, 0);
				spread = 0.5F * (a + c);
			}
			case Archon.FEATHERS -> {
				float a = ease(t, 4, Archon.FEATHERS_ON - 4) * (1 - ease(t, Archon.FEATHERS_OFF, Archon.FEATHERS_END)), kick = a * Math.max(0, sin(t * 1.05F));
				spread = a + 0.25F * kick;
				p.turn("torso", 16 * a, 0, 0).turn("head", 8 * a, 0, 0).move("hips", 0, 10 * a, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 16 * a, 0, 52 * k * a).turn("al_" + n, 24 * a, 0, 0).turn("hand_" + n, -34 * a, 0, 0);
				}
			}
			case Archon.BEAM -> {
				// 두 손으로 가슴의 태양을 감싸 모았다가 젖히며 연다. 긋고 나면 열이 식을 때까지 늘어진다
				float a = ease(t, 0, 16) * (1 - ease(t, Archon.BEAM_ON - 6, Archon.BEAM_ON)), b = ease(t, Archon.BEAM_ON - 6, Archon.BEAM_ON) * (1 - ease(t, Archon.BEAM_OFF, Archon.BEAM_OFF + 10)), c = ease(t, Archon.BEAM_OFF, Archon.BEAM_OFF + 12) * (1 - ease(t, Archon.BEAM_END - 14, Archon.BEAM_END)), w = sin(t * 2.3F) * b;
				p.turn("torso", -14 * a - 12 * b - 20 * c, w * 0.5F, 0).turn("head", -12 * a + 14 * b - 20 * c, 0, 0).move("hips", 0, -8 * c, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 46 * a - 24 * b + 10 * c, 0, (-16 * a + 54 * b - 2 * c) * k).turn("al_" + n, 74 * a + 10 * b - 8 * c, 0, 0).turn("hand_" + n, 20 * a - 30 * b, 0, 0);
				}
				sun += 0.35F * a + 0.55F * b + 0.2F * c + 0.1F * w;
				spread = 0.8F * b;
				fold = 0.35F * c;
				spin += t * 7 * Math.max(a, b);
			}
			case Archon.DIVE -> {
				float a = ease(t, 6, Archon.DIVE_LOCK) * (1 - ease(t, Archon.DIVE_OUT, Archon.DIVE_OUT + 12)), b = ease(t, Archon.DIVE_GO - 6, Archon.DIVE_GO + 2) * (1 - ease(t, Archon.DIVE_OUT - 2, Archon.DIVE_OUT + 10));
				fold = a;
				p.turn("hips", -18 * a - 44 * b, 0, 0).turn("head", 16 * a + 30 * b, 0, 0).turn("tail", -14 * b, 0, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 26 * a + 96 * b, 0, (-6 * a + 14 * b) * k).turn("al_" + n, 44 * a - 36 * b, 0, 0).turn("hand_" + n, 20 * a + 30 * b, 0, 0);
				}
			}
			case Archon.HALO -> {
				float a = ease(t, 0, Archon.HALO_HIT - 6) * (1 - ease(t, Archon.HALO_HIT - 5, Archon.HALO_HIT)), b = ease(t, Archon.HALO_HIT - 4, Archon.HALO_HIT) * (1 - ease(t, 60, Archon.HALO_END));
				p.turn("torso", 12 * a - 16 * b, 0, 0).turn("head", 8 * a + 8 * b, 0, 0).move("hips", 0, 12 * a - 10 * b, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 90 * a + 10 * b, 0, (40 * a + 20 * b) * k).turn("al_" + n, 30 * a - 8 * b, 0, 0).turn("hand_" + n, 40 * a + 24 * b, 0, 0);
				}
				ring = a;
				drop = b;
				spin += t * 16 * Math.max(a, b);
				spread = 0.6F * a;
			}
			case Archon.STAGGER -> {
				float k = ease(t, 0, 8) * (1 - ease(t, Archon.STAGGER_END - 18, Archon.STAGGER_END)), w = sin(t * 0.24F) * k;
				p.turn("torso", -30 * k, 5 * w, 6 * w).turn("head", -26 * k, 8 * w, 0).move("hips", 0, -14 * k, 0);
				for (String n : new String[] {"r", "l"}) {
					p.turn("au_" + n, 34 * k, 0, 0).turn("al_" + n, -12 * k, 0, 0).turn("hand_" + n, 10 * k + 6 * w, 0, 0);
				}
				fold = 0.55F * k;
				drop = 0.8F * k;
				sun += 0.3F * k + 0.1F * sin(t * 0.9F) * k;
			}
			case Boss.BREAK -> {
				float a = ease(t, 0, 26) * (1 - ease(t, Archon.BREAK_HIT - 4, Archon.BREAK_HIT)), b = ease(t, Archon.BREAK_HIT - 4, Archon.BREAK_HIT) * (1 - ease(t, 58, Archon.BREAK_END)), w = sin(t * 2.7F) * (a + 0.4F * b);
				fold = a;
				spread = 1.2F * b;
				p.turn("torso", -32 * a + 26 * b, w, 0).turn("head", -18 * a + 22 * b, 0, w).move("hips", w, -12 * a + 8 * b, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 50 * a - 16 * b, 0, (-12 * a + 62 * b) * k).turn("al_" + n, 62 * a, 0, 0);
				}
				sun += 0.3F * a + 0.6F * b;
				spin += t * 9;
			}
			default -> {
			}
		}
		if (s.death > 0) {
			float d = ease(s.death, 0, 0.5F);
			fold = Math.max(fold, 0.7F * d);
			drop = Math.max(drop, d);
			p.move("hips", 0, -26 * d, 0).turn("torso", -34 * d, 0, 12 * d).turn("head", -28 * d, 0, 0).turn("au_r", 30 * d, 0, 0).turn("au_l", 18 * d, 0, -20 * d);
		}
		for (int i = 0; i < 2; i++) {
			String n = i == 0 ? "r" : "l";
			float k = i == 0 ? 1 : -1;
			p.turn("wing_" + n, 0, (flap + 62 * fold - 12 * spread) * k, (-24 * fold + 12 * spread + 3 * beat) * k).turn("tip_" + n, 0, (flap * 0.6F + 30 * fold) * k, (-46 * fold + 9 * spread + 2 * sin(s.age * 0.09F - 0.6F)) * k);
			p.turn("hoop_" + n, 3 * sin(slow + i), 0, 3 * sin(slow * 1.3F) * k).move("hoop_" + n, 0, 2 * sin(slow - 1), 0);
		}
		p.turn("belt", 3 * sin(slow * 0.8F), spin, 3 * sin(slow * 0.9F + 1)).move("belt", 0, 2 * sin(slow - 0.6F) + 26 * ring - 52 * drop, 0).turn("core", 0, 0, s.age * 1.6F).move("core", 0, 0, -12 * (sun - 1));
	}

	public static void manager(Rig.Pose p, State s) {
		float breath = sin(s.age * 0.06F), t = s.at, jaw = 4 + 3 * breath, nail = 0, crown = 0;
		stomp(p, s.step * 0.3F, s.pace, 26, 4);
		p.turn("torso", -12 + breath * 1.5F, 0, 0).turn("head", 12 - s.pitch * 0.4F - breath, -s.look * 0.6F, 0).move("hips", 0, -5, 0);
		for (int i = 0; i < 2; i++) {
			String n = i == 0 ? "r" : "l";
			float k = i == 0 ? 1 : -1;
			p.turn("au_" + n, 12, 0, (9 + breath) * k).turn("al_" + n, 26, 0, -8 * k).turn("hand_" + n, -10, 0, 0).turn("lu_" + n, 15, 0, 7 * k).turn("ll_" + n, -26, 0, -4 * k).turn("lf_" + n, 11, 0, -3 * k);
		}
		switch (s.action) {
			case Manager.RISE -> {
				// 천장에서 떨어져 한 무릎으로 내려앉았다가 일어나 포효한다
				float fall = 1 - ease(t, 0, Manager.RISE_HIT), low = 1 - ease(t, 24, 42), roar = ease(t, 40, 46) * (1 - ease(t, 54, Manager.RISE_END));
				p.move("hips", 0, 150 * fall * fall - 20 * low, 0).turn("torso", -34 * low + 22 * roar, 0, 0).turn("head", 10 * low + 16 * roar, 0, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("lu_" + n, 50 * low, 0, 0).turn("ll_" + n, -66 * low, 0, 0).turn("lf_" + n, 14 * low, 0, 0).turn("au_" + n, 24 * low - 24 * roar, 0, 44 * k * roar);
				}
				jaw += 30 * roar;
				nail = roar;
			}
			case Manager.CLAW -> {
				float a = windup(t, Manager.CLAW_HIT), b = blow(t, Manager.CLAW_HIT, Manager.CLAW_END);
				p.turn("torso", 12 * a - 32 * b, -34 * a + 30 * b, 8 * b).turn("head", 4 * a + 22 * b, 22 * a - 20 * b, 0).move("hips", 0, 3 * a - 15 * b, 5 * a - 7 * b);
				p.turn("au_r", 148 * a + 52 * b, 0, 16 * a - 12 * b).turn("al_r", 30 * a - 18 * b, 0, 0).turn("hand_r", 20 * a + 16 * b, 0, 0).turn("au_l", -26 * a - 30 * b, 0, -22 * a - 34 * b).turn("al_l", 18 * b, 0, 0);
				p.turn("lu_r", -14 * a + 4 * b, 0, 0).turn("lu_l", 14 * a + 34 * b, 0, 0).turn("ll_l", -10 * a - 30 * b, 0, 0).turn("ll_r", -26 * b, 0, 0);
				jaw += 24 * a + 10 * b;
				nail = Math.max(ease(t, 6, 16), 0) * (1 - ease(t, 40, Manager.CLAW_END));
			}
			case Manager.SWEEP -> {
				float a = windup(t, Manager.SWEEP_HIT), hold = s.phase == 2 ? Manager.SWEEP_BACK : 34, b = ease(t, Manager.SWEEP_HIT - 3, Manager.SWEEP_HIT) * (1 - ease(t, hold - 3, s.phase == 2 ? hold : Manager.SWEEP_END)), c = s.phase == 2 ? blow(t, hold, Manager.SWEEP_END) : 0;
				p.turn("torso", -8 * a - 12 * b - 12 * c, -44 * a + 54 * b - 54 * c, 0).turn("head", 0, 24 * a - 30 * b + 30 * c, 0).move("hips", 0, -3 * a - 6 * (b + c), 0);
				p.turn("au_r", 46 * a + 60 * b - 10 * c, 0, 62 * a + 8 * b + 20 * c).turn("al_r", 18 * a, 0, 0).turn("au_l", -12 * b + 64 * c, 0, -18 * b - 30 * c).turn("lu_l", 12 * a, 0, 0).turn("lu_r", 14 * b, 0, 0);
				nail = ease(t, 4, 14) * (1 - ease(t, 44, Manager.SWEEP_END));
			}
			case Manager.LAMPS -> {
				// 두 팔을 벌려 들고 왕관을 울린다. 가슴이 훤히 열린다
				float a = ease(t, 4, Manager.LAMPS_ON) * (1 - ease(t, Manager.LAMPS_OFF, Manager.LAMPS_END)), beat = Math.max(0, sin(s.age * 0.5F)) * a;
				p.turn("torso", 24 * a + 2 * beat, 0, 0).turn("head", 12 * a + 5 * beat, 0, 0).move("hips", 0, 3 * a, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 84 * a + 6 * beat, 0, 46 * k * a).turn("al_" + n, 26 * a, 0, 0).turn("hand_" + n, -30 * a, 0, 0);
				}
				jaw += 24 * a;
				crown = a;
			}
			case Manager.LEAP -> {
				float a = ease(t, 0, Manager.LEAP_GO - 2) * (1 - ease(t, Manager.LEAP_GO - 1, Manager.LEAP_GO + 3)), air = ease(t, Manager.LEAP_GO, Manager.LEAP_GO + 6) * (1 - ease(t, Manager.LEAP_HIT - 3, Manager.LEAP_HIT)), b = blow(t, Manager.LEAP_HIT, Manager.LEAP_END);
				p.move("hips", 0, -18 * a - 18 * b, 0).turn("torso", -24 * a + 14 * air - 26 * b, 0, 0).turn("head", 14 * a + 18 * b, 0, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, -46 * a + 140 * air + 50 * b, 0, (14 * a - 4 * air) * k).turn("al_" + n, 20 * air - 16 * b, 0, 0).turn("lu_" + n, 44 * a + (i == 0 ? 40 : 10) * air + 46 * b, 0, 0).turn("ll_" + n, -58 * a - 50 * air - 62 * b, 0, 0).turn("lf_" + n, 14 * a + 14 * b, 0, 0);
				}
				nail = ease(t, 10, 20) * (1 - ease(t, 54, Manager.LEAP_END));
				jaw += 24 * air;
			}
			case Manager.STAGGER -> {
				float k = ease(t, 0, 6) * (1 - ease(t, Manager.STAGGER_END - 16, Manager.STAGGER_END)), w = sin(t * 0.3F) * k;
				p.turn("torso", -26 * k, 6 * w, 8 * w).turn("head", -22 * k, 9 * w, -7 * w).move("hips", 3 * w, -19 * k, 4 * k).turn("au_r", 46 * k, 0, 0).turn("au_l", 14 * k, 0, -12 * k);
				p.turn("lu_r", 46 * k, 0, 0).turn("ll_r", -64 * k, 0, 0).turn("lu_l", 16 * k, 0, 0).turn("ll_l", -52 * k, 0, 0).turn("crown", 0, 0, 14 * k);
				jaw += 20 * k;
			}
			case Boss.BREAK -> {
				float a = ease(t, 0, 24) * (1 - ease(t, Manager.BREAK_HIT - 4, Manager.BREAK_HIT)), b = ease(t, Manager.BREAK_HIT - 4, Manager.BREAK_HIT) * (1 - ease(t, 52, Manager.BREAK_END)), w = sin(t * 2.7F) * (a + 0.4F * b);
				p.turn("torso", -30 * a + 30 * b, w * 1.4F, 0).turn("head", -16 * a + 22 * b, 0, w).move("hips", w, -14 * a, 0);
				for (int i = 0; i < 2; i++) {
					String n = i == 0 ? "r" : "l";
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 60 * a - 10 * b, 0, -12 * k * a + 62 * k * b).turn("al_" + n, 50 * a, 0, 0).turn("lu_" + n, 26 * a, 0, 0).turn("ll_" + n, -36 * a, 0, 0);
				}
				jaw += 38 * b;
				nail = b;
				crown = b;
			}
			default -> {
			}
		}
		if (s.death > 0) {
			float d = ease(s.death, 0, 0.5F);
			p.move("hips", 0, -26 * d, 0).turn("torso", -30 * d, 0, 10 * d).turn("head", -26 * d, 0, 0).turn("lu_r", 46 * d, 0, 0).turn("ll_r", -70 * d, 0, 0).turn("lu_l", 46 * d, 0, 0).turn("ll_l", -70 * d, 0, 0).move("crown", 0, -8 * d, -30 * d);
		}
		p.turn("jaw", -jaw, 0, 0).move("crown", 0, breath * 1.2F + 9 * crown, 0).turn("crown", 0, s.age * (0.5F + 9 * crown), 0);
		p.move("nail_r", 0, 17 * (1 - nail), 2 * (1 - nail)).move("nail_l", 0, 17 * (1 - nail), 2 * (1 - nail));
	}

	private static final String[] SIDES = {"r", "l"};

	public static void alpha(Rig.Pose p, State s) {
		float g = s.step * 0.5F, w = s.pace, breath = sin(s.age * 0.09F), t = s.at, shut = 13 + 2 * breath;
		for (int i = 0; i < 2; i++) {
			String n = SIDES[i];
			float a = g + i * Mth.PI, b = a + Mth.PI * 0.9F;
			p.turn("fu_" + n, sin(a) * 27 * w, 0, 0).turn("fl_" + n, Math.max(0, sin(a + 1.2F)) * -34 * w, 0, 0).turn("fp_" + n, (Math.max(0, sin(a + 1.2F)) * 20 - sin(a) * 12) * w, 0, 0);
			p.turn("hu_" + n, sin(b) * 25 * w, 0, 0).turn("hl_" + n, Math.max(0, sin(b + 1)) * 22 * w, 0, 0).turn("hp_" + n, Math.max(0, sin(b + 1)) * -26 * w, 0, 0);
		}
		p.move("body", 0, Math.abs(sin(g)) * 2.6F * w + breath * 0.4F, 0).turn("body", sin(g * 2) * 1.8F * w, 0, sin(g) * 1.4F * w).turn("chest", breath * 0.7F, sin(g) * 3 * w, 0);
		p.turn("neck", breath, -s.look * 0.4F, 0).turn("head", -s.pitch * 0.5F, -s.look * 0.4F, 0);
		for (int i = 0; i < 5; i++) {
			p.turn("t" + i, 2 * breath, sin(s.age * 0.07F - i * 0.5F) * 4, sin(s.age * 0.07F - i * 0.6F) * (4 + 4 * w));
		}
		switch (s.action) {
			case Alpha.POUNCE -> {
				float a = ease(t, 0, Alpha.POUNCE_GO - 4) * (1 - ease(t, Alpha.POUNCE_GO - 1, Alpha.POUNCE_GO + 2)), air = ease(t, Alpha.POUNCE_GO - 1, Alpha.POUNCE_GO + 4) * (1 - ease(t, Alpha.POUNCE_HIT - 3, Alpha.POUNCE_HIT)), pant = ease(t, Alpha.POUNCE_HIT, Alpha.POUNCE_HIT + 6) * (1 - ease(t, Alpha.POUNCE_END - 12, Alpha.POUNCE_END));
				float hit = blow(t, Alpha.POUNCE_HIT, Alpha.POUNCE_HIT + 20);
				p.move("body", sin(s.age * 2.2F) * 0.5F * a, -12 * a - 9 * hit - 5 * pant, 9 * a).turn("body", -11 * a + 16 * air - 8 * hit + 5 * pant, 0, 0).turn("neck", 18 * a - 8 * air - 10 * pant, 0, 0).turn("head", 8 * air - 12 * pant + 5 * sin(s.age * 0.45F) * pant, 0, 0);
				for (String n : SIDES) {
					p.turn("fu_" + n, 32 * a + 66 * air + 30 * hit + 12 * pant, 0, 0).turn("fl_" + n, -46 * a + 20 * air - 48 * hit - 18 * pant, 0, 0).turn("fp_" + n, 16 * a - 20 * air + 20 * hit + 6 * pant, 0, 0);
					p.turn("hu_" + n, 26 * a - 48 * air + 18 * hit, 0, 0).turn("hl_" + n, -34 * a + 6 * air - 20 * hit, 0, 0).turn("hp_" + n, 18 * a - 24 * air + 8 * hit, 0, 0);
				}
				shut -= 22 * air + 16 * pant + 8 * a;
			}
			case Alpha.RAKE -> {
				float a = windup(t, Alpha.RAKE_HIT), b = blow(t, Alpha.RAKE_HIT, Alpha.RAKE_BACK - 2), c = windup(t - Alpha.RAKE_HIT + 1, Alpha.RAKE_BACK - Alpha.RAKE_HIT) , e = blow(t, Alpha.RAKE_BACK, Alpha.RAKE_END);
				p.turn("body", 15 * a + 4 * b + 13 * c - 2 * e, -16 * a + 14 * b + 12 * c - 14 * e, 0).turn("neck", -8 * (a + c), 0, 0).move("body", 0, 4 * (a + c), -4 * (b + e));
				p.turn("fu_r", 78 * a + 34 * b, 0, 22 * a - 26 * b).turn("fl_r", 34 * a - 10 * b, 0, 0).turn("fu_l", 78 * c + 34 * e, 0, -22 * c + 26 * e).turn("fl_l", 34 * c - 10 * e, 0, 0);
				p.turn("hu_r", -14 * a, 0, 0).turn("hu_l", -14 * c, 0, 0);
				shut -= 20 * (a + b + c + e);
			}
			case Alpha.VOLLEY -> {
				// 등을 둥글게 말고 결정을 쏘아 올린다
				float a = ease(t, 0, Alpha.VOLLEY_ON - 2) * (1 - ease(t, Alpha.VOLLEY_END - 12, Alpha.VOLLEY_END)), kick = t > Alpha.VOLLEY_ON && t < Alpha.VOLLEY_ON + 30 ? Math.max(0, 1 - (t - Alpha.VOLLEY_ON) % 5 / 3) : 0;
				p.move("body", 0, -7 * a - 2.4F * kick, 0).turn("chest", -14 * a, 0, 0).turn("neck", -10 * a, 0, 0).turn("head", -10 * a, 0, 0);
				for (String n : SIDES) {
					p.turn("fu_" + n, 28 * a, 0, 0).turn("fl_" + n, -34 * a, 0, 0).turn("fp_" + n, 22 * a, 0, 0).turn("hu_" + n, 18 * a, 0, 0).turn("hl_" + n, -24 * a, 0, 0).turn("hp_" + n, 10 * a, 0, 0);
				}
				shut += 4 * a;
			}
			case Alpha.HOWL -> {
				float a = ease(t, 0, 10) * (1 - ease(t, Alpha.HOWL_HIT - 6, Alpha.HOWL_HIT - 1)), b = ease(t, Alpha.HOWL_HIT - 4, Alpha.HOWL_HIT) * (1 - ease(t, Alpha.HOWL_END - 10, Alpha.HOWL_END));
				p.turn("body", -6 * a + 9 * b, 0, 0).turn("neck", -22 * a + 30 * b, 0, 0).turn("head", -14 * a + 32 * b, 0, sin(t * 2.3F) * 1.6F * b);
				for (int i = 0; i < 5; i++) {
					p.turn("t" + i, -7 * b, 0, 0);
				}
				shut -= 26 * b;
			}
			default -> { }
		}
		if (s.death > 0) {
			float d = ease(s.death, 0, 0.5F);
			p.move("body", 0, -24 * d, 0).turn("body", -8 * d, 0, 14 * d).turn("neck", -24 * d, 0, 0);
			for (String n : SIDES) {
				p.turn("fu_" + n, 50 * d, 0, 0).turn("fl_" + n, -80 * d, 0, 0).turn("hu_" + n, 40 * d, 0, 0).turn("hl_" + n, -60 * d, 0, 0);
			}
		}
		p.turn("jaw", shut, 0, 0);
	}

	/** 턱 셋이 저마다 다른 쪽을 보므로, 벌리는 축도 그쪽으로 돌린다. */
	private static void gape(Rig.Pose p, String n, float yaw, float open) {
		float c = Mth.cos(yaw * Mth.DEG_TO_RAD), d = sin(yaw * Mth.DEG_TO_RAD);
		p.turn("jaw_" + n, -open * c, 0, open * d).turn("head_" + n, open * 0.35F * c, 0, -open * 0.35F * d);
	}

	public static void lamppost(Rig.Pose p, State s) {
		float t = s.at, swing = sin(s.age * 0.05F), under = 0;
		float[] open = {-12 + 7 * sin(s.age * 0.06F), -10 + 9 * sin(s.age * 0.083F + 2), -12 + 8 * sin(s.age * 0.071F + 4)};
		p.turn("low", swing * 1.2F, 0, sin(s.age * 0.037F) * 1.6F).turn("pole", sin(s.age * 0.05F - 0.6F) * 1.6F, sin(s.age * 0.03F) * 5, sin(s.age * 0.043F) * 1.4F);
		p.turn("arm_a", swing * 3, sin(s.age * 0.041F) * 7, sin(s.age * 0.05F + 1) * 3).turn("arm_b", sin(s.age * 0.06F + 2) * 4, sin(s.age * 0.05F) * 9, 0).turn("arm_c", sin(s.age * 0.055F + 1) * 3, sin(s.age * 0.044F + 3) * 8, sin(s.age * 0.06F) * 3);
		p.turn("lantern", -swing * 5, 0, -sin(s.age * 0.05F + 0.7F) * 7).turn("gem", 0, s.age * 1.4F, 0);
		switch (s.action) {
			case Lamppost.BITE -> {
				float back = ease(t, 0, 10) * (1 - ease(t, 50, Lamppost.BITE_END));
				p.turn("pole", 9 * back, 0, 0);
				for (int i = 0; i < 3; i++) {
					float at = Lamppost.BITES[i], a = ease(t, at - 11, at - 5) * (1 - ease(t, at - 4, at)), b = ease(t, at - 4, at) * (1 - ease(t, at + 2, at + 10)), side = i == 1 ? -1 : 1;
					// 기둥째 허리를 꺾어 땅을 문다
					p.turn("low", 7 * a - 24 * b, 0, 0).turn("pole", 12 * a - 62 * b, (-20 * a + 34 * b) * -side, 0);
					int k = i == 0 ? 0 : i == 1 ? 1 : 2;
					open[k] += 34 * a - 6 * b;
				}
			}
			case Lamppost.SHOCK -> {
				float a = ease(t, 0, 16) * (1 - ease(t, Lamppost.SHOCK_END - 14, Lamppost.SHOCK_END)), beat = Math.max(0, sin(t * 0.52F)) * a;
				p.turn("pole", 8 * a + 1.5F * beat, 0, sin(t * 1.9F) * 0.9F * a).turn("arm_a", 16 * a, 12 * a, 0).turn("arm_b", 18 * a, 0, 0).turn("arm_c", 14 * a, 0, 0).turn("lantern", 6 * beat, 0, 8 * sin(t * 1.3F) * a).turn("gem", 0, t * 14 * a, 0).move("gem", 0, 2 * beat, 0);
				for (int i = 0; i < 3; i++) {
					open[i] += 20 * a + 6 * beat;
				}
			}
			case Lamppost.SINK -> under = ease(t, 4, Lamppost.SINK_END);
			case Lamppost.RISE -> {
				under = 1 - ease(t, Lamppost.RISE_HIT - 5, Lamppost.RISE_HIT + 2);
				float b = blow(t, Lamppost.RISE_HIT + 2, Lamppost.RISE_END);
				p.turn("pole", -8 * b, 0, 0).turn("low", 4 * b, 0, 0);
				for (int i = 0; i < 3; i++) {
					open[i] += 26 * b;
				}
			}
			default -> { }
		}
		p.move("root", sin(s.age * 3) * (under > 0 && under < 1 ? 0.8F : 0), -215 * under, 0);
		if (s.death > 0) {
			float d = ease(s.death, 0, 0.6F);
			p.turn("low", -22 * d, 0, 8 * d).turn("pole", -44 * d, 0, 12 * d).turn("lantern", 30 * d, 0, 0);
		}
		gape(p, "a", -62, open[0]);
		gape(p, "b", 54, open[1]);
		gape(p, "c", 48, open[2]);
	}

	public static void golem(Rig.Pose p, State s) {
		float breath = sin(s.age * 0.05F), t = s.at;
		stomp(p, s.step * 0.34F, s.pace, 25, 3);
		p.turn("torso", -5 + breath * 1.2F, 0, 0).turn("head", 5 - s.pitch * 0.4F - breath, -s.look * 0.5F, 0).turn("au_r", 8, 0, 3 + breath).turn("au_l", 8, 0, -3 - breath).turn("al_r", 12, 0, 0).turn("al_l", 12, 0, 0);
		switch (s.action) {
			case Golem.SMASH -> {
				float a = windup(t, Golem.SMASH_HIT), b = blow(t, Golem.SMASH_HIT, Golem.SMASH_END);
				p.turn("torso", 22 * a - 38 * b, 0, 0).turn("head", -12 * a + 28 * b, 0, 0).move("hips", 0, 3 * a - 15 * b, 0);
				p.turn("au_r", 148 * a + 52 * b, 0, -14 * a - 8 * b).turn("al_r", 26 * a + 4 * b, 0, 0).turn("au_l", 148 * a + 52 * b, 0, 14 * a + 8 * b).turn("al_l", 26 * a + 4 * b, 0, 0);
				for (String n : SIDES) {
					p.turn("lu_" + n, 42 * b, 0, 0).turn("ll_" + n, -54 * b, 0, 0);
				}
			}
			case Golem.SWING -> {
				float a = windup(t, Golem.SWING_HIT), b = blow(t, Golem.SWING_HIT, Golem.SWING_END);
				p.turn("torso", -2 * a - 12 * b, -44 * a + 52 * b, 0).turn("head", 0, 24 * a - 28 * b, 0).move("hips", 0, -4 * (a + b), 0);
				p.turn("au_r", 30 * a + 66 * b, 0, 58 * a + 4 * b).turn("al_r", 20 * a + 4 * b, 0, 0).turn("au_l", -14 * b, 0, -16 * b).turn("lu_r", -10 * a + 16 * b, 0, 0).turn("lu_l", 14 * a - 10 * b, 0, 0);
			}
			case Golem.RUSH -> {
				float a = ease(t, 0, Golem.RUSH_GO - 6) * (1 - ease(t, Golem.RUSH_GO - 3, Golem.RUSH_GO)), b = ease(t, Golem.RUSH_GO - 3, Golem.RUSH_GO) * (1 - ease(t, Golem.RUSH_OFF, Golem.RUSH_END)), run = sin(s.age * 0.85F) * b;
				p.turn("torso", -16 * a - 26 * b, 20 * a + 40 * b, 0).turn("head", 10 * a + 18 * b, -18 * a - 36 * b, 0).move("hips", 0, -12 * a - 8 * b + Math.abs(run) * 3, 7 * a);
				p.turn("au_r", 38 * b, 0, -14 * b).turn("al_r", 70 * b, 0, 0).turn("au_l", -34 * a - 22 * b, 0, -10 * b);
				p.turn("lu_r", 34 * a + 40 * run, 0, 0).turn("ll_r", -44 * a - 24 * b + 20 * run, 0, 0).turn("lu_l", -6 * a - 40 * run, 0, 0).turn("ll_l", -24 * a - 24 * b - 20 * run, 0, 0);
			}
			case Golem.THROW -> {
				float a = ease(t, 0, 18) * (1 - ease(t, Golem.THROW_HIT - 4, Golem.THROW_HIT)), b = blow(t, Golem.THROW_HIT, Golem.THROW_END);
				p.turn("torso", 22 * a - 26 * b, 0, 0).turn("head", 4 * a + 14 * b, 0, 0);
				p.turn("au_r", 164 * a + 78 * b, 0, 18 * a).turn("al_r", 34 * a, 0, 0).turn("au_l", 164 * a + 78 * b, 0, -18 * a).turn("al_l", 34 * a, 0, 0).turn("lu_r", -12 * a + 18 * b, 0, 0).turn("lu_l", 10 * a - 10 * b, 0, 0);
			}
			case Golem.STUN -> {
				float k = ease(t, 0, 5) * (1 - ease(t, Golem.STUN_END - 14, Golem.STUN_END)), w = sin(t * 0.26F) * k;
				p.turn("torso", 16 * k, 5 * w, 7 * w).turn("head", -26 * k, 10 * w, 0).move("hips", 2 * w, -17 * k, 5 * k).turn("au_r", -22 * k, 0, 24 * k).turn("au_l", -22 * k, 0, -24 * k);
				p.turn("lu_r", 54 * k, 0, 0).turn("ll_r", -70 * k, 0, 0).turn("lu_l", 30 * k, 0, 0).turn("ll_l", -56 * k, 0, 0);
			}
			default -> { }
		}
		if (s.death > 0) {
			float d = ease(s.death, 0, 0.5F);
			p.move("hips", 0, -28 * d, 0).turn("torso", -34 * d, 0, 6 * d).turn("head", -20 * d, 0, 0).turn("lu_r", 46 * d, 0, 0).turn("ll_r", -76 * d, 0, 0).turn("lu_l", 46 * d, 0, 0).turn("ll_l", -76 * d, 0, 0);
		}
	}

	public static void teller(Rig.Pose p, State s) {
		float breath = sin(s.age * 0.055F), t = s.at, spin = s.age * 0.35F, merry = s.age * 0.6F;
		stomp(p, s.step * 0.27F, s.pace, 24, 4);
		p.turn("torso", -7 + breath * 1.3F, 0, 0).turn("head", 7 - s.pitch * 0.35F - breath, -s.look * 0.5F, 0).move("hips", 0, -4, 0);
		for (int i = 0; i < 2; i++) {
			String n = SIDES[i];
			float k = i == 0 ? 1 : -1;
			p.turn("au_" + n, 9, 0, (5 + breath) * k).turn("al_" + n, 20, 0, -6 * k).turn("hand_" + n, -6, 0, 0).turn("lu_" + n, 13, 0, 5 * k).turn("ll_" + n, -23, 0, -3 * k).turn("lf_" + n, 10, 0, -2 * k);
		}
		switch (s.action) {
			case Teller.RISE -> {
				// 웅크린 고철 더미가 벼락을 맞고 일어선다
				float low = 1 - ease(t, 12, Teller.RISE_HIT), roar = ease(t, Teller.RISE_HIT - 2, Teller.RISE_HIT + 6) * (1 - ease(t, 54, Teller.RISE_END)), w = sin(t * 2.2F) * low;
				p.move("hips", w * 0.6F, -34 * low, 8 * low).turn("torso", -52 * low + 20 * roar, 0, w).turn("head", -18 * low + 16 * roar, 0, 0);
				for (int i = 0; i < 2; i++) {
					String n = SIDES[i];
					float k = i == 0 ? 1 : -1;
					p.turn("lu_" + n, 76 * low, 0, 0).turn("ll_" + n, -104 * low, 0, 0).turn("lf_" + n, 28 * low, 0, 0).turn("au_" + n, 46 * low - 20 * roar, 0, 46 * k * roar).turn("al_" + n, 34 * low, 0, 0);
				}
				spin += 40 * roar;
			}
			case Teller.SLAM -> {
				float a = windup(t, Teller.SLAM_HIT), b = blow(t, Teller.SLAM_HIT, Teller.SLAM_END);
				p.turn("torso", 22 * a - 40 * b, 0, 0).turn("head", -8 * a + 30 * b, 0, 0).move("hips", 0, 4 * a - 20 * b, 6 * a - 8 * b);
				for (int i = 0; i < 2; i++) {
					String n = SIDES[i];
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 142 * a + 58 * b, 0, (-8 * a - 4 * b) * k).turn("al_" + n, 34 * a - 14 * b, 0, 0).turn("hand_" + n, 26 * a + 14 * b, 0, 0).turn("lu_" + n, 48 * b, 0, 0).turn("ll_" + n, -60 * b, 0, 0).turn("lf_" + n, 12 * b, 0, 0);
				}
			}
			case Teller.SWIPE -> {
				float hold = s.phase == 2 ? Teller.SWIPE_BACK : 36, a = windup(t, Teller.SWIPE_HIT), b = ease(t, Teller.SWIPE_HIT - 3, Teller.SWIPE_HIT) * (1 - ease(t, hold - 3, s.phase == 2 ? hold : Teller.SWIPE_END)), c = s.phase == 2 ? blow(t, hold, Teller.SWIPE_END) : 0;
				p.turn("torso", -6 * a - 12 * (b + c), -42 * a + 52 * b - 52 * c, 0).turn("head", 0, 24 * a - 28 * b + 28 * c, 0).move("hips", 0, -4 * a - 6 * (b + c), 0);
				p.turn("au_r", 40 * a + 64 * b - 8 * c, 0, 60 * a + 6 * b + 16 * c).turn("al_r", 16 * a, 0, 0).turn("au_l", -10 * b + 66 * c, 0, -16 * b - 28 * c).turn("lu_l", 12 * a, 0, 0).turn("lu_r", 14 * b, 0, 0);
			}
			case Teller.HORSES -> {
				// 두 팔을 벌려 어깨를 내밀고, 말이 뛰쳐나갈 때마다 한쪽씩 털어 낸다
				float a = ease(t, 2, Teller.HORSES_ON - 4) * (1 - ease(t, Teller.HORSES_END - 34, Teller.HORSES_END - 20)), beat = t < Teller.HORSES_ON ? 0 : Math.max(0, 1 - (t - Teller.HORSES_ON) % Teller.HORSES_GAP / 12) * a;
				p.turn("torso", 10 * a - 16 * beat, sin(t * 0.14F) * 8 * a, 0).turn("head", 4 * a, 0, 0).move("hips", 0, -7 * a, 0);
				for (int i = 0; i < 2; i++) {
					String n = SIDES[i];
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 24 * a + 14 * beat, 0, 34 * k * a).turn("al_" + n, 30 * a, 0, 0).turn("lu_" + n, 16 * a, 0, 0).turn("ll_" + n, -20 * a, 0, 0);
				}
				merry += 16 * t * a;
			}
			case Teller.WHEEL -> {
				float a = ease(t, 2, Teller.WHEEL_ON) * (1 - ease(t, Teller.WHEEL_OFF, Teller.WHEEL_END)), jolt = sin(t * 1.7F) * a;
				p.turn("torso", -30 * a, 0, jolt).turn("head", 30 * a, 0, 0).move("hips", 0, -13 * a, 4 * a);
				for (int i = 0; i < 2; i++) {
					String n = SIDES[i];
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 52 * a, 0, 16 * k * a).turn("al_" + n, 8 * a, 0, 0).turn("lu_" + n, 34 * a, 0, 0).turn("ll_" + n, -46 * a, 0, 0).turn("lf_" + n, 12 * a, 0, 0);
				}
				spin += Math.max(0, Math.min(t, Teller.WHEEL_OFF + 8) - 6) * 13;
			}
			case Teller.FURNACE -> {
				float a = ease(t, 0, Teller.FURNACE_ON - 6) * (1 - ease(t, Teller.FURNACE_ON - 4, Teller.FURNACE_ON)), b = ease(t, Teller.FURNACE_ON - 4, Teller.FURNACE_ON) * (1 - ease(t, Teller.FURNACE_OFF, Teller.FURNACE_END)), w = sin(t * 2.4F) * b;
				p.turn("torso", 20 * a - 12 * b, w * 0.8F, 0).turn("head", 6 * a + 20 * b, 0, w).move("hips", 0, -6 * b, 5 * a - 4 * b).move("core", 0, 0, -5 * b + 0.6F * w);
				for (int i = 0; i < 2; i++) {
					String n = SIDES[i];
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, -24 * a - 30 * b, 0, (20 * a + 30 * b) * k).turn("al_" + n, 16 * b, 0, 0).turn("lu_" + n, 16 * b, 0, 0).turn("ll_" + n, -22 * b, 0, 0);
				}
			}
			case Teller.STAGGER -> {
				float k = ease(t, 0, 7) * (1 - ease(t, Teller.STAGGER_END - 18, Teller.STAGGER_END)), w = sin(t * 0.28F) * k;
				p.turn("torso", -28 * k, 5 * w, 7 * w).turn("head", -16 * k, 9 * w, -7 * w).move("hips", 3 * w, -24 * k, 5 * k).turn("au_r", 44 * k, 0, 0).turn("au_l", 20 * k, 0, -10 * k);
				p.turn("lu_r", 54 * k, 0, 0).turn("ll_r", -74 * k, 0, 0).turn("lu_l", 22 * k, 0, 0).turn("ll_l", -62 * k, 0, 0);
			}
			case Boss.BREAK -> {
				float a = ease(t, 0, 24) * (1 - ease(t, Teller.BREAK_HIT - 4, Teller.BREAK_HIT)), b = ease(t, Teller.BREAK_HIT - 4, Teller.BREAK_HIT) * (1 - ease(t, 54, Teller.BREAK_END)), w = sin(t * 2.7F) * (a + 0.4F * b);
				p.turn("torso", -32 * a + 28 * b, w, 0).turn("head", -12 * a + 20 * b, 0, w).move("hips", w * 0.7F, -16 * a, 0);
				for (int i = 0; i < 2; i++) {
					String n = SIDES[i];
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + n, 54 * a - 8 * b, 0, (-8 * a + 58 * b) * k).turn("al_" + n, 46 * a, 0, 0).turn("lu_" + n, 28 * a, 0, 0).turn("ll_" + n, -40 * a, 0, 0);
				}
				spin += t * 11 * (a + b);
				merry += t * 14 * (a + b);
			}
			default -> { }
		}
		if (s.death > 0) {
			float d = ease(s.death, 0, 0.5F);
			p.move("hips", 0, -34 * d, 0).turn("torso", -44 * d, 0, 7 * d).turn("head", -24 * d, 0, 0);
			for (String n : SIDES) {
				p.turn("lu_" + n, 58 * d, 0, 0).turn("ll_" + n, -94 * d, 0, 0).turn("lf_" + n, 26 * d, 0, 0).turn("au_" + n, 40 * d, 0, 0);
			}
			spin += 90 * d;
		}
		p.turn("wheel", 0, 0, spin % 360).turn("merry_r", 0, merry % 360, 0).turn("merry_l", 0, -merry % 360, 0);
		for (int i = 0; i < 10; i++) {
			// 객차는 바퀴가 돌아도 바로 매달려 있다
			p.turn("g" + i, 0, 0, -spin % 360 + sin(s.age * 0.1F + i) * 5);
		}
	}

	/** 떠 있는 동안 갓이 기울고 촉수가 물결친다. 떨어뜨리기 직전에 촉수를 오므렸다가 활짝 편다. */
	public static void jelly(Rig.Pose p, State s) {
		float beat = sin(s.age * 0.11F), draw = 0, burst = 0, sink = 0;
		if (s.action == RiftMob.WINDUP) {
			draw = ease(s.at, 0, Jelly.DROP - 4);
		} else if (s.action == RiftMob.RECOVER) {
			burst = 1 - ease(s.at, 2, 16);
			sink = ease(s.at, 6, 18) * (1 - ease(s.at, Jelly.SINK - 10, Jelly.SINK));
		}
		p.move("root", 0, beat * 1.3F + 2 * draw - 3 * burst, 0).turn("root", sin(s.age * 0.05F) * 5 + 8 * sink, s.age * 0.6F + draw * s.at * 1.6F, sin(s.age * 0.043F) * 5);
		p.turn("core", 0, s.age * (2 + 9 * draw), 0).move("core", 0, sin(s.age * 0.09F) * 0.8F - 1.6F * draw, 0);
		for (int i = 0; i < 8; i++) {
			float a = Mth.TWO_PI * i / 8 + 0.2F;
			for (int k = 0; k < 3; k++) {
				float w = sin(s.age * 0.11F - k * 0.9F + i * 0.5F) * (5 + 3 * k), open = 13 - 15 * draw + 34 * burst - 6 * sink + w;
				p.turn("t" + i + k, -sin(a) * open, 0, Mth.cos(a) * open);
			}
		}
	}

	/** 길 끝에 버티고 선 거인. 두 팔을 벌리고 등을 굽힌다. */
	public static void titan(Rig.Pose p, State s) {
		float breath = sin(s.age * 0.035F), t = s.at, open = 0;
		p.turn("torso", -9 + breath * 1.5F, 0, 0).turn("head", 6 - breath, -s.look * 0.4F, 0);
		p.turn("au_r", 8 + breath, 0, 15 + breath * 1.5F).turn("al_r", 20, 0, -12).turn("au_l", 8 + breath, 0, -15 - breath * 1.5F).turn("al_l", 20, 0, 12);
		p.turn("lu_r", 10, 0, 5).turn("ll_r", -14, 0, -4).turn("lu_l", 10, 0, -5).turn("ll_l", -14, 0, 4).move("hips", 0, -3, 0);
		switch (s.action) {
			case Titan.RISE -> {
				// 웅크렸다가 팔로 땅을 짚고 일어선다
				float low = 1 - ease(t, 30, 84), push = ease(t, 10, 34) * (1 - ease(t, 60, 88)), roar = ease(t, 80, 88) * (1 - ease(t, 94, 100));
				p.move("hips", 0, -44 * low - 70 * (1 - ease(t, 0, 30)), 0).turn("torso", -46 * low + 14 * roar, 0, 0).turn("head", 30 * low + 16 * roar, 0, 0);
				for (int i = -1; i <= 1; i += 2) {
					String n = i > 0 ? "r" : "l";
					p.turn("lu_" + n, 74 * low, 0, 10 * i * low).turn("ll_" + n, -92 * low, 0, 0).turn("lf_" + n, 20 * low, 0, 0).turn("au_" + n, 40 * push - 10 * roar, 0, (14 * low + 26 * roar) * i).turn("al_" + n, -12 * push, 0, 0);
				}
			}
			case Titan.THROW -> {
				float a = windup(t, Titan.THROW_HIT), b = blow(t, Titan.THROW_HIT, Titan.THROW_END);
				p.turn("torso", 16 * a - 20 * b, 0, 0).turn("au_r", 128 * a + 46 * b, 0, 18 * a - 8 * b).turn("al_r", 44 * a - 8 * b, 0, 0).turn("au_l", 122 * a + 40 * b, 0, -18 * a + 8 * b).turn("al_l", 44 * a - 8 * b, 0, 0).move("hips", 0, -5 * a, 0);
			}
			case Titan.BEAM -> {
				open = ease(t, Titan.BEAM_ON - 18, Titan.BEAM_ON) * (1 - ease(t, Titan.BEAM_OFF + 14, Titan.BEAM_END));
				float fire = ease(t, Titan.BEAM_ON - 2, Titan.BEAM_ON + 2) * (1 - ease(t, Titan.BEAM_OFF, Titan.BEAM_OFF + 4)), tremble = sin(s.age * 1.9F) * 0.8F * fire;
				p.turn("torso", 17 * open + tremble, sin((t - Titan.BEAM_ON) * 0.06F) * 5 * fire, 0).turn("head", 9 * open, 0, 0).turn("au_r", -22 * open, 0, 34 * open).turn("au_l", -22 * open, 0, -34 * open).turn("al_r", 16 * open, 0, 0).turn("al_l", 16 * open, 0, 0).move("hips", 0, -6 * open, 0);
			}
			case Titan.STOMP -> {
				float a = windup(t, Titan.STOMP_HIT), b = blow(t, Titan.STOMP_HIT, Titan.STOMP_END);
				p.turn("torso", 12 * a - 30 * b, 0, 0).turn("au_r", 150 * a + 62 * b, 0, 4 * a).turn("au_l", 150 * a + 62 * b, 0, -4 * a).turn("al_r", 20 * a - 20 * b, 0, 0).turn("al_l", 20 * a - 20 * b, 0, 0).move("hips", 0, 3 * a - 20 * b, 0);
				p.turn("lu_r", 34 * b, 0, 0).turn("ll_r", -50 * b, 0, 0).turn("lf_r", 16 * b, 0, 0).turn("lu_l", 34 * b, 0, 0).turn("ll_l", -50 * b, 0, 0).turn("lf_l", 16 * b, 0, 0);
			}
			case Boss.BREAK -> {
				float a = ease(t, 0, 30) * (1 - ease(t, 34, 40)), b = ease(t, 34, 40) * (1 - ease(t, 60, Titan.BREAK_END));
				p.turn("torso", -26 * a + 22 * b, 0, sin(s.age * 1.6F) * 1.6F * (a + b)).turn("head", -8 * a + 20 * b, 0, 0).turn("au_r", 46 * a - 16 * b, 0, -14 * a + 44 * b).turn("au_l", 46 * a - 16 * b, 0, 14 * a - 44 * b).move("hips", 0, -14 * a, 0);
				open = b;
			}
			default -> {
			}
		}
		if (s.death > 0) {
			// 무릎을 꿇으며 무너진다
			float d = ease(s.death, 0, 0.55F);
			p.move("hips", 0, -30 * d, 0).turn("torso", -34 * d, 0, 8 * d).turn("head", -20 * d, 0, 0).turn("lu_r", 50 * d, 0, 0).turn("ll_r", -84 * d, 0, 0).turn("lu_l", 50 * d, 0, 0).turn("ll_l", -84 * d, 0, 0);
		}
		p.move("core", 0, 0, 5 - 9 * open).turn("core", 0, 0, s.age * (0.5F + 5 * open));
	}

	public static void wreck(Rig.Pose p, State s) {
		float breath = sin(s.age * 0.045F), t = s.at, jaw = 13 + 3 * breath, curl = 1, lag = 0, swing = 0, roll = -s.step * 30, open = 0, reach = 0;
		stomp(p, s.step * 0.2F, s.pace, 19, 5);
		p.turn("torso", -5 + breath, 0, 0).turn("head", 3 - s.pitch * 0.3F - breath, -s.look * 0.35F, 0).turn("au_r", 12, 0, 6 + breath).turn("al_r", 20, 0, -4).turn("au_l", 8, 0, -7 - breath).turn("al_l", 14, 0, 2);
		String[] sides = {"r", "l"};
		switch (s.action) {
			case Wreck.SWIPE -> {
				float a = windup(t, Wreck.SWIPE_HIT), b = blow(t, Wreck.SWIPE_HIT, Wreck.SWIPE_END);
				p.turn("torso", 6 * a - 24 * b, -38 * a + 44 * b, 0).turn("hips", 0, -8 * a + 10 * b, 0).move("hips", 0, 3 * a - 14 * b, 0).turn("head", -4 * a + 14 * b, 22 * a - 26 * b, 0);
				p.turn("au_r", 128 * a + 48 * b, 30 * b, 34 * a - 8 * b).turn("al_r", 40 * a + 4 * b, 0, 0).turn("hand_r", -24 * a + 10 * b, 0, 0).turn("lu_r", 24 * b, 0, 0).turn("ll_r", -34 * b, 0, 0).turn("lf_r", 10 * b, 0, 0).turn("lu_l", -10 * b, 0, 0);
				for (int i = 0; i < 3; i++) {
					p.turn("f" + i, 34 * a - 16 * b, 0, (i - 1) * 9 * a);
				}
				p.turn("thumb", -30 * a + 12 * b, 0, 0);
				jaw += 14 * a;
			}
			case Wreck.STOMP -> {
				float a = windup(t, Wreck.STOMP_HIT), b = blow(t, Wreck.STOMP_HIT, Wreck.STOMP_END);
				p.turn("lu_r", 62 * a + 8 * b, 0, 0).turn("ll_r", -58 * a - 12 * b, 0, 0).turn("lf_r", 8 * a, 0, 0).move("hips", -9 * a, 4 * a - 13 * b, 0).turn("hips", 0, 0, 6 * a).turn("torso", 9 * a - 18 * b, 0, -4 * a).turn("lu_l", 18 * b, 0, 0).turn("ll_l", -26 * b, 0, 0);
				p.turn("au_r", 26 * a - 14 * b, 0, 34 * a + 10 * b).turn("au_l", 26 * a - 14 * b, 0, -34 * a - 10 * b);
				jaw += 10 * b;
			}
			case Wreck.WHIP -> {
				boolean two = s.phase == 2;
				float end = two ? Wreck.WHIP_BACK + Wreck.WHIP_SWING : Wreck.WHIP_HIT + Wreck.WHIP_SWING;
				float a = ease(t, 0, Wreck.WHIP_HIT - 8) * (1 - ease(t, end, end + 14)), k = ease(t, Wreck.WHIP_HIT - 2, Wreck.WHIP_HIT + Wreck.WHIP_SWING);
				if (two) {
					k -= ease(t, Wreck.WHIP_BACK - 2, Wreck.WHIP_BACK + Wreck.WHIP_SWING);
				}
				// 왼쪽 끝에서 오른쪽 끝까지. 몸통이 절반, 팔이 절반을 돈다
				float yaw = (Wreck.ARC - 2 * Wreck.ARC * k) * a;
				boolean fast = t > Wreck.WHIP_HIT - 2 && t < Wreck.WHIP_HIT + Wreck.WHIP_SWING || two && t > Wreck.WHIP_BACK - 2 && t < end;
				lag = (fast ? t < Wreck.WHIP_HIT + Wreck.WHIP_SWING ? 1 : -1 : 0) * 2.6F * a;
				curl = 1 - a;
				reach = a;
				p.turn("torso", -20 * a, yaw * 0.42F, 0).turn("hips", 0, yaw * 0.12F, 0).move("hips", 0, -15 * a, 0).turn("head", 12 * a, -yaw * 0.2F, 0);
				p.turn("au_l", 44 * a, yaw * 0.46F, 7 * a).turn("al_l", -12 * a, 0, -2 * a).turn("au_r", -20 * a, 0, 22 * a);
				for (int i = 0; i < 2; i++) {
					p.turn("lu_" + sides[i], (i == 0 ? 26 : 12) * a, 0, 0).turn("ll_" + sides[i], (i == 0 ? -34 : -24) * a, 0, 0).turn("lf_" + sides[i], 9 * a, 0, 0);
				}
				open = ease(t, end, end + 6) * (1 - ease(t, end + 30, end + 40));
				p.turn("torso", -12 * open + 2 * sin(s.age * 0.3F) * open, 0, 0).move("hips", 0, -8 * open, 0);
			}
			case Wreck.GRAB -> {
				float last = s.phase == 2 ? 18 : 0, a = ease(t, 0, Wreck.GRAB_DROP - 4) * (1 - ease(t, Wreck.GRAB_DROP - 2, Wreck.GRAB_DROP + 2)), b = ease(t, Wreck.GRAB_DROP - 2, Wreck.GRAB_DROP + 2) * (1 - ease(t, Wreck.GRAB_HIT + 10 + last, Wreck.GRAB_END + last));
				p.turn("crane", 16 * a - 20 * b, -34 * a - 52 * b, 0).turn("jib", 0, -16 * b, 14 * a - 8 * b).turn("grab", 0, 0, sin(s.age * 0.3F) * 10 * a).turn("torso", 5 * a - 9 * b, 0, 0).turn("au_r", 14 * a, 0, 16 * a).move("hips", 0, -4 * a - 6 * b, 0);
				// 떨어뜨린 집게는 따로 그린다
				p.move("grab", 0, (t > Wreck.GRAB_DROP - 1 && t < Wreck.GRAB_END - 12 + last ? 4000 : 0), 0);
				for (int i = 0; i < 6; i++) {
					float q = Mth.PI * i / 3;
					p.turn("tine" + i, -Mth.cos(q) * 22 * a, 0, Mth.sin(q) * 22 * a);
				}
			}
			case Wreck.VOLLEY -> {
				float a = windup(t, Wreck.VOLLEY_HIT), b = ease(t, Wreck.VOLLEY_HIT - 3, Wreck.VOLLEY_HIT) * (1 - ease(t, Wreck.VOLLEY_END - 16, Wreck.VOLLEY_END)), w = sin((t - Wreck.VOLLEY_HIT) * Mth.PI / 7) * b;
				p.turn("torso", 15 * a - 10 * b, 11 * w, 0).turn("head", -6 * a + 8 * b, -6 * w, 0).move("hips", 0, -8 * a, 0).turn("au_r", 20 * a - 22 * b, 0, 24 * a + 24 * b + 12 * w).turn("au_l", 20 * a - 22 * b, 0, -24 * a - 24 * b + 12 * w);
				for (String n : sides) {
					p.turn("lu_" + n, 20 * a, 0, 0).turn("ll_" + n, -28 * a, 0, 0).turn("lf_" + n, 8 * a, 0, 0);
				}
				jaw += 12 * b;
			}
			case Wreck.BREATH -> {
				float a = ease(t, 0, Wreck.BREATH_ON - 5) * (1 - ease(t, Wreck.BREATH_ON - 4, Wreck.BREATH_ON)), b = ease(t, Wreck.BREATH_ON - 4, Wreck.BREATH_ON) * (1 - ease(t, Wreck.BREATH_OFF, Wreck.BREATH_END));
				p.turn("torso", 15 * a - 16 * b, 0, 0).turn("head", 12 * a - 15 * b + sin(s.age * 1.7F) * 0.6F * b, 0, 0).move("hips", 0, -4 * a - 12 * b, 3 * a);
				for (int i = 0; i < 2; i++) {
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + sides[i], -18 * a - 22 * b, 0, 18 * k * a + 24 * k * b).turn("lu_" + sides[i], 22 * b, 0, 0).turn("ll_" + sides[i], -30 * b, 0, 0).turn("lf_" + sides[i], 9 * b, 0, 0);
				}
				jaw += 8 * a + 24 * b;
				open = Math.max(a, b);
			}
			case Wreck.RUSH -> {
				float a = ease(t, 0, 20) * (1 - ease(t, Wreck.RUSH_GO - 2, Wreck.RUSH_GO + 2)), b = ease(t, Wreck.RUSH_GO - 2, Wreck.RUSH_GO + 2) * (1 - ease(t, Wreck.RUSH_STOP, Wreck.RUSH_END)), shake = sin(s.age * 2.3F);
				p.turn("torso", -14 * a - 30 * b, 0, shake * 0.5F * (a + b)).turn("head", 8 * a + 24 * b, 0, 0).move("hips", 0, -12 * a - 20 * b + shake * 0.7F * (a + b), 10 * a - 6 * b);
				for (int i = 0; i < 2; i++) {
					float k = i == 0 ? 1 : -1;
					p.turn("lu_" + sides[i], 30 * a + (i == 0 ? 34 : 8) * b, 0, 0).turn("ll_" + sides[i], -46 * a - (i == 0 ? 36 : 40) * b, 0, 0).turn("lf_" + sides[i], 16 * a + (i == 0 ? 2 : 32) * b, 0, 0).turn("au_" + sides[i], -30 * a + 30 * b, 0, 14 * k * (a + b)).turn("al_" + sides[i], 30 * b, 0, 0);
				}
				roll = -s.age * (26 * a + 44 * b);
				jaw += 16 * b;
			}
			case Wreck.STAGGER -> {
				float k = ease(t, 0, 5) * (1 - ease(t, Wreck.STAGGER_END - 18, Wreck.STAGGER_END)), w = sin(t * 0.28F) * k;
				p.turn("torso", -24 * k, 6 * w, 7 * w).turn("head", -10 * k, 6 * w, -6 * w).move("hips", 5 * w, -24 * k, 6 * k).turn("au_r", 32 * k, 0, 10 * k).turn("au_l", 18 * k, 0, -14 * k).turn("crane", 10 * w, 0, 8 * k);
				p.turn("lu_r", 48 * k, 0, 0).turn("ll_r", -72 * k, 0, 0).turn("lf_r", 24 * k, 0, 0).turn("lu_l", 20 * k, 0, 0).turn("ll_l", -46 * k, 0, 0).turn("lf_l", 26 * k, 0, 0);
				jaw += 14 * k;
				open = k;
			}
			case Wreck.BREAK -> {
				float a = ease(t, 0, 26) * (1 - ease(t, Wreck.BREAK_HIT - 4, Wreck.BREAK_HIT)), b = ease(t, Wreck.BREAK_HIT - 4, Wreck.BREAK_HIT) * (1 - ease(t, 54, Wreck.BREAK_END)), w = sin(t * 2.6F) * (a + 0.4F * b);
				p.turn("torso", -30 * a + 18 * b, w, 0).turn("head", -10 * a + 18 * b, 0, w).move("hips", w, -16 * a - 3 * b, 0);
				for (int i = 0; i < 2; i++) {
					float k = i == 0 ? 1 : -1;
					p.turn("au_" + sides[i], 50 * a - 20 * b, 0, -6 * k * a + 50 * k * b).turn("al_" + sides[i], 40 * a + 8 * b, 0, 0).turn("lu_" + sides[i], 28 * a, 0, 0).turn("ll_" + sides[i], -42 * a, 0, 0).turn("lf_" + sides[i], 14 * a, 0, 0);
				}
				jaw += 30 * b;
				open = a;
			}
			case Wreck.RISE -> {
				float k = 1 - ease(t, 0, 62), a = ease(t, 0, 10) * (1 - ease(t, 56, 70)), b = ease(t, 60, 68) * (1 - ease(t, 74, Wreck.RISE_END)), w = sin(t * 2.2F) * (k > 0 ? 1 : 0);
				p.move("hips", w, -330 * k, 0).turn("torso", -18 * a + 14 * b, w * 0.6F, 0).turn("head", 16 * a + 16 * b, 0, 0);
				for (int i = 0; i < 2; i++) {
					float q = i == 0 ? 1 : -1;
					p.turn("au_" + sides[i], 96 * a - 16 * b, 0, 30 * q * a + 44 * q * b).turn("al_" + sides[i], 20 * a, 0, 0);
				}
				jaw += 30 * b;
			}
			default -> { }
		}
		p.turn("jaw", -jaw, 0, 0).move("core", 0, 0, -5 * open).turn("turbine", 0, 0, s.age * (s.phase == 2 ? 22 : 9)).turn("crane", breath, 3 * sin(s.age * 0.021F), 0).turn("grab", 2 * breath, 0, 3 * sin(s.age * 0.06F));
		for (int i = 0; i < 16; i++) {
			// 늘어진 사슬은 물결치고, 휘두를 때는 펴져 끝이 뒤따른다
			p.turn("ch" + i, (i > 9 ? 2.4F : 0) * reach, 0, (i > 1 ? 11 * (curl - 1) : 0) + lag + sin(s.age * 0.09F - i * 0.5F) * 1.3F * curl);
		}
		for (String n : sides) {
			for (int i = 0; i < 4; i++) {
				p.turn("w" + i + "_" + n + "a", roll, 0, 0).turn("w" + i + "_" + n + "b", roll, 0, 0);
			}
		}
	}

	private Motions() {
	}
}
