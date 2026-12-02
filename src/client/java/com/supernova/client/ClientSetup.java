package com.supernova.client;

import net.ruleta.client.fx.Fx;
import net.ruleta.client.fx.FxShader;
import net.ruleta.client.fx.FxTarget;
import net.ruleta.client.fx.RS;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.supernova.SupernovaMod;

import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.resources.Identifier;

public class ClientSetup {
   private static final FxShader sphere = FxShader.de("supernova");
   private static final FxShader additive = sphere;
   private static final FxShader multiply = sphere;




   public static FxShader getSphere() {
      return sphere;
   }

   public static FxShader getAdditive() {
      return additive;
   }

   public static FxShader getMultiply() {
      return multiply;
   }

   public static void registrar() {
      net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(SupernovaMod.SUPERNOVA.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
   }
}
