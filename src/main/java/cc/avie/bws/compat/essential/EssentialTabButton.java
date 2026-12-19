package cc.avie.bws.compat.essential;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Shows a tab button of Essential in the style of the tabs in the world creation screen.
 */
public class EssentialTabButton extends AbstractButton {
	public static final int TAB_COUNT = 3;

	// Same values as in MenuTabBar
	private static final int HEIGHT = 24;
	private static final int MAX_BAR_WIDTH = 400;
	private static final int BAR_MARGIN = 14;
	private static final int SELECTED_OFFSET = 3;
	private static final int BORDER = 2;
	private static final int TEXT_MARGIN = 1;
	private static final int UNDERLINE_MARGIN = 2;

	private static final int UNDERLINE_COLOR = 0xFFFFFFFF;

	private static final WidgetSprites SPRITES = new WidgetSprites(
		Identifier.withDefaultNamespace("widget/tab_selected"),
		Identifier.withDefaultNamespace("widget/tab"),
		Identifier.withDefaultNamespace("widget/tab_selected_highlighted"),
		Identifier.withDefaultNamespace("widget/tab_highlighted")
	);

	// Not visible, Essential still changes its text and state
	private final Button original;

	/**
	 * @param bottom the end of the header, the tab stands on it
	 */
	public EssentialTabButton(Button original, int index, int screenWidth, int bottom) {
		super(getBarX(screenWidth) + index * getTabWidth(screenWidth), bottom - HEIGHT, getTabWidth(screenWidth), HEIGHT, original.getMessage());
		this.original = original;
		// Essential places other things next to its buttons
		original.setRectangle(this.getWidth(), this.getHeight(), this.getX(), this.getY());
	}

	/**
	 * @return the left side of the first tab
	 */
	public static int getBarX(int screenWidth) {
		return (screenWidth - getBarWidth(screenWidth)) / 2;
	}

	/**
	 * @return the width of all tabs together
	 */
	public static int getBarWidth(int screenWidth) {
		return getTabWidth(screenWidth) * TAB_COUNT;
	}

	private static int getTabWidth(int screenWidth) {
		return Mth.roundToward((Math.min(MAX_BAR_WIDTH, screenWidth) - BAR_MARGIN * 2) / TAB_COUNT, 2);
	}

	// Essential turns off the button of the opened tab
	private boolean isSelected() {
		return !this.original.active;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		if (!this.isSelected()) {
			this.original.onPress(input);
		}
	}

	// The tabs of vanilla are silent as well
	@Override
	public void playDownSound(SoundManager soundManager) {
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		// The number of friends can change. Only the text is used, it would be gray for the opened tab otherwise.
		this.setMessage(Component.literal(this.original.getMessage().getString()));

		boolean selected = this.isSelected();
		graphics.blitSprite(GuiPipeline.TEXTURED, SPRITES.get(selected, this.isHighlighted()), this.getX(), this.getY(), this.getWidth(), this.getHeight());
		if (selected) {
			this.drawBackground(graphics);
			this.drawUnderline(graphics);
		}

		int textY = this.getY() + (selected ? 0 : SELECTED_OFFSET);
		graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE)
			.acceptScrollingWithDefaultCenter(this.getMessage(), this.getX() + TEXT_MARGIN, this.getRight() - TEXT_MARGIN, textY, this.getBottom());
	}

	// Same background as the list, so the opened tab blends into it
	private void drawBackground(GuiGraphicsExtractor graphics) {
		Identifier texture = Minecraft.getInstance().level == null ? Screen.MENU_LIST_BACKGROUND : Screen.INWORLD_MENU_LIST_BACKGROUND;
		int x = this.getX() + BORDER;
		int y = this.getY() + BORDER;
		Screen.extractMenuBackgroundTexture(graphics, texture, x, y, 0.0F, 0.0F, this.getRight() - BORDER - x, this.getBottom() - y);
	}

	private void drawUnderline(GuiGraphicsExtractor graphics) {
		int width = Math.min(Minecraft.getInstance().font.width(this.getMessage()), this.getWidth() - UNDERLINE_MARGIN * 2);
		int x = this.getX() + (this.getWidth() - width) / 2;
		int y = this.getBottom() - UNDERLINE_MARGIN;
		graphics.fill(x, y, x + width, y + 1, UNDERLINE_COLOR);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
