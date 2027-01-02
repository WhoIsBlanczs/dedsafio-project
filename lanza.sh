cd /home/claude/w/h121; U=https://github.com/WhoIsBlanczs/dedsafio-project; python3 convertir.py | grep -v ^bloq
[ -d .git ] || git init -q -b hombrosafio-1.21.1
git add -A; git commit -qm "${1:-Hombrosafio 1.21.1: dimensiones}"; H=$(git rev-parse HEAD); git push -q -f $U hombrosafio-1.21.1 2>&1 | grep -v remote
for i in $(seq 55); do sleep 10; git fetch -q $U hombrosafio-1.21.1-salida 2>/dev/null && git log -1 --format=%s FETCH_HEAD | grep -q $H && break; done
rm -rf /tmp/sal121; mkdir /tmp/sal121; git archive FETCH_HEAD | tar x -C /tmp/sal121; git log -1 --format=%s FETCH_HEAD; echo $H; ls /tmp/sal121; grep -E "error:|PRUEBA|FOTO" /tmp/sal121/*.txt | cut -c1-420 | head -${2:-60}
