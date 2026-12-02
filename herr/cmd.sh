J=$(ls *.jar|tr "\n" ":")
javap -p -c -cp "$J" net.minecraft.client.renderer.RenderPipelines | sed -n '820,856p'
javap -p -c -cp "$J" net.minecraft.client.renderer.RenderPipelines | grep -n -B14 "putstatic.*Field MATRICES_FOG_SNIPPET" | head -30
javap -p -c -cp "$J" net.minecraft.client.renderer.RenderPipelines | grep -n -B14 "putstatic.*Field GLOBALS_SNIPPET" | head -30
javap -p -cp "$J" com.mojang.renderpearl.api.pipeline.BlendFunction | grep static
javap -p -cp "$J" com.mojang.renderpearl.api.pipeline.ColorTargetState | grep public
javap -p -cp "$J" com.mojang.renderpearl.api.pipeline.DepthStencilState | grep public
javap -p -cp "$J" com.mojang.renderpearl.api.vertex.DefaultVertexFormat 2>/dev/null| grep static || javap -p -cp "$J" com.mojang.blaze3d.vertex.DefaultVertexFormat | grep static
for f in $(unzip -l minecraft-clientOnly-*.jar | grep -o "assets/minecraft/shaders/core/rendertype_lightning[^ ]*\|assets/minecraft/shaders/core/position_color[^ ]*"); do echo "== $f"; unzip -p minecraft-clientOnly-*.jar $f; done
# 1796185104
