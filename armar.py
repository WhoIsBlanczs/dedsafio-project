import os,re,shutil,sys
from reglas import comun
shutil.rmtree('src',ignore_errors=True)
CL=set()
TX={}
for r,d,f in os.walk('orig'):
    for n in f:TX[os.path.relpath(os.path.join(r,n),'orig')[:-5]]=open(os.path.join(r,n)).read()
for k,t in TX.items():
    if re.search(r'^import (net\.minecraft\.client|com\.mojang\.(renderpearl|blaze3d)|com\.geckolib\.(renderer|model|cache)|net\.fabricmc\.fabric\.api\.client|de\.maxhenkel\.voicechat\.(?!api))',t,re.M) or '/client/' in k:CL.add(k)
SOLO='--cliente' not in sys.argv
print('cliente',len(CL),'servidor',len(TX)-len(CL))
for r,d,f in os.walk('orig'):
    for n in f:
        p=os.path.join(r,n)
        if SOLO and os.path.relpath(p,'orig')[:-5] in CL:continue
        s=comun(open(p).read());q='src/main/java/'+os.path.relpath(p,'orig');os.makedirs(os.path.dirname(q),exist_ok=True);open(q,'w').write(s)
os.makedirs('src/main/resources',exist_ok=True);open('src/main/resources/fabric.mod.json','w').write('{"schemaVersion":1,"id":"hombrosafio","version":"0.2.0"}')
