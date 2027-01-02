cd /home/claude/w/h121t; U=https://github.com/WhoIsBlanczs/dedsafio-project; B=hombrosafio-1.21.1-todo; python3 armar.py || exit 1
[ -d .git ] || git init -q -b $B
git add -A; git commit -q --allow-empty -m "${1:-avance}"; H=$(git rev-parse HEAD); git push -q -f $U $B 2>&1 | grep -iE "error|reject"
for i in $(seq 55); do sleep 9; git fetch -q $U $B-salida 2>/dev/null && git log -1 --format=%s FETCH_HEAD | grep -q $H && break; done
rm -rf /tmp/salt; mkdir /tmp/salt; git archive FETCH_HEAD | tar x -C /tmp/salt; gunzip -f /tmp/salt/compila.txt.gz; git log -1 --format=%s FETCH_HEAD; echo "$H"; python3 resumen.py
