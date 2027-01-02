package kr.rift.combat;


import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.gear.Affix;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Arm;
import kr.rift.gear.Edge;
import kr.rift.gear.Slot;
import kr.rift.gear.Stats;
import kr.rift.gear.Unique;
import kr.rift.grow.Perk;
import kr.rift.item.RiftItems;
import kr.rift.mob.RiftMob;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import kr.rift.quest.Contracts;
import kr.rift.ride.Garage;
import kr.rift.ride.Vehicle;
import kr.rift.world.Nest;
import kr.rift.social.Crews;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** 서버 쪽 전투 처리. 화면에 보이는 체력은 바닐라 체력의 50배다. */
public final class Combat {
	public static final float HP_SCALE = 50;
	private static final ResourceKey<DamageType> MANA = ResourceKey.create(Registries.DAMAGE_TYPE, Rift.id("mana"));
	private static final double RANGE = 64;
	private static final Identifier AWAY = Rift.id("empty"), LAUNCHER = Rift.id("wire_launcher");
	private static final Map<UUID, Session> SESSIONS = new HashMap<>();

	/** 여진: 잠시 뒤 한 번 더 들어갈 피해. */
	private record Echo(LivingEntity target, float amount, int at) {
	}

	/** 날아가는 유탄. 작은 것은 다시 나뉘지 않는다. */
	private static final class Shell {
		Vec3 at, go;
		final boolean small;
		int left = 70;

		Shell(Vec3 at, Vec3 go, boolean small) {
			this.at = at;
			this.go = go;
			this.small = small;
		}
	}

	private record Crater(Vec3 at, int when) {
	}

	private static final class Session {
		final List<Shell> shells = new ArrayList<>();
		final Fighter fighter = new Fighter();
		final List<LivingEntity> targets = new ArrayList<>();
		final List<Echo> echoes = new ArrayList<>();
		/** 드론이 표시한 적과 표시가 풀리는 때. */
		final Map<LivingEntity, Integer> marked = new java.util.WeakHashMap<>();
		Drone drone;
		Wire.Line wire;
		int wireLeft;
		/** 와이어로 뜬 뒤 땅에 닿을 때까지 떨어지는 피해를 받지 않는다. */
		boolean aloft;
		boolean riding;
		/** 해머를 내려칠 때, 뒤이어 번질 충격. */
		int smash;
		final List<Crater> craters = new ArrayList<>();
		int combo;
		int goal, goalMax, goalKind;
	}

	public static void register() {
		Drone.register();
		ServerPlayNetworking.registerGlobalReceiver(Packets.Act.TYPE, (p, ctx) -> act(ctx.player(), p.action()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
			armIfEmpty(h.player);
			// 도시는 부수는 곳이 아니다. 서버 설정을 그대로 둔 경우에도 모험 방식으로 바꾼다
			if (h.player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL) {
				h.player.setGameMode(GameType.ADVENTURE);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
			Session s = SESSIONS.remove(h.player.getUUID());
			if (s != null) {
				s.targets.forEach(Entity::discard);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(Combat::tick));
		CommandRegistrationCallback.EVENT.register((d, access, env) -> {
			var spawn = Commands.literal("spawn");
			for (String n : RiftMobs.NAMES) {
				spawn.then(Commands.literal(n).executes(c -> spawn(c.getSource().getPlayerOrException(), n, 1))
					.then(Commands.argument("count", IntegerArgument.integer(1, 12)).executes(c -> spawn(c.getSource().getPlayerOrException(), n, IntegerArgument.getInteger(c, "count")))));
			}
			d.register(Commands.literal("rift").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("train").executes(c -> train(c.getSource().getPlayerOrException()))).then(spawn));
		});
	}

	public static Fighter fighter(ServerPlayer p) {
		return session(p).fighter;
	}

	private static Session session(ServerPlayer p) {
		return SESSIONS.computeIfAbsent(p.getUUID(), k -> new Session());
	}

	private static void tick(ServerPlayer p) {
		Session s = session(p);
		Fighter me = s.fighter;
		me.weak = p.getHealth() < p.getMaxHealth() * 0.3F;
		me.aloft = !p.onGround() && !p.isInWater() && !p.isPassenger();
		if (p.tickCount % 10 == 0) {
			me.together = me.stats.has(Perk.TOGETHER) && p.level().getPlayers(o -> o != p && o.isAlive() && o.distanceTo(p) < 16 && Crews.together(p, o)).size() > 0;
		}
		if (s.riding && !p.isPassenger() && me.stats.has(Perk.AMBUSH)) {
			me.ambush = 100;
		}
		s.riding = Vehicle.driven(p) != null;
		me.tick();
		if (me.calm > Fighter.FRESH && p.tickCount % 20 == 0 && p.isAlive()) {
			p.heal(me.stats.value(Perk.BREATH) / HP_SCALE);
		}
		if (s.fighter.trip(p.getHealth() / p.getMaxHealth())) {
			fx(p, Packets.FX_WARD, p.position(), p.position(), 0);
		}
		// 결계가 켜진 동안 왼손에 방패를 편다
		ItemStack off = p.getOffhandItem();
		if (s.fighter.ward > 0 ? off.isEmpty() : off.is(RiftItems.get("ward_shield"))) {
			p.setItemInHand(InteractionHand.OFF_HAND, s.fighter.ward > 0 ? new ItemStack(RiftItems.get("ward_shield")) : ItemStack.EMPTY);
		}
		wire(p, s);
		// 드론을 날린 동안에는 손에 들고 있지 않다
		ItemStack held = p.getInventory().getItem(RiftItems.WEAPONS.indexOf("tactical_drone"));
		boolean out = s.drone != null && !s.drone.isRemoved();
		if (held.is(RiftItems.get("tactical_drone")) && !(s.wire != null && held == p.getMainHandItem()) && out != AWAY.equals(held.get(DataComponents.ITEM_MODEL))) {
			if (out) {
				held.set(DataComponents.ITEM_MODEL, AWAY);
			} else {
				held.set(DataComponents.ITEM_MODEL, Rift.id("tactical_drone"));
			}
		}
		for (Echo e : List.copyOf(s.echoes)) {
			if (p.tickCount >= e.at) {
				s.echoes.remove(e);
				if (e.target.isAlive()) {
					Vec3 c = e.target.getBoundingBox().getCenter();
					fx(p, Packets.FX_BLADE, c.subtract(p.getLookAngle().scale(2.2)), c, damage(p, e.target, e.amount));
				}
			}
		}
		if (s.smash > 0 && --s.smash == 0 && p.isAlive() && p.getMainHandItem().is(RiftItems.get(Edge.HAMMER.item))) {
			smash(p, s);
		}
		for (Crater c : List.copyOf(s.craters)) {
			if (p.tickCount >= c.when) {
				s.craters.remove(c);
				crater(p, c.at, Edge.SPREAD);
			}
		}
		for (Shell b : List.copyOf(s.shells)) {
			fly(p, s, b);
		}
		if (s.goalMax > 0) {
			s.targets.removeIf(t -> !t.isAlive());
			s.goal = s.goalMax - s.targets.size();
		}
		if (ServerPlayNetworking.canSend(p, Packets.State.TYPE)) {
			Fighter f = s.fighter;
			int[] g = {s.goal, s.goalMax, s.goalKind}, nest = s.goalMax == 0 || s.targets.isEmpty() ? Nest.goal(p) : null;
			if (nest != null) {
				g = nest;
			}
			ServerPlayNetworking.send(p, new Packets.State(f.mana, f.overload, f.mag, f.reserve, f.reload, f.ward, f.cooldown.clone(), g[0], g[1], g[2], Nest.stage(p), Contracts.hold(p)));
		}
	}

	/** 무기를 쥐여 주고 앞쪽 길에 표적 셋을 세운다. */
	private static int train(ServerPlayer p) {
		Session s = session(p);
		s.targets.forEach(Entity::discard);
		s.targets.clear();
		arm(p);
		ServerLevel level = p.level();
		float yaw = p.getYRot() * Mth.DEG_TO_RAD;
		Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)), side = new Vec3(ahead.z, 0, -ahead.x);
		for (int i = 0; i < 3; i++) {
			Vec3 at = p.position().add(ahead.scale(9 + i * 3)).add(side.scale((i - 1) * 2.6));
			TrainingTarget t = new TrainingTarget(TrainingTarget.TYPE, level);
			t.snapTo(at.x, p.getY(), at.z, p.getYRot() + 180, 0);
			t.setYBodyRot(p.getYRot() + 180);
			level.addFreshEntity(t);
			s.targets.add(t);
		}
		s.goal = 0;
		s.goalMax = 3;
		s.goalKind = 0;
		return 1;
	}

	/** 일시정지 화면의 "시작 지점으로 가기" (Packets.Act 번호). */
	public static final int HOME = 60;

	/** 싸우는 중이나 폐역 안에서는 쓸 수 없다. */
	private static void home(ServerPlayer p) {
		String no = kr.rift.ride.Travel.barred(p);
		if (no != null) {
			Garage.tip(p, no);
		} else {
			p.stopRiding();
			unhook(p, session(p));
			p.teleport(p.findRespawnPositionAndUseSpawnBlock(false, net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING));
			p.resetFallDistance();
		}
	}

	/** 걸어 둔 와이어를 놓는다. 다른 곳으로 옮겨 갈 때 쓴다. */
	public static void release(ServerPlayer p) {
		unhook(p, session(p));
	}

	private static void act(ServerPlayer p, int action) {
		if (!p.isAlive() || p.isSpectator()) {
			return;
		}
		if (action == HOME) {
			home(p);
			return;
		}
		Fighter f = fighter(p);
		if (action == Packets.RELEASE) {
			unhook(p, session(p));
			return;
		}
		Vehicle ride = Vehicle.driven(p);
		if (ride != null) {
			// 운전 중에는 가속만 된다
			if (action == Packets.SKILL + Skill.DASH.ordinal() && f.use(Skill.DASH)) {
				ride.boost();
				fx(p, Packets.FX_DASH, p.position().add(0, 0.6, 0), p.position().add(ride.getForward().scale(4)).add(0, 0.6, 0), 0);
			}
			return;
		}
		if (p.isPassenger() && (action == Packets.SKILL + Skill.DASH.ordinal() || action == Packets.SKILL + Skill.WIRE.ordinal())) {
			return;
		}
		if (action == Packets.SKILL + Skill.WIRE.ordinal()) {
			hook(p, f);
			return;
		}
		boolean rifle = p.getMainHandItem().is(RiftItems.get(f.stats.gun.item));
		if (action == Packets.FIRE) {
			if (rifle && f.fire()) {
				switch (f.stats.gun) {
					case RIFLE -> shoot(p, f);
					case RAIL -> rail(p, f);
					case PULSE -> lob(p);
				}
			} else if (p.getMainHandItem().is(RiftItems.get(f.stats.edge.item)) && f.slash()) {
				melee(p, f);
			} else if (p.getMainHandItem().is(RiftItems.get("tactical_drone"))) {
				drone(p, f);
			} else if (p.getMainHandItem().is(RiftItems.get("gravity_gauntlet")) && f.pull()) {
				pull(p, f);
			}
		} else if (action == Packets.RELOAD) {
			if (rifle) {
				f.startReload();
			}
		} else {
			int i = action - Packets.SKILL;
			if (i < Skill.values().length && f.use(Skill.values()[i])) {
				skill(p, f, Skill.values()[i]);
			}
		}
	}

	private static void shoot(ServerPlayer p, Fighter f) {
		Vec3 eye = p.getEyePosition(), dir = p.getLookAngle();
		HitResult wall = p.level().clip(new ClipContext(eye, eye.add(dir.scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		Vec3 end = wall.getLocation();
		EntityHitResult hit = aim(p, eye, end);
		int hits = 0;
		if (hit != null) {
			end = hit.getLocation();
			LivingEntity e = (LivingEntity) hit.getEntity();
			hits = damage(p, e, f.outgoing(f.stats.main(Slot.RIFLE)));
			if (f.stats.has(Unique.WIRE) && ++f.streak % 6 == 0) {
				Vec3 c = e.getBoundingBox().getCenter();
				around(p, c, 6).stream().filter(o -> o != e).min(Comparator.comparingDouble(o -> o.distanceToSqr(c)))
					.ifPresent(o -> fx(p, Packets.FX_SHOCK, c, o.getBoundingBox().getCenter(), damage(p, o, f.outgoing(f.stats.main(Slot.RIFLE) * 2))));
			}
		}
		fx(p, Packets.FX_SHOT, eye, end, hits);
	}

	/** 한 줄로 선 적을 모두 꿰뚫는다. 꿰뚫을 때마다 힘이 조금씩 빠진다. */
	private static void rail(ServerPlayer p, Fighter f) {
		Vec3 eye = p.getEyePosition(), dir = p.getLookAngle();
		Vec3 end = p.level().clip(new ClipContext(eye, eye.add(dir.scale(RANGE * 1.5)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
		List<LivingEntity> in = new ArrayList<>();
		Vec3 to = end;
		for (EntityHitResult h; in.size() < 6 && (h = RiftMob.pick(p, eye, to, e -> valid(p, e) && !in.contains(e))) != null;) {
			in.add((LivingEntity) h.getEntity());
		}
		float amount = f.outgoing(f.stats.main(Slot.RIFLE)), step = f.stats.has(Unique.EXPRESS) ? 1.3F : 0.85F;
		int best = 0;
		for (LivingEntity e : in) {
			int hit = damage(p, e, amount);
			push(p, e, 0.45);
			best = best < 0 || hit < 0 ? -1 : hit == 3 ? Math.max(best, best == 0 ? 3 : best) : best == 3 ? hit : Math.max(best, hit);
			amount *= step;
		}
		fx(p, Packets.FX_RAIL, eye, end, best);
	}

	private static void lob(ServerPlayer p) {
		Vec3 dir = p.getLookAngle();
		session(p).shells.add(new Shell(p.getEyePosition().add(0, -0.12, 0), dir.scale(1.75).add(0, 0.13, 0), false));
		fx(p, Packets.FX_SHELL, p.getEyePosition(), p.getEyePosition().add(dir), 1);
	}

	private static void fly(ServerPlayer p, Session s, Shell b) {
		Vec3 to = b.at.add(b.go);
		HitResult wall = p.level().clip(new ClipContext(b.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
		EntityHitResult hit = aim(p, b.at, wall.getLocation());
		boolean end = hit != null || wall.getType() != HitResult.Type.MISS || --b.left <= 0;
		Vec3 stop = hit != null ? hit.getLocation() : wall.getLocation();
		if (!b.small || b.left < 68) {
			fx(p, Packets.FX_SHELL, b.at, stop, 0);
		}
		b.at = stop;
		b.go = b.go.scale(0.985).add(0, -0.065, 0);
		if (end) {
			s.shells.remove(b);
			// 벽에 파묻히지 않게 조금 물러난 자리에서 터뜨린다
			blast(p, s, b, stop.subtract(b.go.normalize().scale(0.25)));
		}
	}

	/** 가운데에서 멀수록 약해진다. 쏜 사람과 시민은 다치지 않는다. */
	private static void blast(ServerPlayer p, Session s, Shell b, Vec3 at) {
		Fighter f = fighter(p);
		double r = b.small ? 2.4 : 3.6;
		float amount = f.outgoing(f.stats.main(Slot.RIFLE)) * (b.small ? 0.3F : 1);
		int n = 0;
		boolean kill = false;
		for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, r * 2, r * 2, r * 2).inflate(4), e -> valid(p, e) && RiftMob.nearSqr(e, at) <= r * r)) {
			Vec3 c = e.getBoundingBox().getCenter();
			if (!open(p, at, e)) {
				continue;
			}
			float far = (float) (Math.sqrt(RiftMob.nearSqr(e, at)) / r);
			kill |= damage(p, e, amount * (1 - 0.5F * far), at) < 0;
			Vec3 away = at.subtract(c);
			e.knockback(b.small ? 0.2 : 0.5, away.x, away.z, source(p), 0);
			n++;
		}
		fx(p, Packets.FX_BLAST, at, at.add(0, r, 0), kill ? -n : n);
		if (!b.small && f.stats.has(Unique.PILEUP)) {
			double turn = p.getRandom().nextDouble() * Math.PI * 2;
			for (int i = 0; i < 3; i++) {
				double a = turn + i * Math.PI * 2 / 3;
				s.shells.add(new Shell(at.add(0, 0.2, 0), new Vec3(Math.cos(a) * 0.26, 0.42, Math.sin(a) * 0.26), true));
			}
		}
	}

	/** 폭발이 몸의 어느 한 곳에라도 닿는가. 벽은 막지만 가로등 같은 가는 기둥은 막지 못한다. */
	private static boolean open(ServerPlayer p, Vec3 at, LivingEntity e) {
		AABB b = e.getBoundingBox().deflate(0.1);
		for (Vec3 c : new Vec3[]{b.getCenter(), new Vec3(b.minX, b.maxY, b.minZ), new Vec3(b.maxX, b.maxY, b.maxZ), new Vec3(b.minX, b.maxY, b.maxZ), new Vec3(b.maxX, b.maxY, b.minZ)}) {
			if (p.level().clip(new ClipContext(at, c, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) {
				return true;
			}
		}
		return false;
	}

	private static EntityHitResult aim(ServerPlayer p, Vec3 from, Vec3 to) {
		return RiftMob.pick(p, from, to, e -> valid(p, e));
	}

	private static void skill(ServerPlayer p, Fighter f, Skill s) {
		Vec3 at = p.position(), look = p.getLookAngle(), eye = p.getEyePosition();
		switch (s) {
			case DASH -> {
				Vec3 move = p.getLastClientMoveIntent();
				Vec3 dir = (move.horizontalDistanceSqr() > 1e-4 ? move : look).multiply(1, 0, 1).normalize();
				p.setDeltaMovement(dir.x * 1.35 * f.stats.perk(Perk.SLIDE), p.onGround() ? 0.12 : Math.max(0.05, p.getDeltaMovement().y), dir.z * 1.35 * f.stats.perk(Perk.SLIDE));
				p.syncVelocity = true;
				fx(p, Packets.FX_DASH, at.add(0, 0.9, 0), at.add(dir.scale(4)).add(0, 0.9, 0), 0);
			}
			case WARD -> fx(p, Packets.FX_WARD, at, at, 0);
			case SHOCK -> {
				Vec3 end = p.level().clip(new ClipContext(eye, eye.add(look.scale(28)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
				EntityHitResult hit = aim(p, eye, end);
				if (hit == null) {
					fx(p, Packets.FX_SHOCK, eye, end, 0);
					return;
				}
				// 맞은 대상에서 가까운 둘에게 번지고, 번질 때마다 70%로 줄어든다
				List<LivingEntity> done = new ArrayList<>();
				LivingEntity cur = (LivingEntity) hit.getEntity();
				Vec3 from = eye;
				float amount = f.outgoing(f.stats.skill(Fighter.SHOCK));
				int most = f.stats.has(Unique.SUBSTATION) ? 6 : 3;
				while (cur != null) {
					done.add(cur);
					Vec3 c = cur.getBoundingBox().getCenter();
					fx(p, Packets.FX_SHOCK, from, c, damage(p, cur, amount));
					amount *= 0.7F;
					from = c;
					cur = done.size() >= most ? null : around(p, c, 6).stream().filter(e -> !done.contains(e)).min(Comparator.comparingDouble(e -> e.distanceToSqr(c))).orElse(null);
				}
			}
			case BURST -> {
				float amount = f.releaseOverload();
				int n = 0;
				boolean kill = false;
				for (LivingEntity e : around(p, at, 7)) {
					kill |= damage(p, e, amount * (1 - 0.5F * Math.min(1, e.distanceTo(p) / 7))) < 0;
					push(p, e, 0.9);
					n++;
				}
				if (kill && f.stats.has(Unique.COOKER)) {
					f.reset(Skill.DASH, Skill.WARD);
				}
				fx(p, Packets.FX_BURST, at, at, kill ? -n : n);
			}
			case MELEE -> slash(p, f, f.stats.skill(Fighter.STRIKE), 2.8, false);
			case WIRE -> { }
		}
	}

	/** 와이어를 쏜다. 닿는 데가 없으면 마나를 쓰지 않는다. */
	private static void hook(ServerPlayer p, Fighter f) {
		Session s = session(p);
		if (s.wire != null) {
			unhook(p, s);
			return;
		}
		if (!f.ready(Skill.WIRE)) {
			return;
		}
		double far = Wire.RANGE + f.stats.value(Perk.REACH);
		Wire.Line l = Wire.cast(p, far);
		Vec3 eye = p.getEyePosition();
		if (l == null) {
			f.cooldown[Skill.WIRE.ordinal()] = 8;
			fx(p, Packets.FX_WIRE, eye, eye.add(p.getLookAngle().scale(far)), 0);
			return;
		}
		f.use(Skill.WIRE);
		s.wire = l;
		s.wireLeft = Wire.TIME + 6;
		s.aloft = true;
		fx(p, Packets.FX_WIRE, eye, l.hook(), 1);
	}

	/** 와이어에 매달려 있는가. */
	public static boolean wired(ServerPlayer p) {
		return session(p).wire != null;
	}

	private static void unhook(ServerPlayer p, Session s) {
		if (s.wire != null) {
			s.wire = null;
			fx(p, Packets.FX_WIRE_END, p.position(), p.position(), 0);
		}
	}

	/** 몸을 끌어당기는 것은 화면 쪽에서 하고, 서버는 시간과 거리만 지킨다. */
	private static void wire(ServerPlayer p, Session s) {
		if (s.wire != null && (--s.wireLeft <= 0 || !p.isAlive() || p.isPassenger() || p.position().distanceTo(s.wire.hook()) > Wire.RANGE + 24)) {
			unhook(p, s);
		}
		if (s.aloft) {
			p.resetFallDistance();
			s.aloft = s.wire != null || !p.onGround() && !p.isInWater() && p.isAlive();
		}
		// 쏘는 동안에는 손에 든 무기 대신 팔에 찬 발사기가 보인다
		for (int i = 0; i < RiftItems.WEAPONS.size(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			boolean on = s.wire != null && st == p.getMainHandItem();
			if (RiftItems.WEAPONS.stream().anyMatch(n -> st.is(RiftItems.get(n))) && on != LAUNCHER.equals(st.get(DataComponents.ITEM_MODEL))) {
				st.set(DataComponents.ITEM_MODEL, on ? LAUNCHER : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()));
			}
		}
	}

	/** 탈것으로 들이받는다. */
	public static void ram(ServerPlayer p, LivingEntity e, float amount, Vec3 dir, double power) {
		int hits = damage(p, e, amount * fighter(p).stats.perk(Perk.BUMPER));
		e.knockback(power, -dir.x, -dir.z, source(p), 0);
		fx(p, Packets.FX_RAM, e.getBoundingBox().getCenter(), e.getBoundingBox().getCenter().add(dir), hits);
	}

	private static void melee(ServerPlayer p, Fighter f) {
		Session s = session(p);
		switch (f.stats.edge) {
			case BLADE -> slash(p, f, f.stats.main(Slot.BLADE), Edge.BLADE.reach, true);
			case HAMMER -> {
				s.smash = Edge.HEAVE;
				p.swing(InteractionHand.MAIN_HAND, new SwingAnimation(SwingAnimationType.WHACK, Edge.HEAVE * 2), true);
				fx(p, Packets.FX_HEAVE, p.getEyePosition(), p.getEyePosition().add(p.getLookAngle()), 0);
			}
			case HALBERD -> {
				if (++s.combo % 3 == 0) {
					thrust(p, f);
				} else {
					slash(p, f, f.stats.main(Slot.BLADE), Edge.HALBERD.reach, true);
				}
			}
		}
	}

	/** 겨눈 바닥을 내려친다. 앞에 벽이나 적이 있으면 그 자리다. */
	private static void smash(ServerPlayer p, Session s) {
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		double far = Edge.HAMMER.reach;
		Vec3 end = p.level().clip(new ClipContext(eye, eye.add(look.scale(far)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
		EntityHitResult hit = RiftMob.pick(p, eye, end, e -> valid(p, e));
		Vec3 at = ground(p, (hit != null ? hit.getLocation() : end).subtract(look.scale(0.3)));
		crater(p, at, 1);
		if (s.fighter.stats.has(Unique.PILEDRIVER)) {
			Vec3 way = new Vec3(look.x, 0, look.z).normalize();
			for (int i = 1; i <= 2; i++) {
				s.craters.add(new Crater(ground(p, at.add(way.scale(i * 2.8)).add(0, 1, 0)), p.tickCount + i * 4));
			}
		}
	}

	private static Vec3 ground(ServerPlayer p, Vec3 at) {
		return p.level().clip(new ClipContext(at, at.add(0, -4, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
	}

	/** 내려친 자리. 둘레의 가벼운 적은 가운데로 끌려오며 떠오른다. */
	private static void crater(ServerPlayer p, Vec3 at, float k) {
		Fighter f = fighter(p);
		float amount = f.outgoing(f.stats.main(Slot.BLADE) * k);
		int n = 0;
		boolean kill = false;
		for (LivingEntity e : around(p, at.add(0, 0.4, 0), Edge.CRATER)) {
			kill |= damage(p, e, amount, at.add(0, 0.4, 0)) < 0;
			double light = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			if (light > 0) {
				Vec3 to = at.subtract(e.position());
				e.setDeltaMovement(to.x * 0.22 * light, 0.42 * light, to.z * 0.22 * light);
				e.syncVelocity = true;
			}
			struckBy(p, f, e, amount);
			n++;
		}
		finish(f, kill);
		fx(p, Packets.FX_SMASH, at, at.add(0, Edge.CRATER * (k < 1 ? 0.7 : 1), 0), kill ? -n : n);
	}

	/** 한 줄로 길게 찌르고, 맨 앞에 맞은 적에게서 가까운 적들로 전격이 옮겨붙는다. */
	private static void thrust(ServerPlayer p, Fighter f) {
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		Vec3 end = p.level().clip(new ClipContext(eye, eye.add(look.scale(Edge.THRUST_REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
		List<LivingEntity> in = new ArrayList<>();
		for (EntityHitResult h; in.size() < 4 && (h = RiftMob.pick(p, eye, end, e -> valid(p, e) && !in.contains(e))) != null;) {
			in.add((LivingEntity) h.getEntity());
		}
		float amount = f.outgoing(f.stats.main(Slot.BLADE) * Edge.THRUST);
		boolean kill = false;
		for (LivingEntity e : in) {
			kill |= damage(p, e, amount) < 0;
			push(p, e, 0.5);
			struckBy(p, f, e, amount);
		}
		if (!in.isEmpty()) {
			Vec3 c = in.getFirst().getBoundingBox().getCenter();
			List<LivingEntity> near = around(p, c, 5.5).stream().filter(e -> !in.contains(e)).sorted(Comparator.comparingDouble(e -> e.distanceToSqr(c))).limit(f.stats.has(Unique.FEEDER) ? 5 : 2).toList();
			for (LivingEntity e : near) {
				int hit = damage(p, e, amount * Edge.ARC);
				kill |= hit < 0;
				fx(p, Packets.FX_ARC, c, e.getBoundingBox().getCenter(), hit);
			}
		}
		finish(f, kill);
		p.swing(InteractionHand.MAIN_HAND, new SwingAnimation(SwingAnimationType.STAB, 9), true);
		fx(p, Packets.FX_THRUST, eye, end, kill ? -in.size() : in.size());
	}

	/** 근접 무기가 맞을 때마다: 마나를 얻고, 여진이 따라붙는다. 느린 무기는 한 번에 더 얻는다. */
	private static void struckBy(ServerPlayer p, Fighter f, LivingEntity e, float amount) {
		f.bladeHit();
		if (f.stats.has(Unique.AFTERSHOCK)) {
			session(p).echoes.add(new Echo(e, amount / 2, p.tickCount + 8));
		}
	}

	private static void finish(Fighter f, boolean kill) {
		if (kill && f.stats.has(Unique.RESTART)) {
			f.reset(Skill.SHOCK);
		}
	}

	/** 앞쪽 부채꼴을 벤다. blade 면 근접 무기, 아니면 맨손 밀치기다. */
	private static void slash(ServerPlayer p, Fighter f, float base, double r, boolean blade) {
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		int n = 0;
		boolean kill = false;
		for (LivingEntity e : around(p, eye, r + 1)) {
			boolean ahead = e.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > 0.45 || e instanceof RiftMob m && m.parts().stream().anyMatch(b -> b.distanceToSqr(eye) <= r * r && b.getCenter().subtract(eye).normalize().dot(look) > 0.45);
			if (RiftMob.nearSqr(e, eye) <= r * r && ahead) {
				kill |= damage(p, e, f.outgoing(base)) < 0;
				push(p, e, 0.35);
				if (blade) {
					struckBy(p, f, e, f.outgoing(base));
				} else {
					f.bladeHit();
				}
				n++;
			}
		}
		finish(f, blade && kill);
		p.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
		fx(p, r > Edge.BLADE.reach ? Packets.FX_REAP : Packets.FX_BLADE, eye, eye.add(look.scale(r)), kill ? -n : n);
	}

	/** 드론을 띄우거나, 떠 있는 드론에게 조준한 적을 맡긴다. */
	private static void drone(ServerPlayer p, Fighter f) {
		Session s = session(p);
		boolean flying = s.drone != null && !s.drone.isRemoved();
		if (!flying) {
			if (!f.launch()) {
				return;
			}
			s.drone = Drone.launch(p);
		}
		Vec3 eye = p.getEyePosition(), end = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(32)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
		EntityHitResult hit = aim(p, eye, end);
		if (hit != null) {
			s.drone.order((LivingEntity) hit.getEntity());
		}
	}

	/** 겨눈 곳으로 주변의 적을 끌어모으며 짓누른다. 무거운 적은 덜 끌려온다. */
	private static void pull(ServerPlayer p, Fighter f) {
		Vec3 eye = p.getEyePosition(), end = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(16)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
		EntityHitResult hit = aim(p, eye, end);
		Vec3 c = hit != null ? hit.getEntity().getBoundingBox().getCenter() : end;
		List<LivingEntity> in = around(p, c, 5.5);
		float amount = f.outgoing(f.stats.main(Slot.GAUNTLET)) * (f.stats.has(Unique.DRAIN) ? 1 + 0.2F * Math.max(0, in.size() - 1) : 1);
		boolean kill = false;
		for (LivingEntity e : in) {
			Vec3 to = c.subtract(e.getBoundingBox().getCenter());
			double k = 0.24 * (1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
			if (k > 0) {
				e.setDeltaMovement(to.x * k, Math.min(0.4, 0.18 + to.y * k), to.z * k);
				e.syncVelocity = true;
			}
			kill |= damage(p, e, amount) < 0;
		}
		p.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
		fx(p, Packets.FX_PULL, eye, c, kill ? -in.size() : in.size());
	}

	/** 결계를 켠 직후에 맞으면 방패로 받아치고, 가벼운 적은 밀려난다. */
	public static boolean parry(LivingEntity e, RiftMob by) {
		if (!(e instanceof ServerPlayer p) || !fighter(p).parry()) {
			return false;
		}
		Vec3 to = by.getBoundingBox().getCenter().subtract(p.getEyePosition());
		push(p, by, 0.8);
		fx(p, Packets.FX_PARRY, p.getEyePosition(), p.getEyePosition().add(to.normalize().scale(1.4)), 0);
		if (fighter(p).stats.has(Perk.SPARK)) {
			Vec3 at = p.getBoundingBox().getCenter();
			float amount = fighter(p).stats.skill(Fighter.SHOCK) * fighter(p).stats.value(Perk.SPARK) / 100;
			around(p, at, 5).forEach(o -> fx(p, Packets.FX_SHOCK, at, o.getBoundingBox().getCenter(), damage(p, o, amount)));
		}
		struck(e, by);
		return true;
	}

	/** 몬스터가 사람을 때린 직후. */
	public static void struck(LivingEntity e, RiftMob by) {
		if (e instanceof ServerPlayer p && fighter(p).ward > 0 && fighter(p).stats.has(Unique.BARBED) && by.isAlive()) {
			Vec3 c = by.getBoundingBox().getCenter();
			fx(p, Packets.FX_SHOCK, p.getEyePosition(), c, damage(p, by, fighter(p).stats.skill(Fighter.SHOCK) * 0.5F));
		}
	}

	private static void push(ServerPlayer p, LivingEntity e, double power) {
		Vec3 d = p.position().subtract(e.position());
		e.knockback(power, d.x, d.z, source(p), 0);
	}

	private static List<LivingEntity> around(ServerPlayer p, Vec3 c, double r) {
		return p.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(c, r * 2, r * 2, r * 2).inflate(6), e -> valid(p, e) && RiftMob.nearSqr(e, c) <= r * r && p.hasLineOfSight(e));
	}

	private static boolean valid(ServerPlayer p, Entity e) {
		return e instanceof LivingEntity l && l.isAlive() && !(e instanceof ServerPlayer) && e != p;
	}

	/** 전용 피해 유형. 연사가 피격 무적에 막히지 않고, 밀치기는 push 로만 한다. */
	private static DamageSource source(ServerPlayer p) {
		return new DamageSource(p.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(MANA), p);
	}

	/** 명중 결과(Packets.Fx 의 hits 값)를 돌려준다. 몬스터마다 맞은 방향에 따라 약점이나 방패가 있다. */
	/** 드론이 맞힌 적을 표시한다. */
	static void mark(ServerPlayer p, LivingEntity e) {
		if (fighter(p).stats.has(Perk.MARK)) {
			session(p).marked.put(e, p.level().getServer().getTickCount() + 60);
		}
	}

	static int damage(ServerPlayer p, LivingEntity e, float amount) {
		return damage(p, e, amount, p.getEyePosition());
	}

	static int damage(ServerPlayer p, LivingEntity e, float amount, Vec3 from) {
		Stats st = fighter(p).stats;
		float rate = e instanceof RiftMob m ? m.taken(from) : 1;
		if (rate > 1) {
			amount *= st.weakPower();
		}
		if (e.getHealth() < e.getMaxHealth() * 0.25F) {
			amount *= st.perk(Perk.EXECUTE);
		}
		// 표시는 누가 때리든 통한다
		for (ServerPlayer o : p.level().players()) {
			if (session(o).marked.getOrDefault(e, 0) > p.level().getServer().getTickCount()) {
				amount *= 1 + Perk.MARK.per / 100;
				break;
			}
		}
		boolean crit = p.getRandom().nextFloat() < st.critChance();
		if (crit) {
			amount *= st.critPower();
		}
		if (e instanceof RiftMob m) {
			amount /= Gear.growth(m.stage);
		}
		e.hurtServer(p.level(), source(p), amount * rate / HP_SCALE);
		if (!e.isAlive()) {
			fighter(p).addAmmo(Fighter.KILL_AMMO + Math.round(st.value(Perk.SCAVENGE)));
			p.heal(st.sum(Affix.LEECH) / HP_SCALE);
			return -1;
		}
		return crit ? 4 : rate > 1 ? 2 : rate < 1 ? 3 : 1;
	}

	/** 맨손인 사람에게만 무기를 준다. 무기 칸에 뭐라도 있으면 건드리지 않는다. */
	public static void armIfEmpty(ServerPlayer p) {
		if (!p.isCreative() && java.util.stream.IntStream.range(0, 4).allMatch(i -> p.getInventory().getItem(i).isEmpty())) {
			arm(p);
		}
	}

	/** 총과 근접 무기를 지금 낀 것으로 바꿔 든다. */
	public static void hold(ServerPlayer p, kr.rift.gear.Stats now) {
		for (int i = 0; i < 4; i++) {
			ItemStack s = p.getInventory().getItem(i);
			for (Arm want : new Arm[] {now.gun, now.edge}) {
				if (!s.is(RiftItems.get(want.item())) && one(s, want instanceof kr.rift.gear.Gun ? Slot.RIFLE : Slot.BLADE)) {
					p.getInventory().setItem(i, new ItemStack(RiftItems.get(want.item())));
				}
			}
		}
	}

	private static boolean one(ItemStack s, Slot slot) {
		return java.util.Arrays.stream(Arm.of(slot)).anyMatch(a -> s.is(RiftItems.get(a.item())));
	}

	/** 무기를 쥐여 준다. */
	private static void arm(ServerPlayer p) {
		for (int i = 0; i < 4; i++) {
			p.getInventory().setItem(i, new ItemStack(RiftItems.get(RiftItems.WEAPONS.get(i))));
		}
		hold(p, fighter(p).stats);
		p.getInventory().setSelectedSlot(0);
	}

	private static int spawn(ServerPlayer p, String name, int count) {
		Session s = session(p);
		s.targets.forEach(Entity::discard);
		s.targets.clear();
		if (!armed(p)) {
			arm(p);
		}
		float yaw = p.getYRot() * Mth.DEG_TO_RAD;
		boolean boss = RiftMobs.create(name, p.level()) instanceof kr.rift.mob.Boss;
		Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)).scale(boss ? 20 : 12), side = new Vec3(ahead.z, 0, -ahead.x).normalize();
		for (int i = 0; i < count; i++) {
			RiftMob m = RiftMobs.create(name, p.level());
			m.stage = Armory.of(p).stage;
			Vec3 at = p.position().add(ahead).add(side.scale((i - (count - 1) / 2.0) * 2.6));
			m.snapTo(at.x, p.getY() + (name.equals("sentinel") ? 2.5 : 0), at.z, p.getYRot() + 180, 0);
			m.setYBodyRot(p.getYRot() + 180);
			m.setPersistenceRequired();
			p.level().addFreshEntity(m);
			s.targets.add(m);
		}
		s.goal = 0;
		s.goalMax = count;
		s.goalKind = boss ? 2 : 1;
		return count;
	}

	private static boolean armed(ServerPlayer p) {
		return one(p.getInventory().getItem(0), Slot.RIFLE);
	}

	/** 근처 사람들에게 효과를 보낸다. 몬스터도 이걸 쓴다. */
	public static void fx(Entity owner, int kind, Vec3 from, Vec3 to, int hits) {
		Packets.Fx fx = new Packets.Fx(kind, owner.getId(), from, to, hits);
		for (ServerPlayer o : PlayerLookup.around((ServerLevel) owner.level(), from, 96)) {
			if (ServerPlayNetworking.canSend(o, Packets.Fx.TYPE)) {
				ServerPlayNetworking.send(o, fx);
			}
		}
	}

	private Combat() {
	}
}
