package mrfaza.statisticmerge;

import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.StatsCounter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntConsumer;

/** Вкладки слева на экране статистики. */
public final class StatsTabs {
	private StatsTabs() {
	}

	private static Screen parent;       // куда вернуться после статистики
	private static Screen shown;        // экран статистики, который мы уже обработали
	private static int waiting;         // сколько тиков ещё ждём ответ сервера
	private static int offset;          // прокрутка вкладок слева
	private static int worldOffset;     // прокрутка миров справа
	private static String viewWorld;    // открытый мир профиля, null = весь профиль
	private static final List<AbstractWidget> buttons = new ArrayList<>();

	public static boolean isStatsOpen(Minecraft client) {
		return client.gui.screen() instanceof StatsScreen;
	}

	public static void tick(Minecraft client) {
		Screen screen = client.gui.screen();

		if (screen instanceof ProfilesScreen) {
			shown = null;
			waiting = 0;
			buttons.clear();
			return; // parent не трогаем: из этого окна возвращаемся в статистику
		}
		if (!(screen instanceof StatsScreen)) {
			parent = screen;
			shown = null;
			waiting = 0;
			buttons.clear();
			return;
		}
		if (client.player == null) return;

		if (screen != shown) {
			// Статистику открыли обычной кнопкой: восстанавливаем последнюю вкладку
			shown = screen;
			buttons.clear();
			viewWorld = null;
			if (selectedProfile() != null) select(client);
		}

		if (waiting > 0 && --waiting == 0) open(client); // сервер не ответил: показываем сохранённое

		if (buttons.isEmpty() || !Screens.getWidgets(screen).contains(buttons.getFirst())) {
			addButtons(client, screen);
		}
	}

	public static void onStatsReceived(Minecraft client) {
		if (waiting > 0) open(client);
	}

	private static Data.Profile selectedProfile() {
		String id = StatisticMerge.data.selected;
		return id == null ? null : StatisticMerge.data.profiles.get(id);
	}

	/** Сначала обновляем статистику текущего мира, потом открываем вкладку. */
	private static void select(Minecraft client) {
		waiting = 40;
		StatisticMerge.requestStats(client);
	}

	private static void open(Minecraft client) {
		waiting = 0;
		if (client.player == null) return;
		Data.Profile profile = selectedProfile();
		if (profile == null || !profile.worlds.contains(viewWorld)) viewWorld = null;

		StatsCounter counter;
		if (profile == null) {
			counter = client.player.getStats();
		} else if (viewWorld == null) {
			counter = Stats2.toCounter(client.player, StatisticMerge.merged(profile));
		} else {
			Data.World world = StatisticMerge.data.worlds.get(viewWorld);
			counter = Stats2.toCounter(client.player, world == null ? Map.of() : world.stats);
		}

		Screen next = new StatsScreen(parent, counter);
		shown = next;
		buttons.clear();
		client.gui.setScreen(next);
	}

	/** Переход из окна всех профилей обратно в статистику. */
	static void back(Minecraft client) {
		if (client.player == null) return;
		shown = null; // tick сам восстановит выбранную вкладку
		client.gui.setScreen(new StatsScreen(parent, client.player.getStats()));
	}

	private static String worldName(String key, String unnamed) {
		Data.World world = key == null ? null : StatisticMerge.data.worlds.get(key);
		return world == null || world.name == null ? unnamed : world.name;
	}

	private static void addButtons(Minecraft client, Screen screen) {
		buttons.clear();

		String current = StatisticMerge.currentKey();
		Data.Profile selected = selectedProfile();
		String selectedId = selected == null ? null : StatisticMerge.data.selected;

		// Слева: этот мир, профили с этим миром (и выбранный), все профили
		List<String> ids = new ArrayList<>();
		ids.add(null);
		StatisticMerge.data.profiles.forEach((id, profile) -> {
			if (profile.worlds.contains(current) || id.equals(selectedId)) ids.add(id);
		});

		int width = Math.max(60, Math.min(110, (screen.width - 310) / 2 - 8));
		int rows = Math.max(1, (screen.height - 132) / 22);
		offset = Math.max(0, Math.min(offset, ids.size() - rows));

		int y = 40;
		for (String id : ids.subList(offset, Math.min(ids.size(), offset + rows))) {
			String label = id == null ? worldName(current, "Этот мир") : StatisticMerge.data.profiles.get(id).name;
			boolean marked = Objects.equals(id, selectedId);
			Button button = button(marked ? "> " + label : label, 4, y, width, () -> {
				StatisticMerge.data.selected = id;
				StatisticMerge.data.save();
				viewWorld = null;
				select(client);
			});
			button.active = !marked || viewWorld != null; // клик по профилю возвращает общую сумму
			y += 22;
		}
		if (ids.size() > rows) {
			arrows(screen, 4, y, width, step -> offset += step);
			y += 22;
		}
		button("Все профили", 4, y, width, () -> client.gui.setScreen(new ProfilesScreen()));

		// Справа: миры выбранного профиля
		if (selected != null) {
			List<String> worlds = new ArrayList<>(selected.worlds);
			int x = screen.width - width - 4;
			int worldRows = Math.max(1, (screen.height - 110) / 22);
			worldOffset = Math.max(0, Math.min(worldOffset, worlds.size() - worldRows));

			int worldY = 40;
			for (String key : worlds.subList(worldOffset, Math.min(worlds.size(), worldOffset + worldRows))) {
				String label = worldName(key, key.equals(current) ? "Этот мир" : "Другой мир");
				boolean marked = key.equals(viewWorld);
				Button button = button(marked ? "> " + label : label, x, worldY, width, () -> {
					viewWorld = key;
					select(client);
				});
				button.active = !marked;
				worldY += 22;
			}
			if (worlds.size() > worldRows) {
				arrows(screen, x, worldY, width, step -> worldOffset += step);
			}
		}

		Screens.getWidgets(screen).addAll(buttons);

		// Рисуются кнопки поверх списка, а клики должны получать раньше него
		@SuppressWarnings("unchecked")
		List<GuiEventListener> children = (List<GuiEventListener>) (List<?>) screen.children();
		children.removeAll(buttons);
		children.addAll(0, buttons);
	}

	private static Button button(String label, int x, int y, int width, Runnable action) {
		Button button = Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, width, 20).build();
		buttons.add(button);
		return button;
	}

	private static void arrows(Screen screen, int x, int y, int width, IntConsumer scroll) {
		button("▲", x, y, width / 2 - 1, () -> redraw(screen, scroll, -1));
		button("▼", x + width / 2 + 1, y, width / 2 - 1, () -> redraw(screen, scroll, 1));
	}

	private static void redraw(Screen screen, IntConsumer scroll, int step) {
		scroll.accept(step);
		Screens.getWidgets(screen).removeAll(buttons);
		buttons.clear(); // на следующем тике кнопки создадутся заново
	}
}
