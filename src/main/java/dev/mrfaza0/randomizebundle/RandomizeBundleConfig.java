package dev.mrfaza0.randomizebundle;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Mod settings, stored in config/randomizebundle.json.
 */
public final class RandomizeBundleConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("randomizebundle");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("randomizebundle.json");

	private static RandomizeBundleConfig instance = new RandomizeBundleConfig();

	/** Master switch: turns the whole mod on or off. */
	public boolean enabled = true;

	/** When the random pick applies, relative to holding Shift. */
	public ShiftMode shiftMode = ShiftMode.ONLY_NO_SHIFT;

	public enum ShiftMode {
		/** Random item both with and without Shift. */
		ALWAYS("always"),
		/** Random item only with Shift; without Shift it is vanilla. */
		ONLY_SHIFT("only_shift"),
		/** Random item only without Shift; with Shift it is vanilla. */
		ONLY_NO_SHIFT("only_no_shift");

		private final String key;

		ShiftMode(String key) {
			this.key = key;
		}

		public boolean allows(boolean shiftHeld) {
			return switch (this) {
				case ALWAYS -> true;
				case ONLY_SHIFT -> shiftHeld;
				case ONLY_NO_SHIFT -> !shiftHeld;
			};
		}

		public Component displayName() {
			return Component.translatable("randomizebundle.mode." + key);
		}
	}

	public static RandomizeBundleConfig get() {
		return instance;
	}

	public static void load() {
		if (Files.exists(FILE)) {
			try {
				RandomizeBundleConfig loaded = GSON.fromJson(Files.readString(FILE), RandomizeBundleConfig.class);
				if (loaded != null) {
					if (loaded.shiftMode == null) {
						loaded.shiftMode = ShiftMode.ONLY_NO_SHIFT;
					}
					instance = loaded;
				}
			} catch (IOException | RuntimeException e) {
				LOGGER.error("Could not read {}, using defaults", FILE, e);
			}
		}
		save(); // writes the file on first launch and fixes up broken values
	}

	public static void save() {
		try {
			Files.writeString(FILE, GSON.toJson(instance));
		} catch (IOException e) {
			LOGGER.error("Could not write {}", FILE, e);
		}
	}
}
