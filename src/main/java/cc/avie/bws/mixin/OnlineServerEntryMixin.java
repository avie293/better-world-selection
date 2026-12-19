package cc.avie.bws.mixin;

import java.util.List;

import cc.avie.bws.gui.GroupedServerList;
import cc.avie.bws.gui.MenuButton;
import cc.avie.bws.gui.ServerMenuHolder;
import cc.avie.bws.playtime.PlayTimeText;
import cc.avie.bws.playtime.ServerPlayTime;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerSelectionList.OnlineServerEntry.class)
public abstract class OnlineServerEntryMixin extends ServerSelectionList.Entry {
	// Vanilla values: space for the server icon, size of the ping icon and the space next to it
	@Unique
	private static final int TEXT_OFFSET = 35;

	@Unique
	private static final int PING_ICON_WIDTH = 10;

	@Unique
	private static final int PING_ICON_MARGIN = 5;

	// Space between the description, the player count and the menu button
	@Unique
	private static final int MARGIN = 10;

	// Moves the ping icon and the player count from the top to the middle of the entry
	@Unique
	private static final int STATUS_OFFSET = 11;

	// Same with the play time below it
	@Unique
	private static final int STATUS_OFFSET_WITH_PLAY_TIME = 5;

	@Unique
	private static final int PLAY_TIME_Y = 18;

	@Shadow
	@Final
	private JoinMultiplayerScreen screen;

	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	@Final
	private ServerData serverData;

	// Empty if there is none
	@Unique
	private String playTime = "";

	// The time only changes while playing, the list is created again afterwards. Editing a server changes its address,
	// but creates the list again as well.
	@Inject(method = "<init>", at = @At("TAIL"))
	private void loadPlayTime(CallbackInfo ci) {
		this.playTime = PlayTimeText.format(ServerPlayTime.get(this.minecraft, this.serverData.ip));
	}

	@WrapOperation(
		method = "extractContent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V")
	)
	private void shortenName(GuiGraphicsExtractor graphics, Font font, String name, int x, int y, int color, Operation<Void> original) {
		original.call(graphics, font, font.plainSubstrByWidth(name, this.getLeftTextWidth()), x, y, color);
	}

	@WrapOperation(
		method = "extractContent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;split(Lnet/minecraft/network/chat/FormattedText;I)Ljava/util/List;")
	)
	private List<FormattedCharSequence> wrapDescription(Font font, FormattedText text, int width, Operation<List<FormattedCharSequence>> original) {
		return original.call(font, text, this.getLeftTextWidth());
	}

	// Keeps the name and the description from running into the player count
	@Unique
	private int getLeftTextWidth() {
		boolean incompatible = this.serverData.state() == ServerData.State.INCOMPATIBLE;
		Component status = incompatible ? this.serverData.version : this.serverData.status;
		int statusWidth = status == null ? 0 : this.minecraft.font.width(status);

		int rightWidth = Math.max(statusWidth + PING_ICON_MARGIN + PING_ICON_WIDTH, this.minecraft.font.width(this.playTime));
		int rightX = MenuButton.getX(this) - MARGIN - rightWidth;
		return Math.max(rightX - MARGIN - this.getContentX() - TEXT_OFFSET, this.getContentWidth() / 4);
	}

	// Moves the ping icon, the player count and their tooltips next to the menu button
	@ModifyExpressionValue(
		method = "extractContent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList$OnlineServerEntry;getContentRight()I")
	)
	private int moveStatusToMenuButton(int original) {
		return MenuButton.getX(this) - MARGIN + PING_ICON_MARGIN;
	}

	@ModifyExpressionValue(
		method = "extractContent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList$OnlineServerEntry;getContentY()I"),
		slice = @Slice(
			from = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList$OnlineServerEntry;getContentRight()I"),
			to = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setTooltipForNextFrame(Ljava/util/List;II)V")
		)
	)
	private int moveStatusToMiddle(int original) {
		return original + (this.playTime.isEmpty() ? STATUS_OFFSET : STATUS_OFFSET_WITH_PLAY_TIME);
	}

	// Vanilla only checks the mouse position, but the server could be behind the menu or the pinned entry
	@WrapOperation(
		method = "extractContent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setTooltipForNextFrame(Lnet/minecraft/network/chat/Component;II)V")
	)
	private void hidePingTooltip(GuiGraphicsExtractor graphics, Component tooltip, int x, int y, Operation<Void> original, @Local(argsOnly = true) boolean hovered) {
		if (hovered) {
			original.call(graphics, tooltip, x, y);
		}
	}

	@WrapOperation(
		method = "extractContent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setTooltipForNextFrame(Ljava/util/List;II)V")
	)
	private void hidePlayersTooltip(GuiGraphicsExtractor graphics, List<FormattedCharSequence> tooltip, int x, int y, Operation<Void> original, @Local(argsOnly = true) boolean hovered) {
		if (hovered) {
			original.call(graphics, tooltip, x, y);
		}
	}

	// Vanilla uses the position in the whole list for the move arrows. Servers only move inside of their group, so all
	// positions are the ones in the group instead.
	@ModifyExpressionValue(
		method = {"extractContent", "keyPressed", "mouseClicked"},
		at = @At(value = "INVOKE", target = "Ljava/util/List;indexOf(Ljava/lang/Object;)I")
	)
	private int getPositionInGroup(int original) {
		return this.getGroup().indexOf((Object) this);
	}

	@WrapOperation(
		method = {"extractContent", "keyPressed", "mouseClicked"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ServerList;size()I")
	)
	private int getGroupSize(ServerList servers, Operation<Integer> original) {
		return this.getGroup().size();
	}

	@Inject(method = "swap", at = @At("HEAD"), cancellable = true)
	private void swapInGroup(int from, int to, CallbackInfo ci) {
		List<ServerSelectionList.OnlineServerEntry> group = this.getGroup();
		this.getList().bws$swap(group.get(from), group.get(to));
		ci.cancel();
	}

	@Unique
	private List<ServerSelectionList.OnlineServerEntry> getGroup() {
		return this.getList().bws$getGroup((ServerSelectionList.OnlineServerEntry) (Object) this);
	}

	@Unique
	private GroupedServerList getList() {
		return (GroupedServerList) ((JoinMultiplayerScreenAccessor) this.screen).bws$getServerSelectionList();
	}

	@Inject(method = "extractContent", at = @At("RETURN"))
	private void drawMenuButton(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
		MenuButton.draw(graphics, this, hovered);
		PlayTimeText.drawRightAligned(graphics, this.minecraft.font, this.playTime, MenuButton.getX(this) - MARGIN, this.getContentY() + PLAY_TIME_Y);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void clickMenuButton(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (event.isLeftMouse() && MenuButton.isMouseOver(this, event.x(), event.y())) {
			((ServerMenuHolder) this.screen).bws$openMenu(this);
			cir.setReturnValue(true);
		}
	}

}
