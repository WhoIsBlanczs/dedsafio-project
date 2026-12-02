MC=$(ls minecraft-clientOnly-*.jar | head -1)
mkdir -p /tmp/x /tmp/o && cd /tmp/x && unzip -q -o $OLDPWD/$MC && cd $OLDPWD
java -jar ../../herr/vf.jar -dgs=1 /tmp/x/net/minecraft/client/MouseHandler.class /tmp/o >/dev/null 2>&1
sed -n '/public void onButton/,/^   }/p' /tmp/o/MouseHandler.java | head -120
# 1796242949
