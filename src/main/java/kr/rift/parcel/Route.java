package kr.rift.parcel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** 한 사람의 배달: 받을 수 있는 주문, 지금 나르는 것, 지난 기록. */
public final class Route {
	public static final int KEEP = 12;
	/** 시간이 지난 뒤 이만큼 더 늦으면 주문이 취소된다(초). */
	public static final int GRACE = 60;

	public record Past(Order order, int won, int cond, long when) {
		static final Codec<Past> CODEC = RecordCodecBuilder.create(i -> i.group(Order.CODEC.fieldOf("order").forGetter(Past::order), Codec.INT.fieldOf("won").forGetter(Past::won),
			Codec.INT.fieldOf("cond").forGetter(Past::cond), Codec.LONG.fieldOf("when").forGetter(Past::when)).apply(i, Past::new));
		static final StreamCodec<RegistryFriendlyByteBuf, Past> STREAM = StreamCodec.composite(Order.STREAM, Past::order, ByteBufCodecs.VAR_INT, Past::won, ByteBufCodecs.VAR_INT, Past::cond, ByteBufCodecs.VAR_LONG, Past::when, Past::new);

		public boolean ok() {
			return won > 0;
		}
	}

	public static final Codec<Route> CODEC = RecordCodecBuilder.create(i -> i.group(Order.CODEC.listOf().fieldOf("board").forGetter(r -> r.board), Order.CODEC.optionalFieldOf("now").forGetter(r -> Optional.ofNullable(r.now)),
		Codec.BOOL.fieldOf("loaded").forGetter(r -> r.loaded), Codec.INT.fieldOf("left").forGetter(r -> r.left), Codec.INT.fieldOf("cond").forGetter(r -> r.cond), Codec.BOOL.fieldOf("met").forGetter(r -> r.met),
		Past.CODEC.listOf().fieldOf("past").forGetter(r -> r.past), Codec.INT.fieldOf("done").forGetter(r -> r.done), Codec.LONG.fieldOf("earned").forGetter(r -> r.earned), Codec.LONG.fieldOf("made").forGetter(r -> r.made))
		.apply(i, (b, n, l, t, c, m, p, d, e, w) -> new Route(b, n.orElse(null), l, t, c, m, p, d, e, w)));
	public static final StreamCodec<RegistryFriendlyByteBuf, Route> STREAM = StreamCodec.of((b, r) -> {
		Order.STREAM.apply(ByteBufCodecs.list()).encode(b, r.board);
		b.writeBoolean(r.now != null);
		if (r.now != null) {
			Order.STREAM.encode(b, r.now);
		}
		b.writeBoolean(r.loaded);
		b.writeVarInt(r.left + GRACE * 20);
		b.writeVarInt(r.cond);
		Past.STREAM.apply(ByteBufCodecs.list()).encode(b, r.past);
		b.writeVarInt(r.done);
		b.writeVarLong(r.earned);
	}, b -> new Route(Order.STREAM.apply(ByteBufCodecs.list()).decode(b), b.readBoolean() ? Order.STREAM.decode(b) : null, b.readBoolean(), b.readVarInt() - GRACE * 20, b.readVarInt(), false, Past.STREAM.apply(ByteBufCodecs.list()).decode(b), b.readVarInt(), b.readVarLong(), 0));

	public final List<Order> board = new ArrayList<>();
	public Order now;
	/** 짐을 실었는가. 싣기 전에는 시간이 가지 않는다. */
	public boolean loaded;
	/** 남은 틱. 0 보다 작으면 늦은 만큼이다. */
	public int left;
	/** 짐의 상태 0~100. */
	public int cond = 100;
	/** 마력이 새는 짐이 이미 침식체를 불러냈는가. */
	boolean met;
	public final List<Past> past = new ArrayList<>();
	public int done;
	public long earned;
	/** 주문판을 새로 만든 때. */
	long made;

	public Route() {
	}

	private Route(List<Order> board, Order now, boolean loaded, int left, int cond, boolean met, List<Past> past, int done, long earned, long made) {
		this.board.addAll(board);
		this.now = now;
		this.loaded = loaded;
		this.left = left;
		this.cond = cond;
		this.met = met;
		this.past.addAll(past);
		this.done = done;
		this.earned = earned;
		this.made = made;
	}

	public Order.Stop goal() {
		return now == null ? null : loaded ? now.to() : now.from();
	}

	public int late() {
		return left >= 0 ? 0 : (-left + 19) / 20;
	}

	void take(int i) {
		now = board.remove(i);
		loaded = false;
		left = now.seconds() * 20;
		cond = 100;
		met = false;
	}

	/** 끝난 일을 적는다. 못 끝냈으면 won 은 0. */
	void end(int won, long when) {
		past.addFirst(new Past(now, won, cond, when));
		while (past.size() > KEEP) {
			past.removeLast();
		}
		if (won > 0) {
			done++;
			earned += won;
		}
		now = null;
		loaded = false;
	}
}
