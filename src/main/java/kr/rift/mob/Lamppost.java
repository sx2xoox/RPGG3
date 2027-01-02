package kr.rift.mob;

import java.util.List;
import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 정예 가로등. 걷지 않고 땅속으로 옮겨 다닌다. 턱 셋으로 물고, 등롱에 빛을 모아 벼락을 내린다. 등롱이 켜진 동안이 기회다. */
public final class Lamppost extends Elite {
	public static final int BITE = 4, SHOCK = 5, SINK = 6, RISE = 7;
	public static final int[] BITES = {16, 30, 44};
	public static final int BITE_END = 64, SHOCK_ON = 24, SHOCK_END = 92, SINK_END = 26, RISE_HIT = 22, RISE_END = 44;
	private static final double REACH = 10;
	private final Vec3[] aim = new Vec3[3];
	private int count;

	public Lamppost(EntityType<? extends Lamppost> type, Level level) {
		super(type, level);
	}

	@Override
	public boolean open() {
		return action() == SHOCK && actionTime > 8 && actionTime < SHOCK_END - 8;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.lamppost(open());
	}

	/** 등롱이 매달린 자리. */
	private Vec3 lantern() {
		return spot(1.4, 7, 0.9);
	}

	@Override
	public List<AABB> parts() {
		return action() == SINK || action() == RISE && actionTime < RISE_HIT ? List.of() : List.of(AABB.ofSize(lantern(), 1.6, 2.6, 1.6), AABB.ofSize(spot(4.2, 9.8, 1.6), 3, 2.4, 3), AABB.ofSize(spot(-3.2, 7, 1.6), 2.8, 2.2, 2.8));
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		return (action() != SINK || actionTime < 12) && super.hurtServer(level, source, amount);
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		land(level, lantern());
		setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
		switch (action()) {
			case BITE -> {
				turnTo(t.position(), 3);
				for (int i = 0; i < 3; i++) {
					if (actionTime == BITES[i] - 10) {
						LivingEntity at = pick(level, t, i, REACH);
						Vec3 d = at.position().subtract(position()).multiply(1, 0, 1);
						aim[i] = ground(level, position().add(d.normalize().scale(Math.min(REACH, Math.max(2.4, d.length())))));
						fx(Packets.FX_MARK, aim[i], aim[i].add(2, 0, 0), 10);
					} else if (actionTime == BITES[i] && aim[i] != null) {
						fx(Packets.FX_RAKE, spot(i == 1 ? -3 : 3, 8, 2), aim[i].add(0, 0.6, 0), 0);
						for (Player p : players(level, aim[i], 2)) {
							strike(level, p, 150, 0.6, 0.4);
						}
					}
				}
				finish(BITE_END, 16);
			}
			case SHOCK -> {
				turnTo(t.position(), 2);
				int k = actionTime - SHOCK_ON;
				if (k >= 0 && k < 48 && k % 6 == 0) {
					LivingEntity at = pick(level, t, k / 6, 30);
					double a = k * 1.1, r = k % 18 == 0 ? 0 : 3;
					mark(level, at.position().add(at.getKnownMovement().multiply(6, 0, 6)).add(Math.cos(a) * r, 0, Math.sin(a) * r), 18, Packets.FX_STORM, 1.9, 120, null);
				}
				finish(SHOCK_END, 20);
			}
			case SINK -> {
				if (actionTime == 1) {
					fx(Packets.FX_SLAM, position(), position(), 3);
				}
				if (actionTime >= SINK_END) {
					Vec3 to = exit(level, t);
					teleportTo(to.x, to.y, to.z);
					turnTo(t.position(), 360);
					fx(Packets.FX_MARK, to, to.add(3.2, 0, 0), RISE_HIT);
					act(RISE);
				}
			}
			case RISE -> {
				if (actionTime == RISE_HIT) {
					fx(Packets.FX_SLAM, position(), position(), 5);
					for (Player p : players(level, position(), 3.2)) {
						strike(level, p, 180, 1, 0.8);
					}
				}
				finish(RISE_END, 8);
			}
			default -> {
				turnTo(t.position(), 4);
				if (rest == 0) {
					count++;
					if (dist > REACH + 2 && count % 2 == 0 || !hasLineOfSight(t) || count % 5 == 0) {
						act(SINK);
					} else {
						act(dist < REACH + 1 && count % 3 != 0 ? BITE : SHOCK);
					}
				}
			}
		}
	}

	/** 사람 둘레에서 솟을 수 있는 평평한 자리. 없으면 제자리. */
	private Vec3 exit(ServerLevel level, LivingEntity t) {
		for (int k = 0; k < 14; k++) {
			double a = random.nextDouble() * Math.PI * 2, r = 4 + k % 4;
			Vec3 g = ground(level, t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r));
			if (Math.abs(g.y - getY()) < 3 && level.noCollision(this, getBoundingBox().move(g.subtract(position())).deflate(0.1).move(0, 0.15, 0)) && !level.getBlockState(net.minecraft.core.BlockPos.containing(g.add(0, -0.5, 0))).isAir()) {
				return g;
			}
		}
		return position();
	}
}
