package kr.rift.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import kr.rift.Rift;
import net.fabricmc.loader.api.FabricLoader;

/** 마인크래프트 설정에 없는 것만 따로 저장한다. */
public final class Prefs {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rift-client.json");
	private static Prefs now;

	/** HUD 진하기(0.3~1). */
	public float hud = 1;
	/** 큰 충격이 가까이서 터질 때 화면이 튀는 정도(0~1). */
	public float shake = 1;

	public static Prefs get() {
		if (now == null) {
			try {
				now = Files.exists(FILE) ? GSON.fromJson(Files.readString(FILE), Prefs.class) : null;
			} catch (IOException | RuntimeException e) {
				Rift.LOG.warn("화면 설정을 읽지 못해 기본값을 쓴다", e);
			}
			if (now == null) {
				now = new Prefs();
			}
			now.hud = Math.clamp(now.hud, 0.3F, 1);
			now.shake = Math.clamp(now.shake, 0, 1);
		}
		return now;
	}

	public static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(get()));
		} catch (IOException e) {
			Rift.LOG.warn("화면 설정을 저장하지 못했다", e);
		}
	}
}
