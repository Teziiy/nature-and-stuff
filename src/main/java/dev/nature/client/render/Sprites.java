package dev.nature.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/**
 * The mod's sprites on the vanilla particle atlas (which stitches every textures/particle/ texture of
 * every namespace), so nothing has to be registered and servers never need the mod.
 */
public final class Sprites {
	private static TextureAtlas atlas;
	private static TextureAtlasSprite white;

	private Sprites() {}

	public static TextureAtlasSprite get(String name) {
		TextureAtlas a = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
		if (a != atlas) {
			atlas = a;
			white = null;
		}
		return a.getSprite(Identifier.fromNamespaceAndPath("nature", name));
	}

	/** Plain white, tinted per cube. */
	public static TextureAtlasSprite white() {
		TextureAtlasSprite w = white;
		if (w == null || atlas != Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES)) {
			w = get("white");
			white = w;
		}
		return w;
	}
}
