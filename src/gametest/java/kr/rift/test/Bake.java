package kr.rift.test;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.IndexColorModel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;
import kr.rift.client.hud.CityMap;

/** 도시 전체를 위에서 본 그림을 굽는다. 결과 citymap.png 를 tools/assets/map 에 옮기면 worldmap.py 가 지도를 칠한다. */
final class Bake {
	/** 가운데에서 청크 수. 한 점이 블록 두 칸이다. */
	private static final int HALF = 160, N = HALF * 2 * 8;
	private static final byte ROAD = 1, ROOF = 5;

	static void run() {
		byte[] all = new byte[N * N];
		long t = System.nanoTime();
		IntStream.range(-HALF, HALF).parallel().forEach(cz -> {
			for (int cx = -HALF; cx < HALF; cx++) {
				byte[] top = CityMap.survey(cx, cz);
				for (int i = 0; i < 64; i++) {
					int x = i % 8, z = i / 8;
					all[(cx + HALF) * 8 + x + ((cz + HALF) * 8 + z) * N] = most(top, x * 2 + z * 2 * 16);
				}
			}
		});
		byte[] g = new byte[7];
		for (int i = 0; i < 7; i++) {
			g[i] = (byte) (i * 40);
		}
		// 산지의 높이. 한 점이 블록 네 칸이고, 밝기 하나가 한 칸이다
		BufferedImage hill = new BufferedImage(N / 2, N / 2, BufferedImage.TYPE_BYTE_GRAY);
		IntStream.range(0, N / 2).parallel().forEach(z -> {
			for (int x = 0; x < N / 2; x++) {
				((DataBufferByte) hill.getRaster().getDataBuffer()).getData()[x + z * (N / 2)] = (byte) CityMap.height(x * 4 - HALF * 16, z * 4 - HALF * 16);
			}
		});
		BufferedImage im = new BufferedImage(N, N, BufferedImage.TYPE_BYTE_INDEXED, new IndexColorModel(8, 7, g, g, g));
		System.arraycopy(all, 0, ((DataBufferByte) im.getRaster().getDataBuffer()).getData(), 0, all.length);
		try {
			Path out = Path.of(System.getProperty("user.dir"), "screenshots", "citymap.png");
			Files.createDirectories(out.getParent());
			ImageIO.write(im, "png", out.toFile());
			ImageIO.write(hill, "png", out.resolveSibling("cityhill.png").toFile());
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		System.out.println("[지도] " + (System.nanoTime() - t) / 1_000_000_000 + "초");
	}

	/** 네 칸 가운데 가장 많은 것. 비기면 건물과 길을 먼저 친다. */
	private static byte most(byte[] top, int at) {
		int[] n = new int[7];
		for (int k : new int[] {0, 1, 16, 17}) {
			n[top[at + k]] += 4;
		}
		n[ROOF] += n[ROOF] > 0 ? 2 : 0;
		n[ROAD] += n[ROAD] > 0 ? 1 : 0;
		byte best = 0;
		for (byte i = 1; i < 7; i++) {
			if (n[i] > n[best]) {
				best = i;
			}
		}
		return best;
	}

	private Bake() {
	}
}
