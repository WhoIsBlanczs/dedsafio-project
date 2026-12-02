J=$(ls *.jar|tr "\n" ":")
MC=$(ls minecraft-clientOnly-*.jar | head -1)
unzip -l $MC | grep -o "com/mojang/renderpearl/api/[^ ]*\.class" | grep -v '\$' | tr '\n' ' '
echo
for c in com.mojang.renderpearl.api.RenderPass com.mojang.renderpearl.api.CommandEncoder com.mojang.renderpearl.api.GpuDevice com.mojang.renderpearl.api.pipeline.BindGroupLayout net.minecraft.client.renderer.BindGroupLayouts; do javap -cp "$J" $c 2>&1 | head -60; done
FA=$(ls fabric-rendering-v1*.jar | head -1); unzip -l $FA | grep -o "net/fabricmc[^ ]*world[^ ]*\.class"
javap -cp "$J" net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents 2>&1 | head -30
# 1796185208
