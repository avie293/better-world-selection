package cc.avie.bws.mixin;

import cc.avie.bws.gui.WorldMenuHolder;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WorldSelectionList.class)
public abstract class WorldSelectionListMixin extends ObjectSelectionList<WorldSelectionList.Entry> {
	// Space on both sides of the entries, the scrollbar (6 wide) has to fit into the right one
	@Unique
	private static final int SIDE_MARGIN = 10;

	@Unique
	private static final int SCROLLBAR_GAP = 2;

	@Shadow
	public abstract Screen getScreen();

	private WorldSelectionListMixin(Minecraft minecraft, int width, int height, int y, int entryHeight) {
		super(minecraft, width, height, y, entryHeight);
	}

	@ModifyReturnValue(method = "getRowWidth", at = @At("RETURN"))
	private int useFullWidth(int original) {
		return this.width - SIDE_MARGIN * 2;
	}

	// Vanilla places the scrollbar further away from the entries, which would be off the screen here
	@Override
	protected int scrollBarX() {
		return this.getRowRight() + SCROLLBAR_GAP;
	}

	// The worlds behind an opened menu should not react to the mouse
	@Override
	public boolean isMouseOver(double mouseX, double mouseY) {
		if (this.getScreen() instanceof WorldMenuHolder holder && holder.bws$isWorldMenuOpen()) {
			return false;
		}
		return super.isMouseOver(mouseX, mouseY);
	}
}
