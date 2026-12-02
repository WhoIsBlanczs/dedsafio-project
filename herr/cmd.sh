MC=$(ls minecraft-clientOnly-*.jar | head -1)
mkdir -p /tmp/x /tmp/o && cd /tmp/x && unzip -q -o $OLDPWD/$MC && cd $OLDPWD
L=""
for c in net/minecraft/client/renderer/rendertype/PreparedRenderType net/minecraft/client/renderer/ShaderManager com/mojang/renderpearl/api/pipeline/PrimitiveTopology com/mojang/renderpearl/api/textures/GpuTexture com/mojang/blaze3d/systems/RenderSystem\$AutoStorageIndexBuffer net/minecraft/client/renderer/MappableRingBuffer com/mojang/renderpearl/api/pipeline/CompiledRenderPipeline net/minecraft/client/renderer/texture/TextureManager; do L="$L /tmp/x/$c.class"; for i in /tmp/x/$c\$*.class; do [ -f "$i" ] && L="$L $i"; done; done
java -jar ../../herr/vf.jar -dgs=1 $L /tmp/o >/dev/null 2>&1
tar czf /tmp/o.tgz -C /tmp o
echo "B64INICIO"; base64 -w 16000 /tmp/o.tgz; echo "B64FIN"
# 1796186135
