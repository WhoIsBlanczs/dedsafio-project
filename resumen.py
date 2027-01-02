import re,collections
L=[l for l in open('/tmp/salt/compila.txt',errors='replace') if re.match(r'\S+\.java:\d+:\d+: compiler\.err',l)]
L=list(dict.fromkeys(L));print('ERRORES',len(L));F=collections.Counter(l.split(':')[0] for l in L);print('archivos con error',len(F))
K=collections.Counter(re.sub(r'^\S+\.java:\d+:\d+: compiler\.err\.','',l).strip()[:170] for l in L)
for k,v in K.most_common(110):print(v,k)
