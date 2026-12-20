package io.github.opponentindicator.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.opponentindicator.OpponentIndicatorClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Settings, stored in config/opponentindicator.json. The renderer reads them live every frame. */
public final class IndicatorConfig {
	public static final double MIN_SCALE = 0.5, MAX_SCALE = 2.0;
	public static final double MIN_HEIGHT = -1.0, MAX_HEIGHT = 2.0;
	public static final double MIN_DISTANCE = 4, MAX_DISTANCE = 64;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static IndicatorConfig instance = new IndicatorConfig();

	public boolean enabled = true;
	public boolean showArmor = true;
	public boolean showHeldItems = true;
	public boolean showHealth = true;
	public double scale = 1.0;
	public double heightOffset = 0.0;
	public double maxDistance = 24;

	public static IndicatorConfig get() {
		return instance;
	}

	public static void load() {
		load(path());
	}

	public static void save() {
		save(path());
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(OpponentIndicatorClient.MOD_ID + ".json");
	}

	static void load(Path path) {
		IndicatorConfig loaded = null;
		if (Files.exists(path)) {
			try {
				loaded = GSON.fromJson(Files.readString(path), IndicatorConfig.class);
			} catch (Exception e) {
				OpponentIndicatorClient.LOGGER.warn("Could not read {}, using default settings", path, e);
			}
		}
		instance = loaded == null ? new IndicatorConfig() : loaded;
		instance.sanitize();
	}

	static void save(Path path) {
		try {
			Files.createDirectories(path.getParent());
			// Write to a temporary file first so a crash can't leave a half-written config.
			Path temp = path.resolveSibling(path.getFileName() + ".tmp");
			Files.writeString(temp, GSON.toJson(instance));
			Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			OpponentIndicatorClient.LOGGER.error("Could not save {}", path, e);
		}
	}

	private void sanitize() {
		scale = clamp(scale, MIN_SCALE, MAX_SCALE, 1.0);
		heightOffset = clamp(heightOffset, MIN_HEIGHT, MAX_HEIGHT, 0.0);
		maxDistance = clamp(maxDistance, MIN_DISTANCE, MAX_DISTANCE, 24);
	}

	private static double clamp(double value, double min, double max, double fallback) {
		return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
	}
}
