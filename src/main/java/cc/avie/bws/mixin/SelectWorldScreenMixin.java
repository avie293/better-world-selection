package cc.avie.bws.mixin;

import java.util.function.Consumer;

import cc.avie.bws.gui.WorldMenu;
import cc.avie.bws.gui.WorldMenuHolder;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SelectWorldScreen.class)
public abstract class SelectWorldScreenMixin extends Screen implements WorldMenuHolder {
	@Unique
	private static final int FOOTER_BUTTON_GAP = 8;

	@Shadow
	@Final
	private HeaderAndFooterLayout layout;

	// The opened menu, null if there is none
	@Unique
	private WorldMenu worldMenu;

	private SelectWorldScreenMixin(Component title) {
		super(title);
	}

	// The options of the selected world are in the world menu, only the other two buttons stay at the bottom.
	// Vanilla skips updating its buttons if they were not created.
	@Inject(method = "createFooterButtons", at = @At("HEAD"), cancellable = true)
	private void createSmallFooter(Consumer<WorldSelectionList.WorldListEntry> onPlay, WorldSelectionList list, CallbackInfo ci) {
		this.layout.setFooterHeight(HeaderAndFooterLayout.DEFAULT_HEADER_AND_FOOTER_HEIGHT);

		LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(FOOTER_BUTTON_GAP));
		footer.addChild(Button.builder(Component.translatable("selectWorld.create"),
				button -> CreateWorldScreen.openFresh(this.minecraft, list::returnToScreen)).build());
		footer.addChild(Button.builder(CommonComponents.GUI_BACK, button -> this.onClose()).build());
		ci.cancel();
	}

	@Override
	public void bws$openWorldMenu(WorldSelectionList.WorldListEntry entry, int buttonX, int buttonY, int buttonSize) {
		this.worldMenu = new WorldMenu(this.font, entry, buttonX, buttonY, buttonSize, this.height);
	}

	@Override
	public boolean bws$isWorldMenuOpen() {
		return this.worldMenu != null;
	}

	// The menu would be at the wrong position after resizing the window
	@Inject(method = "repositionElements", at = @At("HEAD"))
	private void closeMenuOnResize(CallbackInfo ci) {
		this.worldMenu = null;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		if (this.worldMenu != null) {
			// Draws the menu on top of everything else
			graphics.nextStratum();
			this.worldMenu.draw(graphics);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.worldMenu == null) {
			return super.mouseClicked(event, doubleClick);
		}
		if (this.worldMenu.click(event)) {
			this.worldMenu = null;
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		this.worldMenu = null;
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.worldMenu != null) {
			this.worldMenu = null;
			if (event.isEscape()) {
				return true;
			}
		}
		return super.keyPressed(event);
	}
}
