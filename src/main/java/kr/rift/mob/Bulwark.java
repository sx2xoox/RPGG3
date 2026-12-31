package kr.rift.mob;

import kr.rift.net.Packets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 방벽 거인. 방패로 정면을 막으며 걸어온다. 천천히 돌기 때문에 등을 노리거나 공격 뒤 빈틈을 친다. */
public final class Bulwark extends RiftMob {
	/** 행동 번호: WINDUP/STRIKE/RECOVER 대신 두 공격을 따로 둔다. */
	public static final int BASH = 4, SLAM = 5;
	public static final int BASH_HIT = 17, BASH_END = 36, SLAM_HIT = 27, SLAM_END = 58;
	private int count;

	public Bulwark(EntityType<? extends Bulwark> type, Level level) {
		super(type, level);
	}

	public boolean guarding() {
		return action() == IDLE || action() == BASH && actionTime < BASH_HIT;
	}

	@Override
	public float taken(Vec3 attacker) {
		return MobRules.bulwark(angleTo(attacker), guarding());
	}

	@Override
	protected void think(ServerLevel level, LivingEntity t, float dist) {
		switch (action()) {
			case BASH -> {
				getNavigation().stop();
				if (actionTime < BASH_HIT - 5) {
					turnTo(t.position(), 3.5F);
				} else if (actionTime == BASH_HIT - 3) {
					setDeltaMovement(facing().scale(0.55).add(0, 0.05, 0));
				} else if (actionTime == BASH_HIT) {
					sweep(level, 4.6, 55, 140, 1.3, 0.35);
				} else if (actionTime >= BASH_END) {
					done(24);
				}
			}
			case SLAM -> {
				getNavigation().stop();
				if (actionTime == SLAM_HIT) {
					Vec3 c = position().add(facing().scale(1.6));
					// 땅을 타고 오는 충격이라 떠 있으면 맞지 않는다
					for (Player p : players(level, c, 6)) {
						if (p.onGround()) {
							strike(level, p, 180, 0.7, 0.55);
						}
					}
					fx(Packets.FX_SLAM, c, c, 6);
				} else if (actionTime >= SLAM_END) {
					done(30);
				}
			}
			default -> {
				if (dist > 3.2F) {
					getNavigation().moveTo(t, 1);
				} else {
					getNavigation().stop();
				}
				turnTo(t.position(), 3.5F);
				if (rest == 0 && dist < 4.6F && hasLineOfSight(t)) {
					// 옆이나 뒤에 붙으면 바닥을 쳐서 떼어 낸다
					act(angleTo(t.position()) > 60 || ++count % 3 == 0 ? SLAM : BASH);
				}
			}
		}
	}

	private void done(int wait) {
		rest = wait;
		act(IDLE);
	}

	@Override
	public int deathLength() {
		return 34;
	}
}
