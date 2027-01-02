package kr.rift.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import kr.rift.Rift;
import kr.rift.combat.Combat;
import kr.rift.craft.Workshop;
import kr.rift.grow.Perk;
import kr.rift.grow.Training;
import kr.rift.mob.RiftMob;
import kr.rift.net.Packets;
import kr.rift.run.Find;
import kr.rift.run.Raid;
import kr.rift.shop.Market;
import kr.rift.shop.Shop;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** 장비의 서버 쪽 처리: 저장, 끼고 빼기, 전리품 나누기. */
public final class Armory {
	public static final int EQUIP = 0, SALVAGE = 1, LOCK = 2, UPGRADE = 3, CLEAR = 4;
	private static final double SHARE = 48;

	public static final Codec<Loadout> LOADOUT = RecordCodecBuilder.create(i -> i.group(
		Gear.CODEC.listOf().fieldOf("worn").forGetter(l -> List.copyOf(l.worn.values())),
		Gear.CODEC.listOf().fieldOf("bag").forGetter(l -> List.copyOf(l.bag)),
		Codec.INT.fieldOf("shards").forGetter(l -> l.shards),
		Codec.INT.fieldOf("stage").forGetter(l -> l.stage),
		Codec.INT.fieldOf("dry").forGetter(l -> l.dry),
		Codec.INT.fieldOf("next_id").forGetter(l -> l.nextId)).apply(i, Loadout::new));
	static final AttachmentType<Loadout> KIT = AttachmentRegistry.create(Rift.id("loadout"), b -> b.persistent(LOADOUT).copyOnDeath().initializer(Loadout::new));

	public static void register() {
		LootDrop.register();
		ServerPlayNetworking.registerGlobalReceiver(Packets.GearAct.TYPE, (p, ctx) -> act(ctx.player(), p.op(), p.id()));
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> refresh(h.player));
		ServerPlayerEvents.LEAVE.register(p -> {
			// 아직 못 주운 전리품은 가방에 넣고 나간다
			for (ServerLevel level : p.level().getServer().getAllLevels()) {
				level.getEntities(LootDrop.TYPE, d -> d.isFor(p)).forEach(d -> d.pocket(p));
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
			refresh(now);
			now.setHealth(now.getMaxHealth());
			Combat.armIfEmpty(now);
		});
	}

	public static Loadout of(ServerPlayer p) {
		return p.getAttachedOrCreate(KIT);
	}

	public static void act(ServerPlayer p, int op, int id) {
		Loadout l = of(p);
		if (op == SALVAGE) {
			l.bag.stream().filter(g -> g.id() == id && !g.locked()).findFirst().ifPresent(g -> Workshop.learn(p, g.unique()));
		}
		boolean ok = switch (op) {
			case EQUIP -> l.equip(id);
			case SALVAGE -> l.salvage(id);
			case LOCK -> l.lock(id);
			case UPGRADE -> l.upgrade(id);
			case CLEAR -> l.clear() > 0;
			default -> false;
		};
		if (ok) {
			refresh(p);
		}
	}

	/** 바뀐 장비를 전투 수치와 화면에 반영한다. */
	public static void refresh(ServerPlayer p) {
		Loadout l = of(p);
		p.setAttached(KIT, l);
		Stats s = l.stats(Training.of(p));
		Combat.fighter(p).equip(s);
		Combat.hold(p, s);
		p.getAttribute(Attributes.MAX_HEALTH).addOrUpdateTransientModifier(new AttributeModifier(Rift.id("gear"), s.health() / Combat.HP_SCALE, AttributeModifier.Operation.ADD_VALUE));
		p.getAttribute(Attributes.MOVEMENT_SPEED).addOrUpdateTransientModifier(new AttributeModifier(Rift.id("legs"), s.value(Perk.LEGS) / 100, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		// 물 위의 제트스키나 난간 너머의 사람에게도 손이 닿게 한다
		p.getAttribute(Attributes.ENTITY_INTERACTION_RANGE).addOrUpdateTransientModifier(new AttributeModifier(Rift.id("reach"), 1.5, AttributeModifier.Operation.ADD_VALUE));
		p.setHealth(Math.min(p.getHealth(), p.getMaxHealth()));
		Training.sync(p);
		if (ServerPlayNetworking.canSend(p, Packets.Kit.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Kit(Packets.still(LOADOUT, l)));
		}
		kr.rift.codex.Codex.see(p, l);
	}

	/** 몬스터가 쓰러지면 근처에서 함께 싸운 모두에게 각자의 몫을 준다. */
	public static void loot(RiftMob m) {
		ServerLevel level = (ServerLevel) m.level();
		String name = BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath();
		for (ServerPlayer p : level.getPlayers(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceTo(m) < (m instanceof kr.rift.mob.Titan ? SHARE * 2.4 : SHARE) && Raid.carrying(p) == Raid.below(m))) {
			Loadout l = of(p);
			l.shards += Math.round(Loot.shards(name, m.stage) * l.stats(Training.of(p)).perk(Perk.SORTING));
			List<Gear> got = Loot.drop(l, name, m.stage, new java.util.Random(p.getRandom().nextLong()));
			for (int i = 0; i < got.size(); i++) {
				LootDrop.toss(level, m, p, got.get(i), i, got.size());
			}
			refresh(p);
			Shop.pay(p, Market.bounty(name, m.stage));
			Training.gain(p, Market.bounty(name, m.stage) / 400);
			Workshop.drop(p, name);
			kr.rift.codex.Codex.note(p, "kill." + name);
			if (m instanceof kr.rift.mob.Elite) {
				kr.rift.codex.Codex.note(p, "hunt");
			}
		}
	}

	/** 바닥에서 주웠다. 폐역 안에서는 나올 때까지 전리품으로 들고 있는다. */
	static void pick(ServerPlayer p, Gear g) {
		if (Raid.carrying(p)) {
			Raid.found(p, Find.of(g));
		} else {
			take(p, g);
		}
	}

	/** 장비를 가방에 넣고 알린다. */
	public static void take(ServerPlayer p, Gear g) {
		Loadout l = of(p);
		Gear lost = l.add(g);
		refresh(p);
		if (ServerPlayNetworking.canSend(p, Packets.Got.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Got(g, lost == null ? "" : lost.name()));
		}
	}

	private Armory() {
	}
}
