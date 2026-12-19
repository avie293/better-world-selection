package cc.avie.bws;

import cc.avie.bws.playtime.ServerPlayTime;

import net.fabricmc.api.ClientModInitializer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BetterWorldSelection implements ClientModInitializer {
	public static final String MOD_ID = "better-world-selection";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		ServerPlayTime.register();
	}
}
