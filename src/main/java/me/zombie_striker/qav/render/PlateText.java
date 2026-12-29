package me.zombie_striker.qav.render;

import me.zombie_striker.qav.ui.Glyphs;
import org.bukkit.ChatColor;
import org.jetbrains.annotations.NotNull;

/**
 * Writes with the letters of the license plates, that are in the font of the resource pack with the same pixels of the
 * model of the plate.
 */
final class PlateText {
	static final int MODEL = 56;
	/** The size of the texture of the plate */
	static final int PLATE_WIDTH = 176, PLATE_HEIGHT = 32;
	/** From the center of the plate to the one of the text, that is on the right of the blue strip */
	static final float OFFSET_X = 10.5f, OFFSET_Y = 0;
	private static final int FIRST = 0xE95C;
	private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-";
	private static final int SPACING = 2, SPACE = 9;

	private PlateText() {
	}

	static @NotNull String write(@NotNull String plate) {
		StringBuilder text = new StringBuilder(ChatColor.WHITE.toString());
		for (int i = 0; i < plate.length(); i++) {
			int letter = LETTERS.indexOf(plate.charAt(i));
			if (letter < 0) text.append(Glyphs.space(SPACE));
			else text.append((char) (FIRST + letter));
			if (i < plate.length() - 1) text.append(Glyphs.space(SPACING));
		}
		return text.toString();
	}
}
