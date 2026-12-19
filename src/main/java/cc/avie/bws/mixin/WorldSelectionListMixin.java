package cc.avie.bws.mixin;

import java.util.List;

import cc.avie.bws.gui.CreateWorldEntry;
import cc.avie.bws.gui.WorldMenuHolder;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.world.level.storage.LevelSummary;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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

	// Always the first entry, no matter what is searched for
	@Inject(
		method = "fillLevels",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/worldselection/WorldSelectionList;clearEntries()V", shift = At.Shift.AFTER)
	)
	private void addCreateWorldEntry(String filter, List<LevelSummary> levels, CallbackInfo ci) {
		// The world upload to Realms uses the same list, but can't create worlds
		if (this.getScreen() instanceof WorldMenuHolder) {
			this.addEntry(new CreateWorldEntry(this.minecraft, (WorldSelectionList) (Object) this));
		}
	}

	// Cuts off the worlds below the pinned entry, so they don't show up behind it
	@Override
	protected void extractListItems(GuiGraphicsExtractor graphics) {
		CreateWorldEntry pinned = this.getPinnedEntry();
		if (pinned == null) {
			super.extractListItems(graphics);
			return;
		}

		this.extractItem(graphics, pinned);

		int top = pinned.getY() + pinned.getHeight();
		graphics.enableScissor(this.getX(), top, this.getRight(), this.getBottom());
		for (WorldSelectionList.Entry entry : this.children()) {
			if (entry != pinned && entry.getY() + entry.getHeight() > top && entry.getY() < this.getBottom()) {
				this.extractItem(graphics, entry);
			}
		}
		graphics.disableScissor();
	}

	// Vanilla only scrolls the selected world to the top of the list, where the pinned entry covers it
	@Inject(method = "setSelected(Lnet/minecraft/client/gui/screens/worldselection/WorldSelectionList$Entry;)V", at = @At("TAIL"))
	private void scrollBelowPinnedEntry(WorldSelectionList.Entry entry, CallbackInfo ci) {
		CreateWorldEntry pinned = this.getPinnedEntry();
		if (entry == null || pinned == null || entry == pinned) {
			return;
		}

		int covered = pinned.getY() + pinned.getHeight() - entry.getY();
		if (covered > 0) {
			this.setScrollAmount(this.scrollAmount() - covered);
		}
	}

	@Unique
	private CreateWorldEntry getPinnedEntry() {
		return !this.children().isEmpty() && this.children().getFirst() instanceof CreateWorldEntry pinned ? pinned : null;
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
