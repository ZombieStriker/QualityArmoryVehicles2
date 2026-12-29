package me.zombie_striker.qav.ui;

import org.jetbrains.annotations.NotNull;

/**
 * Places characters at a fixed distance from the center of the screen. The final text has no width, so it is not moved
 * when its content changes.
 */
public final class GlyphLine {
	private final StringBuilder text = new StringBuilder();
	private int cursor = 0;

	/**
	 * @param x         the pixels from the center of the screen
	 * @param character the character to draw
	 * @param width     the width of the character in the font
	 */
	public @NotNull GlyphLine at(int x, int character, int width) {
		text.append(Glyphs.space(x - cursor)).append((char) character);
		cursor = x + width;
		return this;
	}

	public @NotNull String build() {
		return text + Glyphs.space(-cursor);
	}
}
