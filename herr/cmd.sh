MC=$(ls minecraft-clientOnly-*.jar | head -1)
mkdir -p /tmp/x /tmp/o && cd /tmp/x && unzip -q -o $OLDPWD/$MC && cd $OLDPWD
L=""
for c in com/mojang/blaze3d/pipeline/RenderTarget com/mojang/blaze3d/pipeline/TextureTarget com/mojang/renderpearl/api/textures/GpuTexture com/mojang/renderpearl/api/GpuFormat com/mojang/renderpearl/api/commands/RenderPassDescriptor com/mojang/renderpearl/api/commands/RenderPass net/minecraft/client/renderer/ProjectionMatrixBuffer com/mojang/renderpearl/api/pipeline/RenderPipeline net/minecraft/client/renderer/PostPass com/mojang/blaze3d/vertex/DefaultVertexFormat com/mojang/renderpearl/api/vertex/VertexFormatElement; do L="$L /tmp/x/$c.class"; for i in /tmp/x/$c\$*.class; do [ -f "$i" ] && L="$L $i"; done; done
java -jar ../../herr/vf.jar -dgs=1 $L /tmp/o >/dev/null 2>&1
cp /tmp/x/assets/minecraft/shaders/core/blit_screen* /tmp/o/ 2>/dev/null; ls /tmp/x/assets/minecraft/shaders/core | tr '\n' ' ' > /tmp/o/shaders.txt
tar czf /tmp/o.tgz -C /tmp o
echo "B64INICIO"; base64 -w 16000 /tmp/o.tgz; echo "B64FIN"
# 1796185948
