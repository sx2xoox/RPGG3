package kr.rift.week;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

/** 한 사람에게 보내는 이번 주 화면. rank 는 1 부터이고, 순위표는 앞의 몇 쪽만 담는다. */
public record Sheet(long week, long left, int rank, int people, Board.Row mine, List<Line> lines) {
	public static final Sheet EMPTY = new Sheet(0, 0, 0, 0, Board.Row.fresh(""), List.of());

	public record Line(String id, String name, int score, int best) {
		static final Codec<Line> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("id").forGetter(Line::id), Codec.STRING.fieldOf("name").forGetter(Line::name),
			Codec.INT.fieldOf("score").forGetter(Line::score), Codec.INT.fieldOf("best").forGetter(Line::best)).apply(i, Line::new));
	}

	public static final Codec<Sheet> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.fieldOf("week").forGetter(Sheet::week), Codec.LONG.fieldOf("left").forGetter(Sheet::left), Codec.INT.fieldOf("rank").forGetter(Sheet::rank),
		Codec.INT.fieldOf("people").forGetter(Sheet::people), Board.Row.CODEC.fieldOf("mine").forGetter(Sheet::mine), Line.CODEC.listOf().fieldOf("lines").forGetter(Sheet::lines)).apply(i, Sheet::new));
}
