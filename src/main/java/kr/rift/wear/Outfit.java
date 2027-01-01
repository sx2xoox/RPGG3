package kr.rift.wear;

import com.mojang.serialization.Codec;
import kr.rift.Rift;
import kr.rift.net.Packets;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;

/** 플레이어가 입는 옷. 겉모습만 바뀌고, 고른 옷은 둘레의 모든 사람에게 그대로 보인다. */
public enum Outfit {
	WIND("바람막이", "가볍게 걸치는 검은 바람막이", "후드 달린 바람막이", "흰 티셔츠", "크로스백", "카고 바지", "운동화"),
	FLIGHT("항공 점퍼", "단이 줄무늬인 두툼한 점퍼", "비니", "항공 점퍼", "허리 주머니", "밑단을 접은 청바지", "운동화"),
	PACK("후드 배낭", "짐이 많은 날에 편한 차림", "후드 집업", "주머니 조끼", "배낭", "카고 청바지", "흰 운동화"),
	LEATHER("블루종", "깃을 세운 검은 가죽 재킷", "가죽 재킷", "목폴라", "벨트와 사슬", "검은 바지", "끈 부츠");

	private static final AttachmentType<Integer> WORN = AttachmentRegistry.create(Rift.id("outfit"), b -> b.persistent(Codec.INT).copyOnDeath().syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

	public final String ko, text;
	public final String[] parts;

	Outfit(String ko, String text, String... parts) {
		this.ko = ko;
		this.text = text;
		this.parts = parts;
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Wear.TYPE, (p, ctx) -> {
			if (p.outfit() >= 0 && p.outfit() < values().length) {
				ctx.player().setAttached(WORN, p.outfit());
			}
		});
	}

	/** 아직 고르지 않은 사람은 저마다 정해진 옷을 입고 시작한다. */
	public static Outfit of(Player p) {
		Integer i = p.getAttached(WORN);
		return values()[i == null || i < 0 || i >= values().length ? Math.floorMod(p.getUUID().hashCode(), values().length) : i];
	}
}
