package kr.rift.wear;

import com.mojang.serialization.Codec;
import java.util.List;
import kr.rift.Rift;
import kr.rift.gear.Armory;
import kr.rift.gear.Gear;
import kr.rift.gear.Grade;
import kr.rift.gear.Slot;
import kr.rift.net.Packets;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** 플레이어가 입는 옷. 겉모습만 바뀌고, 둘레의 모든 사람에게 그대로 보인다. 앞 넷은 고르는 평상복, 뒤 넷은 조끼 등급에 딸린 전투복. */
public enum Outfit {
	WIND("바람막이", "가볍게 걸치는 검은 바람막이", "후드 달린 바람막이", "흰 티셔츠", "크로스백", "카고 바지", "운동화"),
	FLIGHT("항공 점퍼", "단이 줄무늬인 두툼한 점퍼", "비니", "항공 점퍼", "허리 주머니", "밑단을 접은 청바지", "운동화"),
	PACK("후드 배낭", "짐이 많은 날에 편한 차림", "후드 집업", "주머니 조끼", "배낭", "카고 청바지", "흰 운동화"),
	LEATHER("블루종", "깃을 세운 검은 가죽 재킷", "가죽 재킷", "목폴라", "벨트와 사슬", "검은 바지", "끈 부츠"),
	SCOUT("정찰복", "일반·고급 조끼를 입으면 갖추는 가벼운 전투복", "통신 헤드셋", "탄창 조끼", "무릎 보호대", "허벅지 권총집", "야전 부츠"),
	VANGUARD("선봉 장갑", "희귀 조끼와 함께 입는 반쯤 덮인 장갑", "전술 고글", "청록 가슴판", "무전 배낭", "팔뚝 단말", "정강이 판"),
	AEGIS("이지스 장갑", "영웅 조끼와 함께 입는 온몸 장갑", "밀폐 투구", "마력 심장", "등 분사 장치", "겹판 어깨", "전신 외골격"),
	LORD("균열 군주", "전설 조끼와 함께 입는 금테 갑주", "날개 투구", "불꽃 핵", "결정 날개", "겹어깨", "갈라진 자락");

	public static final List<Outfit> CLOTHES = List.of(WIND, FLIGHT, PACK, LEATHER), SUITS = List.of(SCOUT, VANGUARD, AEGIS, LORD);
	/** 복장 요청 가운데 옷 번호가 아닌 것: 전투복을 드러내거나 감춘다. */
	public static final int SHOW = -1, HIDE = -2;

	private static final AttachmentType<Integer> WORN = AttachmentRegistry.create(Rift.id("outfit"), b -> b.persistent(Codec.INT).copyOnDeath().syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));

	/** 지금 낀 조끼에 딸린 전투복. 조끼가 없거나 감췄으면 -1. */
	private static final AttachmentType<Integer> SUIT = AttachmentRegistry.create(Rift.id("suit"), b -> b.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));
	private static final AttachmentType<Boolean> PLAIN = AttachmentRegistry.create(Rift.id("suit_off"), b -> b.persistent(Codec.BOOL).copyOnDeath().syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));

	public final String ko, text, art;
	public final String[] parts;

	Outfit(String ko, String text, String... parts) {
		this.ko = ko;
		art = ordinal() < 4 ? "outfit_" + ordinal() : "suit_" + (ordinal() - 4);
		this.text = text;
		this.parts = parts;
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Wear.TYPE, (p, ctx) -> {
			if (p.outfit() >= 0 && p.outfit() < CLOTHES.size()) {
				ctx.player().setAttached(WORN, p.outfit());
			} else if (p.outfit() == SHOW || p.outfit() == HIDE) {
				ctx.player().setAttached(PLAIN, p.outfit() == HIDE);
				fit(ctx.player());
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 10 == 0) {
				s.getPlayerList().getPlayers().forEach(Outfit::fit);
			}
		});
	}

	/** 낀 조끼의 등급에 맞는 전투복을 입힌다. */
	private static void fit(ServerPlayer p) {
		Gear vest = Armory.of(p).worn.get(Slot.VEST);
		int want = vest == null || hidden(p) ? -1 : by(vest.grade()).ordinal();
		if (!Integer.valueOf(want).equals(p.getAttached(SUIT))) {
			p.setAttached(SUIT, want);
		}
	}

	public static Outfit by(Grade g) {
		return switch (g) {
			case COMMON, FINE -> SCOUT;
			case RARE -> VANGUARD;
			case EPIC -> AEGIS;
			case LEGEND -> LORD;
		};
	}

	public static boolean hidden(Player p) {
		return Boolean.TRUE.equals(p.getAttached(PLAIN));
	}

	/** 남에게 보이는 모습: 전투복을 갖췄으면 전투복, 아니면 고른 옷. */
	public static Outfit of(Player p) {
		Integer i = p.getAttached(SUIT);
		return i == null || i < CLOTHES.size() || i >= values().length ? clothes(p) : values()[i];
	}

	/** 아직 고르지 않은 사람은 저마다 정해진 옷을 입고 시작한다. */
	public static Outfit clothes(Player p) {
		Integer i = p.getAttached(WORN);
		return CLOTHES.get(i == null || i < 0 || i >= CLOTHES.size() ? Math.floorMod(p.getUUID().hashCode(), CLOTHES.size()) : i);
	}
}
