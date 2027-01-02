package com.nahuel.hombroafio;

import java.lang.reflect.Method;
import net.minecraft.world.level.block.Block;

public class TestReflection {
   public static void main(String[] args) {
      for (Method m : Block.class.getDeclaredMethods()) {
         if (m.getName().contains("entityInside")) {
            System.out.println(m);
         }
      }
   }
}
