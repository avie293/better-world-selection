package cc.avie.bws.mixin;

import java.util.List;
import java.util.function.Consumer;

import cc.avie.bws.group.FavoriteWorlds;
import cc.avie.bws.gui.DropdownMenu;
import cc.avie.bws.gui.GroupedList;
import cc.avie.bws.gui.WorldMenuHolder;

import com.mojang.blaze3d.Blaze3D;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SelectWorldScreen.class)
public abstract class SelectWorldScreenMixin extends Screen implements WorldMenuHolder {
	@Shadow
	@Final
	private HeaderAndFooterLayout layout;

	@Shadow
	private WorldSelectionList list;

	// The opened menu, null if there is none
	@Unique
	private DropdownMenu menu;

	private SelectWorldScreenMixin(Component title) {
		super(title);
	}

	// The world options are in the world menu and new worlds are created in the list, only the back button stays at the bottom.
	// Vanilla skips updating its buttons if they were not created.
	@Inject(method = "createFooterButtons", at = @At("HEAD"), cancellable = true)
	private void createSmallFooter(Consumer<WorldSelectionList.WorldListEntry> onPlay, WorldSelectionList list, CallbackInfo ci) {
		this.layout.setFooterHeight(HeaderAndFooterLayout.DEFAULT_HEADER_AND_FOOTER_HEIGHT);
		this.layout.addToFooter(Button.builder(CommonComponents.GUI_BACK, button -> this.onClose()).build());
		ci.cancel();
	}

	@Override
	public void bws$openMenu(WorldSelectionList.WorldListEntry entry) {
		// Selecting a partly hidden world scrolls the list, this has to happen before the menu gets its position
		this.list.setSelected(entry);

		LevelSummary summary = entry.getLevelSummary();
		this.menu = new DropdownMenu(this.font, List.of(
				new DropdownMenu.Item(summary.primaryActionMessage(), summary.primaryActionActive(), entry::joinWorld),
				DropdownMenu.Item.favorite(FavoriteWorlds.contains(summary.getLevelId()), () -> this.toggleFavorite(summary)),
				new DropdownMenu.Item(Component.translatable("selectWorld.edit"), summary.canEdit(), entry::editWorld),
				new DropdownMenu.Item(Component.translatable("selectWorld.recreate"), summary.canRecreate(), entry::recreateWorld),
				new DropdownMenu.Item(Component.translatable("selectWorld.edit.openFolder"), true, () -> this.openFolder(summary)),
				new DropdownMenu.Item(Component.translatable("selectWorld.delete"), summary.canDelete(), entry::deleteWorld)
		), entry, this.height);
	}

	@Override
	public boolean bws$isMenuOpen() {
		return this.menu != null;
	}

	@Unique
	private void toggleFavorite(LevelSummary summary) {
		FavoriteWorlds.toggle(summary.getLevelId());
		((GroupedList) this.list).bws$regroup();
	}

	@Unique
	private void openFolder(LevelSummary summary) {
		Blaze3D.openPath(this.minecraft.getLevelSource().getLevelPath(summary.getLevelId()));
	}

	// The menu would be at the wrong position after resizing the window
	@Inject(method = "repositionElements", at = @At("HEAD"))
	private void closeMenuOnResize(CallbackInfo ci) {
		this.menu = null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		if (this.menu != null) {
			// Draws the menu on top of everything else
			graphics.nextStratum();
			this.menu.draw(graphics);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.menu == null) {
			return super.mouseClicked(event, doubleClick);
		}
		if (this.menu.click(event)) {
			this.menu = null;
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		this.menu = null;
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.menu != null) {
			this.menu = null;
			if (event.isEscape()) {
				return true;
			}
		}
		return super.keyPressed(event);
	}
}
