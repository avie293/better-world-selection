package cc.avie.bws.mixin;

import java.util.List;

import cc.avie.bws.compat.essential.EssentialServers;
import cc.avie.bws.compat.essential.EssentialTabs;
import cc.avie.bws.gui.GroupedServerList;
import cc.avie.bws.gui.MenuButton;
import cc.avie.bws.gui.ServerMenuHolder;
import cc.avie.bws.gui.ServerStatusLayout;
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
public abstract class OnlineServerEntryMixin extends ServerSelectionList.Entry implements ServerStatusLayout {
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

	// Essential shows the heads of friends at the top, the player count and the play time are below them
	@Unique
	private static final int PLAY_TIME_Y_WITH_FRIENDS = 23;

	// The player count is at the top there
	@Unique
	private static final int PLAY_TIME_Y_WITHOUT_MENU = 12;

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
		int rightWidth = Math.max(this.bws$getStatusWidth() + PING_ICON_MARGIN + PING_ICON_WIDTH, this.minecraft.font.width(this.playTime));
		int rightX = this.bws$getStatusRight() - rightWidth;
		return Math.max(rightX - MARGIN - this.getContentX() - TEXT_OFFSET, this.getContentWidth() / 4);
	}

	@Override
	public int bws$getStatusWidth() {
		boolean incompatible = this.serverData.state() == ServerData.State.INCOMPATIBLE;
		Component status = incompatible ? this.serverData.version : this.serverData.status;
		return status == null ? 0 : this.minecraft.font.width(status);
	}

	@Override
	public int bws$getStatusRight() {
		return EssentialTabs.hasServerMenu() ? MenuButton.getX(this) - MARGIN : this.getContentRight() - PING_ICON_MARGIN;
	}

	// Moves the ping icon, the player count and their tooltips next to the menu button
	@ModifyExpressionValue(
		method = "extractContent",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/multiplayer/ServerSelectionList$OnlineServerEntry;getContentRight()I")
	)
	private int moveStatusToMenuButton(int original) {
		return this.bws$getStatusRight() + PING_ICON_MARGIN;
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
		if (!EssentialTabs.hasServerMenu()) {
			return original;
		}
		boolean middle = this.playTime.isEmpty() || EssentialServers.hasFriends(this);
		return original + (middle ? STATUS_OFFSET : STATUS_OFFSET_WITH_PLAY_TIME);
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
		ServerSelectionList.OnlineServerEntry self = (ServerSelectionList.OnlineServerEntry) (Object) this;
		// The servers of Essential have a fixed order, alone in a group there is nowhere to move
		return EssentialTabs.isCustomTabOpen() ? List.of(self) : this.getList().bws$getGroup(self);
	}

	@Unique
	private GroupedServerList getList() {
		return (GroupedServerList) ((JoinMultiplayerScreenAccessor) this.screen).bws$getServerSelectionList();
	}

	@Inject(method = "extractContent", at = @At("RETURN"))
	private void drawMenuButton(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
		int playTimeY = PLAY_TIME_Y_WITHOUT_MENU;
		if (EssentialTabs.hasServerMenu()) {
			MenuButton.draw(graphics, this, hovered);
			playTimeY = EssentialServers.hasFriends(this) ? PLAY_TIME_Y_WITH_FRIENDS : PLAY_TIME_Y;
		}
		PlayTimeText.drawRightAligned(graphics, this.minecraft.font, this.playTime, this.bws$getStatusRight(), this.getContentY() + playTimeY);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void clickMenuButton(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (EssentialTabs.hasServerMenu() && event.isLeftMouse() && MenuButton.isMouseOver(this, event.x(), event.y())) {
			((ServerMenuHolder) this.screen).bws$openMenu(this);
			cir.setReturnValue(true);
		}
	}

}
