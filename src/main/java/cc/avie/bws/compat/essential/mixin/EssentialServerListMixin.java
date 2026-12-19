package cc.avie.bws.compat.essential.mixin;

import cc.avie.bws.compat.essential.EssentialTabButton;
import cc.avie.bws.compat.essential.EssentialTabs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// Only does something if Essential is installed
@Mixin(ServerSelectionList.class)
public abstract class EssentialServerListMixin extends ObjectSelectionList<ServerSelectionList.Entry> {
	@Unique
	private static final int SEPARATOR_HEIGHT = 2;

	private EssentialServerListMixin(Minecraft minecraft, int width, int height, int y, int entryHeight) {
		super(minecraft, width, height, y, entryHeight);
	}

	// Leaves out the line below the tabs, they have their own one
	@Override
	protected void extractListSeparators(GuiGraphicsExtractor graphics) {
		if (!EssentialTabs.isEnabled()) {
			super.extractListSeparators(graphics);
			return;
		}

		int top = this.getY() - SEPARATOR_HEIGHT;
		int tabsX = this.getX() + EssentialTabButton.getBarX(this.getWidth());
		int tabsRight = tabsX + EssentialTabButton.getBarWidth(this.getWidth());
		this.extractSeparatorsInside(graphics, this.getX(), top, tabsX, this.getY());
		this.extractSeparatorsInside(graphics, tabsRight, top, this.getRight(), this.getY());
		this.extractSeparatorsInside(graphics, this.getX(), this.getBottom(), this.getRight(), this.getBottom() + SEPARATOR_HEIGHT);
	}

	@Unique
	private void extractSeparatorsInside(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
		graphics.enableScissor(left, top, right, bottom);
		super.extractListSeparators(graphics);
		graphics.disableScissor();
	}
}
