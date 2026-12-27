package cc.avie.bws.mixin;

import java.util.List;
import java.util.function.Consumer;

import cc.avie.bws.group.EntryGroup;
import cc.avie.bws.gui.CreateWorldEntry;
import cc.avie.bws.gui.GroupHeader;
import cc.avie.bws.gui.SmoothScroll;
import cc.avie.bws.gui.StickyHeader;
import cc.avie.bws.gui.GroupedList;
import cc.avie.bws.gui.WorldGroupHeader;
import cc.avie.bws.gui.WorldMenuHolder;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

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
public abstract class WorldSelectionListMixin extends ObjectSelectionList<WorldSelectionList.Entry> implements GroupedList {
	// Space on both sides of the entries, the scrollbar (6 wide) has to fit into the right one
	@Unique
	private static final int SIDE_MARGIN = 10;

	@Unique
	private static final int SCROLLBAR_GAP = 2;

	@Shadow
	private String filter;

	// Null until the worlds are loaded
	@Shadow
	private List<LevelSummary> currentlyDisplayedLevels;

	@Shadow
	public abstract Screen getScreen();

	@Shadow
	private void fillLevels(String filter, List<LevelSummary> levels) {
		throw new AssertionError();
	}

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

	@WrapOperation(method = "fillLevels", at = @At(value = "INVOKE", target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V"))
	private void addInGroups(List<WorldSelectionList.Entry> worlds, Consumer<WorldSelectionList.Entry> addEntry, Operation<Void> original) {
		if (!(this.getScreen() instanceof WorldMenuHolder)) {
			original.call(worlds, addEntry);
			return;
		}

		for (EntryGroup group : EntryGroup.values()) {
			List<WorldSelectionList.Entry> inGroup = worlds.stream().filter(world -> EntryGroup.of(world.getLevelSummary()) == group).toList();
			if (!inGroup.isEmpty()) {
				this.addEntry(new WorldGroupHeader(this.minecraft.font, group.getWorldLabel()), GroupHeader.HEIGHT);
				original.call(inGroup, addEntry);
			}
		}
	}

	@Override
	public void bws$regroup() {
		if (this.currentlyDisplayedLevels != null) {
			double scrollAmount = this.scrollAmount();
			this.fillLevels(this.filter, this.currentlyDisplayedLevels);
			this.setScrollAmount(scrollAmount);
		}
	}

	@Unique
	private final SmoothScroll smoothScroll = new SmoothScroll();

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (!this.isVisible() || !this.scrollable()) {
			return false;
		}
		this.smoothScroll.scroll(this, -scrollY * this.scrollRate());
		return true;
	}

	// Cuts off the worlds below the pinned entry and the title of their group, so they don't show up behind them
	@Override
	protected void extractListItems(GuiGraphicsExtractor graphics) {
		this.smoothScroll.tick(this);

		CreateWorldEntry pinned = this.getPinnedEntry();
		if (pinned == null) {
			super.extractListItems(graphics);
			return;
		}

		this.extractItem(graphics, pinned);

		int top = pinned.getY() + pinned.getHeight();
		StickyHeader sticky = StickyHeader.find(this.children(), top);
		int visibleTop = sticky == null ? top : sticky.bottom();
		graphics.enableScissor(this.getX(), visibleTop, this.getRight(), this.getBottom());
		for (WorldSelectionList.Entry entry : this.children()) {
			if (entry != pinned && entry.getY() + entry.getHeight() > visibleTop && entry.getY() < this.getBottom()) {
				if (entry instanceof GroupHeader) {
					// Without the frame of a hovered or selected world
					entry.extractContent(graphics, false);
				} else {
					this.extractItem(graphics, entry);
				}
			}
		}
		graphics.disableScissor();

		if (sticky != null) {
			graphics.enableScissor(this.getX(), top, this.getRight(), visibleTop);
			sticky.header().extractAt(graphics, sticky.y());
			graphics.disableScissor();
		}
	}

	@Override
	public boolean bws$isOverStickyHeader(double mouseY) {
		CreateWorldEntry pinned = this.getPinnedEntry();
		if (pinned == null) {
			return false;
		}
		int top = pinned.getY() + pinned.getHeight();
		return mouseY >= top && mouseY < StickyHeader.visibleTop(this.children(), top);
	}

	// Vanilla only scrolls the selected world to the top of the list, where the pinned entry and the title cover it
	@Inject(method = "setSelected(Lnet/minecraft/client/gui/screens/worldselection/WorldSelectionList$Entry;)V", at = @At("TAIL"))
	private void scrollBelowPinnedEntry(WorldSelectionList.Entry entry, CallbackInfo ci) {
		CreateWorldEntry pinned = this.getPinnedEntry();
		if (entry == null || pinned == null || entry == pinned) {
			return;
		}

		// Room for the title of its group as well
		int title = StickyHeader.isInGroup(this.children(), entry) ? GroupHeader.HEIGHT : 0;
		int covered = pinned.getY() + pinned.getHeight() + title - entry.getY();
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
		if (this.getScreen() instanceof WorldMenuHolder holder && holder.bws$isMenuOpen()) {
			return false;
		}
		return super.isMouseOver(mouseX, mouseY);
	}
}
