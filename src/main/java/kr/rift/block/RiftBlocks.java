package kr.rift.block;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import kr.rift.Rift;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 에셋 빌드(tools/assets)가 내보낸 rift_blocks.json 을 읽어 등록한다. 모델과 충돌 형상의 출처가 하나로 유지된다. */
public final class RiftBlocks {
	private static final Map<String, Block> BY_NAME = new LinkedHashMap<>();
	public static BlockEntityType<PoleBlockEntity> POLE;
	public static BlockEntityType<MeshBlock.Entity> MESH;

	private RiftBlocks() {
	}

	public static Block get(String name) {
		Block b = BY_NAME.get(name);
		if (b == null) {
			throw new IllegalArgumentException("등록되지 않은 블록: " + name);
		}
		return b;
	}

	public static void register() {
		JsonObject root;
		try (var in = new InputStreamReader(RiftBlocks.class.getResourceAsStream("/rift_blocks.json"), StandardCharsets.UTF_8)) {
			root = JsonParser.parseReader(in).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		for (Map.Entry<String, JsonElement> e : root.entrySet()) {
			add(e.getKey(), e.getValue().getAsJsonObject());
		}
		POLE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Rift.id("pole"), FabricBlockEntityTypeBuilder.create(PoleBlockEntity::new, get("pole_cross")).build());
		MESH = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Rift.id("mesh"), FabricBlockEntityTypeBuilder.create(MeshBlock.Entity::new, BY_NAME.values().stream().filter(b -> b instanceof MeshBlock).toArray(Block[]::new)).build());
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Rift.id("main"), FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.rift.main"))
			.icon(() -> new ItemStack(get("vending_hi")))
			.displayItems((params, out) -> BY_NAME.values().forEach(out::accept))
			.build());
	}

	private static void add(String name, JsonObject d) {
		int light = d.get("light").getAsInt();
		BlockBehaviour.Properties p = BlockBehaviour.Properties.of().strength(2.0F, 6.0F);
		Function<BlockBehaviour.Properties, Block> factory = switch (d.get("kind").getAsString()) {
			case "cube" -> Block::new;
			case "low" -> {
				p.noOcclusion();
				yield q -> new LowBlock(q, d.get("height").getAsInt());
			}
			case "framed" -> {
				p.noOcclusion();
				yield q -> new FramedBlock(q, d.get("glass").getAsBoolean());
			}
			default -> {
				p.noOcclusion();
				VoxelShape shape = shape(d.getAsJsonArray("shape"));
				boolean solid = d.get("solid").getAsBoolean();
				if (d.has("mesh")) {
					yield q -> new MeshBlock(q, shape, solid, name);
				}
				if (d.has("door")) {
					p.dynamicShape();
					yield q -> new ScreenDoorBlock(q, shape);
				}
				if (d.has("belt")) {
					int belt = d.get("belt").getAsInt();
					yield q -> new EscalatorBlock(q, shape, belt);
				}
				yield name.equals("pole_cross") ? q -> new PoleBlock(q, shape, solid) : q -> new PropBlock(q, shape, solid);
			}
		};
		if (light > 0) {
			p.lightLevel(s -> s.hasProperty(FramedBlock.LIT) && !s.getValue(FramedBlock.LIT) ? 0 : light);
		}
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Rift.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(p.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Rift.id(name));
		BlockItem item = Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));
		item.registerBlocks(Item.BY_BLOCK, item);
		BY_NAME.put(name, block);
	}

	private static VoxelShape shape(JsonArray boxes) {
		VoxelShape s = Shapes.empty();
		for (JsonElement e : boxes) {
			JsonArray b = e.getAsJsonArray();
			double[] v = new double[6];
			for (int i = 0; i < 6; i++) {
				v[i] = Math.clamp(b.get(i).getAsDouble(), -16, 32) / 16;
			}
			s = Shapes.or(s, Shapes.box(v[0], v[1], v[2], v[3], v[4], v[5]));
		}
		return s;
	}
}
