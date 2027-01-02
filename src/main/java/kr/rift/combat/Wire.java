package kr.rift.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 와이어 이동의 규칙: 어디에 걸리고, 어떻게 끌려가고, 언제 놓는가. */
public final class Wire {
	public static final double RANGE = 52, PULL = 1.35;
	public static final int TIME = 70;
	/** 벽에 걸렸을 때 이만큼 위까지 올라설 턱을 찾는다. */
	private static final int CLIMB = 6;

	/** hook: 와이어가 박힌 곳. goal: 몸이 향하는 곳. land: 올라설 수 있는 자리인가. */
	public record Line(Vec3 hook, Vec3 goal, boolean land) {
	}

	/** 바라보는 곳에 건다. 닿는 데가 없으면 null. */
	public static Line cast(Player p, double range) {
		Vec3 eye = p.getEyePosition();
		BlockHitResult hit = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		return hit.getType() == HitResult.Type.MISS ? null : line(p.level(), hit);
	}

	public static Line line(Level level, BlockHitResult hit) {
		Vec3 at = hit.getLocation();
		if (hit.getDirection() == Direction.UP) {
			return new Line(at, at.add(0, 0.5, 0), true);
		}
		if (hit.getDirection() == Direction.DOWN) {
			return new Line(at, at.add(0, -2.2, 0), false);
		}
		BlockPos b = hit.getBlockPos();
		for (int k = 0; k <= CLIMB; k++) {
			BlockPos top = b.above(k);
			double h = level.getBlockState(top).getCollisionShape(level, top).max(Direction.Axis.Y);
			if (h > 0 && open(level, top.above()) && open(level, top.above(2))) {
				return new Line(at, new Vec3(top.getX() + 0.5, top.getY() + h + 0.4, top.getZ() + 0.5), true);
			}
		}
		Vec3 out = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i()).scale(0.6);
		return new Line(at, at.add(out).add(0, -1, 0), false);
	}

	private static boolean open(Level level, BlockPos p) {
		return level.getBlockState(p).getCollisionShape(level, p).isEmpty();
	}

	/** 다음 틱의 속도. 다 왔으면 null. walled: 벽에 막혀 있다. */
	public static Vec3 pull(Vec3 at, Vec3 v, Line l, boolean walled) {
		Vec3 to = l.goal.subtract(at);
		double flat = to.horizontalDistance();
		if (l.land ? !walled && flat < 0.6 && to.y < 0.35 : to.length() < 1.3) {
			return null;
		}
		if (walled && to.y > -2.6) {
			// 벽을 타고 올라간다. 난간이 있으면 그 위까지
			return new Vec3(v.x * 0.5 + to.x / Math.max(1, flat) * 0.25, Math.min(0.95, 0.34 + Math.max(0, to.y) * 0.16), v.z * 0.5 + to.z / Math.max(1, flat) * 0.25);
		}
		Vec3 want = to.normalize().scale(Math.min(PULL, 0.45 + to.length() * 0.14));
		return v.lerp(want, 0.28);
	}

	/** 놓을 때 속도. 올라설 곳이면 턱 위로 살짝 뛰어오르고, 아니면 가던 힘을 남긴다. */
	public static Vec3 release(Vec3 at, Vec3 v, Line l) {
		Vec3 to = l.goal.subtract(at).multiply(1, 0, 1);
		return l.land ? new Vec3(to.x * 0.25, Math.clamp((l.goal.y - at.y) * 0.3 + 0.2, 0.12, 0.5), to.z * 0.25) : new Vec3(v.x * 0.85, Math.max(v.y * 0.7, 0.2), v.z * 0.85);
	}

	private Wire() {
	}
}
