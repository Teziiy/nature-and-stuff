package dev.nature.client;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

/**
 * Nature & Stuff settings: /nature settings, or Mod Menu. Built on the game's own scrolling options
 * list so it looks like the vanilla settings screens. Every critter has its own switch and amount.
 */
public final class NatureSettingsScreen extends OptionsSubScreen {
	private static final int BUTTON_W = 150;

	public NatureSettingsScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.literal("Nature & Stuff Settings"));
	}

	@Override
	protected void addOptions() {
		list.addHeader(Component.literal("General"));
		list.addSmall(
			toggle("Wildlife", NatureConfig.enabled, v -> NatureConfig.enabled = v, "Turn all of the mod's critters on or off."),
			new Slider("Range", 12, 64, NatureConfig.range, v -> Math.round(v) + " blocks",
				v -> NatureConfig.range = (int) Math.round(v), "How far from you critters appear and live. Lower is lighter on performance."));
		list.addSmall(
			new Slider("Max critters", 20, 800, NatureConfig.maxCritters, v -> Long.toString(Math.round(v)),
				v -> NatureConfig.maxCritters = (int) Math.round(v), "The most critters around at once, all kinds together."),
			new Slider("Shyness", 0.2, 3.0, NatureConfig.shyness, v -> Math.round(v * 100) + "%",
				v -> NatureConfig.shyness = v, "How far away critters take fright. Higher and they flee sooner."));
		list.addSmall(
			toggle("Calm when still", NatureConfig.calm, v -> NatureConfig.calm = v,
				"Standing still or sneaking for a while calms wildlife: it lets you closer and butterflies drift over. Sprinting, jumping or swinging breaks the calm."),
			new Slider("Tree life", 0.0, 3.0, NatureConfig.treeLife, v -> Math.round(v * 100) + "%",
				v -> NatureConfig.treeLife = v, "How likely birds, owls and squirrels are to come out of trees you chop."));
		list.addSmall(
			toggle("Weather", NatureConfig.weather, v -> NatureConfig.weather = v,
				"Critters shelter from rain, the dawn chorus brings more birds, and worms come up after rain."),
			toggle("Loud scares", NatureConfig.loudScares, v -> NatureConfig.loudScares = v,
				"Arrows, explosions and lightning send birds out of the trees and everything running."));
		list.addSmall(
			toggle("Leaf kick-up", NatureConfig.leafKick, v -> NatureConfig.leafKick = v,
				"Leaves and petals kick up behind you when you run through woods and cherry groves."),
			toggle("Glow lighting", NatureConfig.glowLight, v -> NatureConfig.glowLight = v,
				"Fireflies and glow worms softly light the ground and walls around them."));
		list.addSmall(
			toggle("Mouse snacks", NatureConfig.mouseSnacks, v -> NatureConfig.mouseSnacks = v,
				"Some field mice scurry about carrying a wedge of cheese or a bunch of grapes."),
			toggle("Chef mice", NatureConfig.chefHats, v -> NatureConfig.chefHats = v,
				"Now and then a field mouse wears a tiny chef's hat."));
		list.addSmall(
			new Slider("Glow brightness", 0.0, 2.5, NatureConfig.glowStrength, v -> Math.round(v * 100) + "%",
				v -> NatureConfig.glowStrength = v, "How brightly fireflies and glow worms glow and light their surroundings."),
			new Slider("Critter size", 0.5, 2.5, NatureConfig.size, v -> Math.round(v * 100) + "%",
				v -> NatureConfig.size = v, "How big the critters are. 100% is life-size next to Minecraft blocks; a little bigger is easier to spot."));
		list.addSmall(
			toggle("Seasons", NatureConfig.seasons, v -> NatureConfig.seasons = v,
				"Seasons turn every few in-game days: spring nests and babies, summer insects, autumn geese and acorn-burying squirrels, winter fluffed-up birds."),
			new Slider("Season length", 1, 30, NatureConfig.seasonDays, v -> Math.round(v) + " days",
				v -> NatureConfig.seasonDays = (int) Math.round(v), "How many in-game days each season lasts."));
		list.addSmall(
			toggle("Thunderstorms", NatureConfig.storms, v -> NatureConfig.storms = v,
				"Wildlife hides in a thunderstorm and comes out all together once it passes."),
			toggle("Feeding", NatureConfig.feeding, v -> NatureConfig.feeding = v,
				"Bread and seeds you drop bring songbirds down, and ducks paddle over to food by the water. The items are left alone."));
		list.addSmall(
			toggle("Garden birds", NatureConfig.gardenBirds, v -> NatureConfig.gardenBirds = v,
				"A robin follows you while you dig, snatching up worms; sparrows visit new seed and crows fresh-tilled soil."),
			toggle("Fishing company", NatureConfig.fishingVisitors, v -> NatureConfig.fishingVisitors = v,
				"Fish nose at your bobber and a heron may wait nearby to pinch a fish. Just for show: your catch is untouched."));
		list.addSmall(
			toggle("Door critters", NatureConfig.doorCritters, v -> NatureConfig.doorCritters = v,
				"Opening a door or trapdoor now and then disturbs a spider or woodlouse."),
			toggle("Bells scare birds", NatureConfig.bellScares, v -> NatureConfig.bellScares = v,
				"Ringing a bell or playing a note block sends birds up out of the trees."));
		list.addSmall(
			toggle("Campfire moths", NatureConfig.fireMoths, v -> NatureConfig.fireMoths = v,
				"Moths gather over a lit campfire at night, and bats swoop through after them."),
			toggle("Butterfly visits", NatureConfig.headVisits, v -> NatureConfig.headVisits = v,
				"Stand still long enough and a butterfly may land on your head (see it in third person)."));
		list.addSmall(
			toggle("Rare finds", NatureConfig.trinkets, v -> NatureConfig.trinkets = v,
				"Now and then a squirrel carries a mushroom or a golden acorn, or a crow a shiny trinket."),
			toggle("Duckling rides", NatureConfig.ducklingRides, v -> NatureConfig.ducklingRides = v,
				"Ducklings sometimes ride on their mother's back."));

		for (Species.Category cat : Species.Category.values()) {
			list.addHeader(Component.literal(cat.title));
			for (Species s : Species.values()) {
				if (s.category != cat) {
					continue;
				}
				list.addSmall(
					toggle(s.title, s.enabled, v -> s.enabled = v, s.description),
					new Slider(s.title + " amount", 0.0, 3.0, s.amount, v -> Math.round(v * 100) + "%",
						v -> s.amount = v, "How many " + s.title.toLowerCase(java.util.Locale.ROOT) + " can be around at once (100% = up to " + s.cap + ")."));
			}
		}
	}

	private static AbstractWidget toggle(String label, boolean value, Consumer<Boolean> set, String tip) {
		return CycleButton.onOffBuilder(value)
			.withTooltip(v -> Tooltip.create(Component.literal(tip)))
			.create(0, 0, BUTTON_W, 20, Component.literal(label), (button, v) -> set.accept(v));
	}

	@Override
	public void removed() {
		NatureConfig.save();
	}

	private static final class Slider extends AbstractSliderButton {
		private final String label;
		private final double min;
		private final double max;
		private final DoubleFunction<String> format;
		private final Consumer<Double> set;

		Slider(String label, double min, double max, double value, DoubleFunction<String> format, Consumer<Double> set, String tip) {
			super(0, 0, BUTTON_W, 20, Component.empty(), Math.clamp((value - min) / (max - min), 0.0, 1.0));
			this.label = label;
			this.min = min;
			this.max = max;
			this.format = format;
			this.set = set;
			setTooltip(Tooltip.create(Component.literal(tip)));
			updateMessage();
		}

		private double current() {
			return min + (max - min) * value;
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.literal(label + ": " + format.apply(current())));
		}

		@Override
		protected void applyValue() {
			set.accept(current());
		}
	}
}
