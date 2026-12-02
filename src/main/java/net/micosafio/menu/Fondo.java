package net.micosafio.menu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * El vídeo de fondo: 38 fotogramas JPG a 12 por segundo que se repiten.
 * Cada fotograma se descomprime aparte (fuera del hilo de dibujo) y se sube a una sola textura.
 */
public final class Fondo {
	public static final Identifier ID = Identifier.fromNamespaceAndPath("micosafio_menu", "dynamic/fondo");
	public static final int ANCHO = 1280;
	public static final int ALTO = 708;
	private static final int FPS = 12;

	private static final List<byte[]> FOTOGRAMAS = new ArrayList<>();
	private static DynamicTexture textura;
	private static int mostrado = -1;
	private static int pedido = -1;
	private static CompletableFuture<ByteBuffer> enCurso;
	private static long inicio = Util.getMillis();

	private Fondo() {
	}

	private static void cargar() {
		if (textura != null) {
			return;
		}

		for (int i = 1; ; i++) {
			String ruta = String.format("/assets/micosafio_menu/fondo/%02d.jpg", i);

			try (InputStream in = Fondo.class.getResourceAsStream(ruta)) {
				if (in == null) {
					break;
				}

				FOTOGRAMAS.add(in.readAllBytes());
			} catch (IOException e) {
				break;
			}
		}

		textura = new DynamicTexture(() -> "micosafio_fondo", ANCHO, ALTO, false);
		Minecraft.getInstance().getTextureManager().register(ID, textura);
		inicio = Util.getMillis();
	}

	/** Llamar en cada fotograma de dibujo: avanza el vídeo. Devuelve si ya hay imagen. */
	public static boolean actualizar() {
		cargar();

		if (FOTOGRAMAS.isEmpty()) {
			return false;
		}

		if (enCurso != null && enCurso.isDone()) {
			ByteBuffer pixeles = enCurso.getNow(null);
			enCurso = null;

			if (pixeles != null) {
				copiar(pixeles);
				STBImage.stbi_image_free(pixeles);
				mostrado = pedido;
			}
		}

		int toca = (int) ((Util.getMillis() - inicio) * FPS / 1000L % FOTOGRAMAS.size());

		if (toca != mostrado && enCurso == null) {
			pedido = toca;
			byte[] datos = FOTOGRAMAS.get(toca);
			enCurso = CompletableFuture.supplyAsync(() -> descomprimir(datos), Util.backgroundExecutor());
		}

		return mostrado >= 0;
	}

	private static ByteBuffer descomprimir(byte[] datos) {
		ByteBuffer origen = MemoryUtil.memAlloc(datos.length);

		try (MemoryStack pila = MemoryStack.stackPush()) {
			origen.put(datos).flip();
			IntBuffer w = pila.mallocInt(1);
			IntBuffer h = pila.mallocInt(1);
			IntBuffer c = pila.mallocInt(1);
			ByteBuffer px = STBImage.stbi_load_from_memory(origen, w, h, c, 4);

			if (px != null && (w.get(0) != ANCHO || h.get(0) != ALTO)) {
				STBImage.stbi_image_free(px);
				return null;
			}

			return px;
		} finally {
			MemoryUtil.memFree(origen);
		}
	}

	private static void copiar(ByteBuffer rgba) {
		NativeImage img = textura.getPixels();

		if (img == null) {
			return;
		}

		IntBuffer px = rgba.order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();

		for (int y = 0; y < ALTO; y++) {
			int fila = y * ANCHO;

			for (int x = 0; x < ANCHO; x++) {
				img.setPixelABGR(x, y, px.get(fila + x));
			}
		}

		textura.upload();
	}
}
