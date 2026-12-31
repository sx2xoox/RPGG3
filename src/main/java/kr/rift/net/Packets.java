package kr.rift.net;

import java.util.List;
import kr.rift.Rift;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.quest.Journal;
import kr.rift.ride.Purse;
import kr.rift.run.Find;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public final class Packets {
	public static final int FIRE = 0, RELOAD = 1, SKILL = 2, RELEASE = 30;     // SKILL + 스킬 번호
	public static final int FX_SHOT = 0, FX_BLADE = 1, FX_SHOCK = 2, FX_BURST = 3, FX_WARD = 4, FX_DASH = 5,
		FX_AIM = 6, FX_RAY = 7, FX_SLAM = 8, FX_SPIKE = 9, FX_HIT = 10, FX_SHATTER = 11, FX_BOLT = 12, FX_DRONE = 13, FX_PULL = 14, FX_PARRY = 15, FX_WIRE = 16, FX_WIRE_END = 17, FX_RAM = 18, FX_USE = 19,
		/** 예고와 폐역 공격. MARK: from 둘레 (to 까지 거리)만큼 hits 틱 동안 차오른다. ROCK: hits 틱 동안 날아간다. LANE: 돌진할 길. */
		FX_MARK = 20, FX_ROCK = 21, FX_FLAME = 22, FX_LANE = 23, FX_NOVA = 24;

	/** 클라이언트 → 서버: 무엇을 하려는지만 보낸다. 판정은 전부 서버. */
	public record Act(int action) implements CustomPacketPayload {
		public static final Type<Act> TYPE = new Type<>(Rift.id("act"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = CustomPacketPayload.codec((p, b) -> b.writeByte(p.action), b -> new Act(b.readUnsignedByte()));

		@Override
		public Type<Act> type() {
			return TYPE;
		}
	}

	public record State(float mana, float overload, int mag, int reserve, int reload, int ward, int[] cooldown, int goal, int goalMax, int goalKind, int stage, int hold) implements CustomPacketPayload {
		public static final Type<State> TYPE = new Type<>(Rift.id("state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = CustomPacketPayload.codec((p, b) -> {
			b.writeFloat(p.mana).writeFloat(p.overload);
			b.writeVarInt(p.mag).writeVarInt(p.reserve).writeVarInt(p.reload).writeVarInt(p.ward).writeVarIntArray(p.cooldown).writeVarInt(p.goal).writeVarInt(p.goalMax).writeVarInt(p.goalKind).writeVarInt(p.stage).writeVarInt(p.hold);
		}, b -> new State(b.readFloat(), b.readFloat(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarIntArray(16), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()));

		@Override
		public Type<State> type() {
			return TYPE;
		}
	}

	/** 효과 한 건. hits: 0 빗나감, 1 명중, 2 약점, 3 막힘, 4 치명타, 음수 처치. 몬스터 효과에서는 반지름이나 단계로 쓴다. */
	public record Fx(int kind, int owner, Vec3 from, Vec3 to, int hits) implements CustomPacketPayload {
		public static final Type<Fx> TYPE = new Type<>(Rift.id("fx"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = CustomPacketPayload.codec((p, b) -> {
			b.writeByte(p.kind);
			b.writeVarInt(p.owner);
			Vec3.STREAM_CODEC.encode(b, p.from);
			Vec3.STREAM_CODEC.encode(b, p.to);
			b.writeByte(p.hits);
		}, b -> new Fx(b.readByte(), b.readVarInt(), Vec3.STREAM_CODEC.decode(b), Vec3.STREAM_CODEC.decode(b), b.readByte()));

		@Override
		public Type<Fx> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 장비를 끼거나 분해하거나 잠그거나 강화한다. */
	public record GearAct(int op, int id) implements CustomPacketPayload {
		public static final Type<GearAct> TYPE = new Type<>(Rift.id("gear"));
		public static final StreamCodec<RegistryFriendlyByteBuf, GearAct> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.op).writeVarInt(p.id), b -> new GearAct(b.readVarInt(), b.readVarInt()));

		@Override
		public Type<GearAct> type() {
			return TYPE;
		}
	}

	/** 장비 전체. 바뀔 때만 보낸다. */
	public record Kit(Loadout loadout) implements CustomPacketPayload {
		public static final Type<Kit> TYPE = new Type<>(Rift.id("kit"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Kit> CODEC = ByteBufCodecs.fromCodecWithRegistries(Armory.LOADOUT).map(Kit::new, Kit::loadout);

		@Override
		public Type<Kit> type() {
			return TYPE;
		}
	}

	/** 장비를 주웠다. lost 는 가방이 차서 파편이 된 장비 이름. */
	public record Got(Gear gear, String lost) implements CustomPacketPayload {
		public static final Type<Got> TYPE = new Type<>(Rift.id("got"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Got> CODEC = StreamCodec.composite(ByteBufCodecs.fromCodecWithRegistries(Gear.CODEC), Got::gear, ByteBufCodecs.STRING_UTF8, Got::lost, Got::new);

		@Override
		public Type<Got> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 메신저에서 답하거나, 읽거나, 의뢰를 화면에 띄운다. */
	public record Note(int op, int contact, int index) implements CustomPacketPayload {
		public static final Type<Note> TYPE = new Type<>(Rift.id("note"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Note> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.op).writeVarInt(p.contact).writeVarInt(p.index), b -> new Note(b.readVarInt(), b.readVarInt(), b.readVarInt()));

		@Override
		public Type<Note> type() {
			return TYPE;
		}
	}

	/** 메신저 전체. 바뀔 때만 보낸다. */
	public record Mail(Journal journal) implements CustomPacketPayload {
		public static final Type<Mail> TYPE = new Type<>(Rift.id("mail"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Mail> CODEC = ByteBufCodecs.fromCodecWithRegistries(Journal.CODEC).map(Mail::new, Mail::journal);

		@Override
		public Type<Mail> type() {
			return TYPE;
		}
	}

	/** 새 메시지 한 건. 화면 알림에만 쓴다. */
	public record Ping(int contact, String text) implements CustomPacketPayload {
		public static final Type<Ping> TYPE = new Type<>(Rift.id("ping"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Ping> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Ping::contact, ByteBufCodecs.STRING_UTF8, Ping::text, Ping::new);

		@Override
		public Type<Ping> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 탈것을 부른다. 음수면 마지막에 타던 것. */
	public record Call(int ride) implements CustomPacketPayload {
		public static final Type<Call> TYPE = new Type<>(Rift.id("call"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Call> CODEC = CustomPacketPayload.codec((p, b) -> b.writeByte(p.ride), b -> new Call(b.readByte()));

		@Override
		public Type<Call> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 사고팔기와 소모품 쓰기. */
	public record Deal(int op, int id, int count) implements CustomPacketPayload {
		public static final Type<Deal> TYPE = new Type<>(Rift.id("deal"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Deal> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Deal::op, ByteBufCodecs.VAR_INT, Deal::id, ByteBufCodecs.VAR_INT, Deal::count, Deal::new);

		@Override
		public Type<Deal> type() {
			return TYPE;
		}
	}

	/** 돈과 탈것. 바뀔 때만 보낸다. */
	public record Wallet(Purse purse) implements CustomPacketPayload {
		public static final Type<Wallet> TYPE = new Type<>(Rift.id("wallet"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Wallet> CODEC = ByteBufCodecs.fromCodecWithRegistries(Purse.CODEC).map(Wallet::new, Wallet::purse);

		@Override
		public Type<Wallet> type() {
			return TYPE;
		}
	}

	/** 화면 아래에 잠깐 띄우는 한 줄. */
	public record Tip(String text) implements CustomPacketPayload {
		public static final Type<Tip> TYPE = new Type<>(Rift.id("tip"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Tip> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Tip::text, Tip::new);

		@Override
		public Type<Tip> type() {
			return TYPE;
		}
	}

	/** 폐역에서의 지금. left 는 남은 초, exits 는 열린 출구 비트, what 은 지금 머물러 하고 있는 일. 바뀔 때만 보낸다. */
	public record Raid(boolean in, int left, int exits, boolean boss, int count, long value, int hold, int max, String what) implements CustomPacketPayload {
		public static final Type<Raid> TYPE = new Type<>(Rift.id("raid"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Raid> CODEC = CustomPacketPayload.codec((p, b) -> {
			b.writeBoolean(p.in);
			b.writeVarInt(p.left).writeVarInt(p.exits).writeBoolean(p.boss);
			b.writeVarInt(p.count).writeVarLong(p.value).writeVarInt(p.hold).writeVarInt(p.max).writeUtf(p.what);
		}, b -> new Raid(b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarLong(), b.readVarInt(), b.readVarInt(), b.readUtf()));

		@Override
		public Type<Raid> type() {
			return TYPE;
		}
	}

	/** 폐역에서 하나를 챙겼다. kept 가 거짓이면 자리가 없어 그것을 두고 왔고, 참인데 lost 가 있으면 대신 lost 를 두고 왔다. */
	public record Found(Find find, String lost, boolean kept) implements CustomPacketPayload {
		public static final Type<Found> TYPE = new Type<>(Rift.id("found"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Found> CODEC = StreamCodec.composite(ByteBufCodecs.fromCodecWithRegistries(Find.CODEC), Found::find, ByteBufCodecs.STRING_UTF8, Found::lost, ByteBufCodecs.BOOL, Found::kept, Found::new);

		@Override
		public Type<Found> type() {
			return TYPE;
		}
	}

	/** 폐역을 나왔다. items 는 비싼 것부터이고, 못 나왔으면 앞의 Haul.SAFE 개만 남았다. */
	public record Outcome(boolean ok, String cause, int left, List<Find> items) implements CustomPacketPayload {
		public static final Type<Outcome> TYPE = new Type<>(Rift.id("outcome"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Outcome> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Outcome::ok, ByteBufCodecs.STRING_UTF8, Outcome::cause, ByteBufCodecs.VAR_INT, Outcome::left,
			ByteBufCodecs.fromCodecWithRegistries(Find.CODEC.listOf()), Outcome::items, Outcome::new);

		@Override
		public Type<Outcome> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Raid.TYPE, Raid.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Found.TYPE, Found.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Outcome.TYPE, Outcome.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Call.TYPE, Call.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Deal.TYPE, Deal.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Wallet.TYPE, Wallet.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Tip.TYPE, Tip.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Note.TYPE, Note.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Mail.TYPE, Mail.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Ping.TYPE, Ping.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(GearAct.TYPE, GearAct.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Kit.TYPE, Kit.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Got.TYPE, Got.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Act.TYPE, Act.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(State.TYPE, State.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Fx.TYPE, Fx.CODEC);
	}

	private Packets() {
	}
}
