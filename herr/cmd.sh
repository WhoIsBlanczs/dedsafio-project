MC=$(ls minecraft-clientOnly-*.jar | head -1)
mkdir -p /tmp/x /tmp/o && cd /tmp/x && unzip -q -o $OLDPWD/$MC && cd $OLDPWD
L=""
for c in net/minecraft/client/renderer/CloudRenderer net/minecraft/client/renderer/SkyRenderer net/minecraft/client/renderer/DynamicGpuData net/minecraft/client/renderer/RenderPipelines net/minecraft/client/renderer/BindGroupLayouts net/minecraft/client/renderer/rendertype/RenderType net/minecraft/client/renderer/rendertype/RenderSetup com/mojang/blaze3d/systems/RenderSystem net/minecraft/client/renderer/WorldBorderRenderer net/minecraft/client/renderer/LevelTargetBundle net/minecraft/client/renderer/state/level/CameraRenderState; do L="$L /tmp/x/$c.class"; for i in /tmp/x/$c\$*.class; do [ -f "$i" ] && L="$L $i"; done; done
java -jar ../../herr/vf.jar -dgs=1 $L /tmp/o >/dev/null 2>&1
mkdir -p /tmp/sh; cp -r /tmp/x/assets/minecraft/shaders /tmp/sh/
ls /tmp/x/net/minecraft/client/renderer/ | tr '\n' ' ' > /tmp/o/lista.txt
tar czf /tmp/o.tgz -C /tmp o sh
echo "B64INICIO"; base64 -w0 /tmp/o.tgz; echo; echo "B64FIN"
# 1796185348
