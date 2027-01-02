package kr.rift.mob;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import kr.rift.Rift;
import kr.rift.combat.Combat;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

public final class RiftMobs {
	public static final Map<String, EntityType<? extends RiftMob>> ALL = new LinkedHashMap<>();
	/** 체력은 화면에 보이는 값. 월드에 저장하지 않아 서버를 껐다 켜도 떠도는 몬스터가 남지 않는다. */
	public static final EntityType<Hound> HOUND = make("hound", Hound::new, 1.3F, 1.5F, 1.25F);
	public static final EntityType<Sentinel> SENTINEL = make("sentinel", Sentinel::new, 1.1F, 2.7F, 1.6F);
	public static final EntityType<Bulwark> BULWARK = make("bulwark", Bulwark::new, 1.9F, 3.5F, 3.1F);
	public static final EntityType<Colossus> COLOSSUS = make("colossus", Colossus::new, 3.2F, 8.8F, 7.8F);
	public static final EntityType<Crawler> CRAWLER = make("crawler", Crawler::new, 1.9F, 1.5F, 1.1F);
	public static final EntityType<Dynamo> DYNAMO = make("dynamo", Dynamo::new, 2.2F, 4.4F, 2.4F);
	public static final EntityType<Dozer> DOZER = make("dozer", Dozer::new, 2.9F, 2.8F, 2F);
	public static final EntityType<LastTrain> LASTTRAIN = make("lasttrain", LastTrain::new, 3.6F, 9.4F, 8F);
	public static final EntityType<Wreck> WRECK = make("wreck", Wreck::new, 5.4F, 16F, 14F);
	public static final EntityType<Jelly> JELLY = make("jelly", Jelly::new, 1.2F, 2.5F, 1.6F);
	public static final EntityType<Titan> TITAN = make("titan", Titan::new, 9, 26, 22);
	public static final EntityType<Teller> TELLER = make("teller", Teller::new, 4.2F, 10.2F, 8.2F);
	public static final EntityType<Manager> MANAGER = make("manager", Manager::new, 3.2F, 8.6F, 7.2F);
	public static final EntityType<Archon> ARCHON = make("archon", Archon::new, 5.4F, 14.4F, 11);
	public static final EntityType<Alpha> ALPHA = make("hound_elite", Alpha::new, 2.9F, 4.4F, 3.6F);
	public static final EntityType<Lamppost> LAMPPOST = make("sentinel_elite", Lamppost::new, 2.4F, 10.6F, 7);
	public static final EntityType<Golem> GOLEM = make("bulwark_elite", Golem::new, 3.4F, 8.4F, 7.2F);
	public static final Set<String> NAMES = ALL.keySet();

	private static <T extends RiftMob> EntityType<T> make(String name, EntityType.EntityFactory<T> f, float w, float h, float eye) {
		EntityType<T> t = EntityType.Builder.of(f, MobCategory.MONSTER).noLootTable().noSave().sized(w, h).eyeHeight(eye).clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE, Rift.id(name)));
		ALL.put(name, t);
		return t;
	}

	public static void register() {
		ALL.forEach((n, t) -> Registry.register(BuiltInRegistries.ENTITY_TYPE, Rift.id(n), t));
		stats(HOUND, 320, 0.28, 1.1, 0.2);
		stats(SENTINEL, 260, 0.2, 0.6, 0.3);
		stats(BULWARK, 1300, 0.16, 1.1, 1);
		stats(COLOSSUS, 9000, 0.2, 2.1, 1);
		stats(CRAWLER, 640, 0.27, 1.1, 0.7);
		stats(DYNAMO, 560, 0.2, 0.6, 0.8);
		stats(DOZER, 1900, 0.17, 1.1, 1);
		stats(LASTTRAIN, 13000, 0.2, 2.1, 1);
		stats(WRECK, 16000, 0.22, 2.1, 1);
		stats(JELLY, 220, 0.2, 0.6, 0.3);
		stats(MANAGER, 14500, 0.21, 1.6, 1);
		stats(ARCHON, 24000, 0.2, 2.1, 1);
		stats(TELLER, 18500, 0.2, 1.6, 1);
		stats(ALPHA, 2900, 0.27, 1.6, 1);
		stats(LAMPPOST, 2500, 0, 0.6, 1);
		stats(GOLEM, 4300, 0.18, 1.6, 1);
		stats(TITAN, 11000, 0.2, 2.1, 1);
	}

	private static void stats(EntityType<? extends RiftMob> t, double hp, double speed, double step, double steady) {
		FabricDefaultAttributeRegistry.register(t, Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, hp / Combat.HP_SCALE).add(Attributes.MOVEMENT_SPEED, speed)
			.add(Attributes.STEP_HEIGHT, step).add(Attributes.KNOCKBACK_RESISTANCE, steady).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.SAFE_FALL_DISTANCE, 64));
	}

	public static RiftMob create(String name, Level level) {
		return switch (name) {
			case "hound" -> new Hound(HOUND, level);
			case "sentinel" -> new Sentinel(SENTINEL, level);
			case "bulwark" -> new Bulwark(BULWARK, level);
			case "colossus" -> new Colossus(COLOSSUS, level);
			case "crawler" -> new Crawler(CRAWLER, level);
			case "dynamo" -> new Dynamo(DYNAMO, level);
			case "dozer" -> new Dozer(DOZER, level);
			case "lasttrain" -> new LastTrain(LASTTRAIN, level);
			case "wreck" -> new Wreck(WRECK, level);
			case "jelly" -> new Jelly(JELLY, level);
			case "titan" -> new Titan(TITAN, level);
			case "manager" -> new Manager(MANAGER, level);
			case "archon" -> new Archon(ARCHON, level);
			case "teller" -> new Teller(TELLER, level);
			case "hound_elite" -> new Alpha(ALPHA, level);
			case "sentinel_elite" -> new Lamppost(LAMPPOST, level);
			case "bulwark_elite" -> new Golem(GOLEM, level);
			default -> throw new IllegalArgumentException(name);
		};
	}

	private RiftMobs() {
	}
}
