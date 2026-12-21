package dev.mrfaza0.randomizebundle;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Adds the settings button for this mod in Mod Menu.
 */
public class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return ModMenuIntegration::createScreen;
	}

	private static Screen createScreen(Screen parent) {
		RandomizeBundleConfig config = RandomizeBundleConfig.get();
		RandomizeBundleConfig defaults = new RandomizeBundleConfig();

		Option<Boolean> enabled = Option.<Boolean>createBuilder()
				.name(Component.translatable("randomizebundle.option.enabled"))
				.description(OptionDescription.of(Component.translatable("randomizebundle.option.enabled.desc")))
				.binding(defaults.enabled, () -> config.enabled, value -> config.enabled = value)
				.controller(TickBoxControllerBuilder::create)
				.build();

		Option<RandomizeBundleConfig.ShiftMode> shiftMode = Option.<RandomizeBundleConfig.ShiftMode>createBuilder()
				.name(Component.translatable("randomizebundle.option.shift_mode"))
				.description(OptionDescription.of(Component.translatable("randomizebundle.option.shift_mode.desc")))
				.binding(defaults.shiftMode, () -> config.shiftMode, value -> config.shiftMode = value)
				.controller(option -> EnumControllerBuilder.create(option)
						.enumClass(RandomizeBundleConfig.ShiftMode.class)
						.formatValue(RandomizeBundleConfig.ShiftMode::displayName))
				.build();

		return YetAnotherConfigLib.createBuilder()
				.title(Component.translatable("randomizebundle.title"))
				.category(ConfigCategory.createBuilder()
						.name(Component.translatable("randomizebundle.title"))
						.option(enabled)
						.option(shiftMode)
						.build())
				.save(RandomizeBundleConfig::save)
				.build()
				.generateScreen(parent);
	}
}
