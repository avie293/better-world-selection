package cc.avie.bws.mixin;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import cc.avie.bws.BetterWorldSelection;
import cc.avie.bws.gui.WorldMenuHolder;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelSummary;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class WorldListEntryMixin extends WorldSelectionList.Entry {
	@Unique
	private static final int TEXT_COLOR = 0xFF808080;

	@Unique
	private static final int HARDCORE_COLOR = 0xFFFF0000;

	// Same color as the vanilla text for incompatible worlds
	@Unique
	private static final int OTHER_VERSION_COLOR = 0xFFFF5555;

	// Space between the world name and the last played date
	@Unique
	private static final int LINE_GAP = 4;

	// Space between the texts on the left and the info text
	@Unique
	private static final int INFO_MARGIN = 10;

	@Unique
	private static final Identifier MENU_ICON = Identifier.fromNamespaceAndPath(BetterWorldSelection.MOD_ID, "gui/buttons/3dot.png");

	@Unique
	private static final int MENU_ICON_SIZE = 16;

	@Unique
	private static final int MENU_BUTTON_SIZE = 20;

	// Space between the menu button and the right side of the entry
	@Unique
	private static final int MENU_BUTTON_MARGIN = 6;

	// Same colors as the frame around the selected world
	@Unique
	private static final int MENU_BACKGROUND_COLOR = 0xFF000000;

	@Unique
	private static final int MENU_BORDER_COLOR = 0xFF808080;

	@Unique
	private static final int MENU_BORDER_HOVERED_COLOR = 0xFFFFFFFF;

	@Shadow
	@Final
	private WorldSelectionList list;

	@Shadow
	@Final
	private LevelSummary summary;

	@Shadow
	@Final
	private StringWidget worldNameText;

	@Shadow
	@Final
	private StringWidget idAndLastPlayedText;

	@Shadow
	@Final
	private StringWidget infoText;

	@Shadow
	private int getTextX() {
		throw new AssertionError();
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void changeTexts(CallbackInfo ci) {
		// Broken worlds have no date, they keep the folder name
		long lastPlayed = this.summary.getLastPlayed();
		if (lastPlayed != -1L) {
			ZonedDateTime date = ZonedDateTime.ofInstant(Instant.ofEpochMilli(lastPlayed), ZoneId.systemDefault());
			this.idAndLastPlayedText.setMessage(Component.literal(WorldSelectionList.DATE_FORMAT.format(date)).withColor(TEXT_COLOR));
		}

		// Worlds that can't be played keep the vanilla text, it contains the reason
		if (!this.summary.isDisabled() && !this.isBroken()) {
			this.infoText.setMessage(this.createInfoText());
		}

		// Keep the texts on the left from running into the info text
		int rowWidth = this.list.getRowWidth();
		this.infoText.setMaxWidth(rowWidth / 3);
		int leftWidth = (rowWidth - this.infoText.getWidth()) / 2 - this.getTextX() - INFO_MARGIN;
		this.worldNameText.setMaxWidth(leftWidth);
		this.idAndLastPlayedText.setMaxWidth(leftWidth);
	}

	// These worlds have no game mode and no version, asking for them would crash
	@Unique
	private boolean isBroken() {
		return this.summary instanceof LevelSummary.CorruptedLevelSummary || this.summary instanceof LevelSummary.SymlinkLevelSummary;
	}

	@Unique
	private Component createInfoText() {
		// Worlds from another version can still be opened, but they get upgraded or may break
		if (this.summary.shouldBackup()) {
			return Component.translatable("selectWorld.incompatible.info", this.summary.getWorldVersionName()).withColor(OTHER_VERSION_COLOR);
		}
		if (this.summary.isHardcore()) {
			return Component.translatable("gameMode.hardcore").withColor(HARDCORE_COLOR);
		}
		return this.summary.getGameMode().getLongDisplayName().copy().withColor(TEXT_COLOR);
	}

	@WrapOperation(
		method = "extractContent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/StringWidget;setPosition(II)V")
	)
	private void moveTexts(StringWidget text, int x, int y, Operation<Void> original) {
		int top = this.getContentYMiddle() - (this.worldNameText.getHeight() + LINE_GAP + this.idAndLastPlayedText.getHeight()) / 2;

		if (text == this.worldNameText) {
			y = top;
		} else if (text == this.idAndLastPlayedText) {
			y = top + this.worldNameText.getHeight() + LINE_GAP;
		} else if (text == this.infoText) {
			x = (this.getContentX() + this.getContentRight() - text.getWidth()) / 2;
			y = this.getContentYMiddle() - text.getHeight() / 2;
		}
		original.call(text, x, y);
	}

	// Vanilla moves the play arrow to the left to make space for a warning icon, but draws no icon for worlds that only need an upgrade
	@WrapOperation(
		method = "extractContent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/LevelSummary;shouldBackup()Z")
	)
	private boolean centerPlayArrow(LevelSummary summary, Operation<Boolean> original) {
		boolean hasWarningIcon = summary.isDowngrade() || !SharedConstants.getCurrentVersion().stable();
		return original.call(summary) && hasWarningIcon;
	}

	// Not TAIL, vanilla returns early for broken worlds
	@Inject(method = "extractContent", at = @At("RETURN"))
	private void drawMenuButton(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
		// The world upload to Realms uses the same list, but has no menu
		if (!(this.list.getScreen() instanceof WorldMenuHolder)) {
			return;
		}

		int x = this.getMenuButtonX();
		int y = this.getMenuButtonY();
		boolean buttonHovered = hovered && this.isOverMenuButton(graphics.mouseX(), graphics.mouseY());
		int iconOffset = (MENU_BUTTON_SIZE - MENU_ICON_SIZE) / 2;

		graphics.fill(x, y, x + MENU_BUTTON_SIZE, y + MENU_BUTTON_SIZE, MENU_BACKGROUND_COLOR);
		graphics.outline(x, y, MENU_BUTTON_SIZE, MENU_BUTTON_SIZE, buttonHovered ? MENU_BORDER_HOVERED_COLOR : MENU_BORDER_COLOR);
		graphics.blit(GuiPipeline.TEXTURED, MENU_ICON, x + iconOffset, y + iconOffset, 0.0F, 0.0F,
				MENU_ICON_SIZE, MENU_ICON_SIZE, MENU_ICON_SIZE, MENU_ICON_SIZE);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void clickMenuButton(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (event.isLeftMouse() && this.isOverMenuButton(event.x(), event.y())
				&& this.list.getScreen() instanceof WorldMenuHolder holder) {
			WorldSelectionList.WorldListEntry entry = (WorldSelectionList.WorldListEntry) (Object) this;
			// Selecting a partly hidden world scrolls the list, this has to happen before the menu gets its position
			this.list.setSelected(entry);
			holder.bws$openWorldMenu(entry, this.getMenuButtonX(), this.getMenuButtonY(), MENU_BUTTON_SIZE);
			cir.setReturnValue(true);
		}
	}

	@Unique
	private int getMenuButtonX() {
		return this.getContentRight() - MENU_BUTTON_MARGIN - MENU_BUTTON_SIZE;
	}

	@Unique
	private int getMenuButtonY() {
		return this.getContentYMiddle() - MENU_BUTTON_SIZE / 2;
	}

	@Unique
	private boolean isOverMenuButton(double mouseX, double mouseY) {
		int x = this.getMenuButtonX();
		int y = this.getMenuButtonY();
		return mouseX >= x && mouseX < x + MENU_BUTTON_SIZE && mouseY >= y && mouseY < y + MENU_BUTTON_SIZE;
	}
}
