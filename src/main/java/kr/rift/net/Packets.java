package kr.rift.net;

import kr.rift.Rift;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public final class Packets {
	public static final int FIRE = 0, RELOAD = 1, SKILL = 2;     // SKILL + 스킬 번호
	public static final int FX_SHOT = 0, FX_BLADE = 1, FX_SHOCK = 2, FX_BURST = 3, FX_WARD = 4, FX_DASH = 5,
		FX_AIM = 6, FX_RAY = 7, FX_SLAM = 8, FX_SPIKE = 9, FX_HIT = 10, FX_SHATTER = 11, FX_BOLT = 12;

	/** 클라이언트 → 서버: 무엇을 하려는지만 보낸다. 판정은 전부 서버. */
	public record Act(int action) implements CustomPacketPayload {
		public static final Type<Act> TYPE = new Type<>(Rift.id("act"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = CustomPacketPayload.codec((p, b) -> b.writeByte(p.action), b -> new Act(b.readUnsignedByte()));

		@Override
		public Type<Act> type() {
			return TYPE;
		}
	}

	public record State(float mana, float overload, int mag, int reserve, int reload, int ward, int[] cooldown, int goal, int goalMax, int goalKind) implements CustomPacketPayload {
		public static final Type<State> TYPE = new Type<>(Rift.id("state"));
		public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = CustomPacketPayload.codec((p, b) -> {
			b.writeFloat(p.mana).writeFloat(p.overload);
			b.writeVarInt(p.mag).writeVarInt(p.reserve).writeVarInt(p.reload).writeVarInt(p.ward).writeVarIntArray(p.cooldown).writeVarInt(p.goal).writeVarInt(p.goalMax).writeVarInt(p.goalKind);
		}, b -> new State(b.readFloat(), b.readFloat(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarIntArray(16), b.readVarInt(), b.readVarInt(), b.readVarInt()));

		@Override
		public Type<State> type() {
			return TYPE;
		}
	}

	/** 효과 한 건. hits: 0 빗나감, 1 명중, 2 약점, 3 막힘, 음수 처치. 몬스터 효과에서는 반지름이나 단계로 쓴다. */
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

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Act.TYPE, Act.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(State.TYPE, State.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Fx.TYPE, Fx.CODEC);
	}

	private Packets() {
	}
}
