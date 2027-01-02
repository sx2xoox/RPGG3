package kr.rift.world;

import java.util.List;
import kr.rift.block.RiftBlocks;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.gear.Loadout;
import kr.rift.mob.Wreck;
import kr.rift.mob.RiftMobs;
import kr.rift.ride.Garage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** 항만 야적장의 싸움터. 부두 경적을 울리면 좌초선이 땅을 가르고 일어선다. */
public final class Dock {
	/** 싸움터의 넓이. Harbor 가 이 자리를 비우고 꾸민다. */
	static final int X0 = Harbor.QUAY + 28, X1 = Harbor.QUAY + 112, Z0 = -108, Z1 = -15;
	public static final Vec3 CENTER = new Vec3((X0 + X1) / 2 + 0.5, 65, (Z0 + Z1) / 2 + 0.5);
	public static final BlockPos HORN = new BlockPos(X0 + 3, 65, (Z0 + Z1) / 2 + 6);
	private static final double NEAR = 56, LEAVE = 76;
	private static final int REST = 6000, ABANDON = 400;

	private static Wreck boss;
	private static int rest, empty;

	private Dock() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(s -> tick(s.overworld()));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			boss = null;
			rest = 0;
		});
		UseBlockCallback.EVENT.register((p, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !level.getBlockState(hit.getBlockPos()).is(RiftBlocks.get("dock_horn"))) {
				return InteractionResult.PASS;
			}
			if (p instanceof ServerPlayer s) {
				horn(s);
			}
			return InteractionResult.SUCCESS;
		});
	}

	static boolean inside(int x, int z) {
		return x >= X0 && x <= X1 && z >= Z0 && z <= Z1;
	}

	private static double away(ServerPlayer p) {
		return p.position().subtract(CENTER).horizontalDistance();
	}

	private static boolean fights(ServerPlayer p) {
		return p.isAlive() && !p.isCreative() && !p.isSpectator();
	}

	private static void horn(ServerPlayer p) {
		ServerLevel level = p.level();
		if (boss != null) {
			Garage.tip(p, "좌초선이 이미 깨어 있습니다");
		} else if (rest > 0) {
			int s = (rest + 19) / 20;
			Garage.tip(p, "아직 조용합니다 · " + (s >= 60 ? s / 60 + "분 " : "") + s % 60 + "초 뒤에 다시 울려 보세요");
		} else {
			List<ServerPlayer> in = level.getPlayers(q -> fights(q) && away(q) < NEAR);
			if (in.isEmpty()) {
				Garage.tip(p, "크리에이티브에서는 깨어나지 않습니다");
				return;
			}
			in.forEach(Combat::armIfEmpty);
			wake(level, in);
			Combat.fx(p, kr.rift.net.Packets.FX_HORN, Vec3.atCenterOf(HORN), Vec3.atCenterOf(HORN), 0);
		}
	}

	private static void wake(ServerLevel level, List<ServerPlayer> in) {
		Wreck w = (Wreck) RiftMobs.create("wreck", level);
		Vec3 near = in.getFirst().position();
		float yaw = (float) Math.toDegrees(Math.atan2(near.z - CENTER.z, near.x - CENTER.x)) - 90;
		w.snapTo(CENTER.x, CENTER.y, CENTER.z, yaw, 0);
		w.setYBodyRot(yaw);
		// 가장 낮은 단계에 맞춰 처음 온 친구도 함께 싸울 수 있게 한다
		w.stage = in.stream().mapToInt(p -> Armory.of(p).stage).min().orElse(1);
		var hp = w.getAttribute(Attributes.MAX_HEALTH);
		hp.setBaseValue(hp.getBaseValue() * (1 + 0.6 * (in.size() - 1)));
		w.setHealth(w.getMaxHealth());
		w.home = CENTER;
		w.setPersistenceRequired();
		w.setTarget(in.getFirst());
		level.addFreshEntity(w);
		w.rise();
		boss = w;
		empty = 0;
	}

	private static void tick(ServerLevel level) {
		rest = Math.max(0, rest - 1);
		if (boss == null) {
			return;
		}
		if (!boss.isAlive()) {
			rest = boss.isDeadOrDying() ? REST : 0;
			boss = null;
			return;
		}
		empty = level.getPlayers(p -> fights(p) && away(p) < LEAVE).isEmpty() ? empty + 1 : 0;
		if (empty > ABANDON) {
			boss.discard();
			boss = null;
		}
	}

	/** 시험과 관리용. */
	public static Wreck boss() {
		return boss;
	}
}
