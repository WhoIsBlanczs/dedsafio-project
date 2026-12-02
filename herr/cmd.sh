MC=$(ls minecraft-clientOnly-*.jar | head -1)
mkdir -p /tmp/x /tmp/o && cd /tmp/x && unzip -q -o $OLDPWD/$MC && cd $OLDPWD
L=""
for f in $(grep -rl "transientMemory\|uploadGpu" /tmp/x/net /tmp/x/com | head -12); do L="$L $f"; done
echo "$L" > /tmp/o/usuarios.txt
for c in com/mojang/blaze3d/pipeline/PipelineCache com/mojang/blaze3d/vertex/MeshData com/mojang/blaze3d/vertex/BufferBuilder com/mojang/blaze3d/vertex/Tesselator com/mojang/blaze3d/vertex/ByteBufferBuilder com/mojang/renderpearl/api/buffers/GpuBuffer com/mojang/blaze3d/buffers/Std140Builder net/minecraft/client/renderer/DynamicGpuDataStorageMapped net/minecraft/client/renderer/DynamicGpuDataStorage net/minecraft/client/Minecraft net/minecraft/client/renderer/LevelRenderer net/minecraft/client/renderer/GameRenderer; do L="$L /tmp/x/$c.class"; for i in /tmp/x/$c\$*.class; do [ -f "$i" ] && L="$L $i"; done; done
java -jar ../../herr/vf.jar -dgs=1 $L /tmp/o >/dev/null 2>&1
FA=$(ls fabric-rendering-v1*.jar | head -1); mkdir -p /tmp/fa && cd /tmp/fa && unzip -q -o $OLDPWD/$FA && cd $OLDPWD
java -jar ../../herr/vf.jar -dgs=1 $(find /tmp/fa -name "LevelRender*.class" -o -name "LevelTerrainRenderContext*.class" -o -name "*LevelRendererMixin*.class") /tmp/o >/dev/null 2>&1
tar czf /tmp/o.tgz -C /tmp o
echo "B64INICIO"; base64 -w 16000 /tmp/o.tgz; echo "B64FIN"
# 1796185462
# 1796185523
