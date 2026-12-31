package kr.rift.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 결정 사냥개. 둘레를 돌며 틈을 보다가 몸을 낮춘 뒤 덮친다. 한꺼번에 덮치는 건 둘까지. */
public final class Hound extends RiftMob {
	public static final int CROUCH = 13, LEAP = 14, STAGGER = 16;
	private int side = random.nextBoolean() ? 1 : -1;
	private boolean bitten;

	public Hound(EntityType<? extends Hound> type, Level level) {
		super(type, level);
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		switch (action()) {
			case WINDUP -> {
				getNavigation().stop();
				turnTo(t.position(), 14);
				if (actionTime >= CROUCH) {
					Vec3 to = t.position().add(t.getKnownMovement().scale(3)).subtract(position()).multiply(1, 0, 1);
					double d = Math.min(1.25, 0.35 + to.length() * 0.115);
					to = to.normalize();
					setDeltaMovement(to.x * d, 0.36, to.z * d);
					syncVelocity = true;
					bitten = false;
					act(STRIKE);
				}
			}
			case STRIKE -> {
				if (!bitten) {
					for (Player p : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.45), p -> p.isAlive() && !p.isCreative() && !p.isSpectator())) {
						strike(level, p, 90, 0.45, 0.2);
						bitten = true;
					}
				}
				if (actionTime > LEAP || actionTime > 4 && onGround()) {
					act(RECOVER);
				}
			}
			case RECOVER -> {
				if (actionTime >= STAGGER) {
					rest = 22 + random.nextInt(30);
					side = -side;
					act(IDLE);
				}
			}
			default -> {
				if (dist > 7.5F || !hasLineOfSight(t)) {
					getNavigation().moveTo(t, 1.3);
				} else {
					// 5칸 거리를 두고 옆으로 돈다
					Vec3 out = position().subtract(t.position()).multiply(1, 0, 1).normalize();
					Vec3 goal = t.position().add(out.yRot(side * 0.7F).scale(5));
					if (tickCount % 5 == 0 && !getNavigation().moveTo(goal.x, t.getY(), goal.z, 1.0)) {
						side = -side;
					}
					getLookControl().setLookAt(t, 30, 30);
					if (rest == 0 && dist > 2 && onGround() && attackers(level) < 2) {
						act(WINDUP);
					}
				}
			}
		}
	}

	private int attackers(ServerLevel level) {
		return level.getEntitiesOfClass(Hound.class, getBoundingBox().inflate(14), h -> h != this && (h.action() == WINDUP || h.action() == STRIKE)).size();
	}
}
