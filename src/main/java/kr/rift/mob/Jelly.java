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

/** 등불해파리. 머리 위로 떠와 발밑에 전기를 떨어뜨린다. 바닥의 고리가 차기 전에 벗어나면 되고, 쏜 뒤에는 낮게 내려앉는다. */
public final class Jelly extends RiftMob {
	public static final int LOCK = 8, DROP = 32, SINK = 46;
	public static final double RADIUS = 2.8;
	private Vec3 under = Vec3.ZERO;
	private final float sway = random.nextFloat() * 6;

	public Jelly(EntityType<? extends Jelly> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		double high = action() == RECOVER ? 1.2 : 4.4, pace = action() == WINDUP ? 0.02 : action() == RECOVER ? 0.1 : 0.24;
		Vec3 base = action() == IDLE ? t.position().add(Mth.cos(tickCount * 0.03F + sway) * 1.1, 0, Mth.sin(tickCount * 0.037F + sway) * 1.1) : under;
		Vec3 top = base.add(0, high, 0);
		// 지붕 아래에서는 천장에 닿지 않게 낮춘다
		double roof = level.clip(new ClipContext(base.add(0, 1.9, 0), top.add(0, 2.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation().y - 2.6;
		Vec3 step = new Vec3(top.x, Math.max(base.y + 0.3, Math.min(top.y, roof)), top.z).subtract(position());
		if (horizontalCollision) {
			step = step.add(0, 6, 0);
		}
		setDeltaMovement(getDeltaMovement().lerp(step.length() > 1 ? step.normalize().scale(pace) : step.scale(pace), 0.14));
		turnTo(t.position(), 6);
		switch (action()) {
			case WINDUP -> {
				if (actionTime == 1) {
					under = ground(level, t.position());
				}
				if (actionTime == LOCK) {
					under = ground(level, t.position());
					fx(Packets.FX_MARK, under, under.add(RADIUS, 0, 0), DROP - LOCK);
				}
				if (actionTime >= DROP) {
					fx(Packets.FX_DROP, position().add(0, 0.4, 0), under, 1);
					for (Player p : players(level, under, RADIUS)) {
						if (Math.abs(p.getY() - under.y) < 3.5) {
							strike(level, p, 140, 0.35, 0.2);
						}
					}
					act(RECOVER);
				}
			}
			case RECOVER -> {
				if (actionTime >= SINK) {
					rest = 20 + random.nextInt(30);
					act(IDLE);
				}
			}
			default -> {
				if (rest == 0 && position().subtract(t.position()).horizontalDistance() < 3 && hasLineOfSight(t)) {
					act(WINDUP);
				}
			}
		}
	}

	private Vec3 ground(ServerLevel level, Vec3 at) {
		return level.clip(new ClipContext(at.add(0, 1, 0), at.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
	}

	@Override
	public boolean causeFallDamage(double d, float m, DamageSource s) {
		return false;
	}
}
