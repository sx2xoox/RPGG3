package kr.rift.ride;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.net.Packets;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 지갑 저장과 탈것 부르기. 한 사람이 세워 둘 수 있는 탈것은 한 대다. */
public final class Garage {
	/** 이 거리 안에 세워 둔 탈것은 부르기 키로 돌려보낸다. */
	private static final double NEAR = 8;
	static final AttachmentType<Purse> PURSE = AttachmentRegistry.create(Rift.id("purse"), b -> b.persistent(Purse.CODEC).copyOnDeath().initializer(Purse::new));
	private static final Map<UUID, Vehicle> OUT = new HashMap<>();

	public static void register() {
		Vehicle.register();
		ServerPlayNetworking.registerGlobalReceiver(Packets.Call.TYPE, (p, ctx) -> call(ctx.player(), p.ride()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> sync(h.player));
		ServerPlayerEvents.LEAVE.register(Garage::store);
		ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> sync(now));
		CommandRegistrationCallback.EVENT.register((d, access, env) -> {
			var ride = Commands.literal("ride");
			for (Ride r : Ride.values()) {
				ride.then(Commands.literal(r.id()).executes(c -> {
					give(c.getSource().getPlayerOrException(), r);
					return call(c.getSource().getPlayerOrException(), r.ordinal()) ? 1 : 0;
				}));
			}
			d.register(Commands.literal("rift").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).then(ride));
		});
	}

	public static Purse of(ServerPlayer p) {
		return p.getAttachedOrCreate(PURSE);
	}

	/** 바뀐 지갑을 저장하고 화면에 알린다. */
	public static void sync(ServerPlayer p) {
		p.setAttached(PURSE, of(p));
		if (ServerPlayNetworking.canSend(p, Packets.Wallet.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Wallet(Packets.still(Purse.CODEC, of(p))));
		}
	}

	public static void give(ServerPlayer p, Ride r) {
		of(p).own(r);
		sync(p);
	}

	public static Vehicle out(ServerPlayer p) {
		Vehicle v = OUT.get(p.getUUID());
		return v == null || v.isRemoved() ? null : v;
	}

	/** 세워 둔 탈것을 돌려보낸다. */
	private static void store(ServerPlayer p) {
		Vehicle v = OUT.remove(p.getUUID());
		if (v != null) {
			v.ejectPassengers();
			v.discard();
		}
	}

	/** 옆에 있으면 돌려보내고, 없으면 앞에 부른다. which 가 음수면 마지막에 타던 것. */
	public static boolean call(ServerPlayer p, int which) {
		Purse purse = of(p);
		Ride r = which < 0 ? purse.last : which < Ride.values().length ? Ride.values()[which] : null;
		if (!p.isAlive() || p.isSpectator() || p.isPassenger()) {
			return false;
		}
		if (which < 0 && purse.rides.contains(Ride.JETSKI)) {
			// 물가에서는 제트스키를, 뭍에서는 마지막에 타던 것을 부른다
			Vehicle v = out(p);
			boolean wet = v != null && v.ride.boat() ? v.distanceTo(p) < NEAR + 4 : moor(p, Vehicle.create(Ride.JETSKI, p.level())) != null;
			r = wet ? Ride.JETSKI : r == Ride.JETSKI ? purse.rides.stream().filter(o -> !o.boat()).findFirst().orElse(r) : r;
		}
		if (kr.rift.world.Site.at(p.position()) != null) {
			tip(p, "여기서는 탈것을 부를 수 없습니다");
			return false;
		}
		if (r == null || !purse.rides.contains(r)) {
			tip(p, "부를 탈것이 없습니다");
			return false;
		}
		Vehicle old = out(p);
		if (old != null && !old.getPassengers().isEmpty()) {
			tip(p, "다른 사람이 타고 있습니다");
			return false;
		}
		if (old != null && old.ride == r && old.distanceTo(p) < NEAR + (r.boat() ? 4 : 0)) {
			store(p);
			return true;
		}
		Vehicle v = Vehicle.create(r, p.level());
		Vec3 at = r.boat() ? moor(p, v) : spot(p, v);
		if (at == null) {
			tip(p, r.boat() ? "제트스키는 물가에서 불러 주세요" : "세울 자리가 없습니다. 넓은 곳에서 불러 주세요");
			return false;
		}
		store(p);
		v.snapTo(at.x, at.y, at.z, v.getYRot(), 0);
		p.level().addFreshEntity(v);
		OUT.put(p.getUUID(), v);
		if (purse.last != r && !(r.boat() && purse.rides.size() > 1)) {
			purse.last = r;
			sync(p);
		}
		return true;
	}

	/** 가까운 물 위의 빈 자리. 물가에 나란히 띄운다. */
	private static Vec3 moor(ServerPlayer p, Vehicle v) {
		ServerLevel level = p.level();
		for (double d = 1.6; d < 8; d += 0.8) {
			for (int a : new int[] {0, 30, -30, 60, -60, 90, -90, 135, -135, 180}) {
				float yaw = (p.getYRot() + a) * Mth.DEG_TO_RAD;
				Vec3 flat = p.position().add(-Mth.sin(yaw) * d, 0, Mth.cos(yaw) * d);
				for (int dy = 1; dy >= -3; dy--) {
					net.minecraft.core.BlockPos b = net.minecraft.core.BlockPos.containing(flat.add(0, dy, 0));
					var f = level.getFluidState(b);
					if (f.isEmpty()) {
						if (!level.getBlockState(b).isAir()) {
							break;
						}
						continue;
					}
					Vec3 at = new Vec3(flat.x, b.getY() + f.getHeight(level, b) - 0.24, flat.z);
					if (!level.getFluidState(b.below()).isEmpty() && !kr.rift.world.Ferry.hits(at.x, at.z, 2, level.getGameTime())) {
						for (int t : new int[] {90, -90, 0, 45, -45}) {
							float face = Math.round(p.getYRot() / 45) * 45 + t;
							if (v.fits(at, face)) {
								v.setYRot(face);
								return at;
							}
						}
					}
					break;
				}
			}
		}
		return null;
	}

	/** 바라보는 쪽부터 둘레를 훑어 빈 자리를 찾고 방향을 맞춘다. */
	private static Vec3 spot(ServerPlayer p, Vehicle v) {
		ServerLevel level = p.level();
		for (double d = v.ride.width / 2 + 1.4; d < 7; d += 1) {
			for (int a : new int[] {0, 30, -30, 60, -60, 90, -90, 135, -135, 180}) {
				float yaw = (p.getYRot() + a) * Mth.DEG_TO_RAD;
				Vec3 flat = p.position().add(-Mth.sin(yaw) * d, 0, Mth.cos(yaw) * d);
				HitResult floor = level.clip(new ClipContext(flat.add(0, 1.6, 0), flat.add(0, -3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
				if (floor.getType() == HitResult.Type.MISS || !level.getFluidState(net.minecraft.core.BlockPos.containing(floor.getLocation().add(0, -0.1, 0))).isEmpty()) {
					continue;
				}
				Vec3 at = floor.getLocation();
				if (level.clip(new ClipContext(p.getEyePosition(), at.add(0, 0.9, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) {
					continue;
				}
				for (int t : new int[] {0, 90, 45, -45}) {
					float face = Math.round(p.getYRot() / 45) * 45 + t;
					if (v.fits(at, face)) {
						v.setYRot(face);
						return at;
					}
				}
			}
		}
		return null;
	}

	/** 화면 아래에 한 줄로 알린다. */
	/** 놓치면 안 되는 소식. 다른 안내에 덮이면 뒤이어 다시 보인다. */
	public static void news(ServerPlayer p, String text) {
		if (ServerPlayNetworking.canSend(p, Packets.Tip.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Tip(text, true));
		}
	}

	public static void tip(ServerPlayer p, String text) {
		if (ServerPlayNetworking.canSend(p, Packets.Tip.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Tip(text));
		}
	}

	private Garage() {
	}
}
