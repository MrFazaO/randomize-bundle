package mrfaza.statisticmerge;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

import java.util.function.BiConsumer;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public final class Commands {
	private Commands() {
	}

	private static String pendingRemove;
	private static long pendingUntil;

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(literal("statistic")
				.then(literal("new")
						.then(argument("id", StringArgumentType.word())
								.then(argument("name", StringArgumentType.greedyString())
										.executes(Commands::create))))
				.then(literal("addworld").then(existingId().executes(c -> withProfile(c, Commands::addWorld))))
				.then(literal("removeworld").then(existingId().executes(c -> withProfile(c, Commands::removeWorld))))
				.then(literal("remove").then(existingId().executes(c -> withProfile(c, Commands::remove))))
				.then(literal("rename")
						.then(literal("world")
								.executes(c -> renameWorld(c, ""))
								.then(argument("name", StringArgumentType.greedyString()).executes(c -> renameWorld(c, text(c)))))
						.then(existingId()
								.then(argument("name", StringArgumentType.greedyString()).executes(c -> withProfile(c, (ctx, id) -> {
									StatisticMerge.data.profiles.get(id).name = text(ctx);
									StatisticMerge.data.save();
									ok(ctx, "Профиль " + id + " переименован в «" + text(ctx) + "»");
								}))))));
	}

	private static RequiredArgumentBuilder<FabricClientCommandSource, String> existingId() {
		return argument("id", StringArgumentType.word())
				.suggests((c, builder) -> SharedSuggestionProvider.suggest(StatisticMerge.data.profiles.keySet(), builder));
	}

	/** Название без обрамляющих кавычек. */
	private static String text(CommandContext<FabricClientCommandSource> c) {
		String s = StringArgumentType.getString(c, "name").trim();
		if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length() - 1);
		return s;
	}

	private static void ok(CommandContext<FabricClientCommandSource> c, String message) {
		c.getSource().sendFeedback(Component.literal(message).withStyle(ChatFormatting.GREEN));
	}

	private static void error(CommandContext<FabricClientCommandSource> c, String message) {
		c.getSource().sendError(Component.literal(message));
	}

	private static int withProfile(CommandContext<FabricClientCommandSource> c,
			BiConsumer<CommandContext<FabricClientCommandSource>, String> action) {
		String id = StringArgumentType.getString(c, "id");
		if (!StatisticMerge.data.profiles.containsKey(id)) {
			error(c, "Нет профиля с ID " + id);
			return 0;
		}
		action.accept(c, id);
		return 1;
	}

	private static int create(CommandContext<FabricClientCommandSource> c) {
		String id = StringArgumentType.getString(c, "id");
		if (id.equalsIgnoreCase("world")) {
			error(c, "ID world занят командой rename world");
			return 0;
		}
		if (StatisticMerge.data.profiles.containsKey(id)) {
			error(c, "Профиль " + id + " уже есть");
			return 0;
		}
		if (text(c).isBlank()) {
			error(c, "Название не может быть пустым");
			return 0;
		}
		Data.Profile profile = new Data.Profile();
		profile.name = text(c);
		StatisticMerge.data.profiles.put(id, profile);
		StatisticMerge.data.save();
		ok(c, "Создан профиль «" + profile.name + "» (" + id + ")");
		return 1;
	}

	private static void addWorld(CommandContext<FabricClientCommandSource> c, String id) {
		String key = StatisticMerge.currentKey();
		if (key == null) return;
		StatisticMerge.data.world(key);
		boolean added = StatisticMerge.data.profiles.get(id).worlds.add(key);
		StatisticMerge.data.save();
		StatisticMerge.requestStats(c.getSource().getClient());
		ok(c, added ? "Этот мир добавлен в профиль " + id : "Этот мир уже есть в профиле " + id);
	}

	private static void removeWorld(CommandContext<FabricClientCommandSource> c, String id) {
		String key = StatisticMerge.currentKey();
		if (StatisticMerge.data.profiles.get(id).worlds.remove(key)) {
			StatisticMerge.data.save();
			ok(c, "Этот мир убран из профиля " + id);
		} else {
			error(c, "Этого мира нет в профиле " + id);
		}
	}

	/** Первый вызов спрашивает подтверждение, повторный (или кнопка в чате) удаляет. */
	private static void remove(CommandContext<FabricClientCommandSource> c, String id) {
		if (!id.equals(pendingRemove) || System.currentTimeMillis() > pendingUntil) {
			pendingRemove = id;
			pendingUntil = System.currentTimeMillis() + 30_000;
			c.getSource().sendFeedback(Component.literal("Удалить профиль «" + StatisticMerge.data.profiles.get(id).name + "»? ")
					.append(Component.literal("[Удалить]").withStyle(style -> style
							.withColor(ChatFormatting.RED)
							.withBold(true)
							.withClickEvent(new ClickEvent.RunCommand("/statistic remove " + id)))));
			return;
		}
		pendingRemove = null;
		StatisticMerge.data.profiles.remove(id);
		if (id.equals(StatisticMerge.data.selected)) StatisticMerge.data.selected = null;
		StatisticMerge.data.save();
		ok(c, "Профиль " + id + " удалён");
	}

	private static int renameWorld(CommandContext<FabricClientCommandSource> c, String name) {
		String key = StatisticMerge.currentKey();
		if (key == null) return 0;
		StatisticMerge.data.world(key).name = name.isBlank() ? null : name;
		StatisticMerge.data.save();
		ok(c, name.isBlank() ? "Название этого мира сброшено" : "Этот мир теперь называется «" + name + "»");
		return 1;
	}
}
