import re,sys,os,collections
S='src/main/java/';R={}
for r,_,f in os.walk(S):
    for n in f:R.setdefault(n,os.path.join(r,n))
pat=sys.argv[1] if len(sys.argv)>1 else '.';V=set();O=collections.defaultdict(list)
for l in open('/tmp/salt/compila.txt',errors='replace'):
    m=re.match(r'(\S+\.java):(\d+):(\d+): compiler\.err\.(\S+?): (.*)',l)
    if not m or m.groups() in V or not re.search(pat,l):continue
    V.add(m.groups());t=re.sub(r'kindname\.|compiler\.misc\.|\b[a-z_]+\.(?=[a-zA-Z_])','',m[5])[:int(sys.argv[2]) if len(sys.argv)>2 else 90]
    try:x=open(R[m[1]]).read().split('\n')[int(m[2])-1].strip()[:170]
    except Exception:x='?'
    O[m[1]].append(f'{m[2]}:{m[3]} {t} || {x}')
for f,L in O.items():
    print('#',f[:-5]);print('\n'.join(L))
