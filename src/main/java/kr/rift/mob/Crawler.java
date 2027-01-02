package kr.rift.mob;

import java.util.ArrayList;
import java.util.List;
import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 선로지네. 머리 장갑은 단단하지만 물기 전에 몸을 세워 배를 드러낸다.
 * 긴 몸통은 머리가 지나간 길을 따라오고, 몸통 어디를 맞혀도 맞는다.
 */
public final class Crawler extends RiftMob {
	public static final int BITE = 4, WHIP = 5, RUSH = 6;
	public static final int BITE_HIT = 22, BITE_END = 46, WHIP_HIT = 16, WHIP_END = 40, RUSH_GO = 20, RUSH_END = 38, RUSH_REST = 58;
	/** 마디 수와 마디 하나의 길이(블록), 엔티티 자리에서 첫 마디까지. */
	public static final int SEGMENTS = 8;
	private static final double LINK = 14 / 16.0, LEAD = 30 / 16.0;
	private static final int LAG = 3;
	private final float[] trail = new float[SEGMENTS * LAG + 1];
	private boolean started;
	private int count;

	public Crawler(EntityType<? extends Crawler> type, Level level) {
		super(type, level);
	}

	@Override
	public void tick() {
		super.tick();
		if (!started) {
			java.util.Arrays.fill(trail, yBodyRot);
			started = true;
		}
		System.arraycopy(trail, 0, trail, 1, trail.length - 1);
		trail[0] = yBodyRot;
	}

	/** i 번째 마디가 앞 마디에서 꺾인 각(도). */
	public float bend(int i, float partial) {
		return i == 0 ? 0 : Math.clamp(Mth.wrapDegrees(past(i, partial) - past(i - 1, partial)), -30F, 30F);
	}

	private float past(int i, float partial) {
		int k = i * LAG;
		return k + 1 >= trail.length ? trail[trail.length - 1] : Mth.rotLerp(partial, trail[k + 1], trail[k]);
	}

	@Override
	public List<AABB> parts() {
		List<AABB> out = new ArrayList<>();
		float yaw = yBodyRot;
		Vec3 at = position().add(Vec3.directionFromRotation(0, yaw).scale(LEAD));
		out.add(AABB.ofSize(at.add(Vec3.directionFromRotation(0, yaw).scale(0.6)).add(0, 0.85, 0), 1.3, 1, 1.3));
		for (int i = 0; i < SEGMENTS; i++) {
			yaw += bend(i, 1);
			Vec3 d = Vec3.directionFromRotation(0, yaw).scale(LINK);
			out.add(AABB.ofSize(at.subtract(d.scale(0.5)).add(0, 0.9, 0), 1.2, 1.2, 1.2));
			at = at.subtract(d);
		}
		return out;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.crawler(angleTo(attacker), action() == BITE && actionTime < BITE_HIT + 2);
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		if (action() != IDLE) {
			getNavigation().stop();
		}
		switch (action()) {
			case BITE -> {
				if (actionTime < BITE_HIT - 6) {
					turnTo(t.position(), 5);
				} else if (actionTime == BITE_HIT - 2) {
					setDeltaMovement(facing().scale(dist > 4 ? 0.6 : 0.1).add(0, 0.1, 0));
				} else if (actionTime == BITE_HIT) {
					sweep(level, 5.6, 42, 150, 0.7, 0.3);
				}
				finish(BITE_END, 16);
			}
			case WHIP -> {
				if (actionTime == WHIP_HIT) {
					for (Player p : players(level, position(), 5)) {
						strike(level, p, 110, 1.1, 0.35);
					}
					fx(Packets.FX_SLAM, position(), position(), 4);
				}
				finish(WHIP_END, 18);
			}
			case RUSH -> {
				if (actionTime < RUSH_GO - 5) {
					turnTo(t.position(), 7);
				} else if (actionTime >= RUSH_GO && actionTime < RUSH_END) {
					Vec3 v = facing().scale(0.85);
					setDeltaMovement(v.x, getDeltaMovement().y, v.z);
					if ((actionTime - RUSH_GO) % 6 == 2) {
						sweep(level, 3.4, 60, 90, 0.9, 0.35);
					}
					if (horizontalCollision && actionTime > RUSH_GO + 2) {
						act(IDLE);
						rest = 34;
					}
				}
				finish(RUSH_REST, 20);
			}
			default -> {
				turnTo(t.position(), 6);
				if (dist < 3.8F) {
					// 너무 붙으면 물러나 얼굴이 시야를 다 가리지 않게 한다
					getNavigation().stop();
					setDeltaMovement(facing().scale(-0.16).add(0, getDeltaMovement().y, 0));
				} else if (dist > 5) {
					getNavigation().moveTo(t, 1);
				} else {
					getNavigation().stop();
				}
				if (rest == 0 && hasLineOfSight(t)) {
					if (dist < 5.4F) {
						act(angleTo(t.position()) > 55 || ++count % 3 == 0 ? WHIP : BITE);
					} else if (dist > 7 && dist < 16 && angleTo(t.position()) < 20 && Math.abs(t.getY() - getY()) < 2) {
						act(RUSH);
					}
				}
			}
		}
	}

	private void finish(int at, int wait) {
		if (actionTime >= at) {
			rest = wait;
			act(IDLE);
		}
	}

	@Override
	public int deathLength() {
		return 30;
	}
}
