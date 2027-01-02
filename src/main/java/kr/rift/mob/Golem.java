package kr.rift.mob;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 정예 거인. 두 주먹으로 땅을 울리고 어깨로 밀고 들어온다. 가슴의 금은 팔을 들 때만 벌어지고, 벽에 박으면 한참 열려 있다. */
public final class Golem extends Elite {
	public static final int SMASH = 4, SWING = 5, RUSH = 6, THROW = 7, STUN = 8;
	public static final int SMASH_HIT = 30, SMASH_END = 66, SWING_HIT = 20, SWING_END = 48, RUSH_GO = 26, RUSH_OFF = 56, RUSH_END = 78, THROW_HIT = 28, THROW_END = 56, STUN_END = 70;
	private static final double WAVE = 0.8, WAVE_MAX = 12;
	private final Set<UUID> struck = new HashSet<>();
	private Vec3 origin = Vec3.ZERO;
	private double wave = -1;
	private int count;

	public Golem(EntityType<? extends Golem> type, Level level) {
		super(type, level);
	}

	@Override
	public boolean open() {
		return action() == STUN || action() == SMASH && actionTime > 8 && actionTime < SMASH_HIT || action() == THROW && actionTime > 8 && actionTime < THROW_HIT + 6;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.golem(angleTo(attacker), open());
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		land(level, position());
		ring(level);
		if (action() != IDLE) {
			getNavigation().stop();
		}
		switch (action()) {
			case SMASH -> {
				if (actionTime < SMASH_HIT - 8) {
					turnTo(t.position(), 5);
				}
				if (actionTime == SMASH_HIT) {
					origin = spot(0, 0, 4);
					wave = 1;
					fx(Packets.FX_SLAM, origin, origin, (int) WAVE_MAX);
					for (Player p : players(level, origin, 3.4)) {
						strike(level, p, 220, 1, 0.5);
					}
				}
				finish(SMASH_END, 20);
			}
			case SWING -> {
				if (actionTime < SWING_HIT - 5) {
					turnTo(t.position(), 6);
				}
				if (actionTime == SWING_HIT) {
					sweep(level, 7.6, 80, 180, 1.5, 0.35);
					fx(Packets.FX_RAKE, spot(5.4, 3.2, 2), spot(-5, 2, 3), 1);
				}
				finish(SWING_END, 18);
			}
			case RUSH -> rush(level, t);
			case THROW -> {
				if (actionTime < THROW_HIT) {
					turnTo(t.position(), 6);
				}
				if (actionTime == THROW_HIT) {
					for (int i = -1; i <= 1; i++) {
						Vec3 way = t.position().add(t.getKnownMovement().multiply(10, 0, 10)).subtract(position()).multiply(1, 0, 1);
						mark(level, position().add(way.yRot(i * 0.34F)), 24 + Math.abs(i) * 4, Packets.FX_SLAM, 2.6, 170, spot(i * 2, 9, 2));
					}
				}
				finish(THROW_END, 18);
			}
			case STUN -> finish(STUN_END, 6);
			default -> {
				if (dist > 5.5F) {
					getNavigation().moveTo(t, 1);
				} else {
					getNavigation().stop();
				}
				turnTo(t.position(), 4);
				if (rest == 0 && hasLineOfSight(t)) {
					count++;
					if (dist < 7.5F) {
						act(count % 2 == 0 ? SWING : SMASH);
					} else if (dist < 24) {
						act(count % 2 == 0 && dist < 18 && Math.abs(t.getY() - getY()) < 2 ? RUSH : THROW);
					}
				}
			}
		}
	}

	private void rush(ServerLevel level, LivingEntity t) {
		if (actionTime < RUSH_GO - 6) {
			turnTo(t.position(), 5);
		} else if (actionTime == RUSH_GO - 6) {
			fx(Packets.FX_LANE, position(), position().add(facing().scale(20)), 6);
			struck.clear();
		} else if (actionTime >= RUSH_GO && actionTime < RUSH_OFF) {
			Vec3 v = facing().scale(0.74);
			setDeltaMovement(v.x, getDeltaMovement().y, v.z);
			for (Player p : players(level, spot(0, 0, 2), 3)) {
				if (struck.add(p.getUUID())) {
					strike(level, p, 230, 1.9, 0.5);
				}
			}
			if (horizontalCollision && actionTime > RUSH_GO + 3) {
				Vec3 c = spot(0, 0, 3);
				fx(Packets.FX_SLAM, c, c, 6);
				fx(Packets.FX_SHATTER, c.add(0, 5, 0), c, 4);
				act(STUN);
				return;
			}
		}
		finish(RUSH_END, 20);
	}

	/** 주먹에서 퍼지는 고리. 지나갈 때 땅에 발이 붙어 있으면 맞는다. */
	private void ring(ServerLevel level) {
		if (wave < 0) {
			return;
		}
		double before = wave;
		wave += WAVE;
		for (Player p : players(level, origin, wave)) {
			if (p.onGround() && MobRules.ringHits(p.position().subtract(origin).horizontalDistance(), before, wave)) {
				strike(level, p, 130, 0.5, 0.5);
			}
		}
		if (wave > WAVE_MAX) {
			wave = -1;
		}
	}
}
