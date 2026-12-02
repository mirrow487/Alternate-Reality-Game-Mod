package com.mirrow.argmod.client;

import java.util.HashMap;
import java.util.Map;

/** Tiny 5x7 pixel font for the VCR on-screen display. */
final class OsdFont {
	private static final Map<Character, int[]> GLYPHS = new HashMap<>();

	static {
		put(' ', 0, 0, 0, 0, 0, 0, 0);
		put('!', 4, 4, 4, 4, 4, 0, 4);
		put('#', 31, 31, 31, 31, 31, 31, 31);
		put('\'', 4, 4, 8, 0, 0, 0, 0);
		put(',', 0, 0, 0, 0, 12, 4, 8);
		put('-', 0, 0, 0, 31, 0, 0, 0);
		put('.', 0, 0, 0, 0, 0, 12, 12);
		put('/', 1, 1, 2, 4, 8, 16, 16);
		put('0', 14, 17, 19, 21, 25, 17, 14);
		put('1', 4, 12, 4, 4, 4, 4, 14);
		put('2', 14, 17, 1, 2, 4, 8, 31);
		put('3', 31, 2, 4, 2, 1, 17, 14);
		put('4', 2, 6, 10, 18, 31, 2, 2);
		put('5', 31, 16, 30, 1, 1, 17, 14);
		put('6', 6, 8, 16, 30, 17, 17, 14);
		put('7', 31, 1, 2, 4, 8, 8, 8);
		put('8', 14, 17, 17, 14, 17, 17, 14);
		put('9', 14, 17, 17, 15, 1, 2, 12);
		put(':', 0, 4, 4, 0, 4, 4, 0);
		put('<', 1, 3, 7, 15, 7, 3, 1);
		put('>', 16, 24, 28, 30, 28, 24, 16);
		put('?', 14, 17, 1, 2, 4, 0, 4);
		put('A', 14, 17, 17, 31, 17, 17, 17);
		put('B', 30, 17, 17, 30, 17, 17, 30);
		put('C', 14, 17, 16, 16, 16, 17, 14);
		put('D', 30, 17, 17, 17, 17, 17, 30);
		put('E', 31, 16, 16, 30, 16, 16, 31);
		put('F', 31, 16, 16, 30, 16, 16, 16);
		put('G', 14, 17, 16, 23, 17, 17, 15);
		put('H', 17, 17, 17, 31, 17, 17, 17);
		put('I', 14, 4, 4, 4, 4, 4, 14);
		put('J', 7, 2, 2, 2, 2, 18, 12);
		put('K', 17, 18, 20, 24, 20, 18, 17);
		put('L', 16, 16, 16, 16, 16, 16, 31);
		put('M', 17, 27, 21, 21, 17, 17, 17);
		put('N', 17, 25, 21, 19, 17, 17, 17);
		put('O', 14, 17, 17, 17, 17, 17, 14);
		put('P', 30, 17, 17, 30, 16, 16, 16);
		put('Q', 14, 17, 17, 17, 21, 18, 13);
		put('R', 30, 17, 17, 30, 20, 18, 17);
		put('S', 15, 16, 16, 14, 1, 1, 30);
		put('T', 31, 4, 4, 4, 4, 4, 4);
		put('U', 17, 17, 17, 17, 17, 17, 14);
		put('V', 17, 17, 17, 17, 17, 10, 4);
		put('W', 17, 17, 17, 21, 21, 21, 10);
		put('X', 17, 17, 10, 4, 10, 17, 17);
		put('Y', 17, 17, 10, 4, 4, 4, 4);
		put('Z', 31, 1, 2, 4, 8, 16, 31);
		put('|', 27, 27, 27, 27, 27, 27, 27);
	}

	private OsdFont() {
	}

	private static void put(char c, int... rows) {
		GLYPHS.put(c, rows);
	}

	static int width(String text, int scale) {
		return text.isEmpty() ? 0 : (text.length() * 6 - 1) * scale;
	}

	/** Draws text into an ARGB buffer with a 1px dark drop shadow. */
	static void draw(int[] buf, int w, int h, String text, int x, int y, int scale, int color) {
		drawRaw(buf, w, h, text, x + scale, y + scale, scale, 0xFF101010);
		drawRaw(buf, w, h, text, x, y, scale, color);
	}

	private static void drawRaw(int[] buf, int w, int h, String text, int x, int y, int scale, int color) {
		int cx = x;
		for (int i = 0; i < text.length(); i++) {
			int[] g = GLYPHS.get(Character.toUpperCase(text.charAt(i)));
			if (g != null) {
				for (int row = 0; row < 7; row++) {
					for (int col = 0; col < 5; col++) {
						if ((g[row] >> (4 - col) & 1) != 0) {
							for (int sy = 0; sy < scale; sy++) {
								for (int sx = 0; sx < scale; sx++) {
									int px = cx + col * scale + sx;
									int py = y + row * scale + sy;
									if (px >= 0 && py >= 0 && px < w && py < h) {
										buf[py * w + px] = color;
									}
								}
							}
						}
					}
				}
			}
			cx += 6 * scale;
		}
	}
}
