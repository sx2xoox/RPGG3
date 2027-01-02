package kr.rift.gear;

/** 등급. 높을수록 기본 수치가 조금 높고 옵션이 하나씩 는다. */
public enum Grade {
	COMMON("일반", 1, 0xC3CBD1, 1), FINE("고급", 1.05F, 0x7FC98F, 3), RARE("희귀", 1.1F, 0x5AA9F0, 8), EPIC("영웅", 1.16F, 0xB58CF2, 20), LEGEND("전설", 1.22F, 0xF0A848, 60);

	public final String ko;
	public final float power;
	public final int color, shards;

	Grade(String ko, float power, int color, int shards) {
		this.ko = ko;
		this.power = power;
		this.color = color;
		this.shards = shards;
	}

	public int affixes() {
		return ordinal();
	}
}
