package kr.rift.run;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Optional;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.shop.Market;

/** 폐역에서 챙긴 것 하나. 물건이거나 장비이고, 나머지 하나는 null. */
public record Find(Relic relic, int level, Gear gear) {
	private static final Codec<Relic> RELIC = Codec.STRING.comapFlatMap(n -> Arrays.stream(Relic.values()).filter(r -> r.name().equals(n)).findFirst().map(DataResult::success).orElseGet(() -> DataResult.error(() -> "모르는 물건 " + n)), Relic::name);
	public static final Codec<Find> CODEC = RecordCodecBuilder.create(i -> i.group(
		RELIC.optionalFieldOf("relic").forGetter(f -> Optional.ofNullable(f.relic)),
		Codec.INT.optionalFieldOf("level", 1).forGetter(Find::level),
		Gear.CODEC.optionalFieldOf("gear").forGetter(f -> Optional.ofNullable(f.gear))).apply(i, (r, l, g) -> new Find(r.orElse(null), l, g.orElse(null))));

	public static Find of(Relic r, int level) {
		return new Find(r, level, null);
	}

	public static Find of(Gear g) {
		return new Find(null, g.level(), g);
	}

	public String name() {
		return gear != null ? gear.name() : relic.ko;
	}

	public Grade grade() {
		return gear != null ? gear.grade() : relic.grade;
	}

	public long value() {
		return gear != null ? Market.resale(gear) : Math.round(relic.value * (4 + level) / 5F / 1000) * 1000L;
	}
}
