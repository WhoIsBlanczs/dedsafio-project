G=~/.micosafio_mc; S=~/sal; mkdir -p $S
openbox & sleep 2
~/.local/share/micosafio-launcher/MicosafioLauncher > $S/launcher.txt 2>&1 &
sleep 15; import -window root $S/1_abre.png
for i in $(seq 60); do sleep 3; ls $G/mods | grep -q '\.new$' || [ $(ls $G/mods | wc -l) -lt 2 ] || break; done
sleep 8; ls -la $G/mods
xdotool mousemove 936 272 click 1; sleep 1; xdotool type Prueba; sleep 1
xdotool mousemove 762 369 click 1; sleep 1; import -window root $S/2_listo.png
xdotool mousemove 936 662 click 1
for i in $(seq 100); do sleep 3; p=$(pgrep -f KnotClient | head -1); [ -n "$p" ] && break; done
echo "java pid $p"; import -window root $S/3_jugar.png
tr '\0' '\n' < /proc/$p/environ | grep -E '^(LD_|TCL|TK_)' || echo "entorno de java limpio"
sleep 100; import -window root $S/m1.png; xdotool mousemove 636 607 click 1
for i in 2 3 4 5; do sleep 12; import -window root $S/m$i.png; done
kill -0 $p && echo "minecraft sigue abierto"
cp $G/logs/latest.log $S/ ; cp $G/crash-reports/* $S/ ; ls $G $G/mods_no_permitidos
true
