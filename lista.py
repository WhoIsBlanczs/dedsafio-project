import re,collections
L=dict.fromkeys(l for l in open('/tmp/salt/compila.txt',errors='replace') if re.match(r'\S+\.java:\d+:\d+: compiler\.err',l))
M=collections.defaultdict(collections.Counter)
for l in L:
    m=re.match(r'\S+?:\d+:\d+: compiler\.err\.(\S+): (.*)',l)
    if not m:M['?'][l[:150]]+=1;continue
    k,t=m.groups()
    x=re.search(r'kindname\.(\w+), (\w+),',t);loc=re.search(r'location(?:\.1)?: kindname\.\w+, (?:\w+, )?([\w.$<>?, ]+?)(?:, null)?\)',t)
    if k.startswith('cant.resolve'):M['falta '+x[1]][x[2]+(' @'+re.sub(r'[\w]+\.','',loc[1])[:38] if loc and x[1]!='class' else '')]+=1
    elif k=='doesnt.exist':M['paquete'][t]+=1
    elif k.startswith('cant.apply'):
        y=re.search(r'kindname\.\w+, (\w+), (.*?)(?:,\{|, kindname)',t);M['no encaja'][y[1]+'('+re.sub(r'[\w]+\.','',y[2])[:130]+')' if y else t[:120]]+=1
    else:M[k][re.sub(r'\b[a-z_]+\.(?=[a-zA-Z_])','',t)[:170]]+=1
import sys
for k,c in sorted(M.items(),key=lambda q:-sum(q[1].values())):
    print(f'### {k} {sum(c.values())} ({len(c)})');print(' | '.join(f'{a} {b}' for a,b in c.most_common(int(sys.argv[1]) if len(sys.argv)>1 else 400)))
