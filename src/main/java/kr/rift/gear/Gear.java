package kr.rift.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** 장비 한 점. roll 은 0~1 로, 같은 단계와 등급 안에서의 품질이다. unique 는 전설에만 있고 아니면 null. arm 은 총과 근접 무기에만 있다. */
public record Gear(int id, Slot slot, Arm arm, int level, Grade grade, float roll, List<Line> lines, Unique unique, int plus, boolean locked) {
	public static final float GROWTH = 1.1F;
	public static final int MAX_PLUS = 10;

	public Gear {
		if (arm == null) {
			arm = Arm.basic(slot);
		}
	}

	/** 종류를 적지 않으면 지급품과 같은 것이다. */
	public Gear(int id, Slot slot, int level, Grade grade, float roll, List<Line> lines, Unique unique, int plus, boolean locked) {
		this(id, slot, null, level, grade, roll, lines, unique, plus, locked);
	}

	public record Line(Affix affix, int value) {
	}

	private static final Codec<Line> LINE = RecordCodecBuilder.create(i -> i.group(
		named(Affix.values()).fieldOf("affix").forGetter(Line::affix),
		Codec.INT.fieldOf("value").forGetter(Line::value)).apply(i, Line::new));
	public static final Codec<Gear> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(Gear::id),
		named(Slot.values()).fieldOf("slot").forGetter(Gear::slot),
		Codec.STRING.optionalFieldOf("gun").forGetter(g -> g.arm == Arm.basic(g.slot) ? Optional.empty() : Optional.of(g.arm.name())),
		Codec.INT.fieldOf("level").forGetter(Gear::level),
		named(Grade.values()).fieldOf("grade").forGetter(Gear::grade),
		Codec.FLOAT.fieldOf("roll").forGetter(Gear::roll),
		LINE.listOf().fieldOf("lines").forGetter(Gear::lines),
		named(Unique.values()).optionalFieldOf("unique").forGetter(g -> Optional.ofNullable(g.unique())),
		Codec.INT.optionalFieldOf("plus", 0).forGetter(Gear::plus),
		Codec.BOOL.optionalFieldOf("locked", false).forGetter(Gear::locked)).apply(i, (id, slot, gun, level, grade, roll, lines, unique, plus, locked) -> new Gear(id, slot, gun.map(n -> Arm.named(slot, n)).orElse(null), level, grade, roll, lines, unique.orElse(null), plus, locked)));

	/** 이름으로 저장해, 나중에 순서가 바뀌거나 새로 끼워 넣어도 옛 저장이 깨지지 않게 한다. */
	private static <E extends Enum<E>> Codec<E> named(E[] all) {
		return Codec.STRING.comapFlatMap(n -> Arrays.stream(all).filter(e -> e.name().equals(n)).findFirst()
			.map(com.mojang.serialization.DataResult::success).orElseGet(() -> com.mojang.serialization.DataResult.error(() -> "모르는 이름 " + n)), Enum::name);
	}

	/** 주 수치. 단계마다 10%, 강화마다 3% 오른다. */
	public float main() {
		return base() * growth(level) * grade.power * (0.94F + 0.12F * roll) * (1 + 0.03F * plus);
	}

	/** 같은 종류의 지급품이 내는 수치. */
	public float base() {
		return arm == null ? slot.base : slot.base * arm.power();
	}

	public String ko() {
		return arm == null ? slot.ko : arm.ko();
	}

	/** 그림 파일의 이름. */
	public String art() {
		return (arm == null ? slot.name() : arm.name()).toLowerCase(java.util.Locale.ROOT);
	}

	public static float growth(int level) {
		return (float) Math.pow(GROWTH, level - 1);
	}

	/** 견주기 위한 점수. 옵션 하나를 주 수치 4~8% 로 친다. */
	public float score() {
		float k = 1;
		for (Line l : lines) {
			k += 0.04F + 0.04F * (l.value - l.affix.lo) / (l.affix.hi - l.affix.lo);
		}
		return main() / base() * (unique != null ? k + 0.12F : k);
	}

	public String name() {
		return unique != null ? unique.ko : lines.isEmpty() ? ko() : lines.getFirst().affix.prefix + " " + ko();
	}

	public int salvage() {
		int spent = 0;
		for (int i = 0; i < plus; i++) {
			spent += cost(i);
		}
		return grade.shards * (4 + level) / 5 + spent / 2;
	}

	/** 다음 강화에 드는 파편. */
	public int upgradeCost() {
		return cost(plus);
	}

	private int cost(int at) {
		return (4 + grade.shards / 2) * (at + 1) * (4 + level) / 5;
	}

	/** 다른 사람에게 넘어간 장비. 번호는 사람마다 따로 매긴다. */
	public Gear as(int id) {
		return new Gear(id, slot, arm, level, grade, roll, lines, unique, plus, false);
	}

	public Gear with(int plus, boolean locked) {
		return new Gear(id, slot, arm, level, grade, roll, lines, unique, plus, locked);
	}
}
