package kr.rift.item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import kr.rift.Rift;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public final class RiftItems {
	/** 무기 칸 순서와 같다. */
	public static final List<String> WEAPONS = List.of("mana_rifle", "mana_blade", "tactical_drone", "gravity_gauntlet", "ward_shield");
	private static final Map<String, Item> ALL = new LinkedHashMap<>();

	public static Item get(String name) {
		return ALL.get(name);
	}

	public static void register() {
		for (String n : WEAPONS) {
			add(n, new Item.Properties().stacksTo(1));
		}
		add("training_target", new Item.Properties());
	}

	private static void add(String name, Item.Properties p) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Rift.id(name));
		ALL.put(name, Registry.register(BuiltInRegistries.ITEM, key, new Item(p.setId(key))));
	}

	private RiftItems() {
	}
}
