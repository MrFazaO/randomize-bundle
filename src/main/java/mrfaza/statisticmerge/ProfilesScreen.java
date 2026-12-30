package mrfaza.statisticmerge;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Окно со всеми профилями. */
public class ProfilesScreen extends Screen {
	private int page;

	public ProfilesScreen() {
		super(Component.literal("Все профили"));
	}

	@Override
	protected void init() {
		List<Map.Entry<String, Data.Profile>> all = new ArrayList<>(StatisticMerge.data.profiles.entrySet());
		int rows = Math.max(1, (this.height - 100) / 22);
		int pages = Math.max(1, (all.size() + rows - 1) / rows);
		page = Math.max(0, Math.min(page, pages - 1));
		int x = this.width / 2 - 100;

		add(all.isEmpty() ? "Профилей пока нет" : "Все профили", x, 12, 200, () -> { }).active = false;

		int y = 40;
		for (Map.Entry<String, Data.Profile> entry : all.subList(page * rows, Math.min(all.size(), (page + 1) * rows))) {
			String id = entry.getKey();
			add(entry.getValue().name, x, y, 200, () -> {
				StatisticMerge.data.selected = id;
				StatisticMerge.data.save();
				StatsTabs.back(Minecraft.getInstance());
			});
			y += 22;
		}

		if (pages > 1) {
			add("<", x - 24, this.height - 28, 20, () -> turn(-1));
			add(">", x + 204, this.height - 28, 20, () -> turn(1));
		}
		add("Назад", x, this.height - 28, 200, this::onClose);
	}

	private Button add(String label, int x, int y, int width, Runnable action) {
		return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, width, 20).build());
	}

	private void turn(int step) {
		page += step;
		rebuildWidgets();
	}

	@Override
	public void onClose() {
		StatsTabs.back(Minecraft.getInstance());
	}
}
