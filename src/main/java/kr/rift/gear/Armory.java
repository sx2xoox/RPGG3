package kr.rift.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import kr.rift.Rift;
import kr.rift.combat.Combat;
import kr.rift.mob.RiftMob;
import kr.rift.net.Packets;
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

	private static final Codec<Gear.Line> LINE = RecordCodecBuilder.create(i -> i.group(
		named(Affix.values()).fieldOf("affix").forGetter(Gear.Line::affix),
		Codec.INT.fieldOf("value").forGetter(Gear.Line::value)).apply(i, Gear.Line::new));
	public static final Codec<Gear> GEAR = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(Gear::id),
		named(Slot.values()).fieldOf("slot").forGetter(Gear::slot),
		Codec.INT.fieldOf("level").forGetter(Gear::level),
		named(Grade.values()).fieldOf("grade").forGetter(Gear::grade),
		Codec.FLOAT.fieldOf("roll").forGetter(Gear::roll),
		LINE.listOf().fieldOf("lines").forGetter(Gear::lines),
		named(Unique.values()).optionalFieldOf("unique").forGetter(g -> Optional.ofNullable(g.unique())),
		Codec.INT.optionalFieldOf("plus", 0).forGetter(Gear::plus),
		Codec.BOOL.optionalFieldOf("locked", false).forGetter(Gear::locked)).apply(i, (id, slot, level, grade, roll, lines, unique, plus, locked) -> new Gear(id, slot, level, grade, roll, lines, unique.orElse(null), plus, locked)));
	public static final Codec<Loadout> LOADOUT = RecordCodecBuilder.create(i -> i.group(
		GEAR.listOf().fieldOf("worn").forGetter(l -> List.copyOf(l.worn.values())),
		GEAR.listOf().fieldOf("bag").forGetter(l -> List.copyOf(l.bag)),
		Codec.INT.fieldOf("shards").forGetter(l -> l.shards),
		Codec.INT.fieldOf("stage").forGetter(l -> l.stage),
		Codec.INT.fieldOf("dry").forGetter(l -> l.dry),
		Codec.INT.fieldOf("next_id").forGetter(l -> l.nextId)).apply(i, Loadout::new));
	static final AttachmentType<Loadout> KIT = AttachmentRegistry.create(Rift.id("loadout"), b -> b.persistent(LOADOUT).copyOnDeath().initializer(Loadout::new));

	/** 이름으로 저장해, 나중에 순서가 바뀌거나 새로 끼워 넣어도 옛 저장이 깨지지 않게 한다. */
	private static <E extends Enum<E>> Codec<E> named(E[] all) {
		return Codec.STRING.comapFlatMap(n -> Arrays.stream(all).filter(e -> e.name().equals(n)).findFirst()
			.map(com.mojang.serialization.DataResult::success).orElseGet(() -> com.mojang.serialization.DataResult.error(() -> "모르는 이름 " + n)), Enum::name);
	}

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
		Stats s = l.stats();
		Combat.fighter(p).stats = s;
		p.getAttribute(Attributes.MAX_HEALTH).addOrUpdateTransientModifier(new AttributeModifier(Rift.id("gear"), s.sum(Affix.HEALTH) / Combat.HP_SCALE, AttributeModifier.Operation.ADD_VALUE));
		p.setHealth(Math.min(p.getHealth(), p.getMaxHealth()));
		if (ServerPlayNetworking.canSend(p, Packets.Kit.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Kit(l));
		}
	}

	/** 몬스터가 쓰러지면 근처에서 함께 싸운 모두에게 각자의 몫을 준다. */
	public static void loot(RiftMob m) {
		ServerLevel level = (ServerLevel) m.level();
		String name = BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath();
		for (ServerPlayer p : level.getPlayers(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceTo(m) < SHARE)) {
			Loadout l = of(p);
			l.shards += Loot.shards(name, m.stage);
			List<Gear> got = Loot.drop(l, name, m.stage, new java.util.Random(p.getRandom().nextLong()));
			for (int i = 0; i < got.size(); i++) {
				LootDrop.toss(level, m, p, got.get(i), i, got.size());
			}
			refresh(p);
		}
	}

	/** 주운 장비를 가방에 넣고 알린다. */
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
