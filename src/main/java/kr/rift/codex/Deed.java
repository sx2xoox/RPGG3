package kr.rift.codex;

/** 업적. key 로 시작하는 기록을 더한 값이 goal 에 닿으면 이룬다. kinds 면 횟수 대신 종류를 센다. */
public enum Deed {
	FIRST("첫 조우", "침식체를 하나 쓰러뜨린다", "kill.", false, 1, 20_000),
	HUNDRED("백 번째", "침식체를 100마리 쓰러뜨린다", "kill.", false, 100, 120_000),
	THOUSAND("천 번째", "침식체를 1,000마리 쓰러뜨린다", "kill.", false, 1000, 900_000),
	PACK("무리 해산", "결정 사냥개를 50마리 쓰러뜨린다", "kill.hound", false, 50, 100_000),
	LIGHTS("소등", "떠도는 가로등을 30개 끈다", "kill.sentinel", false, 30, 120_000),
	LANTERN("등불 거두기", "등불해파리를 30마리 쓰러뜨린다", "kill.jelly", false, 30, 120_000),
	RAILS("선로 보수", "선로지네를 20마리 쓰러뜨린다", "kill.crawler", false, 20, 150_000),
	FUSE("퓨즈 교체", "떠돌이 변전기를 20대 멈춘다", "kill.dynamo", false, 20, 150_000),
	WALL("철거 승인", "방벽 거인을 15마리 쓰러뜨린다", "kill.bulwark", false, 15, 180_000),
	DIG("공사 중지", "장갑 굴착기를 15대 멈춘다", "kill.dozer", false, 15, 200_000),
	CROSSING("보행자 우선", "교차로의 거인을 쓰러뜨린다", "kill.colossus", false, 1, 200_000),
	BOULDER("길 끝의 바위", "바위거인을 쓰러뜨린다", "kill.titan", false, 1, 250_000),
	TERMINUS("종점", "막차를 세운다", "kill.lasttrain", false, 1, 250_000),
	CLOSED("영업 종료", "지배인을 쓰러뜨린다", "kill.manager", false, 1, 250_000),
	GATE("폐장 안내", "매표원을 쓰러뜨린다", "kill.teller", false, 1, 300_000),
	ANCHOR("출항 금지", "좌초선을 가라앉힌다", "kill.wreck", false, 1, 300_000),
	SKY("하늘은 제자리에", "하늘 교차로에서 군주를 쓰러뜨린다", "kill.archon", false, 1, 800_000),
	RETURN("무사 귀환", "던전에서 한 번 살아 나온다", "raid.", false, 1, 40_000),
	COMMUTE("출퇴근", "던전에서 스무 번 살아 나온다", "raid.", false, 20, 400_000),
	ROUTES("네 군데 모두", "폐역, 백화점, 터널, 놀이공원에서 살아 나온다", "raid.", true, 4, 200_000),
	BITE("첫 손맛", "한강에서 하나 낚는다", "fish.", false, 1, 20_000),
	GUIDE("한강 어보", "낚이는 것을 열 종류 기록한다", "fish.", true, 10, 400_000),
	RACK("무기고", "무기 여섯 종류를 모두 얻는다", "arm.", true, 6, 200_000),
	NAMED("이름난 물건", "전설 장비를 하나 얻는다", "unique.", true, 1, 100_000),
	SHELF("빈자리 없는 선반", "전설 장비를 열네 종류 모두 얻는다", "unique.", true, 14, 1_500_000),
	PARCELS("문 앞에 두었습니다", "배달을 스무 번 마친다", "parcel", false, 20, 200_000),
	SIREN("경보 해제", "도시 침식 경보를 세 번 막아 낸다", "siege", false, 3, 300_000),
	HUNT("신고 접수 완료", "정예 변이를 열 마리 쓰러뜨린다", "hunt", false, 10, 500_000);

	public final String ko, text, key;
	public final boolean kinds;
	public final int goal, won;

	Deed(String ko, String text, String key, boolean kinds, int goal, int won) {
		this.ko = ko;
		this.text = text;
		this.key = key;
		this.kinds = kinds;
		this.goal = goal;
		this.won = won;
	}

	/** 이 침식체를 쓰러뜨리면 느는 업적인가. */
	public boolean about(Specimen s) {
		return ("kill." + s.mob()).startsWith(key);
	}
}
