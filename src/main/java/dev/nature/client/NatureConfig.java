package dev.nature.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Properties-file config at config/nature.properties (delete it to reset). Each critter has its own
 * on/off switch and amount, stored on {@link Species}.
 */
public final class NatureConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger("nature");

	/** Master switch. */
	public static boolean enabled = true;
	/** How far from you critters appear (blocks). */
	public static int range = 28;
	/** Most critters around at once, all kinds together. */
	public static int maxCritters = 220;
	/** How easily critters are startled (1 = normal; higher = they flee from further away). */
	public static double shyness = 1.0;
	/** Standing still or sneaking calms critters down so they come closer. */
	public static boolean calm = true;
	/** Glowing critters (fireflies, glow worms) softly light the ground and walls around them. */
	public static boolean glowLight = true;
	/** How bright that glow is (1 = normal). */
	public static double glowStrength = 1.0;
	/** Critters shelter from rain, scatter at lightning, sing at dawn, and worms come up after rain. */
	public static boolean weather = true;
	/** Leaves and petals kick up when you run through forests and cherry groves. */
	public static boolean leafKick = true;
	/** How likely birds, squirrels and owls are to come out of a tree you chop (1 = normal). */
	public static double treeLife = 1.0;
	/** Bows, explosions and lightning startle wildlife. */
	public static boolean loudScares = true;
	/** Some mice carry a wedge of cheese or a bunch of grapes. */
	public static boolean mouseSnacks = true;
	/** Now and then a mouse wears a tiny chef's hat. */
	public static boolean chefHats = true;
	/** Seasons come round every few in-game days: spring babies and nests, autumn geese and acorns, winter fluff. */
	public static boolean seasons = true;
	/** In-game days per season. */
	public static int seasonDays = 7;
	/** Thunderstorms send everything into hiding; it all comes out together afterwards. */
	public static boolean storms = true;
	/** Birds and ducks come to bread and seeds you drop on the ground. */
	public static boolean feeding = true;
	/** Robins follow you about while you dig, and birds come to new seed and tilled soil. */
	public static boolean gardenBirds = true;
	/** Fish nose at your bobber; a heron may come and watch you fish. */
	public static boolean fishingVisitors = true;
	/** Opening doors and trapdoors now and then disturbs a spider or woodlouse. */
	public static boolean doorCritters = true;
	/** Bells and note blocks send birds up from the trees. */
	public static boolean bellScares = true;
	/** Moths gather at campfires at night, and bats swoop through after them. */
	public static boolean fireMoths = true;
	/** If you stand still long enough, a butterfly may land on your head. */
	public static boolean headVisits = true;
	/** Rare finds: squirrels with mushrooms or golden acorns, crows with shiny trinkets. */
	public static boolean trinkets = true;
	/** Ducklings sometimes ride on their mother's back. */
	public static boolean ducklingRides = true;
	/** Size of the critters (1 = life-size next to Minecraft blocks; a bit bigger is easier to spot). */
	public static double size = 1.25;

	private NatureConfig() {}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("nature.properties");
	}

	public static void load() {
		Path file = file();
		Properties p = new Properties();
		if (Files.exists(file)) {
			try (Reader r = Files.newBufferedReader(file)) {
				p.load(r);
			} catch (IOException e) {
				LOGGER.warn("Could not read {}, using defaults", file, e);
			}
		}
		enabled = bool(p, "enabled", enabled);
		range = (int) Math.clamp(num(p, "range", range), 12, 64);
		maxCritters = (int) Math.clamp(num(p, "maxCritters", maxCritters), 20, 800);
		shyness = Math.clamp(num(p, "shyness", shyness), 0.2, 3.0);
		calm = bool(p, "calm", calm);
		glowLight = bool(p, "glowLight", glowLight);
		glowStrength = Math.clamp(num(p, "glowStrength", glowStrength), 0.0, 2.5);
		weather = bool(p, "weather", weather);
		leafKick = bool(p, "leafKick", leafKick);
		treeLife = Math.clamp(num(p, "treeLife", treeLife), 0.0, 3.0);
		loudScares = bool(p, "loudScares", loudScares);
		mouseSnacks = bool(p, "mouseSnacks", mouseSnacks);
		chefHats = bool(p, "chefHats", chefHats);
		seasons = bool(p, "seasons", seasons);
		storms = bool(p, "storms", storms);
		feeding = bool(p, "feeding", feeding);
		gardenBirds = bool(p, "gardenBirds", gardenBirds);
		fishingVisitors = bool(p, "fishingVisitors", fishingVisitors);
		doorCritters = bool(p, "doorCritters", doorCritters);
		bellScares = bool(p, "bellScares", bellScares);
		fireMoths = bool(p, "fireMoths", fireMoths);
		headVisits = bool(p, "headVisits", headVisits);
		trinkets = bool(p, "trinkets", trinkets);
		ducklingRides = bool(p, "ducklingRides", ducklingRides);
		seasonDays = (int) Math.clamp(num(p, "seasonDays", seasonDays), 1, 60);
		size = Math.clamp(num(p, "size", size), 0.5, 2.5);
		for (Species s : Species.values()) {
			s.enabled = bool(p, s.key() + ".enabled", s.enabled);
			s.amount = Math.clamp(num(p, s.key() + ".amount", s.amount), 0.0, 3.0);
		}
		save();
	}

	public static void save() {
		Path file = file();
		Properties p = new Properties();
		p.setProperty("enabled", Boolean.toString(enabled));
		p.setProperty("range", Integer.toString(range));
		p.setProperty("maxCritters", Integer.toString(maxCritters));
		p.setProperty("shyness", Double.toString(shyness));
		p.setProperty("calm", Boolean.toString(calm));
		p.setProperty("glowLight", Boolean.toString(glowLight));
		p.setProperty("glowStrength", Double.toString(glowStrength));
		p.setProperty("weather", Boolean.toString(weather));
		p.setProperty("leafKick", Boolean.toString(leafKick));
		p.setProperty("treeLife", Double.toString(treeLife));
		p.setProperty("loudScares", Boolean.toString(loudScares));
		p.setProperty("mouseSnacks", Boolean.toString(mouseSnacks));
		p.setProperty("chefHats", Boolean.toString(chefHats));
		p.setProperty("seasons", Boolean.toString(seasons));
		p.setProperty("storms", Boolean.toString(storms));
		p.setProperty("feeding", Boolean.toString(feeding));
		p.setProperty("gardenBirds", Boolean.toString(gardenBirds));
		p.setProperty("fishingVisitors", Boolean.toString(fishingVisitors));
		p.setProperty("doorCritters", Boolean.toString(doorCritters));
		p.setProperty("bellScares", Boolean.toString(bellScares));
		p.setProperty("fireMoths", Boolean.toString(fireMoths));
		p.setProperty("headVisits", Boolean.toString(headVisits));
		p.setProperty("trinkets", Boolean.toString(trinkets));
		p.setProperty("ducklingRides", Boolean.toString(ducklingRides));
		p.setProperty("seasonDays", Integer.toString(seasonDays));
		p.setProperty("size", Double.toString(size));
		for (Species s : Species.values()) {
			p.setProperty(s.key() + ".enabled", Boolean.toString(s.enabled));
			p.setProperty(s.key() + ".amount", Double.toString(s.amount));
		}
		try {
			Files.createDirectories(file.getParent());
			try (Writer w = Files.newBufferedWriter(file)) {
				p.store(w, "Nature & Stuff (client-side). Also editable in game: /nature settings, or Mod Menu.");
			}
		} catch (IOException e) {
			LOGGER.warn("Could not write {}", file, e);
		}
	}

	private static boolean bool(Properties p, String key, boolean def) {
		String v = p.getProperty(key);
		return v == null ? def : Boolean.parseBoolean(v.trim());
	}

	private static double num(Properties p, String key, double def) {
		String v = p.getProperty(key);
		if (v == null) {
			return def;
		}
		try {
			return Double.parseDouble(v.trim());
		} catch (NumberFormatException e) {
			return def;
		}
	}
}
