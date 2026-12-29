package cc.avie.bws.mixin;

import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import cc.avie.bws.group.EntryGroup;
import cc.avie.bws.group.FavoriteWorlds;
import cc.avie.bws.gui.MenuButton;
import cc.avie.bws.gui.WorldMenuHolder;
import cc.avie.bws.playtime.PlayTimeText;
import cc.avie.bws.playtime.WorldPlayTime;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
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

	// Space between the play time and the menu button
	@Unique
	private static final int PLAY_TIME_MARGIN = 10;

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
	@Final
	private Minecraft minecraft;

	// Empty if there is none
	@Unique
	private CompletableFuture<String> playTime;

	// Null if the info text is not the game mode
	@Unique
	private List<Component> gameModeTooltip;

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
		if (!this.summary.isDisabled() && !EntryGroup.isBroken(this.summary)) {
			this.infoText.setMessage(this.createInfoText());
			// Worlds from another version show their version instead
			if (!this.summary.shouldBackup()) {
				this.gameModeTooltip = this.createGameModeTooltip();
			}
		}
	}

	// Every frame, the list keeps its worlds when the window is resized
	@Inject(method = "extractContent", at = @At("HEAD"))
	private void updateTextWidths(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
		// Keep the texts on the left from running into the info text
		int rowWidth = this.list.getRowWidth();
		this.infoText.setMaxWidth(rowWidth / 3);
		int leftWidth = (rowWidth - this.infoText.getWidth()) / 2 - this.getTextX() - INFO_MARGIN;
		this.worldNameText.setMaxWidth(leftWidth);
		this.idAndLastPlayedText.setMaxWidth(leftWidth);
	}

	// Reads the file in the background, the statistics of many worlds would slow down the list
	@Inject(method = "<init>", at = @At("TAIL"))
	private void loadPlayTime(CallbackInfo ci) {
		if (EntryGroup.isBroken(this.summary)) {
			this.playTime = CompletableFuture.completedFuture("");
			return;
		}
		Path world = this.minecraft.getLevelSource().getLevelPath(this.summary.getLevelId());
		UUID player = this.minecraft.getUser().getProfileId();
		this.playTime = CompletableFuture.supplyAsync(() -> PlayTimeText.format(WorldPlayTime.read(world, player)), Util.ioPool());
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

	@Unique
	private List<Component> createGameModeTooltip() {
		Component gameMode = this.summary.isHardcore()
				? Component.translatable("selectWorld.gameMode.hardcore")
				: this.summary.getGameMode().getShortDisplayName();
		return List.of(
				CommonComponents.optionNameValue(Component.translatable("selectWorld.gameMode"), gameMode),
				CommonComponents.optionStatus(Component.translatable("selectWorld.commands"), this.summary.hasCommands()),
				// The vanilla text already ends with a colon
				Component.translatable("selectWorld.version").append(" ").append(this.summary.getWorldVersionName())
		);
	}

	@Inject(method = "extractContent", at = @At("RETURN"))
	private void showGameModeTooltip(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
		if (!hovered || this.gameModeTooltip == null) {
			return;
		}
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		int x = this.infoText.getX();
		int y = this.infoText.getY();
		if (mouseX >= x && mouseX < x + this.infoText.getWidth() && mouseY >= y && mouseY < y + this.infoText.getHeight()) {
			graphics.setComponentTooltipForNextFrame(this.minecraft.font, this.gameModeTooltip, mouseX, mouseY);
		}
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
		if (this.list.getScreen() instanceof WorldMenuHolder) {
			MenuButton.draw(graphics, this, hovered);
			PlayTimeText.drawRightAligned(graphics, this.minecraft.font, this.playTime.getNow(""),
					MenuButton.getX(this) - PLAY_TIME_MARGIN, this.getContentYMiddle() - this.minecraft.font.lineHeight / 2);
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void clickMenuButton(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (event.isLeftMouse() && MenuButton.isMouseOver(this, event.x(), event.y())
				&& this.list.getScreen() instanceof WorldMenuHolder holder) {
			holder.bws$openMenu((WorldSelectionList.WorldListEntry) (Object) this);
			cir.setReturnValue(true);
		}
	}


	// A new world could get the same folder name
	@Inject(method = "doDeleteWorld", at = @At("TAIL"))
	private void removeFavorite(CallbackInfo ci) {
		FavoriteWorlds.remove(this.summary.getLevelId());
	}
}
