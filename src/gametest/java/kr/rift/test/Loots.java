package kr.rift.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import kr.rift.client.ClientState;
import kr.rift.combat.Combat;
import kr.rift.combat.Drone;
import kr.rift.combat.TrainingTarget;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Loadout;
import kr.rift.gear.Loot;
import kr.rift.gear.LootDrop;
import kr.rift.gear.Slot;
import kr.rift.gear.Unique;
import kr.rift.mob.RiftMob;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** 전리품과 장비, 드론과 건틀릿을 실제로 써 본다. */
final class Loots {
	private static ServerPlayer me(net.minecraft.server.MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private static void wear(TestSingleplayerContext game, Slot slot, Unique u) {
		game.getServer().runOnServer(s -> {
			Armory.of(me(s)).worn.put(slot, new Gear(9000 + slot.ordinal(), slot, 1, Grade.LEGEND, 0.5F, List.of(), u, 0, false));
			Armory.refresh(me(s));
		});
	}

	static void loot(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		server.runCommand("gamemode adventure @a");
		server.runCommand("execute as @p at @s run rift spawn colossus");
		ctx.waitTicks(3);
		server.runOnServer(s -> Mobs.mobs(me(s)).getFirst().hurtServer(s.overworld(), s.overworld().damageSources().genericKill(), 100000));
		Mobs.until(ctx, game, "보스가 장비 네 개를 떨어뜨린다", 5, p -> drops(p).size() == 4);
		Mobs.until(ctx, game, "파편을 받는다", 1, p -> Armory.of(p).shards == 25);
		ctx.waitTicks(30);
		// 등급마다 하나씩 세워 겉모습을 찍는다
		server.runOnServer(s -> {
			drops(me(s)).forEach(net.minecraft.world.entity.Entity::discard);
			for (int i = 0; i < 5; i++) {
				Gear g = Loot.roll(500 + i, Slot.values()[i], 1, Grade.values()[i], new Random(i));
				LootDrop.toss(s.overworld(), new Vec3(12, 65, -3.5 + i * 2), Vec3.ZERO, me(s), g);
			}
		});
		ctx.waitTicks(30);
		ctx.runOnClient(mc -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new Vec3(12, 66, 0.5)));
		Shots.snapNow(ctx, "loot_drops");
		for (int i = 0; i < 5; i++) {
			server.runCommand("tp @p 13 65 " + (-3.5 + i * 2) + " 90 0");
			ctx.waitTicks(9);
		}
		Mobs.until(ctx, game, "다가가면 가방에 들어온다", 60, p -> drops(p).isEmpty() && Armory.of(p).bag.size() == 5);
		ctx.waitTicks(6);
		Shots.snapNow(ctx, "loot_notes");
		ctx.getInput().pressKey(InputConstants.KEY_G);
		Mobs.until(ctx, game, "G 로 바로 낀다", 10, p -> !Armory.of(p).worn.isEmpty());
		ctx.waitTicks(3);
		Shots.check(ctx, "화면도 같은 장비를 안다", () -> ClientState.kit.worn.size() == 1 && ClientState.kit.bag.size() == 4);
		server.runOnServer(s -> {
			Loadout l = Armory.of(me(s));
			l.shards = 500;
			Armory.act(me(s), Armory.UPGRADE, l.worn.values().iterator().next().id());
			Armory.act(me(s), Armory.SALVAGE, l.bag.getFirst().id());
			Armory.act(me(s), Armory.EQUIP, 123456);     // 없는 장비는 무시된다
		});
		ctx.waitTicks(3);
		Shots.check(ctx, "강화와 분해", () -> ClientState.kit.bag.size() == 3 && ClientState.kit.worn.values().iterator().next().plus() == 1);

		screen(ctx, game);
		wear(game, Slot.VEST, Unique.BREAKER);
		server.runOnServer(s -> me(s).setHealth(5));
		Mobs.until(ctx, game, "누전차단기: 위험하면 결계가 켜진다", 5, p -> Combat.fighter(p).ward > 0);
		server.runCommand("kill @p");
		ctx.waitTicks(5);
		ctx.runOnClient(mc -> mc.player.respawn());
		ctx.waitTicks(20);
		Mobs.until(ctx, game, "죽어도 장비와 무기가 남는다", 40, p -> p.isAlive() && Armory.of(p).worn.size() >= 1 && Armory.of(p).bag.size() == 3 && !p.getInventory().getItem(0).isEmpty());
		server.runOnServer(s -> LootDrop.toss(s.overworld(), new Vec3(0, 65, 0.5), Vec3.ZERO, me(s), Loot.roll(700, Slot.CORE, 1, Grade.EPIC, new Random(7))));
		ctx.waitTicks(3);
		saved = server.computeOnServer(s -> text(me(s)));
	}

	static void click(ClientGameTestContext ctx, String name) {
		ctx.waitTicks(3);       // 촬영하면서 바꾼 창 크기가 화면에 반영되도록
		double[] at = ctx.computeOnClient(mc -> mc.gui.screen() instanceof kr.rift.client.hud.GearScreen g ? g.locate(name) : mc.gui.screen() instanceof kr.rift.client.hud.MessengerScreen m ? m.locate(name) : mc.gui.screen() instanceof kr.rift.client.hud.ShopScreen o ? o.locate(name) : mc.gui.screen() instanceof kr.rift.client.hud.OutcomeScreen r ? r.locate(name) : mc.gui.screen() instanceof kr.rift.client.hud.FallenScreen f ? f.locate(name) : null);
		if (at == null) {
			throw new AssertionError("단추가 없다: " + name);
		}
		ctx.getInput().setCursorPos(at[0], at[1]);
		ctx.waitTicks(2);
		ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(4);
	}

	/** 장비 화면을 마우스로만 다뤄 본다. 끝나면 원래 장비로 되돌린다. */
	private static void screen(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var keep = server.computeOnServer(s -> new Loadout(List.copyOf(Armory.of(me(s)).worn.values()), List.copyOf(Armory.of(me(s)).bag), Armory.of(me(s)).shards, 1, 0, Armory.of(me(s)).nextId));
		server.runOnServer(s -> {
			Loadout l = Armory.of(me(s));
			l.worn.clear();
			l.bag.clear();
			l.shards = 1420;
			Random r = new Random(5);
			for (int i = 0; i < 5; i++) {
				Slot slot = Slot.values()[i];
				l.worn.put(slot, Loot.roll(800 + i, slot, 3, Grade.values()[new int[] {3, 2, 1, 3, 4}[i]], r).with(i + 1, false));
			}
			for (int i = 0; i < 27; i++) {
				l.bag.add(Loot.roll(900 + i, Slot.values()[r.nextInt(6)], 3 + r.nextInt(2), Grade.values()[Math.min(4, (int) Math.abs(r.nextGaussian() * 2))], r));
			}
			l.bag.add(Loot.roll(990, Slot.RIFLE, 4, Grade.LEGEND, r).with(6, false));
			Armory.refresh(me(s));
		});
		ctx.waitTicks(3);
		ctx.getInput().pressKey(InputConstants.KEY_I);
		ctx.waitTicks(4);
		Shots.check(ctx, "I 로 장비 화면이 열린다", () -> net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof kr.rift.client.hud.GearScreen);
		click(ctx, "bag.990");
		Shots.snapNow(ctx, "gear_compare");
		click(ctx, "lock");
		Mobs.until(ctx, game, "잠금", 5, p -> Armory.of(p).bag.stream().anyMatch(g -> g.id() == 990 && g.locked()));
		Shots.check(ctx, "잠그면 분해 단추가 꺼진다", () -> ((kr.rift.client.hud.GearScreen) net.minecraft.client.Minecraft.getInstance().gui.screen()).locate("salvage") == null);
		click(ctx, "upgrade");
		Mobs.until(ctx, game, "강화하면 파편이 준다", 5, p -> Armory.of(p).shards < 1420 && Armory.of(p).bag.stream().anyMatch(g -> g.id() == 990 && g.plus() == 7));
		click(ctx, "equip");
		Mobs.until(ctx, game, "장착", 5, p -> Armory.of(p).worn.get(Slot.RIFLE).id() == 990);
		Shots.snapNow(ctx, "gear_worn");
		int old = server.computeOnServer(s -> Armory.of(me(s)).bag.stream().filter(g -> g.id() == 800).findFirst().orElseThrow().id());
		click(ctx, "bag." + old);
		click(ctx, "salvage");
		Mobs.until(ctx, game, "한 번 누르면 묻기만 한다", 1, p -> Armory.of(p).bag.size() == 28);
		click(ctx, "salvage");
		Mobs.until(ctx, game, "두 번 누르면 분해", 5, p -> Armory.of(p).bag.size() == 27);
		int junk = server.computeOnServer(s -> Armory.of(me(s)).junk().size());
		click(ctx, "clear");
		Shots.snapNow(ctx, "gear_clear");
		click(ctx, "clear");
		Mobs.until(ctx, game, "일반·고급 한꺼번에 분해 " + junk, 5, p -> junk > 0 && Armory.of(p).bag.size() == 27 - junk);
		click(ctx, "filter.CORE");
		Shots.snapNow(ctx, "gear_filter");
		click(ctx, "filter.ALL");
		server.runOnServer(s -> {
			Loadout l = Armory.of(me(s));
			l.worn.clear();
			l.bag.clear();
			Armory.refresh(me(s));
		});
		ctx.waitTicks(4);
		Shots.snapNow(ctx, "gear_empty");
		ctx.getInput().pressKey(InputConstants.KEY_I);
		ctx.waitTicks(2);
		Shots.check(ctx, "I 로 닫힌다", () -> net.minecraft.client.Minecraft.getInstance().gui.screen() == null);
		server.runOnServer(s -> {
			Loadout l = Armory.of(me(s));
			keep.worn.values().forEach(g -> l.worn.put(g.slot(), g));
			l.bag.addAll(keep.bag);
			l.shards = keep.shards;
			Armory.refresh(me(s));
		});
	}

	private static String saved;

	private static String text(ServerPlayer p) {
		Loadout l = Armory.of(p);
		return l.worn + " " + l.bag + " " + l.shards + " " + l.stage + " " + l.dry + " " + l.nextId;
	}

	/** 월드를 닫았다 다시 연 뒤. */
	static void reopened(ClientGameTestContext ctx, TestSingleplayerContext game) {
		Mobs.until(ctx, game, "다시 접속해도 장비가 그대로다", 40, p -> text(p).startsWith(saved.substring(0, saved.indexOf("] "))) && Armory.of(p).bag.size() == 4 && Armory.of(p).bag.stream().anyMatch(g -> g.slot() == Slot.CORE && g.grade() == Grade.EPIC) && Combat.fighter(p).stats.has(Unique.BREAKER));
		ctx.waitTicks(5);
		Shots.check(ctx, "화면에도 돌아왔다", () -> ClientState.kit.bag.size() == 4);
	}

	/** 드론과 건틀릿, 나머지 고유 효과. */
	static void arms(ClientGameTestContext ctx, TestSingleplayerContext game) {
		var server = game.getServer();
		var in = ctx.getInput();
		server.runCommand("gamemode adventure @a");
		server.runCommand("execute as @p at @s run rift train");
		ctx.waitTicks(10);
		in.pressKey(InputConstants.KEY_3);
		ctx.waitTicks(6);
		Shots.aim(ctx, 1);
		wear(game, Slot.DRONE, Unique.MAGPIE);
		in.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		Mobs.until(ctx, game, "드론이 뜬다", 10, p -> !p.level().getEntitiesOfClass(Drone.class, p.getBoundingBox().inflate(8)).isEmpty());
		ctx.waitTicks(9);
		Shots.snapNow(ctx, "arms_drone_far");
		Mobs.until(ctx, game, "까치집: 드론이 두 표적을 함께 쏜다", 60, p -> targets(p).stream().filter(t -> t.getHealth() < t.getMaxHealth()).count() >= 2);
		Shots.snapNow(ctx, "arms_drone");
		Mobs.until(ctx, game, "드론만으로 표적을 쓰러뜨린다", 200, p -> targets(p).size() <= 1);
		server.runOnServer(s -> me(s).level().getEntitiesOfClass(Drone.class, me(s).getBoundingBox().inflate(16)).forEach(net.minecraft.world.entity.Entity::discard));

		server.runCommand("tp @p 18 65 0.5 90 0");
		server.runCommand("execute as @p at @s run rift train");
		wear(game, Slot.BLADE, Unique.AFTERSHOCK);
		in.pressKey(InputConstants.KEY_2);
		ctx.waitTicks(8);
		server.runOnServer(s -> targets(me(s)).getFirst().snapTo(16, 65, 0.5));
		ctx.waitTicks(3);
		in.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		Mobs.until(ctx, game, "블레이드가 닿는다", 10, p -> near(p).getHealth() < near(p).getMaxHealth());
		float once = server.computeOnServer(s -> near(me(s)).getHealth());
		Mobs.until(ctx, game, "여진: 잠시 뒤 한 번 더", 14, p -> near(p).getHealth() < once);

		server.runCommand("execute as @p at @s run rift spawn hound 3");
		ctx.waitTicks(2);
		server.runOnServer(s -> {
			List<RiftMob> m = Mobs.mobs(me(s));
			for (int i = 0; i < m.size(); i++) {
				m.get(i).setNoAi(false);
				m.get(i).snapTo(9, 65, -3 + i * 3.5, 270, 0);
			}
		});
		in.pressKey(InputConstants.KEY_4);
		ctx.waitTicks(3);
		ctx.runOnClient(mc -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, new Vec3(9, 65.8, 0.5)));
		double wide = server.computeOnServer(s -> spread(me(s)));
		in.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "arms_pull");
		Mobs.until(ctx, game, "건틀릿이 끌어모은다", 12, p -> spread(p) < wide * 0.75);
		Mobs.until(ctx, game, "끌려온 적이 다친다", 1, p -> Mobs.mobs(p).stream().allMatch(m -> m.getHealth() < m.getMaxHealth()));
		ctx.waitTicks(4);
		server.runOnServer(s -> Combat.fighter(me(s)).cooldown[kr.rift.combat.Skill.WARD.ordinal()] = 0);
		in.pressKey(InputConstants.KEY_E);
		Mobs.until(ctx, game, "결계를 켜면 왼손에 방패가 펴진다", 6, p -> !p.getOffhandItem().isEmpty());
		ctx.waitTicks(9);
		Shots.snapNow(ctx, "arms_ward");
		server.runOnServer(s -> {
			Combat.fighter(me(s)).guard = 5;
			Combat.parry(me(s), Mobs.mobs(me(s)).getFirst());
		});
		ctx.waitTicks(2);
		Shots.snapNow(ctx, "arms_parry");
		Mobs.until(ctx, game, "결계가 꺼지면 방패를 접는다", 160, p -> p.getOffhandItem().isEmpty());
		Shots.check(ctx, "소리가 났다", () -> kr.rift.client.fx.Sounds.PLAYED.keySet().containsAll(List.of("drone", "blade", "pull", "ward", "parry")));
		wear(game, Slot.VEST, Unique.BARBED);
		server.runOnServer(s -> Combat.fighter(me(s)).ward = 60);
		float before = server.computeOnServer(s -> Mobs.mobs(me(s)).getFirst().getHealth());
		server.runOnServer(s -> Combat.struck(me(s), Mobs.mobs(me(s)).getFirst()));
		Mobs.until(ctx, game, "철조망: 때린 적이 다친다", 1, p -> Mobs.mobs(p).isEmpty() || Mobs.mobs(p).getFirst().getHealth() < before);
		server.runOnServer(s -> Mobs.mobs(me(s)).forEach(net.minecraft.world.entity.Entity::discard));
		// 다음 시험이 결계를 바로 쓸 수 있게 비운다
		server.runOnServer(s -> Combat.fighter(me(s)).ready(kr.rift.combat.Skill.values()));
	}

	private static double spread(ServerPlayer p) {
		List<RiftMob> m = Mobs.mobs(p);
		return m.stream().mapToDouble(RiftMob::getZ).max().orElse(0) - m.stream().mapToDouble(RiftMob::getZ).min().orElse(0);
	}

	private static List<LootDrop> drops(ServerPlayer p) {
		return p.level().getEntitiesOfClass(LootDrop.class, p.getBoundingBox().inflate(40));
	}

	private static List<TrainingTarget> targets(ServerPlayer p) {
		return p.level().getEntitiesOfClass(TrainingTarget.class, p.getBoundingBox().inflate(30), LivingEntity::isAlive);
	}

	private static TrainingTarget near(ServerPlayer p) {
		return new ArrayList<>(targets(p)).stream().min(java.util.Comparator.comparingDouble(t -> t.distanceTo(p))).orElseThrow();
	}
}
