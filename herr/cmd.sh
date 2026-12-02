J=$(ls *.jar|tr "\n" ":")
P=com.mojang.renderpearl.api
for c in $P.pipeline.BlendFunction $P.pipeline.BlendFactor $P.pipeline.BlendEquation $P.pipeline.BlendOp $P.pipeline.CompareOp 'com.mojang.blaze3d.systems.RenderSystem$AutoStorageIndexBuffer' com.mojang.blaze3d.buffers.Std140Builder com.mojang.blaze3d.systems.SamplerCache net.minecraft.client.renderer.texture.AbstractTexture com.mojang.blaze3d.pipeline.RenderTarget $P.vertex.VertexFormat; do echo "## $c"; javap -cp "$J" "$c" 2>&1 | grep -v "^Compiled" | head -45; done
javap -c -cp "$J" $P.pipeline.BlendFunction | grep -A30 "static {}" | head -60
# 1796185775
