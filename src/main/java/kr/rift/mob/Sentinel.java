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

/** 떠도는 가로등. 거리를 두고 떠서 결정에 빛을 모은다. 마지막 순간 조준이 굳으니 그때 비키면 된다. */
public final class Sentinel extends RiftMob {
	public static final int CHARGE = 36, LOCK = 27, COOL = 24;
	private static final double RANGE = 34;
	private int side = random.nextBoolean() ? 1 : -1;
	private Vec3 aim = Vec3.ZERO;

	public Sentinel(EntityType<? extends Sentinel> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	private Vec3 gem() {
		return position().add(0, 1.9, 0).add(facing().scale(1.1));
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		Vec3 out = position().subtract(t.position()).multiply(1, 0, 1).normalize();
		boolean sees = hasLineOfSight(t);
		float speed = action() == IDLE ? 0.2F : 0.05F;
		if (tickCount % 70 == 0 || horizontalCollision) {
			side = -side;
		}
		Vec3 goal = t.position().add(out.yRot(side * 0.35F).scale(sees ? 12 : 4)).add(0, 2.2 + Mth.sin(tickCount * 0.07F) * 0.4, 0);
		Vec3 step = goal.subtract(position());
		step = step.length() > 1 ? step.normalize() : step;
		setDeltaMovement(getDeltaMovement().lerp(step.scale(speed), 0.15));
		if (action() != WINDUP || actionTime < LOCK) {
			turnTo(t.position(), 9);
			Vec3 d = t.getBoundingBox().getCenter().subtract(gem());
			setXRot((float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG));
			aim = d.normalize();
		}
		switch (action()) {
			case WINDUP -> {
				if (actionTime % 2 == 0) {
					fx(Packets.FX_AIM, gem(), end(level), actionTime >= LOCK ? 2 : 1);
				}
				if (!sees && actionTime < LOCK) {
					act(IDLE);
				} else if (actionTime >= CHARGE) {
					fire(level);
					act(RECOVER);
				}
			}
			case RECOVER -> {
				if (actionTime >= COOL) {
					rest = 25 + random.nextInt(25);
					act(IDLE);
				}
			}
			default -> {
				if (rest == 0 && sees && dist < 22) {
					act(WINDUP);
				}
			}
		}
	}

	private Vec3 end(ServerLevel level) {
		return level.clip(new ClipContext(gem(), gem().add(aim.scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
	}

	private void fire(ServerLevel level) {
		Vec3 a = gem(), b = end(level);
		for (Player p : level.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(a, b).inflate(1.5), p -> p.isAlive() && !p.isCreative() && !p.isSpectator())) {
			Vec3 c = p.getBoundingBox().getCenter();
			if (p.getBoundingBox().inflate(0.35).clip(a, b).isPresent() || MobRules.lineDistanceSqr(c.x, c.y, c.z, a.x, a.y, a.z, b.x, b.y, b.z) < 0.36) {
				strike(level, p, 160, 0.5, 0.15);
			}
		}
		fx(Packets.FX_RAY, a, b, 1);
		setDeltaMovement(getDeltaMovement().add(aim.scale(-0.35)));
	}

	@Override
	public boolean causeFallDamage(double d, float m, DamageSource s) {
		return false;
	}
}
