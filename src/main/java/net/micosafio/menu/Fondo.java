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
 * Cada fotograma se descomprime aparte (fuera del hilo de dibujo) y se sube a una de las dos texturas.
 */
public final class Fondo {
	public static final int ANCHO = 1280;
	public static final int ALTO = 708;
	private static final int FPS = 12;

	private static final List<byte[]> FOTOGRAMAS = new ArrayList<>();
	/** Dos texturas: el fotograma actual y el siguiente, que se funden para que el movimiento sea suave. */
	private static final Identifier[] IDS = {
		Identifier.fromNamespaceAndPath("micosafio_menu", "dynamic/fondo_a"),
		Identifier.fromNamespaceAndPath("micosafio_menu", "dynamic/fondo_b")
	};
	private static final DynamicTexture[] TEX = new DynamicTexture[2];
	private static final int[] CARGADO = {-1, -1};
	private static int destino = -1;
	private static int pedido = -1;
	private static CompletableFuture<ByteBuffer> enCurso;
	private static long inicio = Util.getMillis();

	/** Lo que hay que dibujar en este momento. */
	public record Imagen(Identifier base, Identifier encima, float mezcla) {
	}

	private Fondo() {
	}

	private static void cargar() {
		if (TEX[0] != null) {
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

		for (int i = 0; i < 2; i++) {
			int n = i;
			TEX[i] = new DynamicTexture(() -> "micosafio_fondo_" + n, ANCHO, ALTO, false);
			Minecraft.getInstance().getTextureManager().register(IDS[i], TEX[i]);
		}

		inicio = Util.getMillis();
	}

	/** Fotograma n de la secuencia de ida y vuelta (así el bucle no da saltos). */
	private static int fotograma(long n) {
		int total = FOTOGRAMAS.size();
		int ciclo = Math.max(1, total * 2 - 2);
		int k = (int) (n % ciclo);
		return k < total ? k : ciclo - k;
	}

	/** Llamar en cada fotograma de dibujo: avanza el vídeo. Devuelve null si todavía no hay imagen. */
	public static Imagen actualizar() {
		cargar();

		if (FOTOGRAMAS.isEmpty()) {
			return null;
		}

		if (enCurso != null && enCurso.isDone()) {
			ByteBuffer pixeles = enCurso.getNow(null);
			enCurso = null;

			if (pixeles != null) {
				copiar(TEX[destino], pixeles);
				STBImage.stbi_image_free(pixeles);
				CARGADO[destino] = pedido;
			}
		}

		double pos = (Util.getMillis() - inicio) * FPS / 1000.0;
		long n = (long) Math.floor(pos);
		float mezcla = (float) (pos - n);
		int actual = fotograma(n);
		int siguiente = fotograma(n + 1);

		if (enCurso == null) {
			int[] quiero = {actual, siguiente};

			for (int q : quiero) {
				if (CARGADO[0] != q && CARGADO[1] != q) {
					// se reutiliza la textura que no se necesita ahora
					int libre = CARGADO[0] == actual || CARGADO[0] == siguiente ? 1 : 0;
					destino = libre;
					pedido = q;
					byte[] datos = FOTOGRAMAS.get(q);
					enCurso = CompletableFuture.supplyAsync(() -> descomprimir(datos), Util.backgroundExecutor());
					break;
				}
			}
		}

		int ia = CARGADO[0] == actual ? 0 : CARGADO[1] == actual ? 1 : -1;
		int ib = CARGADO[0] == siguiente ? 0 : CARGADO[1] == siguiente ? 1 : -1;

		if (ia < 0) {
			// el actual aún no está: se enseña lo que haya
			ia = CARGADO[0] >= 0 ? 0 : CARGADO[1] >= 0 ? 1 : -1;
		}

		if (ia < 0) {
			return null;
		}

		return new Imagen(IDS[ia], ib >= 0 && ib != ia ? IDS[ib] : null, mezcla);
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

	private static void copiar(DynamicTexture textura, ByteBuffer rgba) {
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
