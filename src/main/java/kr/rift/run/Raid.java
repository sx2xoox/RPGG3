package kr.rift.run;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.gear.Loot;
import kr.rift.gear.LootDrop;
import kr.rift.mob.RiftMob;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
import kr.rift.shop.Shop;
import kr.rift.world.Canvas;
import kr.rift.world.CityGenerator;
import kr.rift.world.Nest;
import kr.rift.world.Ruin;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * 폐역 탈출. 서버에 한 판만 돌고, 도는 중에도 들어올 수 있다.
 * 시간 안에 열린 출구로 나와야 챙긴 것이 내 것이 된다. 쓰러지거나 시간이 다하면 가장 값진 둘만 남는다.
 */
public final class Raid {
	public static final int LIMIT = 12 * 60 * 20, LAST = 2 * 60 * 20;
	public static final int ENTER = 30, OPEN = 24, LEAVE = 80;
	private static final int CLOSED = 3 * 60 * 20, REST = 100, EMPTY = 1200;
	private static final double WAKE = 20, REACH = 2.1;
	/** 하늘에서 그대로 빠지지 않게, 셔터 바깥 계단은 안으로 치지 않는다. */
	private static final double STAIR = 322.5;

	private static final AttachmentType<Haul> HAUL = AttachmentRegistry.create(Rift.id("haul"), b -> b.persistent(Haul.CODEC).copyOnDeath().initializer(Haul::new));

	/** 도는 판 하나. */
	private static final class Run {
		int left = LIMIT, empty;
		/** 들어온 사람마다 이미 연 상자. */
		final Map<UUID, BitSet> in = new HashMap<>();
		final BitSet lairs = new BitSet(), exits = new BitSet();
		final List<RiftMob> mobs = new ArrayList<>();
		RiftMob boss;
		boolean bossDone;
	}

	private static final class Live {
		int hold, max;
		String what = "";
		Object at;
		Packets.Raid sent;
	}

	private static final Map<UUID, Live> LIVE = new HashMap<>();
	/** 쓰러진 사람은 다시 일어날 때 폐역 앞에서 일어난다. */
	private static final Set<UUID> FELL = new HashSet<>();
	private static Run run;
	private static int rest;

	private Raid() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(s -> tick(s.overworld()));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			run = null;
			rest = 0;
			LIVE.clear();
			FELL.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> end(s.overworld()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
			Haul haul = of(h.player);
			if (haul.inside && (run == null || !run.in.containsKey(h.player.getUUID()))) {
				fail(h.player, "폐역을 벗어남");
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> LIVE.remove(h.player.getUUID()));
		ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
			if (e instanceof ServerPlayer p && carrying(p)) {
				FELL.add(p.getUUID());
				fail(p, "쓰러짐");
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
			if (FELL.remove(now.getUUID())) {
				outside(now);
			}
		});
	}

	public static Haul of(ServerPlayer p) {
		return p.getAttachedOrCreate(HAUL);
	}

	/** 지금 폐역 안에서 전리품을 챙기는 중인가. */
	public static boolean carrying(ServerPlayer p) {
		return of(p).inside;
	}

	/** 폐역 안에 있는 몬스터인가. 땅 위에 있는 사람이 몫을 받지 않게 한다. */
	public static boolean below(Entity e) {
		return e.level().dimension() == net.minecraft.world.level.Level.OVERWORLD && Ruin.INSIDE.contains(e.position());
	}

	private static boolean fights(ServerPlayer p) {
		return p.isAlive() && !p.isCreative() && !p.isSpectator();
	}

	private static void tick(ServerLevel level) {
		if (!(level.getChunkSource().getGenerator() instanceof CityGenerator)) {
			return;
		}
		rest = Math.max(0, rest - 1);
		if (run != null) {
			run(level);
		}
		for (ServerPlayer p : List.copyOf(level.players())) {
			Live live = LIVE.computeIfAbsent(p.getUUID(), k -> new Live());
			if (fights(p)) {
				act(level, p, live);
			} else {
				hold(live, null, "", 0);
			}
			send(p, live);
		}
	}

	private static List<ServerPlayer> team(ServerLevel level) {
		return level.getPlayers(p -> carrying(p) && run.in.containsKey(p.getUUID()));
	}

	/** 판 전체에서 일어나는 일: 시간, 출구, 몬스터. */
	private static void run(ServerLevel level) {
		List<ServerPlayer> team = team(level);
		run.empty = team.isEmpty() ? run.empty + 1 : 0;
		// 모두 나갔으면 바로 닫고, 접속이 끊긴 사람이 있으면 잠시 기다린다
		if (run.empty > (run.in.isEmpty() ? 0 : EMPTY)) {
			end(level);
			return;
		}
		run.left--;
		if (run.left == LAST) {
			open(level, 0);
			open(level, 1);
			tell(level, "2분 남았습니다. 2번 출구와 4번 출구가 모두 열렸습니다");
		}
		if (run.left <= 0) {
			team.forEach(p -> {
				fail(p, "시간 초과");
				outside(p);
			});
			end(level);
			return;
		}
		if (run.boss != null && !run.boss.isAlive() && !run.bossDone) {
			run.bossDone = true;
			open(level, 2);
			tell(level, "환기구 승강기가 움직입니다");
			for (ServerPlayer p : team) {
				if (p.distanceTo(run.boss) < 64) {
					found(p, Find.of(Relic.HEART, run.boss.stage));
					Loadout l = Armory.of(p);
					if (l.stage == run.boss.stage) {
						l.stage++;
						Armory.refresh(p);
					}
				}
			}
		}
		run.mobs.removeIf(m -> !m.isAlive());
		if (run.left % 5 != 0) {
			return;
		}
		for (int i = 0; i < Ruin.LAIRS.size(); i++) {
			Ruin.Lair lair = Ruin.LAIRS.get(i);
			Vec3 at = lair.at();
			if (!run.lairs.get(i) && team.stream().anyMatch(p -> near(p, at, WAKE))) {
				run.lairs.set(i);
				int n = Nest.scaled(lair.mobs().length, (int) team.stream().filter(p -> near(p, at, 40)).count());
				for (int k = 0; k < n; k++) {
					double a = k * 2.4;
					double r = k == 0 ? 0 : 1.1;
					spawn(level, team, lair.mobs()[k % lair.mobs().length], at.add(Math.cos(a) * r, 0, Math.sin(a) * r));
				}
			}
		}
		if (run.boss == null && team.stream().anyMatch(p -> near(p, Ruin.ARENA, 17))) {
			run.boss = spawn(level, team, "lasttrain", Ruin.ARENA);
			var hp = run.boss.getAttribute(Attributes.MAX_HEALTH);
			hp.setBaseValue(hp.getBaseValue() * (1 + 0.6 * (team.stream().filter(p -> near(p, Ruin.ARENA, 48)).count() - 1)));
			run.boss.setHealth(run.boss.getMaxHealth());
			Combat.fx(run.boss, Packets.FX_SLAM, Ruin.ARENA, Ruin.ARENA, 9);
		}
	}

	private static boolean near(ServerPlayer p, Vec3 at, double r) {
		return Math.abs(p.getY() - at.y) < 7 && p.position().subtract(at).horizontalDistance() < r;
	}

	private static RiftMob spawn(ServerLevel level, List<ServerPlayer> team, String name, Vec3 at) {
		RiftMob m = RiftMobs.create(name, level);
		ServerPlayer to = team.stream().min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(at))).orElseThrow();
		float yaw = (float) Math.toDegrees(Math.atan2(to.getZ() - at.z, to.getX() - at.x)) - 90;
		m.snapTo(at.x, at.y + (name.equals("dynamo") ? 0.6 : 0), at.z, yaw, 0);
		m.setYBodyRot(yaw);
		// 함께 있는 사람 중 가장 낮은 단계에 맞춘다
		m.stage = team.stream().mapToInt(p -> Armory.of(p).stage).min().orElse(1);
		m.setPersistenceRequired();
		level.addFreshEntity(m);
		run.mobs.add(m);
		return m;
	}

	/** 한 사람이 서 있는 자리에서 할 수 있는 일. 가만히 머물면 된다. */
	private static void act(ServerLevel level, ServerPlayer p, Live live) {
		if (!carrying(p)) {
			if (Ruin.INSIDE.contains(p.position()) && !(p.getX() < STAIR && p.getY() > 57)) {
				outside(p);
				return;
			}
			boolean at = rest == 0 && p.position().distanceTo(Ruin.DOOR) < REACH;
			boolean late = run != null && run.left < CLOSED;
			hold(live, at ? "door" : null, late ? "곧 출구가 닫혀 지금은 들어갈 수 없습니다" : run == null ? "폐역으로 들어가기" : "폐역으로 들어가기 · 남은 시간 " + clock(run.left), late ? 0 : ENTER);
			if (at && !late && live.hold >= ENTER) {
				enter(level, p);
				live.hold = 0;
			}
			return;
		}
		if (run == null || !run.in.containsKey(p.getUUID()) || !Ruin.INSIDE.contains(p.position())) {
			fail(p, "폐역을 벗어남");
			return;
		}
		for (int i = 0; i < Ruin.EXITS.size(); i++) {
			Ruin.Exit e = Ruin.EXITS.get(i);
			if (run.exits.get(i) && e.zone().contains(p.position())) {
				hold(live, e, e.name() + "로 나가는 중", LEAVE);
				if (live.hold >= LEAVE) {
					succeed(p, e);
				}
				return;
			}
		}
		BitSet done = run.in.get(p.getUUID());
		int best = -1;
		double far = REACH * REACH;
		for (int i = 0; i < Ruin.BOXES.size(); i++) {
			Ruin.Box b = Ruin.BOXES.get(i);
			double d = p.position().distanceToSqr(b.x() + 0.5, b.y(), Ruin.Z + b.s() + 0.5);
			if (!done.get(i) && d < far && Math.abs(p.getY() - b.y()) < 1.5) {
				best = i;
				far = d;
			}
		}
		if (best < 0) {
			hold(live, null, "", 0);
			return;
		}
		Ruin.Box b = Ruin.BOXES.get(best);
		hold(live, b, label(b.kind()) + " 뒤지는 중", OPEN);
		if (live.hold >= OPEN) {
			done.set(best);
			put(level, b.pos(), b.kind() + "_open", b.facing());
			search(p, b.tier());
			live.hold = 0;
		}
	}

	private static String label(String kind) {
		return switch (kind) {
			case "locker" -> "물품 보관함";
			case "safe" -> "금고";
			case "crate" -> "보급 상자";
			default -> "버려진 배낭";
		};
	}

	/** 같은 자리에 머문 틱을 센다. 자리가 바뀌면 처음부터. */
	private static void hold(Live l, Object at, String what, int max) {
		l.hold = at != null && at.equals(l.at) && max > 0 ? l.hold + 1 : 0;
		l.at = at;
		l.what = at == null ? "" : what;
		l.max = max;
	}

	/** 상자 하나의 몫. 사람마다 따로 굴린다. */
	private static void search(ServerPlayer p, int tier) {
		var r = new java.util.Random(p.getRandom().nextLong());
		Loadout l = Armory.of(p);
		int stage = Math.max(1, team((ServerLevel) p.level()).stream().mapToInt(q -> Armory.of(q).stage).min().orElse(1));
		for (int i = 0; i < tier; i++) {
			if (r.nextInt(5) == 0) {
				Grade[] g = tier == 1 ? new Grade[] {Grade.COMMON, Grade.FINE, Grade.FINE, Grade.RARE} : tier == 2 ? new Grade[] {Grade.FINE, Grade.FINE, Grade.RARE, Grade.RARE, Grade.EPIC} : new Grade[] {Grade.RARE, Grade.RARE, Grade.RARE, Grade.EPIC, Grade.EPIC, Grade.EPIC, Grade.EPIC, Grade.LEGEND};
				found(p, Find.of(Loot.roll(l.nextId++, stage, g[r.nextInt(g.length)], r)));
			} else {
				found(p, Find.of(Relic.roll(tier, r), stage));
			}
		}
	}

	/** 폐역 안에서 얻은 것은 나올 때까지 들고 있는다. */
	public static void found(ServerPlayer p, Find f) {
		Haul h = of(p);
		Find left = h.add(f);
		p.setAttached(HAUL, h);
		if (ServerPlayNetworking.canSend(p, Packets.Found.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Found(f, left == null ? "" : left == f ? f.name() : left.name(), left != f));
		}
	}

	private static void enter(ServerLevel level, ServerPlayer p) {
		if (run == null) {
			run = new Run();
			ready(level);
			open(level, level.getRandom().nextInt(2));
		}
		Combat.armIfEmpty(p);
		run.in.put(p.getUUID(), new BitSet());
		p.setAttached(HAUL, new Haul(true, List.of()));
		p.stopRiding();
		p.teleportTo(level, Ruin.START.x, Ruin.START.y, Ruin.START.z, Set.of(), -90, 0, true);
		Ruin.Exit e = Ruin.EXITS.get(run.exits.nextSetBit(0));
		tip(p, "지금은 " + e.name() + "만 열려 있습니다");
	}

	/** 문과 상자를 처음 모습으로. 지난 판이나 갑자기 꺼진 서버가 남긴 것도 여기서 치운다. */
	private static void ready(ServerLevel level) {
		level.getEntitiesOfClass(RiftMob.class, Ruin.INSIDE).forEach(Entity::discard);
		for (Ruin.Box b : Ruin.BOXES) {
			put(level, b.pos(), b.kind(), b.facing());
		}
		for (Ruin.Exit e : Ruin.EXITS) {
			put(level, e.seal(), e.shut(), e.facing());
		}
	}

	private static void open(ServerLevel level, int i) {
		if (!run.exits.get(i)) {
			run.exits.set(i);
			Ruin.Exit e = Ruin.EXITS.get(i);
			put(level, e.seal(), e.open() == null ? "exit_light" : e.open(), e.facing());
		}
	}

	private static void put(ServerLevel level, BlockPos at, String name, Direction facing) {
		BlockState s = name == null ? Blocks.AIR.defaultBlockState() : Canvas.block(name).setValue(kr.rift.block.PropBlock.FACING, facing);
		level.setBlock(at, s, Block.UPDATE_CLIENTS);
	}

	private static void end(ServerLevel level) {
		if (run == null) {
			return;
		}
		run.mobs.forEach(Entity::discard);
		ready(level);
		run = null;
		rest = REST;
	}

	private static void outside(ServerPlayer p) {
		p.teleportTo(p.level().getServer().overworld(), Ruin.MOUTH.x, Ruin.MOUTH.y, Ruin.MOUTH.z, Set.of(), 90, 0, true);
	}

	private static void succeed(ServerPlayer p, Ruin.Exit e) {
		List<Find> all = of(p).sorted();
		int left = run.left / 20;
		leave(p);
		give(p, all);
		p.teleportTo((ServerLevel) p.level(), e.out().x, e.out().y, e.out().z, Set.of(), e.yaw(), 0, true);
		result(p, new Packets.Outcome(true, "", left, all));
		Contracts.extracted(p);
	}

	private static void fail(ServerPlayer p, String why) {
		List<Find> all = of(p).sorted();
		int left = run == null ? 0 : run.left / 20;
		leave(p);
		give(p, all.subList(0, Math.min(Haul.SAFE, all.size())));
		result(p, new Packets.Outcome(false, why, left, all));
	}

	private static void leave(ServerPlayer p) {
		p.setAttached(HAUL, new Haul());
		if (run != null) {
			run.in.remove(p.getUUID());
		}
		// 바닥에 두고 온 것은 두고 온 것이다
		p.level().getServer().overworld().getEntities(LootDrop.TYPE, d -> d.isFor(p) && Ruin.INSIDE.contains(d.position())).forEach(Entity::discard);
	}

	private static void give(ServerPlayer p, List<Find> got) {
		long won = 0;
		Loadout l = Armory.of(p);
		for (Find f : got) {
			if (f.gear() != null) {
				l.add(f.gear());
			} else {
				won += f.value();
			}
		}
		Armory.refresh(p);
		Shop.pay(p, won);
		kr.rift.grow.Training.gain(p, won / 800);
	}

	private static void result(ServerPlayer p, Packets.Outcome o) {
		if (ServerPlayNetworking.canSend(p, Packets.Outcome.TYPE)) {
			ServerPlayNetworking.send(p, o);
		}
	}

	private static void tell(ServerLevel level, String text) {
		team(level).forEach(p -> tip(p, text));
	}

	private static void tip(ServerPlayer p, String text) {
		if (ServerPlayNetworking.canSend(p, Packets.Tip.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Tip(text));
		}
	}

	public static String clock(int ticks) {
		int s = Math.max(0, ticks + 19) / 20;
		return String.format("%02d:%02d", s / 60, s % 60);
	}

	/** 바뀐 것이 있을 때만 보낸다. */
	private static void send(ServerPlayer p, Live l) {
		boolean in = run != null && carrying(p);
		int mask = 0;
		for (int i = 0; in && i < Ruin.EXITS.size(); i++) {
			mask |= run.exits.get(i) ? 1 << i : 0;
		}
		Haul h = of(p);
		Packets.Raid now = new Packets.Raid(in, in ? (run.left + 19) / 20 : 0, mask, in && run.boss != null && !run.bossDone, h.items.size(), h.value(), l.hold, l.max, l.what);
		if (!now.equals(l.sent) && ServerPlayNetworking.canSend(p, Packets.Raid.TYPE)) {
			ServerPlayNetworking.send(p, now);
			l.sent = now;
		}
	}

	// ---------------------------------------------------------------- 시험과 관리용

	public static int left() {
		return run == null ? -1 : run.left;
	}

	public static void hurry(int ticks) {
		if (run != null) {
			run.left = ticks;
		}
	}

	public static boolean opened(int exit) {
		return run != null && run.exits.get(exit);
	}

	public static List<RiftMob> mobs() {
		return run == null ? List.of() : run.mobs;
	}

	public static RiftMob boss() {
		return run == null ? null : run.boss;
	}
}
