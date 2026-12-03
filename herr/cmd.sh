CP=$(ls *.jar | tr '\n' ':')
J=$(for j in *.jar; do unzip -l $j 2>/dev/null | grep -q "net/minecraft/client/renderer/blockentity/BeaconRenderer.class" && echo $j; done | head -1)
mkdir -p /tmp/x && cd /tmp/x && unzip -oq $OLDPWD/$J 'net/minecraft/client/renderer/blockentity/BeaconRenderer*'
java -jar $OLDPWD/../../herr/vf.jar -s net/minecraft/client/renderer/blockentity/BeaconRenderer.class /tmp/y >/dev/null 2>&1
grep -n "submitBeaconBeam\|translate\|private static void\|public static void" -A3 /tmp/y/BeaconRenderer.java | head -80
