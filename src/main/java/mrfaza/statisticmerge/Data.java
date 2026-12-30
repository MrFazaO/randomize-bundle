package mrfaza.statisticmerge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Всё, что мод хранит в config/statisticmerge.json. */
public class Data {
	public static class Profile {
		public String name;
		public Set<String> worlds = new LinkedHashSet<>();
	}

	public static class World {
		public String name; // null, если мир не переименован
		public Map<String, Integer> stats = new LinkedHashMap<>();
	}

	public Map<String, Profile> profiles = new LinkedHashMap<>();
	public Map<String, World> worlds = new LinkedHashMap<>();
	public String selected; // null = этот мир

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("statisticmerge.json");
	}

	public World world(String key) {
		return worlds.computeIfAbsent(key, k -> new World());
	}

	public static Data load() {
		Path file = file();
		if (!Files.exists(file)) return new Data();
		try {
			Data data = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Data.class);
			return data != null ? data : new Data();
		} catch (IOException | RuntimeException e) {
			// Повреждённый файл не затираем, а откладываем в сторону
			try {
				Files.move(file, file.resolveSibling("statisticmerge.broken.json"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException ignored) {
			}
			return new Data();
		}
	}

	public void save() {
		try {
			Path tmp = file().resolveSibling("statisticmerge.json.tmp");
			Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
			Files.move(tmp, file(), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
}
