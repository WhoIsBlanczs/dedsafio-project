find ~/.gradle/caches -name '*.jar' 2>/dev/null | grep -iE 'minecraft|26\.3' | head -20
for j in $(find ~/.gradle/caches -name '*.jar' 2>/dev/null | grep -iE 'minecraft' ); do n=$(unzip -l $j 2>/dev/null | grep -c 'worldgen/'); [ "$n" -gt 0 ] && echo "$j $n"; done | head
