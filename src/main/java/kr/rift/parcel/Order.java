package kr.rift.parcel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** 주문 하나: 무엇을 어디에서 어디로. 거리는 길을 따라 잰 값(m). */
public record Order(Cargo cargo, Stop from, Stop to) {
	/** 받고 내리는 자리. */
	public record Stop(String name, double x, double y, double z) {
		public static final Codec<Stop> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("name").forGetter(Stop::name), Codec.DOUBLE.fieldOf("x").forGetter(Stop::x),
			Codec.DOUBLE.fieldOf("y").forGetter(Stop::y), Codec.DOUBLE.fieldOf("z").forGetter(Stop::z)).apply(i, Stop::new));
		public static final StreamCodec<ByteBuf, Stop> STREAM = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Stop::name, ByteBufCodecs.DOUBLE, Stop::x, ByteBufCodecs.DOUBLE, Stop::y, ByteBufCodecs.DOUBLE, Stop::z, Stop::new);

		public double far(double px, double pz) {
			return Math.hypot(px - x, pz - z);
		}
	}

	public static final Codec<Order> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Cargo::valueOf, Cargo::name).fieldOf("cargo").forGetter(Order::cargo),
		Stop.CODEC.fieldOf("from").forGetter(Order::from), Stop.CODEC.fieldOf("to").forGetter(Order::to)).apply(i, Order::new));
	public static final StreamCodec<ByteBuf, Order> STREAM = StreamCodec.composite(ByteBufCodecs.VAR_INT.map(n -> Cargo.values()[n], Cargo::ordinal), Order::cargo, Stop.STREAM, Order::from, Stop.STREAM, Order::to, Order::new);

	/** 길은 바둑판이라 가로와 세로를 더한 만큼 달린다. */
	public int meters() {
		return (int) Math.round(Math.abs(from.x - to.x) + Math.abs(from.z - to.z));
	}

	/** 짐을 받은 뒤 주어지는 시간(초). */
	public int seconds() {
		float v = cargo.is(Cargo.Trait.URGENT) ? 13 : cargo.is(Cargo.Trait.HEAVY) ? 8 : 9.5F;
		return Math.round((25 + meters() / v) / 5) * 5;
	}

	public int won() {
		float k = 1;
		for (Cargo.Trait t : cargo.traits) {
			k *= t.pay;
		}
		return Math.round((7_000 + 18 * meters()) * k / 500) * 500;
	}

	/** 함께 받는 파편. */
	public int shards() {
		return 1 + meters() / 400 + (cargo.is(Cargo.Trait.MANA) ? 2 : 0);
	}

	/** 늦거나 상한 만큼 깎은 보수. late 는 시간을 넘긴 초. */
	public int paid(int cond, int late) {
		float k = 0.4F + 0.6F * cond / 100F;
		if (late > 0) {
			k *= Math.max(0.4F, 0.8F - late * 0.01F);
		}
		return Math.round(won() * k / 100) * 100;
	}
}
