package kr.rift.grow;

import kr.rift.Rift;
import kr.rift.combat.Combat;
import kr.rift.gear.Armory;
import kr.rift.net.Packets;
import kr.rift.ride.Garage;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** 성장의 서버 쪽 처리. */
public final class Training {
	public static final int LEARN = 0, FORGET = 1;
	private static final AttachmentType<Growth> GROWTH = AttachmentRegistry.create(Rift.id("growth"), b -> b.persistent(Growth.CODEC).copyOnDeath().initializer(Growth::new));
	/** 화면 쪽에서 아는 나의 성장. 탈것처럼 화면이 움직임을 정하는 곳에 쓴다. */
	public static Growth mine = new Growth();

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(Packets.Train.TYPE, (p, ctx) -> act(ctx.player(), p.op(), p.id()));
	}

	public static Growth of(Player p) {
		return p instanceof ServerPlayer s ? s.getAttachedOrCreate(GROWTH) : mine;
	}

	public static void sync(ServerPlayer p) {
		p.setAttached(GROWTH, of(p));
		if (ServerPlayNetworking.canSend(p, Packets.Grown.TYPE)) {
			ServerPlayNetworking.send(p, new Packets.Grown(Packets.still(Growth.CODEC, of(p))));
		}
	}

	private static void act(ServerPlayer p, int op, int id) {
		Growth g = of(p);
		if (op == LEARN && id >= 0 && id < Perk.values().length) {
			if (g.learn(Perk.values()[id])) {
				Armory.refresh(p);
			}
		} else if (op == FORGET && id >= 0 && id < Perk.Tree.values().length) {
			Perk.Tree t = Perk.Tree.values()[id];
			long cost = (long) g.spent(t) * Growth.RESET;
			var purse = Garage.of(p);
			if (cost > 0 && purse.money >= cost) {
				purse.money -= cost;
				Garage.sync(p);
				g.forget(t);
				Armory.refresh(p);
			}
		}
	}

	/** 일해서 번 만큼 경험치를 얻는다. 레벨이 오르면 체력과 마나가 가득 찬다. */
	public static void gain(ServerPlayer p, long xp) {
		if (xp <= 0) {
			return;
		}
		Growth g = of(p);
		if (g.gain(xp) > 0) {
			p.setHealth(p.getMaxHealth());
			Combat.fighter(p).mana = Combat.fighter(p).stats.maxMana();
			Combat.fx(p, Packets.FX_LEVEL, p.position(), p.position(), g.level());
		}
		sync(p);
	}

	private Training() {
	}
}
