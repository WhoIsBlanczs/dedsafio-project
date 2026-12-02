J=$(ls *.jar|tr "\n" ":")
javap -p -cp "$J" 'com.mojang.renderpearl.api.pipeline.RenderPipeline$Builder' | grep public
javap -p -cp "$J" 'com.mojang.renderpearl.api.pipeline.RenderPipeline' | grep "public static"
javap -p -c -cp "$J" net.minecraft.client.renderer.RenderPipelines | grep -n -A40 "LIGHTNING_SNIPPET:L" | grep -B40 "putstatic.*LIGHTNING_SNIPPET" | head -45
javap -p -c -cp "$J" net.minecraft.client.renderer.RenderPipelines | grep -n -B30 "putstatic.*Field LIGHTNING:" | head -40
javap -p -c -cp "$J" net.minecraft.client.renderer.rendertype.RenderTypes | grep -n -B25 "putstatic.*Field LIGHTNING:" | head -30
javap -p -cp "$J" net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents 2>/dev/null | head; ls | head -30
