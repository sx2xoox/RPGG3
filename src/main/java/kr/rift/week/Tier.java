package kr.rift.week;

import kr.rift.craft.Mat;

/** 한 주의 점수로 오르는 등급. 주가 바뀌면 등급에 맞춰 보상이 나온다. */
public enum Tier {
	ENTRY("참가", "teal", 0, 0, 0, null, 0),
	BRONZE("동", "bronze", 3_000, 400_000, 60, Mat.ALLOY, 8),
	SILVER("은", "silver", 10_000, 1_200_000, 180, Mat.CIRCUIT, 6),
	GOLD("금", "gold", 25_000, 3_000_000, 450, Mat.CRYSTAL, 6);

	/** 1등, 2등, 3등에게 더 얹어 주는 돈. 아래에 누가 있을 때만 준다. */
	public static final int[] PODIUM = {1_500_000, 900_000, 500_000};

	public final String ko, art;
	public final int score, won, shards, count;
	public final Mat mat;

	Tier(String ko, String art, int score, int won, int shards, Mat mat, int count) {
		this.ko = ko;
		this.art = art;
		this.score = score;
		this.won = won;
		this.shards = shards;
		this.mat = mat;
		this.count = count;
	}

	public static Tier of(int score) {
		Tier t = ENTRY;
		for (Tier o : values()) {
			if (score >= o.score) {
				t = o;
			}
		}
		return t;
	}

	/** 바로 위 등급. 맨 위면 null. */
	public Tier next() {
		return ordinal() + 1 < values().length ? values()[ordinal() + 1] : null;
	}

	public static int podium(int rank, int people) {
		return rank >= 1 && rank <= PODIUM.length && rank < people ? PODIUM[rank - 1] : 0;
	}
}
