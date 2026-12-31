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

/** 장갑 굴착기. 삽날을 앞세워 곧장 밀고 들어온다. 벽에 박으면 한동안 멈추고, 뒤쪽 배기관이 약점이다. */
public final class Dozer extends RiftMob {
	public static final int CHARGE = 4, PLOW = 5, STUN = 6, SPIN = 7;
	public static final int CHARGE_GO = 26, CHARGE_END = 62, CHARGE_REST = 78, PLOW_HIT = 16, PLOW_END = 40, STUN_END = 64, SPIN_HIT = 14, SPIN_END = 38;
	private final Set<UUID> struck = new HashSet<>();

	public Dozer(EntityType<? extends Dozer> type, Level level) {
		super(type, level);
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.dozer(angleTo(attacker), action() == STUN);
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		if (action() != IDLE) {
			getNavigation().stop();
		}
		switch (action()) {
			case CHARGE -> {
				if (actionTime < CHARGE_GO - 6) {
					turnTo(t.position(), 4);
				} else if (actionTime == CHARGE_GO - 6) {
					fx(Packets.FX_LANE, position(), position().add(facing().scale(18)), 6);
					struck.clear();
				} else if (actionTime >= CHARGE_GO && actionTime < CHARGE_END) {
					Vec3 v = facing().scale(0.72);
					setDeltaMovement(v.x, getDeltaMovement().y, v.z);
					for (Player p : players(level, position().add(facing().scale(1.8)), 2.5)) {
						if (struck.add(p.getUUID())) {
							strike(level, p, 220, 1.7, 0.5);
						}
					}
					if (horizontalCollision && actionTime > CHARGE_GO + 3) {
						Vec3 c = position().add(facing().scale(2.4));
						fx(Packets.FX_SLAM, c, c, 4);
						act(STUN);
						return;
					}
				}
				finish(CHARGE_REST, 24);
			}
			case PLOW -> {
				if (actionTime < PLOW_HIT - 5) {
					turnTo(t.position(), 3);
				} else if (actionTime == PLOW_HIT - 2) {
					setDeltaMovement(facing().scale(0.5));
				} else if (actionTime == PLOW_HIT) {
					sweep(level, 5, 52, 170, 1.3, 0.6);
				}
				finish(PLOW_END, 22);
			}
			case SPIN -> {
				if (actionTime > 6 && actionTime < 30) {
					setYRot(yBodyRot + 15);
					yBodyRot += 15;
				}
				if (actionTime == SPIN_HIT) {
					for (Player p : players(level, position(), 4.6)) {
						strike(level, p, 130, 1.3, 0.35);
					}
				}
				finish(SPIN_END, 26);
			}
			case STUN -> finish(STUN_END, 10);
			default -> {
				turnTo(t.position(), 2.6F);
				if (dist > 4) {
					getNavigation().moveTo(t, 1);
				} else {
					getNavigation().stop();
				}
				if (rest == 0 && hasLineOfSight(t)) {
					float a = angleTo(t.position());
					if (dist < 5) {
						act(a > 70 ? SPIN : PLOW);
					} else if (dist < 20 && a < 25 && Math.abs(t.getY() - getY()) < 2) {
						act(CHARGE);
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
	public boolean isPushable() {
		return false;
	}

	@Override
	public int deathLength() {
		return 34;
	}
}
