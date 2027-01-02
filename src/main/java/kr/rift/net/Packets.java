package kr.rift.net;

import java.util.List;
import java.util.UUID;
import kr.rift.Rift;
import kr.rift.craft.Bench;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Loadout;
import kr.rift.grow.Growth;
import kr.rift.quest.Journal;
import kr.rift.ride.Purse;
import kr.rift.run.Find;
import kr.rift.social.Bazaar;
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
		FX_MARK = 20, FX_ROCK = 21, FX_FLAME = 22, FX_LANE = 23, FX_NOVA = 24, FX_FORGE = 25, FX_CAST = 26, FX_SPLASH = 27, FX_PARCEL = 28, FX_CLAW = 29, FX_CRATE = 30, FX_CHAIN = 31, FX_HORN = 32, FX_LEVEL = 33, FX_HONK = 34,
		/** 레일 저격총의 한 줄, 유탄이 한 틱 동안 날아간 길, 유탄이 터짐. */
		FX_RAIL = 35, FX_SHELL = 36, FX_BLAST = 37, FX_TEAR = 38, FX_DROP = 39, FX_RAKE = 40, FX_LAMP = 41,
		/** 해머를 치켜듦, 내려친 자리(to 까지가 반지름), 할버드의 넓은 베기, 찌르기, 찌르기에서 옮겨붙는 전격. */
		FX_HEAVE = 42, FX_SMASH = 43, FX_REAP = 44, FX_THRUST = 45, FX_ARC = 46,
		/** 군주: 태양의 빛줄기, hits 틱 동안 떨어지는 깃, 하늘에서 내리꽂는 번개. */
		FX_SUN = 47, FX_FEATHER = 48, FX_STORM = 49, FX_HORSE = 50, FX_CABIN = 51;

	/**
	 * 지금 모습의 사본. 묶음은 나중에 통신 스레드에서 적히므로, 서버가 계속 고치는 기록을 그대로 넘기면
	 * 적는 도중에 바뀌어 접속이 끊긴다.
	 */
	public static <T> T still(com.mojang.serialization.Codec<T> codec, T live) {
		var ops = net.minecraft.nbt.NbtOps.INSTANCE;
		return codec.parse(ops, codec.encodeStart(ops, live).getOrThrow()).getOrThrow();
	}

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

	/** 스킬을 익히거나(id 는 스킬) 갈래 하나를 되돌린다(id 는 갈래). */
	public record Train(int op, int id) implements CustomPacketPayload {
		public static final Type<Train> TYPE = new Type<>(Rift.id("train"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Train> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.op).writeVarInt(p.id), b -> new Train(b.readVarInt(), b.readVarInt()));

		@Override
		public Type<Train> type() {
			return TYPE;
		}
	}

	/** 업적 보상을 받는다. */
	public record Claim(int deed) implements CustomPacketPayload {
		public static final Type<Claim> TYPE = new Type<>(Rift.id("claim"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Claim> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.deed), b -> new Claim(b.readVarInt()));

		@Override
		public Type<Claim> type() {
			return TYPE;
		}
	}

	/** 주간 의뢰: 0 새로 고침, 1 마친 의뢰의 보상 받기. */
	public record WeekAct(int op) implements CustomPacketPayload {
		public static final Type<WeekAct> TYPE = new Type<>(Rift.id("week_act"));
		public static final StreamCodec<RegistryFriendlyByteBuf, WeekAct> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.op), b -> new WeekAct(b.readVarInt()));

		@Override
		public Type<WeekAct> type() {
			return TYPE;
		}
	}

	/** 이번 주의 내 기록과 순위표. */
	public record WeekInfo(kr.rift.week.Sheet sheet) implements CustomPacketPayload {
		public static final Type<WeekInfo> TYPE = new Type<>(Rift.id("week_info"));
		public static final StreamCodec<RegistryFriendlyByteBuf, WeekInfo> CODEC = ByteBufCodecs.fromCodecWithRegistries(kr.rift.week.Sheet.CODEC).map(WeekInfo::new, WeekInfo::sheet);

		@Override
		public Type<WeekInfo> type() {
			return TYPE;
		}
	}

	/** 도감. */
	public record Notes(kr.rift.codex.Notebook book) implements CustomPacketPayload {
		public static final Type<Notes> TYPE = new Type<>(Rift.id("notes"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Notes> CODEC = ByteBufCodecs.fromCodecWithRegistries(kr.rift.codex.Notebook.CODEC).map(Notes::new, Notes::book);

		@Override
		public Type<Notes> type() {
			return TYPE;
		}
	}

	/** 지도에서 이 역으로 바로 간다. */
	public record Go(int station) implements CustomPacketPayload {
		public static final Type<Go> TYPE = new Type<>(Rift.id("go"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Go> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.station), b -> new Go(b.readVarInt()));

		@Override
		public Type<Go> type() {
			return TYPE;
		}
	}

	/** 가 본 역들. */
	public record Known(java.util.List<Integer> stations) implements CustomPacketPayload {
		public static final Type<Known> TYPE = new Type<>(Rift.id("known"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Known> CODEC = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(200)).map(Known::new, Known::stations).cast();

		@Override
		public Type<Known> type() {
			return TYPE;
		}
	}

	/** 집에서 하는 일. op 는 Home 의 상수. */
	public record HomeAct(int op, int id) implements CustomPacketPayload {
		public static final Type<HomeAct> TYPE = new Type<>(Rift.id("home_act"));
		public static final StreamCodec<RegistryFriendlyByteBuf, HomeAct> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.op).writeVarInt(p.id), b -> new HomeAct(b.readVarInt(), b.readVarInt()));

		@Override
		public Type<HomeAct> type() {
			return TYPE;
		}
	}

	/** 옷 갈아입기. */
	public record Wear(int outfit) implements CustomPacketPayload {
		public static final Type<Wear> TYPE = new Type<>(Rift.id("wear"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Wear> CODEC = ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().map(Wear::new, Wear::outfit);

		@Override
		public Type<Wear> type() {
			return TYPE;
		}
	}

	/** 내 집 전체. 바뀔 때만 보낸다. */
	public record Lodge(kr.rift.home.Den den) implements CustomPacketPayload {
		public static final Type<Lodge> TYPE = new Type<>(Rift.id("lodge"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Lodge> CODEC = ByteBufCodecs.fromCodecWithRegistries(kr.rift.home.Den.CODEC).map(Lodge::new, Lodge::den);

		@Override
		public Type<Lodge> type() {
			return TYPE;
		}
	}

	/** 인터폰에 뜨는 집 하나. */
	public record Door(int flat, String owner, boolean mine) {
		static final StreamCodec<io.netty.buffer.ByteBuf, Door> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Door::flat, ByteBufCodecs.STRING_UTF8, Door::owner, ByteBufCodecs.BOOL, Door::mine, Door::new);
	}

	/** 지금 들어갈 수 있는 집들. */
	public record Doors(java.util.List<Door> list) implements CustomPacketPayload {
		public static final Type<Doors> TYPE = new Type<>(Rift.id("doors"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Doors> CODEC = Door.CODEC.apply(ByteBufCodecs.list(200)).map(Doors::new, Doors::list).cast();

		@Override
		public Type<Doors> type() {
			return TYPE;
		}
	}

	/** 레벨과 익힌 스킬. */
	public record Grown(Growth growth) implements CustomPacketPayload {
		public static final Type<Grown> TYPE = new Type<>(Rift.id("grown"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Grown> CODEC = ByteBufCodecs.fromCodecWithRegistries(Growth.CODEC).map(Grown::new, Grown::growth);

		@Override
		public Type<Grown> type() {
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

	/** 거리에서 만난 사람의 말. chat 은 이어서 열 대화 상대의 번호, 없으면 -1. */
	public record Say(String who, String text, int chat) implements CustomPacketPayload {
		public static final Type<Say> TYPE = new Type<>(Rift.id("say"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Say> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Say::who, ByteBufCodecs.STRING_UTF8, Say::text, ByteBufCodecs.VAR_INT, Say::chat, Say::new);

		@Override
		public Type<Say> type() {
			return TYPE;
		}
	}

	/** 화면 아래에 잠깐 띄우는 한 줄. */
	public record Tip(String text, boolean news) implements CustomPacketPayload {
		public static final Type<Tip> TYPE = new Type<>(Rift.id("tip"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Tip> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Tip::text, ByteBufCodecs.BOOL, Tip::news, Tip::new);

		/** 바로 한 일에 대한 답. 다른 안내가 오면 사라진다. */
		public Tip(String text) {
			this(text, false);
		}

		@Override
		public Type<Tip> type() {
			return TYPE;
		}
	}

	/** 도시 침식 경보의 지금. (i, j) 는 갈라지는 교차로, arm 은 거인이 선 쪽, left 는 열리기까지 남은 틱. */
	public record Alarm(int state, int i, int j, int arm, int left, int wave, int waves, int down, int size) implements CustomPacketPayload {
		public static final Alarm NONE = new Alarm(0, 0, 0, 0, 0, 0, 0, 0, 0);
		public static final Type<Alarm> TYPE = new Type<>(Rift.id("alarm"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Alarm> CODEC = CustomPacketPayload.codec((p, b) -> {
			for (int v : new int[] {p.state, p.i, p.j, p.arm, p.left, p.wave, p.waves, p.down, p.size}) {
				b.writeInt(v);
			}
		}, b -> new Alarm(b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readInt(), b.readInt()));

		@Override
		public Type<Alarm> type() {
			return TYPE;
		}
	}

	/** 정예 출현의 지금. kind 는 Hunt.KINDS 의 번호이고 없으면 -1, (i, j) 는 교차로, left 는 사라지기까지 남은 초. */
	public record Hunt(int kind, int i, int j, int left) implements CustomPacketPayload {
		public static final Hunt NONE = new Hunt(-1, 0, 0, 0);
		public static final Type<Hunt> TYPE = new Type<>(Rift.id("hunt"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Hunt> CODEC = CustomPacketPayload.codec((p, b) -> b.writeInt(p.kind).writeInt(p.i).writeInt(p.j).writeInt(p.left), b -> new Hunt(b.readInt(), b.readInt(), b.readInt(), b.readInt()));

		@Override
		public Type<Hunt> type() {
			return TYPE;
		}
	}

	/** 탈출하는 곳에서의 지금. site 는 그곳의 번호, lit 는 켠 배전반 수, left 는 남은 초, exits 는 열린 출구 비트, what 은 지금 머물러 하고 있는 일. 바뀔 때만 보낸다. */
	public record Raid(boolean in, int site, int lit, int left, int exits, boolean boss, int count, long value, int hold, int max, String what) implements CustomPacketPayload {
		public static final Type<Raid> TYPE = new Type<>(Rift.id("raid"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Raid> CODEC = CustomPacketPayload.codec((p, b) -> {
			b.writeBoolean(p.in).writeVarInt(p.site).writeVarInt(p.lit);
			b.writeVarInt(p.left).writeVarInt(p.exits).writeBoolean(p.boss);
			b.writeVarInt(p.count).writeVarLong(p.value).writeVarInt(p.hold).writeVarInt(p.max).writeUtf(p.what);
		}, b -> new Raid(b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarLong(), b.readVarInt(), b.readVarInt(), b.readUtf()));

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

	/** 파티원 한 사람. weapon 은 들고 있는 무기 번호(RiftItems.WEAPONS). */
	public record Mate(UUID id, String name, int stage, int weapon, int hp, int max, boolean online, boolean leader, int x, int y, int z) {
		static final StreamCodec<RegistryFriendlyByteBuf, Mate> CODEC = StreamCodec.of((b, m) -> {
			b.writeUUID(m.id).writeUtf(m.name).writeVarInt(m.stage).writeVarInt(m.weapon).writeVarInt(m.hp).writeVarInt(m.max).writeBoolean(m.online).writeBoolean(m.leader);
			b.writeInt(m.x).writeInt(m.y).writeInt(m.z);
		}, b -> new Mate(b.readUUID(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean(), b.readBoolean(), b.readInt(), b.readInt(), b.readInt()));
	}

	/** 파티 전체. 파티가 없으면 빈 목록. 바뀔 때만 보낸다. */
	public record Crew(List<Mate> mates) implements CustomPacketPayload {
		public static final Type<Crew> TYPE = new Type<>(Rift.id("crew"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Crew> CODEC = Mate.CODEC.apply(ByteBufCodecs.list()).map(Crew::new, Crew::mates);

		@Override
		public Type<Crew> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 파티와 거래 청하기, 답하기 (Crews 의 번호). */
	public record Social(int op, UUID who) implements CustomPacketPayload {
		public static final Type<Social> TYPE = new Type<>(Rift.id("social"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Social> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.op).writeUUID(p.who), b -> new Social(b.readVarInt(), b.readUUID()));

		@Override
		public Type<Social> type() {
			return TYPE;
		}
	}

	/** 누가 파티나 거래를 청했다. kind 가 음수면 거둔다. */
	public record Asked(int kind, String name) implements CustomPacketPayload {
		public static final Type<Asked> TYPE = new Type<>(Rift.id("asked"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Asked> CODEC = CustomPacketPayload.codec((p, b) -> b.writeByte(p.kind).writeUtf(p.name), b -> new Asked(b.readByte(), b.readUtf()));

		@Override
		public Type<Asked> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 거래 판에서 한 일 (Trades 의 번호). */
	public record Offer(int op, int id, long amount) implements CustomPacketPayload {
		public static final Type<Offer> TYPE = new Type<>(Rift.id("offer"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Offer> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.op).writeVarInt(p.id).writeVarLong(p.amount), b -> new Offer(b.readVarInt(), b.readVarInt(), b.readVarLong()));

		@Override
		public Type<Offer> type() {
			return TYPE;
		}
	}

	/** 거래에서 한 사람이 내놓은 것. goods 는 물건 번호 × 100 + 개수. */
	public record Half(UUID id, String name, int stage, List<Gear> gear, List<Integer> goods, int shards, long won, boolean locked, boolean sure) {
		static final Half NONE = new Half(new UUID(0, 0), "", 0, List.of(), List.of(), 0, 0, false, false);
		private static final StreamCodec<RegistryFriendlyByteBuf, List<Gear>> GEAR = ByteBufCodecs.fromCodecWithRegistries(Gear.CODEC.listOf());
		static final StreamCodec<RegistryFriendlyByteBuf, Half> CODEC = StreamCodec.of((b, h) -> {
			b.writeUUID(h.id).writeUtf(h.name).writeVarInt(h.stage);
			GEAR.encode(b, h.gear);
			b.writeVarIntArray(h.goods.stream().mapToInt(Integer::intValue).toArray());
			b.writeVarInt(h.shards).writeVarLong(h.won).writeBoolean(h.locked).writeBoolean(h.sure);
		}, b -> new Half(b.readUUID(), b.readUtf(), b.readVarInt(), GEAR.decode(b), java.util.Arrays.stream(b.readVarIntArray(6)).boxed().toList(), b.readVarInt(), b.readVarLong(), b.readBoolean(), b.readBoolean()));
	}

	/** 거래 판. open 이 거짓이면 닫는다. */
	public record Table(boolean open, Half mine, Half his) implements CustomPacketPayload {
		public static final Table NONE = new Table(false, Half.NONE, Half.NONE);
		public static final Type<Table> TYPE = new Type<>(Rift.id("table"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Table> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Table::open, Half.CODEC, Table::mine, Half.CODEC, Table::his, Table::new);

		@Override
		public Type<Table> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 장터 보기, 내걸기, 사기, 거두기 (Bazaar 의 번호). */
	public record Stand(int op, int id, long price) implements CustomPacketPayload {
		public static final Type<Stand> TYPE = new Type<>(Rift.id("stand"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Stand> CODEC = CustomPacketPayload.codec((p, b) -> b.writeVarInt(p.op).writeVarInt(p.id).writeVarLong(p.price), b -> new Stand(b.readVarInt(), b.readVarInt(), b.readVarLong()));

		@Override
		public Type<Stand> type() {
			return TYPE;
		}
	}

	/** 장터에 걸린 것 전부. 화면을 열거나 무언가 했을 때 보낸다. */
	public record Stalls(List<Bazaar.Stall> list) implements CustomPacketPayload {
		public static final Type<Stalls> TYPE = new Type<>(Rift.id("stalls"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Stalls> CODEC = ByteBufCodecs.fromCodecWithRegistries(Bazaar.Stall.CODEC.listOf()).map(Stalls::new, Stalls::list);

		@Override
		public Type<Stalls> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 모루에서 만든다. affix 는 꼭 붙일 옵션 번호. */
	public record Make(int recipe, int affix, int times) implements CustomPacketPayload {
		public static final Type<Make> TYPE = new Type<>(Rift.id("make"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Make> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Make::recipe, ByteBufCodecs.VAR_INT, Make::affix, ByteBufCodecs.VAR_INT, Make::times, Make::new);

		@Override
		public Type<Make> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 낚시. op 는 Fishing 의 상수. */
	public record Reel(int op) implements CustomPacketPayload {
		public static final Type<Reel> TYPE = new Type<>(Rift.id("reel"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Reel> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Reel::op, Reel::new);

		@Override
		public Type<Reel> type() {
			return TYPE;
		}
	}

	/** 낚싯대 하나의 상황. 줄이 모두에게 보이도록 가까운 사람에게도 보낸다. state 가 음수면 낚시를 접었다. */
	public record Angle(int owner, int state, Vec3 at, float tension, float far, int timer, boolean runs, int bait, int net, int rig, int baited, boolean heavy) implements CustomPacketPayload {
		public static final Type<Angle> TYPE = new Type<>(Rift.id("angle"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Angle> CODEC = CustomPacketPayload.codec((a, b) -> {
			b.writeVarInt(a.owner);
			b.writeVarInt(a.state);
			Vec3.STREAM_CODEC.encode(b, a.at);
			b.writeFloat(a.tension);
			b.writeFloat(a.far);
			b.writeVarInt(a.timer);
			b.writeBoolean(a.runs);
			b.writeVarInt(a.bait);
			b.writeVarInt(a.net);
			b.writeVarInt(a.rig);
			b.writeVarInt(a.baited);
			b.writeBoolean(a.heavy);
		}, b -> new Angle(b.readVarInt(), b.readVarInt(), Vec3.STREAM_CODEC.decode(b), b.readFloat(), b.readFloat(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean()));

		@Override
		public Type<Angle> type() {
			return TYPE;
		}
	}

	/** 한 마리를 건졌다. */
	public record Caught(int fish, float cm, int won, boolean best) implements CustomPacketPayload {
		public static final Type<Caught> TYPE = new Type<>(Rift.id("caught"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Caught> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Caught::fish, ByteBufCodecs.FLOAT, Caught::cm, ByteBufCodecs.VAR_INT, Caught::won, ByteBufCodecs.BOOL, Caught::best, Caught::new);

		@Override
		public Type<Caught> type() {
			return TYPE;
		}
	}

	/** 클라이언트 → 서버: 배달. op 는 Delivery 의 상수. */
	public record Parcel(int op, int n) implements CustomPacketPayload {
		public static final Type<Parcel> TYPE = new Type<>(Rift.id("parcel"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Parcel> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Parcel::op, ByteBufCodecs.VAR_INT, Parcel::n, Parcel::new);

		@Override
		public Type<Parcel> type() {
			return TYPE;
		}
	}

	/** 주문판과 지금 나르는 짐. */
	public record Parcels(kr.rift.parcel.Route route) implements CustomPacketPayload {
		public static final Type<Parcels> TYPE = new Type<>(Rift.id("parcels"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Parcels> CODEC = StreamCodec.composite(kr.rift.parcel.Route.STREAM, Parcels::route, Parcels::new);

		@Override
		public Type<Parcels> type() {
			return TYPE;
		}
	}

	/** 가진 재료와 설계도. 바뀔 때만 보낸다. */
	public record Store(Bench bench) implements CustomPacketPayload {
		public static final Type<Store> TYPE = new Type<>(Rift.id("store"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Store> CODEC = ByteBufCodecs.fromCodecWithRegistries(Bench.CODEC).map(Store::new, Store::bench);

		@Override
		public Type<Store> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Make.TYPE, Make.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Store.TYPE, Store.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Reel.TYPE, Reel.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Parcel.TYPE, Parcel.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Parcels.TYPE, Parcels.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Angle.TYPE, Angle.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Caught.TYPE, Caught.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Crew.TYPE, Crew.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Asked.TYPE, Asked.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Table.TYPE, Table.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Stalls.TYPE, Stalls.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Social.TYPE, Social.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Offer.TYPE, Offer.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Stand.TYPE, Stand.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Raid.TYPE, Raid.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Alarm.TYPE, Alarm.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Hunt.TYPE, Hunt.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Found.TYPE, Found.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Outcome.TYPE, Outcome.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Call.TYPE, Call.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Deal.TYPE, Deal.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Wallet.TYPE, Wallet.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Tip.TYPE, Tip.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Say.TYPE, Say.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Note.TYPE, Note.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Mail.TYPE, Mail.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Ping.TYPE, Ping.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Train.TYPE, Train.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Claim.TYPE, Claim.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Notes.TYPE, Notes.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(WeekAct.TYPE, WeekAct.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(WeekInfo.TYPE, WeekInfo.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Go.TYPE, Go.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Known.TYPE, Known.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Grown.TYPE, Grown.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(HomeAct.TYPE, HomeAct.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Wear.TYPE, Wear.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Lodge.TYPE, Lodge.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Doors.TYPE, Doors.CODEC);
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
