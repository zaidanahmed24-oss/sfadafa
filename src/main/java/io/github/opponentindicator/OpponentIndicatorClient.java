package io.github.opponentindicator;

import io.github.opponentindicator.config.IndicatorConfig;
import io.github.opponentindicator.render.IndicatorHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OpponentIndicatorClient implements ClientModInitializer {
	public static final String MOD_ID = "opponentindicator";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		IndicatorConfig.load();
		// addFirst draws behind every vanilla HUD element, so the hotbar and chat stay on top.
		HudElementRegistry.addFirst(Identifier.of(MOD_ID, "indicators"), IndicatorHud::render);
	}
}
