package net.micosafio.menu;

import java.util.function.Supplier;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;

import net.minecraft.client.renderer.texture.DynamicTexture;

/** Textura del vídeo con filtro suave: al agrandarla a pantalla completa no se ven los píxeles. */
public class TexturaSuave extends DynamicTexture {
	public TexturaSuave(Supplier<String> nombre, int ancho, int alto) {
		super(nombre, ancho, alto, false);
		this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
	}
}
