package kr.rift.street;

import kr.rift.quest.Contact;
import kr.rift.world.Roads;

/** 메신저로 연락하던 사람들이 서 있는 자리. 놓인 물건에 막히면 가까운 빈자리를 찾는다. */
public enum Cast {
	HAYUN(0, Contact.HQ, 7.6, 15.5), MINJAE(2, Contact.MINJAE, Roads.x(-3) + 16.5, 7.4), PARK(8, Contact.MARKET, Roads.x(-8) + 7.6, 15.5), OH(3, Contact.RIVER, 42.5, 742.5), CHA(1, Contact.SCRAP, Roads.x(5) - 18.5, Roads.z(3) - 7.4), ERRAND(4, Contact.UNKNOWN, Roads.x(10) - 7.6, -16.5);

	public final int kind;
	public final Contact contact;
	public final double x, z;

	Cast(int kind, Contact contact, double x, double z) {
		this.kind = kind;
		this.contact = contact;
		this.x = x;
		this.z = z;
	}

	/** 화면에 적는 이름. 심부름꾼은 자기 이름을 말하지 않는다. */
	public String ko() {
		return this == ERRAND ? "모자 쓴 청년" : contact.ko;
	}

	public static Cast of(int kind) {
		for (Cast c : values()) {
			if (c.kind == kind) {
				return c;
			}
		}
		return null;
	}

	/** 바라보는 쪽: 가까운 길 가운데. */
	float face() {
		if (this == OH) {
			return 180;
		}
		double ox = x - Roads.x(Roads.near(x, true)), oz = z - Roads.z(Roads.near(z, false));
		return Math.abs(ox) < Math.abs(oz) ? ox > 0 ? 90 : 270 : oz > 0 ? 180 : 0;
	}
}
