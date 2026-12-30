package mrfaza.statisticmerge;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatType;
import net.minecraft.stats.StatsCounter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/** Перевод статистики игры в простую таблицу и обратно. */
public final class Stats2 {
	private Stats2() {
	}

	private static <T> void walk(StatType<T> type, BiConsumer<String, Stat<?>> consumer) {
		String prefix = BuiltInRegistries.STAT_TYPE.getKey(type) + "|";
		for (T value : type.getRegistry()) {
			if (type.contains(value)) {
				consumer.accept(prefix + type.getRegistry().getKey(value), type.get(value));
			}
		}
	}

	private static void forEach(BiConsumer<String, Stat<?>> consumer) {
		for (StatType<?> type : BuiltInRegistries.STAT_TYPE) {
			walk(type, consumer);
		}
	}

	public static Map<String, Integer> snapshot(StatsCounter counter) {
		Map<String, Integer> result = new LinkedHashMap<>();
		forEach((key, stat) -> {
			int value = counter.getValue(stat);
			if (value != 0) result.put(key, value);
		});
		return result;
	}

	public static void add(Map<String, Integer> total, Map<String, Integer> part) {
		part.forEach((key, value) -> total.merge(key, value, (a, b) -> {
			// «Время с последней смерти/сна» не складывается: берём самое недавнее
			if (key.endsWith("time_since_death") || key.endsWith("time_since_rest")) {
				return Math.min(a, b);
			}
			return (int) Math.min(Integer.MAX_VALUE, (long) a + b);
		}));
	}

	public static StatsCounter toCounter(LocalPlayer player, Map<String, Integer> values) {
		StatsCounter counter = new StatsCounter();
		forEach((key, stat) -> {
			Integer value = values.get(key);
			if (value != null) counter.setValue(player, stat, value);
		});
		return counter;
	}
}
