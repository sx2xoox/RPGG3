package kr.rift.combat;


import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.item.RiftItems;
import kr.rift.mob.RiftMob;
import kr.rift.mob.RiftMobs;
import kr.rift.net.Packets;
import kr.rift.world.Nest;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 서버 쪽 전투 처리. 화면에 보이는 체력은 바닐라 체력의 50배다. */
public final class Combat {
	public static final float HP_SCALE = 50;
	private static final ResourceKey<DamageType> MANA = ResourceKey.create(Registries.DAMAGE_TYPE, Rift.id("mana"));
	private static final double RANGE = 64;
	private static final Map<UUID, Session> SESSIONS = new HashMap<>();

	private static final class Session {
		final Fighter fighter = new Fighter();
		final List<LivingEntity> targets = new ArrayList<>();
		int goal, goalMax, goalKind;
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Act.TYPE, (p, ctx) -> act(ctx.player(), p.action()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
			armIfEmpty(h.player);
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
		s.fighter.tick();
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
			ServerPlayNetworking.send(p, new Packets.State(f.mana, f.overload, f.mag, f.reserve, f.reload, f.ward, f.cooldown.clone(), g[0], g[1], g[2]));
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

	private static void act(ServerPlayer p, int action) {
		if (!p.isAlive() || p.isSpectator()) {
			return;
		}
		Fighter f = fighter(p);
		boolean rifle = p.getMainHandItem().is(RiftItems.get("mana_rifle"));
		if (action == Packets.FIRE) {
			if (rifle && f.fire()) {
				shoot(p, f);
			} else if (p.getMainHandItem().is(RiftItems.get("mana_blade")) && f.slash()) {
				slash(p, f, Fighter.BLADE, 3.8);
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
			hits = damage(p, (LivingEntity) hit.getEntity(), f.outgoing(Fighter.RIFLE));
		}
		fx(p, Packets.FX_SHOT, eye, end, hits);
	}

	private static EntityHitResult aim(ServerPlayer p, Vec3 from, Vec3 to) {
		return ProjectileUtil.getEntityHitResult(p, from, to, new AABB(from, to).inflate(1), e -> valid(p, e), from.distanceToSqr(to));
	}

	private static void skill(ServerPlayer p, Fighter f, Skill s) {
		Vec3 at = p.position(), look = p.getLookAngle(), eye = p.getEyePosition();
		switch (s) {
			case DASH -> {
				Vec3 move = p.getLastClientMoveIntent();
				Vec3 dir = (move.horizontalDistanceSqr() > 1e-4 ? move : look).multiply(1, 0, 1).normalize();
				p.setDeltaMovement(dir.x * 1.35, p.onGround() ? 0.12 : Math.max(0.05, p.getDeltaMovement().y), dir.z * 1.35);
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
				float amount = f.outgoing(Fighter.SHOCK);
				while (cur != null) {
					done.add(cur);
					Vec3 c = cur.getBoundingBox().getCenter();
					fx(p, Packets.FX_SHOCK, from, c, damage(p, cur, amount));
					amount *= 0.7F;
					from = c;
					cur = done.size() >= 3 ? null : around(p, c, 6).stream().filter(e -> !done.contains(e)).min(Comparator.comparingDouble(e -> e.distanceToSqr(c))).orElse(null);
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
				fx(p, Packets.FX_BURST, at, at, kill ? -n : n);
			}
			case MELEE -> slash(p, f, Fighter.STRIKE, 2.8);
		}
	}

	/** 앞쪽 부채꼴을 벤다. */
	private static void slash(ServerPlayer p, Fighter f, float base, double r) {
		Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
		int n = 0;
		boolean kill = false;
		for (LivingEntity e : around(p, eye, r + 1)) {
			Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
			if (e.getBoundingBox().distanceToSqr(eye) <= r * r && to.normalize().dot(look) > 0.45) {
				kill |= damage(p, e, f.outgoing(base)) < 0;
				push(p, e, 0.35);
				f.bladeHit();
				n++;
			}
		}
		p.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
		fx(p, Packets.FX_BLADE, eye, eye.add(look.scale(r)), kill ? -n : n);
	}

	private static void push(ServerPlayer p, LivingEntity e, double power) {
		Vec3 d = p.position().subtract(e.position());
		e.knockback(power, d.x, d.z, source(p), 0);
	}

	private static List<LivingEntity> around(ServerPlayer p, Vec3 c, double r) {
		return p.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(c, r * 2, r * 2, r * 2), e -> valid(p, e) && e.getBoundingBox().distanceToSqr(c) <= r * r && p.hasLineOfSight(e));
	}

	private static boolean valid(ServerPlayer p, Entity e) {
		return e instanceof LivingEntity l && l.isAlive() && !(e instanceof ServerPlayer) && e != p;
	}

	/** 전용 피해 유형. 연사가 피격 무적에 막히지 않고, 밀치기는 push 로만 한다. */
	private static DamageSource source(ServerPlayer p) {
		return new DamageSource(p.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(MANA), p);
	}

	/** 명중 결과(Packets.Fx 의 hits 값)를 돌려준다. 몬스터마다 맞은 방향에 따라 약점이나 방패가 있다. */
	private static int damage(ServerPlayer p, LivingEntity e, float amount) {
		float rate = e instanceof RiftMob m ? m.taken(p.getEyePosition()) : 1;
		e.hurtServer(p.level(), source(p), amount * rate / HP_SCALE);
		if (!e.isAlive()) {
			fighter(p).addAmmo(Fighter.KILL_AMMO);
			return -1;
		}
		return rate > 1 ? 2 : rate < 1 ? 3 : 1;
	}

	/** 맨손인 사람에게만 무기를 준다. 무기 칸에 뭐라도 있으면 건드리지 않는다. */
	public static void armIfEmpty(ServerPlayer p) {
		if (!p.isCreative() && java.util.stream.IntStream.range(0, 4).allMatch(i -> p.getInventory().getItem(i).isEmpty())) {
			arm(p);
		}
	}

	/** 무기를 쥐여 준다. */
	private static void arm(ServerPlayer p) {
		for (int i = 0; i < 4; i++) {
			p.getInventory().setItem(i, new ItemStack(RiftItems.get(RiftItems.WEAPONS.get(i))));
		}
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
		boolean boss = name.equals("colossus");
		Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw)).scale(boss ? 20 : 12), side = new Vec3(ahead.z, 0, -ahead.x).normalize();
		for (int i = 0; i < count; i++) {
			RiftMob m = RiftMobs.create(name, p.level());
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
		return p.getInventory().getItem(0).is(RiftItems.get("mana_rifle"));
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
