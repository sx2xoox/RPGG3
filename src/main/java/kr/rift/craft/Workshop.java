package kr.rift.craft;

import java.util.Random;
import kr.rift.Rift;
import kr.rift.block.RiftBlocks;
import kr.rift.combat.Combat;
import kr.rift.gear.Affix;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.gear.Unique;
import kr.rift.net.Packets;
import kr.rift.ride.Garage;
import kr.rift.ride.Purse;
import kr.rift.run.Raid;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** 공방의 서버 쪽. 만들기는 모루 곁에서만 되고, 재료와 값은 모두 여기서 다시 확인한다. */
public final class Workshop {
	/** 모루에 손이 닿는 거리. */
	public static final double REACH = 4.5;
	private static final AttachmentType<Bench> BENCH = AttachmentRegistry.create(Rift.id("bench"), b -> b.persistent(Bench.CODEC).copyOnDeath().initializer(Bench::new));

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Make.TYPE, (p, ctx) -> make(ctx.player(), p.recipe(), p.affix(), p.times()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> sync(h.player));
		ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> sync(now));
		CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(Commands.literal("rift").requires(Commands.hasPermission(net.minecraft.commands.CommandPermissionLevels.LEVEL_GAMEMASTERS))
			.then(Commands.literal("mats").executes(c -> {
				ServerPlayer p = c.getSource().getPlayerOrException();
				for (Mat m : Mat.values()) {
					of(p).add(m, 50);
				}
				sync(p);
				return 1;
			}))));
	}

	public static Bench of(ServerPlayer p) {
		return p.getAttachedOrCreate(BENCH);
	}

	public static void sync(ServerPlayer p) {
		p.setAttached(BENCH, of(p));
		if (ServerPlayNetworking.canSend(p, Packets.Store.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Store(Packets.still(Bench.CODEC, of(p))));
		}
	}

	public static void give(ServerPlayer p, Mat m, int n) {
		if (n > 0) {
			of(p).add(m, n);
			sync(p);
		}
	}

	/** 쓰러뜨린 몬스터에서 나온 재료. */
	public static void drop(ServerPlayer p, String mob) {
		boolean any = false;
		for (Mat m : Mat.values()) {
			int n = Mat.roll(Mat.yield(mob, m), p.getRandom());
			if (n > 0) {
				of(p).add(m, n);
				any = true;
			}
		}
		if (any) {
			sync(p);
		}
	}

	/** 전설 장비를 분해하거나 만들면 그 설계도를 익힌다. */
	public static void learn(ServerPlayer p, Unique u) {
		if (u != null && of(p).known.add(u)) {
			sync(p);
			Garage.news(p, u.ko + " 설계도를 익혔습니다 · 공방에서 만들 수 있습니다");
		}
	}

	/** 누르면 만들기 화면이 열리는 블록인가. 모루 윗면은 위 칸에 걸쳐 있어 망치 칸도 함께 받는다. */
	public static boolean opens(net.minecraft.world.level.block.state.BlockState s) {
		return s.is(RiftBlocks.get("ws_anvil")) || s.is(RiftBlocks.get("ws_hammer"));
	}

	/** 손이 닿는 모루. 없으면 null. */
	public static BlockPos anvil(Level level, Vec3 at) {
		BlockPos c = BlockPos.containing(at);
		for (BlockPos q : BlockPos.betweenClosed(c.offset(-4, -2, -4), c.offset(4, 2, 4))) {
			if (level.getBlockState(q).is(RiftBlocks.get("ws_anvil")) && Vec3.atCenterOf(q).distanceTo(at) < REACH) {
				return q.immutable();
			}
		}
		return null;
	}

	public static void make(ServerPlayer p, int id, int pick, int times) {
		if (!p.isAlive() || id < 0 || id >= Recipe.ALL.size()) {
			return;
		}
		Recipe r = Recipe.ALL.get(id);
		BlockPos anvil = anvil(p.level(), p.position());
		Bench b = of(p);
		Loadout l = Armory.of(p);
		Purse purse = Garage.of(p);
		if (anvil == null || Raid.carrying(p)) {
			Garage.tip(p, "공방 모루 곁에서만 만들 수 있습니다");
			return;
		}
		Affix affix = r.slot == null ? null : pick >= 0 && pick < Affix.values().length && r.choices().contains(Affix.values()[pick]) ? Affix.values()[pick] : r.choices().getFirst();
		if (!b.open(r, l.stage) || b.room(r, l, purse) < 1) {
			return;
		}
		int n = Math.clamp(times, 1, b.room(r, l, purse));
		for (int i = 0; i < n; i++) {
			b.spend(r, l, purse);
		}
		if (r.slot != null) {
			Gear g = r.forge(l.nextId++, l.stage, affix, new Random(p.getRandom().nextLong()));
			Armory.take(p, g);
		} else if (r.good != null) {
			purse.goods.merge(r.good, r.makes * n, Integer::sum);
			Armory.refresh(p);
		} else {
			b.add(r.mat, r.makes * n);
			Armory.refresh(p);
		}
		Garage.sync(p);
		sync(p);
		Vec3 at = Vec3.atCenterOf(anvil).add(0, 0.45, 0);
		Combat.fx(p, Packets.FX_FORGE, at, at, r.grade.ordinal());
		kr.rift.quest.Contracts.crafted(p);
	}

	private Workshop() {
	}
}
