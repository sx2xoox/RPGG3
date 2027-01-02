package kr.rift.item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import kr.rift.Rift;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class RiftItems {
	/** 앞의 넷은 무기 칸 순서와 같다. 뒤의 넷은 첫 칸에 소총, 둘째 칸에 블레이드 대신 드는 것이다. */
	public static final List<String> WEAPONS = List.of("mana_rifle", "mana_blade", "tactical_drone", "gravity_gauntlet", "ward_shield", "rail_sniper", "pulse_launcher", "grav_hammer", "arc_halberd");
	private static final Map<String, Item> ALL = new LinkedHashMap<>();

	public static Item get(String name) {
		return ALL.get(name);
	}

	public static void register() {
		for (String n : WEAPONS) {
			add(n, new Item.Properties().stacksTo(1));
		}
		add("mana_rod", Rod::new, new Item.Properties().stacksTo(1));
		add("training_target", new Item.Properties());
	}

	/** 휠 때 모양만 바뀐다. 손을 내렸다 올리지 않는다. */
	private static final class Rod extends Item {
		Rod(Properties p) {
			super(p);
		}

		@Override
		public boolean allowComponentsUpdateAnimation(Player p, InteractionHand hand, ItemStack before, ItemStack after) {
			return false;
		}
	}

	private static void add(String name, Item.Properties p) {
		add(name, Item::new, p);
	}

	private static void add(String name, Function<Item.Properties, Item> f, Item.Properties p) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Rift.id(name));
		ALL.put(name, Registry.register(BuiltInRegistries.ITEM, key, f.apply(p.setId(key))));
	}

	private RiftItems() {
	}
}
