package cc.avie.bws.mixin;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelSummary;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class WorldListEntryMixin extends WorldSelectionList.Entry {
	@Unique
	private static final int TEXT_COLOR = 0xFF808080;

	@Unique
	private static final int HARDCORE_COLOR = 0xFFFF0000;

	// Space between the world name and the last played date
	@Unique
	private static final int LINE_GAP = 4;

	// Space between the info text and the right side of the entry
	@Unique
	private static final int INFO_MARGIN = 10;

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
		if (!this.summary.isDisabled()) {
			this.infoText.setMessage(this.getGameModeText());
		}

		// Keep the texts on the left from running into the info text
		int rowWidth = this.list.getRowWidth();
		this.infoText.setMaxWidth(rowWidth / 2);
		int leftWidth = rowWidth - this.getTextX() - this.infoText.getWidth() - INFO_MARGIN * 2;
		this.worldNameText.setMaxWidth(leftWidth);
		this.idAndLastPlayedText.setMaxWidth(leftWidth);
	}

	@Unique
	private Component getGameModeText() {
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
			x = this.getContentRight() - INFO_MARGIN - text.getWidth();
			y = this.getContentYMiddle() - text.getHeight() / 2;
		}
		original.call(text, x, y);
	}
}
