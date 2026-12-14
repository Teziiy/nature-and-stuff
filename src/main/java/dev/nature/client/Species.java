package dev.nature.client;

/** Every kind of critter, with its settings (on/off and amount) and how many can be around at once. */
public enum Species {
	// Insects
	BUTTERFLY("Butterflies", Category.INSECTS, 26, "Flutter between flowers by day and scatter when you come close. Different kinds in jungles, cherry groves and flower fields."),
	MOTH("Moths", Category.INSECTS, 8, "Circle torches, lanterns and other lights at night."),
	BEE("Wild bees", Category.INSECTS, 10, "Hover around flowers and buzz off when you pick the flower or get too close."),
	DRAGONFLY("Dragonflies", Category.INSECTS, 6, "Hover over ponds, rivers and swamps and zip away when you approach."),
	FIREFLY("Fireflies", Category.INSECTS, 30, "Blink over grass and water on warm nights, lighting the ground a little, and drift away from you."),
	GLOWWORM("Glow worms", Category.INSECTS, 40, "Hang glowing threads from cave ceilings and dim when you come near."),
	CRICKET("Crickets", Category.INSECTS, 8, "Sit in long grass at dusk and jump out of the grass ahead of you as you walk through it."),
	BEETLE("Beetles & woodlice", Category.INSECTS, 8, "Scatter when you break stone, gravel or old logs on the ground."),
	WORM("Worms", Category.INSECTS, 8, "Wriggle up when you dig or till soil, and after rain."),
	LADYBIRD("Ladybirds", Category.INSECTS, 6, "Crawl over leaves, flowers and grass, and open their red wing cases to fly a short hop."),
	ANTS("Ant trails", Category.INSECTS, 1, "Lines of ants marching along the ground between their nest and food, scattering if you step on them."),
	SNAIL("Snails", Category.INSECTS, 6, "Creep over stone and grass in and after rain, leaving a faint shiny trail, and pull into their shells if you come close."),
	WISP("Swamp lights", Category.INSECTS, 6, "Faint, flickering motes of light drifting low over swamps at night, fading away when you come near."),
	SPIDER("Spiders", Category.INSECTS, 3, "Drop on a silk thread when you break cobwebs or leaves in dark forests."),

	// Birds & bats
	SONGBIRD("Songbirds", Category.BIRDS, 4, "Perch on leaves and fences and hop on the grass. Burst out of trees you chop. Robins, sparrows, tits, finches, cardinals, parrots and more by biome."),
	CROW("Crows", Category.BIRDS, 3, "Peck around your crops and scatter when you come close or swing at them."),
	OWL("Owls", Category.BIRDS, 2, "Sit in dark and spruce forests at night and fly out of trees you chop."),
	STARLING("Starling flocks", Category.BIRDS, 10, "Peck on open grassland and take off together, swirling, when you run at them."),
	GULL("Seagulls", Category.BIRDS, 3, "Circle over beaches and the sea and stand around on the sand."),
	WOODPECKER("Woodpeckers", Category.BIRDS, 1, "Cling to tree trunks in forests and taigas, pecking away."),
	HERON("Herons", Category.BIRDS, 1, "Wade in shallow water in swamps and rivers and take off slowly when disturbed."),
	DUCK("Ducks", Category.BIRDS, 6, "Paddle on rivers and ponds, ducklings in tow, and swim away from you."),
	KINGFISHER("Kingfishers", Category.BIRDS, 1, "Sit on branches over rivers and ponds and dive in, coming back up with a little fish."),
	SWALLOW("Swallows", Category.BIRDS, 4, "Swoop low and fast over water and fields on warm days, lower still as rain comes on."),
	GEESE("Geese", Category.BIRDS, 1, "Fly over high up in a V, mostly in autumn and spring."),
	NEST("Bird nests", Category.BIRDS, 3, "Nests on low branches beside the trunk, with eggs or begging chicks that parents fly in to feed. The chicks duck down if you come close."),
	BAT("Bats", Category.BIRDS, 6, "Flutter out when you mine into caves, and flit around at dusk."),

	// Small animals
	SQUIRREL("Squirrels", Category.ANIMALS, 6, "Red, grey, black, fox and jungle squirrels and chipmunks, sometimes with babies. Run down the trunk and away when you chop their tree, and scamper up trees when you come close."),
	MOUSE("Field mice", Category.ANIMALS, 2, "Forage in fields at dusk and dart out of grass and bushes you cut."),
	HEDGEHOG("Hedgehogs", Category.ANIMALS, 2, "Snuffle about under bushes and hedges at night, curling into a spiky ball if you come close."),
	FOX("Foxes", Category.ANIMALS, 1, "Stalk and pounce on mice at dusk and dawn, and slip away if they see you. White foxes in the snow."),
	TADPOLE("Tadpoles", Category.ANIMALS, 12, "Wriggle in shallow ponds and puddles, mostly in spring."),
	TRACKS("Snow tracks", Category.ANIMALS, 4, "Trails of hare and fox footprints across the snow."),
	HARE("Snow hares", Category.ANIMALS, 3, "Hop around snowy biomes and bolt when you come near."),
	MOLE("Moles", Category.ANIMALS, 1, "Pop out of the ground when you dig dirt, look around and dive back down."),
	LIZARD("Lizards", Category.ANIMALS, 6, "Sun themselves in deserts, badlands and savannas and dart off."),
	CRAB("Crabs", Category.ANIMALS, 7, "Scuttle sideways into the water when you dig sand on beaches."),
	FROG("Pond frogs", Category.ANIMALS, 8, "Sit on lily pads and swamp shores and leap into the water."),
	FISH("Fish", Category.ANIMALS, 16, "Small fish in rivers, lakes and shallows that dart away from you and your fishing bobber.");

	public enum Category {
		INSECTS("Insects & Crawlies"),
		BIRDS("Birds & Bats"),
		ANIMALS("Small Animals & Fish");

		public final String title;

		Category(String title) {
			this.title = title;
		}
	}

	public final String title;
	public final Category category;
	/** Base number that can be around at once (times the amount setting). */
	public final int cap;
	public final String description;

	/** Settings. */
	public boolean enabled = true;
	public double amount = 1.0;

	Species(String title, Category category, int cap, String description) {
		this.title = title;
		this.category = category;
		this.cap = cap;
		this.description = description;
	}

	public String key() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	public boolean on() {
		return this.enabled && this.amount > 0.0 && NatureConfig.enabled;
	}

	public int limit() {
		return (int) Math.round(this.cap * this.amount * Seasons.factor(this));
	}
}
