J=$(ls *.jar|tr "\n" ":")
javap -p -cp "$J" 'com.mojang.blaze3d.pipeline.RenderPipeline$Builder' | grep public
javap -p -cp "$J" 'net.minecraft.client.renderer.rendertype.RenderSetup$RenderSetupBuilder' 2>/dev/null | grep public
javap -p -cp "$J" net.minecraft.client.renderer.rendertype.RenderSetup | grep -E "public|static"
javap -p -cp "$J" net.minecraft.client.renderer.rendertype.RenderType | grep -E "public static|create"
javap -p -c -cp "$J" net.minecraft.client.renderer.rendertype.RenderTypes | sed -n '/lightning()/,/areturn/p' | head -20
javap -p -c -cp "$J" net.minecraft.client.renderer.RenderPipelines | grep -n "LIGHTNING" | head -5
javap -p -cp "$J" net.minecraft.client.renderer.RenderPipelines | grep -E "SNIPPET|register" | head -40
