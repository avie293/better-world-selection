package cc.avie.bws.playtime;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Shows a play time the same way in both lists.
 */
public final class PlayTimeText {
	private static final int COLOR = 0xFF808080;

	private PlayTimeText() {
	}

	/**
	 * @return for example "12h 34m", an empty text if there is no play time
	 */
	public static String format(long seconds) {
		if (seconds <= 0L) {
			return "";
		}
		long minutes = seconds / 60L;
		if (minutes == 0L) {
			return "<1m";
		}
		return minutes < 60L ? minutes + "m" : minutes / 60L + "h " + minutes % 60L + "m";
	}

	public static void drawRightAligned(GuiGraphicsExtractor graphics, Font font, String text, int right, int y) {
		graphics.text(font, text, right - font.width(text), y, COLOR);
	}
}
