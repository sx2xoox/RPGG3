package kr.rift.mob;

import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 떠돌이 변전기. 발밑에 표시를 남기고 벼락을 내린다. 방전하고 나면 껍질이 벌어져 심이 드러난다. */
public final class Dynamo extends RiftMob {
	public static final int BOLTS = 4, NOVA = 5, OPEN = 6;
	/** 표시하는 틱과 떨어지기까지 걸리는 시간. */
	public static final int FIRST = 16, GAP = 11, SHOTS = 3, FALL = 14, BOLTS_END = FIRST + GAP * (SHOTS - 1) + FALL + 4, NOVA_HIT = 28, NOVA_END = 36, OPEN_END = 56;
	public static final double BOLT_R = 1.7, NOVA_R = 6.5;
	private final Vec3[] marks = new Vec3[SHOTS];
	private int side = 1;

	public Dynamo(EntityType<? extends Dynamo> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.dynamo(action() == OPEN);
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		boolean sees = hasLineOfSight(t);
		if (tickCount % 80 == 0 || horizontalCollision) {
			side = -side;
		}
		Vec3 out = position().subtract(t.position()).multiply(1, 0, 1).normalize();
		double high = action() == OPEN ? 0.2 : 0.9;
		Vec3 goal = t.position().add(out.yRot(side * 0.3F).scale(sees ? 8 : 3)).add(0, high + Mth.sin(tickCount * 0.06F) * 0.25, 0), step = goal.subtract(position());
		step = step.length() > 1 ? step.normalize() : step;
		setDeltaMovement(getDeltaMovement().lerp(step.scale(action() == IDLE ? 0.17 : 0.03), 0.12));
		turnTo(t.position(), 5);
		switch (action()) {
			case BOLTS -> {
				for (int i = 0; i < SHOTS; i++) {
					int at = FIRST + GAP * i;
					if (actionTime == at) {
						marks[i] = floor(level, t.position().add(t.getKnownMovement().multiply(i * 3, 0, i * 3)));
						fx(Packets.FX_MARK, marks[i], marks[i].add(BOLT_R, 0, 0), FALL);
					} else if (actionTime == at + FALL && marks[i] != null) {
						fx(Packets.FX_BOLT, position().add(0, 2.4, 0), marks[i], 1);
						for (Player p : players(level, marks[i], BOLT_R)) {
							strike(level, p, 120, 0.3, 0.35);
						}
					}
				}
				if (actionTime >= BOLTS_END) {
					act(OPEN);
				}
			}
			case NOVA -> {
				if (actionTime == 1) {
					Vec3 f = floor(level, position());
					fx(Packets.FX_MARK, f, f.add(NOVA_R, 0, 0), NOVA_HIT);
				} else if (actionTime == NOVA_HIT) {
					Vec3 f = floor(level, position());
					fx(Packets.FX_NOVA, f, f, (int) Math.round(NOVA_R));
					for (Player p : players(level, f, NOVA_R)) {
						if (hasLineOfSight(p)) {
							strike(level, p, 140, 1.4, 0.4);
						}
					}
				}
				if (actionTime >= NOVA_END) {
					act(OPEN);
				}
			}
			case OPEN -> {
				if (actionTime >= OPEN_END) {
					rest = 24 + random.nextInt(20);
					act(IDLE);
				}
			}
			default -> {
				if (rest == 0 && sees && dist < 18) {
					act(dist < 5.5F ? NOVA : BOLTS);
				}
			}
		}
	}

	/** 바로 아래 바닥. */
	private Vec3 floor(ServerLevel level, Vec3 p) {
		return level.clip(new ClipContext(p.add(0, 0.8, 0), p.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
	}

	@Override
	public boolean causeFallDamage(double d, float m, DamageSource s) {
		return false;
	}
}
