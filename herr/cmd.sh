cat > /tmp/mapw.py <<'PYEOF'
import sys, zipfile, io, re, json, urllib.request, gzip
def get(u): return urllib.request.urlopen(u).read()
man = json.loads(get("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"))
v = [x for x in man["versions"] if x["id"]=="1.21.1"][0]
vj = json.loads(get(v["url"]))
moj = get(vj["downloads"]["client_mappings"]["url"]).decode()
inter = zipfile.ZipFile(io.BytesIO(get("https://maven.fabricmc.net/net/fabricmc/intermediary/1.21.1/intermediary-1.21.1-v2.jar"))).read("mappings/mappings.tiny").decode()
# mojang: named -> obf
cls_n2o = {}; cls_o2n = {}
mem = {}  # (obfclass, obfname, kind, argsig_named) -> named
cur=None
prim={'int':'I','float':'F','double':'D','long':'J','boolean':'Z','byte':'B','char':'C','short':'S','void':'V'}
lines = moj.split("\n")
for l in lines:
    if not l or l.startswith("#"): continue
    if not l.startswith(" "):
        n,o = l[:-1].split(" -> "); cls_n2o[n]=o; cls_o2n[o]=n; cur=o
for l in lines:
    if not l or l.startswith("#"): continue
    if not l.startswith(" "):
        n,o = l[:-1].split(" -> "); cur=o; continue
    l=l.strip(); left,obf = l.split(" -> ")
    left = re.sub(r"^\d+:\d+:","",left)
    typ, rest = left.split(" ",1)
    if "(" in rest:
        name, args = rest.split("(",1); args=args.rstrip(")")
        mem[(cur,obf,'m',args)] = name
        mem.setdefault((cur,obf,'m*'),[]).append((args,name))
    else:
        mem[(cur,obf,'f')] = rest
def tdesc(t):
    d=0
    while t.endswith("[]"): t=t[:-2]; d+=1
    s = prim.get(t) or "L"+cls_n2o.get(t,t).replace(".","/")+";"
    return "["*d+s
def args_from_desc(desc):
    a=desc[1:desc.index(")")]; out=[]; i=0
    while i<len(a):
        j=i
        while a[j]=='[': j+=1
        if a[j]=='L': k=a.index(';',j); out.append(a[i:k+1]); i=k+1
        else: out.append(a[i:j+1]); i=j+1
    return out
res={}
curo=None
for l in inter.split("\n")[1:]:
    p=l.split("\t")
    if len(p)>=3 and p[0]=='c':
        curo=p[1]; it=p[2]; nm=cls_o2n.get(curo.replace("/","."))
        if nm: res[it.split("/")[-1]]=nm
    elif len(p)>=5 and p[1] in('m','f'):
        kind,desc,o,it=p[1],p[2],p[3],p[4]
        oc=curo.replace("/",".")
        if kind=='f':
            n=mem.get((oc,o,'f'))
        else:
            n=None; ad=args_from_desc(desc)
            for args,name in mem.get((oc,o,'m*'),[]):
                al=[x.strip() for x in args.split(",")] if args else []
                if len(al)==len(ad) and all(tdesc(x)==y for x,y in zip(al,ad)): n=name;break
        if n and it not in res: res[it]=n
sys.stdout.buffer.write(gzip.compress("\n".join(k+" "+v for k,v in res.items()).encode()))
PYEOF
python3 /tmp/mapw.py > /tmp/map.gz 2>/tmp/err.txt; cat /tmp/err.txt | tail -5
echo "B64INICIO"; base64 -w 16000 /tmp/map.gz; echo "B64FIN"
# 1796185659
