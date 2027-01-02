package kr.rift.run;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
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
import kr.rift.world.Site;
import kr.rift.world.Sky;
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
 * 탈출. 폐역과 백화점마다 서버에 한 판씩 돌고, 도는 중에도 들어올 수 있다.
 * 시간 안에 열린 출구로 나와야 챙긴 것이 내 것이 된다. 쓰러지거나 시간이 다하면 가장 값진 둘만 남는다.
 */
public final class Raid {
	public static final int LIMIT = 12 * 60 * 20, LAST = 2 * 60 * 20;
	public static final int ENTER = 30, OPEN = 24, LEAVE = 80;
	private static final int CLOSED = 3 * 60 * 20, REST = 100, EMPTY = 1200;
	public static final int SWITCH = 50;
	private static final double WAKE = 20, REACH = 2.1;

	private static final AttachmentType<Haul> HAUL = AttachmentRegistry.create(Rift.id("haul"), b -> b.persistent(Haul.CODEC).copyOnDeath().initializer(Haul::new));

	/** 도는 판 하나. */
	private static final class Run {
		final Site site;
		int left = LIMIT, empty;
		/** 들어온 사람마다 이미 연 상자. */
		final Map<UUID, BitSet> in = new HashMap<>();
		/** 들어온 때의 남은 시간. */
		final Map<UUID, Integer> since = new HashMap<>();
		final BitSet lairs = new BitSet(), exits = new BitSet(), lit = new BitSet();
		final List<RiftMob> mobs = new ArrayList<>();
		RiftMob boss;
		boolean bossDone;

		Run(Site site) {
			this.site = site;
		}
	}

	private static final class Live {
		int hold, max;
		String what = "";
		Object at;
		Packets.Raid sent;
	}

	private static final Map<UUID, Live> LIVE = new HashMap<>();
	/** 쓰러진 사람은 다시 일어날 때 들어간 문 앞에서 일어난다. */
	private static final Map<UUID, Site> FELL = new HashMap<>();
	private static final Map<Site, Run> RUNS = new HashMap<>();
	/** 막 닫힌 곳이 다시 열릴 때까지 남은 틱. */
	private static final Map<Site, Integer> REST_LEFT = new HashMap<>();

	private Raid() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(s -> tick(s.overworld()));
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			RUNS.clear();
			REST_LEFT.clear();
			LIVE.clear();
			FELL.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> List.copyOf(RUNS.values()).forEach(r -> end(s.overworld(), r)));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
			Haul haul = of(h.player);
			if (haul.inside && of(h.player.getUUID()) == null) {
				fail(h.player, "그곳을 벗어남");
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> LIVE.remove(h.player.getUUID()));
		ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
			if (e instanceof ServerPlayer p && carrying(p)) {
				Run r = of(p.getUUID());
				if (r != null) {
					FELL.put(p.getUUID(), r.site);
				}
				fail(p, "쓰러짐");
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
			Site s = FELL.remove(now.getUUID());
			if (s != null) {
				outside(now, s);
			}
		});
	}

	public static Haul of(ServerPlayer p) {
		return p.getAttachedOrCreate(HAUL);
	}

	/** 이 사람이 들어가 있는 판. 없으면 null. */
	private static Run of(UUID id) {
		for (Run r : RUNS.values()) {
			if (r.in.containsKey(id)) {
				return r;
			}
		}
		return null;
	}

	/** 지금 그런 곳 안에서 전리품을 챙기는 중인가. */
	public static boolean carrying(ServerPlayer p) {
		return of(p).inside;
	}

	/** 탈출하는 곳 안에 있는 몬스터인가. 밖에 있는 사람이 몫을 받지 않게 한다. */
	public static boolean below(Entity e) {
		return e.level().dimension() == net.minecraft.world.level.Level.OVERWORLD && Site.at(e.position()) != null;
	}

	private static boolean fights(ServerPlayer p) {
		return p.isAlive() && !p.isCreative() && !p.isSpectator();
	}

	private static void tick(ServerLevel level) {
		if (!(level.getChunkSource().getGenerator() instanceof CityGenerator)) {
			return;
		}
		REST_LEFT.replaceAll((k, v) -> Math.max(0, v - 1));
		List.copyOf(RUNS.values()).forEach(r -> run(level, r));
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

	private static List<ServerPlayer> team(ServerLevel level, Run run) {
		return level.getPlayers(p -> carrying(p) && run.in.containsKey(p.getUUID()));
	}

	/** 판 전체에서 일어나는 일: 시간, 출구, 몬스터. */
	private static void run(ServerLevel level, Run run) {
		Site site = run.site;
		List<ServerPlayer> team = team(level, run);
		run.empty = team.isEmpty() ? run.empty + 1 : 0;
		// 모두 나갔으면 바로 닫고, 접속이 끊긴 사람이 있으면 잠시 기다린다
		if (run.empty > (run.in.isEmpty() ? 0 : EMPTY)) {
			end(level, run);
			return;
		}
		run.left--;
		if (run.left == LAST) {
			open(level, run, 0);
			open(level, run, 1);
			tell(level, run, "2분 남았습니다. " + site.exits().get(0).name() + and(site.exits().get(0).name()) + " " + site.exits().get(1).name() + subject(site.exits().get(1).name()) + " 모두 열렸습니다");
		}
		if (run.left <= 0) {
			team.forEach(p -> {
				fail(p, "시간 초과");
				outside(p, site);
			});
			end(level, run);
			return;
		}
		if (run.boss != null && !run.boss.isAlive() && !run.bossDone) {
			run.bossDone = true;
			open(level, run, 2);
			tell(level, run, site.exits().get(2).name() + subject(site.exits().get(2).name()) + " 움직입니다");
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
		for (int i = 0; i < site.lairs().size(); i++) {
			Site.Lair lair = site.lairs().get(i);
			Vec3 at = lair.at();
			if (!run.lairs.get(i) && team.stream().anyMatch(p -> near(p, at, WAKE))) {
				run.lairs.set(i);
				pack(level, run, team, lair.mobs(), at);
			}
		}
		if (!site.boss().isEmpty() && run.boss == null && run.lit.cardinality() == site.breakers().size() && team.stream().anyMatch(p -> near(p, site.arena(), 17))) {
			run.boss = spawn(level, run, team, site.boss(), site.arena());
			var hp = run.boss.getAttribute(Attributes.MAX_HEALTH);
			hp.setBaseValue(hp.getBaseValue() * (1 + 0.6 * (team.stream().filter(p -> near(p, site.arena(), 48)).count() - 1)));
			run.boss.setHealth(run.boss.getMaxHealth());
			if (run.boss instanceof kr.rift.mob.Manager m) {
				m.rise();
			} else if (run.boss instanceof kr.rift.mob.Archon a) {
				a.rise();
			} else if (run.boss instanceof kr.rift.mob.Teller t) {
				t.rise();
			}
			Combat.fx(run.boss, Packets.FX_SLAM, site.arena(), site.arena(), 9);
		}
	}

	/** 한 무리를 내보낸다. 사람이 많으면 수가 는다. */
	private static void pack(ServerLevel level, Run run, List<ServerPlayer> team, String[] mobs, Vec3 at) {
		int n = Nest.scaled(mobs.length, (int) team.stream().filter(p -> near(p, at, 40)).count());
		for (int k = 0; k < n; k++) {
			double a = k * 2.4, r = k == 0 ? 0 : 1.1;
			spawn(level, run, team, mobs[k % mobs.length], at.add(Math.cos(a) * r, 0, Math.sin(a) * r));
		}
	}

	private static boolean near(ServerPlayer p, Vec3 at, double r) {
		return Math.abs(p.getY() - at.y) < 5 && p.position().subtract(at).horizontalDistance() < r;
	}

	private static RiftMob spawn(ServerLevel level, Run run, List<ServerPlayer> team, String name, Vec3 at) {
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
			Site in = Site.at(p.position());
			if (in != null && !in.porch(p.position())) {
				outside(p, in);
				return;
			}
			Site site = Site.all().stream().filter(s -> p.position().distanceTo(s.door()) < REACH && REST_LEFT.getOrDefault(s, 0) == 0).findFirst().orElse(null);
			if (site == null) {
				hold(live, null, "", 0);
				return;
			}
			Run run = RUNS.get(site);
			boolean late = run != null && run.left < CLOSED;
			if (site == Sky.SITE && Armory.of(p).stage < Sky.STAGE) {
				hold(live, site, "침식 " + Sky.STAGE + "단계에 이르면 석판이 움직입니다", 0);
				return;
			}
			String go = site.ko() + by(site.ko()) + (site == Sky.SITE ? " 올라가기" : " 들어가기");
			hold(live, site, late ? "곧 출구가 닫혀 지금은 들어갈 수 없습니다" : run == null ? go : go + " · 남은 시간 " + clock(run.left), late ? 0 : ENTER);
			if (!late && live.hold >= ENTER) {
				enter(level, p, site);
				live.hold = 0;
			}
			return;
		}
		Run run = of(p.getUUID());
		if (run != null && run.site == Sky.SITE && Sky.lost(p.position())) {
			back(level, p);
			return;
		}
		if (run == null || !run.site.holds(p.position())) {
			fail(p, run == null ? "그곳을 벗어남" : run.site.ko() + object(run.site.ko()) + " 벗어남");
			return;
		}
		Site site = run.site;
		for (int i = 0; i < site.exits().size(); i++) {
			Site.Exit e = site.exits().get(i);
			if (run.exits.get(i) && e.zone().contains(p.position())) {
				hold(live, e, e.name() + by(e.name()) + " 나가는 중", LEAVE);
				if (live.hold >= LEAVE) {
					succeed(p, run, e);
				}
				return;
			}
		}
		for (int i = 0; i < site.breakers().size(); i++) {
			Site.Breaker b = site.breakers().get(i);
			if (!run.lit.get(i) && p.position().distanceTo(Vec3.atBottomCenterOf(b.pos())) < REACH) {
				hold(live, b, "비상 배전반 올리는 중", SWITCH);
				if (live.hold >= SWITCH) {
					live.hold = 0;
					power(level, run, i);
				}
				return;
			}
		}
		BitSet done = run.in.get(p.getUUID());
		int best = -1;
		double far = REACH * REACH;
		for (int i = 0; i < site.boxes().size(); i++) {
			Site.Box b = site.boxes().get(i);
			double d = p.position().distanceToSqr(Vec3.atBottomCenterOf(b.pos()));
			if (!done.get(i) && d < far && Math.abs(p.getY() - b.pos().getY()) < 1.5) {
				best = i;
				far = d;
			}
		}
		if (best < 0) {
			hold(live, null, "", 0);
			return;
		}
		Site.Box b = site.boxes().get(best);
		hold(live, b, label(b.kind()) + " 뒤지는 중", OPEN);
		if (live.hold >= OPEN) {
			done.set(best);
			put(level, b.pos(), b.kind() + "_open", b.facing());
			search(p, run, b.tier());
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
	private static void search(ServerPlayer p, Run run, int tier) {
		var r = new java.util.Random(p.getRandom().nextLong());
		Loadout l = Armory.of(p);
		int stage = Math.max(1, team((ServerLevel) p.level(), run).stream().mapToInt(q -> Armory.of(q).stage).min().orElse(1));
		for (int i = 0; i < tier; i++) {
			if (r.nextInt(5) == 0) {
				Grade[] g = tier == 1 ? new Grade[] {Grade.COMMON, Grade.FINE, Grade.FINE, Grade.RARE} : tier == 2 ? new Grade[] {Grade.FINE, Grade.FINE, Grade.RARE, Grade.RARE, Grade.EPIC} : new Grade[] {Grade.RARE, Grade.RARE, Grade.RARE, Grade.EPIC, Grade.EPIC, Grade.EPIC, Grade.EPIC, Grade.LEGEND};
				found(p, Find.of(Loot.roll(l.nextId++, stage, g[r.nextInt(g.length)], r)));
			} else {
				found(p, Find.of(Relic.roll(tier, r), stage));
			}
		}
	}

	/** 그 안에서 얻은 것은 나올 때까지 들고 있는다. */
	public static void found(ServerPlayer p, Find f) {
		Haul h = of(p);
		Find left = h.add(f);
		p.setAttached(HAUL, h);
		if (ServerPlayNetworking.canSend(p, Packets.Found.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Found(f, left == null ? "" : left == f ? f.name() : left.name(), left != f));
		}
	}

	/** 배전반 하나를 켠다. 모두 켜면 마지막 출구가 움직인다. */
	private static void power(ServerLevel level, Run run, int i) {
		Site.Breaker b = run.site.breakers().get(i);
		List<Site.Breaker> all = run.site.breakers();
		run.lit.set(i);
		put(level, b.pos(), "mall_power_on", b.facing());
		List<ServerPlayer> team = team(level, run);
		pack(level, run, team, b.mobs(), b.from());
		if (run.lit.cardinality() < all.size()) {
			tell(level, run, "전기가 들어온 배전반 " + run.lit.cardinality() + "/" + all.size());
			return;
		}
		if (!run.site.boss().isEmpty()) {
			power(level, run.site, true);
			tell(level, run, run.site.hall() + "에 불이 들어왔습니다");
			return;
		}
		power(level, run.site, true);
		open(level, run, 2);
		tell(level, run, run.site.exits().get(2).name() + subject(run.site.exits().get(2).name()) + " 움직입니다");
		for (ServerPlayer p : team) {
			found(p, Find.of(Relic.HEART, Math.max(1, team.stream().mapToInt(q -> Armory.of(q).stage).min().orElse(1))));
		}
	}

	/** 네거리에서 떨어지면 체력 일부를 잃고 처음 자리로 돌아온다. */
	private static void back(ServerLevel level, ServerPlayer p) {
		p.setDeltaMovement(Vec3.ZERO);
		p.fallDistance = 0;
		p.teleportTo(level, Sky.START.x, Sky.START.y, Sky.START.z, Set.of(), Sky.SITE.startYaw(), 0, true);
		p.setHealth(Math.max(1, p.getHealth() - p.getMaxHealth() * 0.2F));
		tip(p, "떨어졌습니다. 교차로가 다시 끌어올렸습니다");
	}

	private static String object(String s) {
		return (s.charAt(s.length() - 1) - '가') % 28 > 0 ? "을" : "를";
	}

	/** 으로/로. */
	public static String by(String s) {
		int end = (s.charAt(s.length() - 1) - '가') % 28;
		return end > 0 && end != 8 ? "으로" : "로";
	}

	public static String subject(String s) {
		return (s.charAt(s.length() - 1) - '가') % 28 > 0 ? "이" : "가";
	}

	private static String and(String s) {
		return (s.charAt(s.length() - 1) - '가') % 28 > 0 ? "과" : "와";
	}

	private static void enter(ServerLevel level, ServerPlayer p, Site site) {
		Run run = RUNS.get(site);
		if (run == null) {
			run = new Run(site);
			RUNS.put(site, run);
			ready(level, site);
			open(level, run, level.getRandom().nextInt(2));
		}
		Combat.armIfEmpty(p);
		run.in.put(p.getUUID(), new BitSet());
		run.since.put(p.getUUID(), run.left);
		p.setAttached(HAUL, new Haul(true, List.of()));
		p.stopRiding();
		p.teleportTo(level, site.start().x, site.start().y, site.start().z, Set.of(), site.startYaw(), 0, true);
		Site.Exit e = site.exits().get(run.exits.nextSetBit(0));
		tip(p, "지금은 " + e.name() + "만 열려 있습니다");
	}

	/** 문과 상자를 처음 모습으로. 지난 판이나 갑자기 꺼진 서버가 남긴 것도 여기서 치운다. */
	private static void ready(ServerLevel level, Site site) {
		level.getEntitiesOfClass(RiftMob.class, site.inside()).forEach(Entity::discard);
		power(level, site, false);
		for (Site.Box b : site.boxes()) {
			put(level, b.pos(), b.kind(), b.facing());
		}
		for (Site.Breaker b : site.breakers()) {
			put(level, b.pos(), "mall_power", b.facing());
		}
		for (Site.Exit e : site.exits()) {
			put(level, e.seal(), e.shut(), e.facing());
		}
	}

	/** 배전반을 모두 올렸을 때 그곳에 들어오는 전기. */
	private static void power(ServerLevel level, Site site, boolean on) {
		if (site == kr.rift.world.Mall.SITE) {
			kr.rift.world.Mall.hallLights(level, on);
		} else if (site == kr.rift.world.Tunnel.SITE) {
			kr.rift.world.Tunnel.power(level, on);
		} else if (site == kr.rift.world.Park.SITE) {
			kr.rift.world.Park.power(level, on);
		}
	}

	private static void open(ServerLevel level, Run run, int i) {
		if (!run.exits.get(i)) {
			run.exits.set(i);
			Site.Exit e = run.site.exits().get(i);
			put(level, e.seal(), e.open() == null ? "exit_light" : e.open(), e.facing());
		}
	}

	private static void put(ServerLevel level, BlockPos at, String name, Direction facing) {
		BlockState s = name == null ? Blocks.AIR.defaultBlockState() : Canvas.block(name).setValue(kr.rift.block.PropBlock.FACING, facing);
		level.setBlock(at, s, Block.UPDATE_CLIENTS);
	}

	private static void end(ServerLevel level, Run run) {
		run.mobs.forEach(Entity::discard);
		ready(level, run.site);
		RUNS.remove(run.site);
		REST_LEFT.put(run.site, REST);
	}

	private static void outside(ServerPlayer p, Site s) {
		p.teleportTo(p.level().getServer().overworld(), s.mouth().x, s.mouth().y, s.mouth().z, Set.of(), s.mouthYaw(), 0, true);
	}

	private static void succeed(ServerPlayer p, Run run, Site.Exit e) {
		List<Find> all = of(p).sorted();
		int left = run.left / 20;
		leave(p);
		give(p, all);
		p.teleportTo((ServerLevel) p.level(), e.out().x, e.out().y, e.out().z, Set.of(), e.yaw(), 0, true);
		result(p, new Packets.Outcome(true, "", left, all));
		Contracts.extracted(p, run.site);
		kr.rift.week.Weekly.escaped(p, run.since.getOrDefault(p.getUUID(), LIMIT) - run.left, run.left);
	}

	private static void fail(ServerPlayer p, String why) {
		List<Find> all = of(p).sorted();
		Run run = of(p.getUUID());
		int left = run == null ? 0 : run.left / 20;
		leave(p);
		give(p, all.subList(0, Math.min(Haul.SAFE, all.size())));
		result(p, new Packets.Outcome(false, why, left, all));
	}

	private static void leave(ServerPlayer p) {
		p.setAttached(HAUL, new Haul());
		RUNS.values().forEach(r -> r.in.remove(p.getUUID()));
		// 바닥에 두고 온 것은 두고 온 것이다
		p.level().getServer().overworld().getEntities(LootDrop.TYPE, d -> d.isFor(p) && Site.at(d.position()) != null).forEach(Entity::discard);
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

	private static void tell(ServerLevel level, Run run, String text) {
		team(level, run).forEach(p -> tip(p, text));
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
		Run run = carrying(p) ? of(p.getUUID()) : null;
		boolean in = run != null;
		int mask = 0;
		for (int i = 0; in && i < run.site.exits().size(); i++) {
			mask |= run.exits.get(i) ? 1 << i : 0;
		}
		Haul h = of(p);
		Packets.Raid now = new Packets.Raid(in, in ? run.site.index() : 0, in ? run.lit.cardinality() : 0, in ? (run.left + 19) / 20 : 0, mask, in && run.boss != null && !run.bossDone, h.items.size(), h.value(), l.hold, l.max, l.what);
		if (!now.equals(l.sent) && ServerPlayNetworking.canSend(p, Packets.Raid.TYPE)) {
			ServerPlayNetworking.send(p, now);
			l.sent = now;
		}
	}

	// ---------------------------------------------------------------- 시험과 관리용

	private static Run first() {
		return RUNS.values().stream().findFirst().orElse(null);
	}

	public static int left() {
		return first() == null ? -1 : first().left;
	}

	public static void hurry(int ticks) {
		if (first() != null) {
			first().left = ticks;
		}
	}

	public static boolean opened(int exit) {
		return first() != null && first().exits.get(exit);
	}

	public static List<RiftMob> mobs() {
		return first() == null ? List.of() : first().mobs;
	}

	public static RiftMob boss() {
		return first() == null ? null : first().boss;
	}
}
