import os,re,shutil,sys
from reglas import comun
shutil.rmtree('src',ignore_errors=True)
for r,d,f in os.walk('orig'):
    for n in f:
        p=os.path.join(r,n);s=comun(open(p).read());q='src/main/java/'+os.path.relpath(p,'orig');os.makedirs(os.path.dirname(q),exist_ok=True);open(q,'w').write(s)
os.makedirs('src/main/resources',exist_ok=True);open('src/main/resources/fabric.mod.json','w').write('{"schemaVersion":1,"id":"hombrosafio","version":"0.2.0"}')
