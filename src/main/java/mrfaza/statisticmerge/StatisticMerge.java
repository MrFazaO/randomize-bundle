package mrfaza.statisticmerge;

import mrfaza.statisticmerge.mixin.BiomeManagerAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class StatisticMerge implements ClientModInitializer {
	public static Data data;

	private static int ticksToRequest = 60;

	@Override
	public void onInitializeClient() {
		data = Data.load();
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> Commands.register(dispatcher));
		ClientTickEvents.END_CLIENT_TICK.register(StatisticMerge::tick);
	}

	private static void tick(Minecraft client) {
		StatsTabs.tick(client);

		if (client.player == null || client.getConnection() == null) {
			ticksToRequest = 60; // после входа или смены подсервера спросим через 3 секунды
			return;
		}
		// Пока открыта статистика, лишних запросов не шлём, чтобы экран не перестраивался
		if (--ticksToRequest <= 0 && !StatsTabs.isStatsOpen(client)) {
			requestStats(client);
		}
	}

	public static void requestStats(Minecraft client) {
		if (client.getConnection() == null) return;
		client.getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
		ticksToRequest = 600; // раз в 30 секунд
	}

	/** Ключ мира: папка соло-мира либо адрес сервера + хеш сида (отличает подсерверы). */
	public static String currentKey() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null) return null;

		if (client.getSingleplayerServer() != null) {
			Path root = client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
			return "sp:" + root.getFileName();
		}

		ServerData server = client.getCurrentServer();
		String address = server == null ? "unknown" : server.ip.trim().toLowerCase(Locale.ROOT);
		if (address.endsWith(":25565")) address = address.substring(0, address.length() - 6);
		long seed = ((BiomeManagerAccessor) client.level.getBiomeManager()).statisticmerge$getSeed();
		return "mp:" + address + "#" + Long.toHexString(seed);
	}

	public static void onStatsReceived() {
		Minecraft client = Minecraft.getInstance();
		String key = currentKey();
		if (key == null || client.player == null) return;

		Map<String, Integer> snapshot = Stats2.snapshot(client.player.getStats());
		if (!snapshot.isEmpty() && !snapshot.equals(data.world(key).stats)) {
			data.world(key).stats = snapshot;
			data.save();
		}
		StatsTabs.onStatsReceived(client);
	}

	/** Сумма статистики всех миров профиля. */
	public static Map<String, Integer> merged(Data.Profile profile) {
		Map<String, Integer> total = new LinkedHashMap<>();
		for (String key : profile.worlds) {
			Data.World world = data.worlds.get(key);
			if (world != null) Stats2.add(total, world.stats);
		}
		return total;
	}
}
