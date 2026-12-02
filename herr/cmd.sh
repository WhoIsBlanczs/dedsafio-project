J=$(ls *.jar|tr "\n" ":")
javap -cp "$J" 'com.mojang.renderpearl.api.pipeline.RenderPipeline$Builder' | grep public | head -40
javap -p -c -cp "$J" net.minecraft.client.renderer.RenderPipelines | grep -B2 -A40 'String pipeline/lightning' | grep -E "ldc|getstatic|invoke" | head -40
for f in $J; do :; done
C=$(ls *.jar | grep -i -E "client|merged|minecraft" | head -3); echo $C
for j in *.jar; do unzip -l $j 2>/dev/null | grep -q "shaders/core/position_color.vsh" && { echo "== $j"; unzip -p $j assets/minecraft/shaders/core/position_color.vsh; unzip -p $j assets/minecraft/shaders/core/position_color.fsh; unzip -l $j | grep "shaders/include" ; unzip -p $j assets/minecraft/shaders/include/dynamictransforms.glsl; unzip -p $j assets/minecraft/shaders/include/projection.glsl; unzip -p $j assets/minecraft/shaders/include/globals.glsl; break; }; done
