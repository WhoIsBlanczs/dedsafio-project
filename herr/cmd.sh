J=$(ls *.jar|tr "\n" ":")
P=com.mojang.renderpearl.api
for c in $P.commands.RenderPass $P.commands.CommandEncoder $P.device.GpuDevice $P.commands.RenderPassDescriptor "$P.pipeline.BindGroupLayout\$Builder" $P.pipeline.UniformType $P.buffers.TransientMemory $P.buffers.GpuBufferSlice com.mojang.blaze3d.systems.RenderSystem 'net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$EndMain' 'net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents$AfterTranslucentFeatures' net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext; do echo "## $c"; javap -cp "$J" "$c" 2>&1 | grep -v "^Compiled" | head -70; done
# 1796185271
