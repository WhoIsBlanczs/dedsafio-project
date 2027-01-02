# Arreglos guiados por los errores del compilador. Trabaja sobre src/ (ya no se regenera).
import re,sys,collections,gzip
S='src/main/java/';CLA=[l.strip() for l in gzip.open('/tmp/salt/clases.gz','rt')]
DONDE=collections.defaultdict(list)
for c in CLA:
    q=c.replace('/','.').replace('$','.');DONDE[q.split('.')[-1]].append(q)
import os
COMP={f[:-5] for f in os.listdir('compat')}
PUENTE=set(re.findall(r'public static (?:<[^(]*?> )?[\w.<>\[\], ?]+ (\w+)\(',open('compat/P.java').read()))
PC=set(re.findall(r'public static (?:<[^(]*?> )?[\w.<>\[\], ?]+ (\w+)\(',open('compat_cliente/C.java').read()))
REN={'identifier':'location','clientboundPlay':'playS2C','serverboundPlay':'playC2S','affectNeighborsAfterRemoval':'affectNeighborsAfterRemoval','asList':'asList'}
def mascara(s):
    return re.sub(r'"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])+\'',lambda m:m[0][0]+'_'*(len(m[0])-2)+m[0][-1],s)
def inicio(m,i):
    "i = posicion justo despues del final de la expresion; devuelve donde empieza"
    while True:
        while i>0 and m[i-1].isspace():i-=1
        if i>0 and m[i-1] in ')]':
            a={')':'(',']':'['}[m[i-1]];c=m[i-1];n=0;i-=1
            while i>=0:
                if m[i]==c:n+=1
                elif m[i]==a:
                    n-=1
                    if n==0:break
                i-=1
            # cast o llamada
            j=i
            while j>0 and m[j-1].isspace():j-=1
            if j>0 and m[j-1]=='>' and re.search(r'new [\w.]+<[^;{}()]*>$',m[:j]):j=re.search(r'new [\w.]+<[^;{}()]*>$',m[:j]).start();return j
            if j>0 and (m[j-1].isalnum() or m[j-1]=='_') and not re.search(r'\b(return|if|while|for|throw|case|instanceof|else|switch|yield)$',m[:j]):i=j
            elif j>0 and m[j-1] in ')]' and a=='[':i=j;continue
            else:return i
        k=i
        while k>0 and (m[k-1].isalnum() or m[k-1]in'_$'):k-=1
        if k==i and not(i<len(m) and m[i] in '(['):
            if i<len(m) and m[i]=='"':return i
            if i>0 and m[i-1]=='"':return m.rindex('"',0,i-1)
            return i
        i=k
        j=i
        while j>0 and m[j-1].isspace():j-=1
        if j>0 and m[j-1]=='.':i=j-1;continue
        if re.search(r'\bnew$',m[:j]):return j-3
        return i
def cierra(m,i):
    n=0
    while i<len(m):
        if m[i]=='(':n+=1
        elif m[i]==')':
            n-=1
            if n==0:return i
        i+=1
def main():
    E=collections.defaultdict(list);V=set()
    for l in open('/tmp/salt/compila.txt',errors='replace'):
        m=re.match(r'(\S+\.java):(\d+):(\d+): compiler\.err\.(\S+?): (.*)',l)
        if m and m.groups()not in V:V.add(m.groups());E[m[1]].append((int(m[2]),int(m[3]),m[4],m[5]))
    hechos=collections.Counter()
    RUTA={}
    for r,_,fs in os.walk(S):
        for n in fs:RUTA.setdefault(n,[]).append(os.path.relpath(os.path.join(r,n),S))
    E={RUTA[k][0]:v for k,v in E.items() if len(RUTA.get(k,[]))==1}
    for f,L in E.items():
        if not os.path.exists(S+f):continue
        s=open(S+f).read();m=mascara(s);of=[0]
        for x in s.split('\n'):of.append(of[-1]+len(x)+1)
        ED={};imp={};quita=set()
        def ed(a,b,t,k):
            if (a,b)in ED and a!=b:return
            if a==b:ED.setdefault((a,b),[]).append(t)
            else:ED[(a,b)]=[t]
            hechos[k]+=1
        for li,co,k,t in L:
            p=of[li-1]+co-1
            linea=s[of[li-1]:of[li]-1]
            if linea.startswith('import ') and (k=='doesnt.exist' or k.startswith('cant.resolve')):
                n=re.search(r'([\w]+);',linea)[1]
                if linea.startswith('import static'):continue
                if n in COMP:quita.add(linea);imp[n]='ar.hombrosafio.compat.'+n
                else:
                    viejo=linea[7:-1];c=[q for q in DONDE.get(n,[]) if not q.startswith(('ar.','com.nahuel'))]
                    if len(c)>1:
                        d=[q for q in c if q.split('.')[-2]==viejo.split('.')[-2]] or [q for q in c if q.startswith('net.minecraft.world') and viejo.startswith('net.minecraft.world')] or ([q for q in c if 'geckolib' in q] if 'geckolib' in viejo else []);c=d[:1] if d else []
                    if c and c[0]!=viejo:quita.add(linea);imp[n]=c[0];hechos['import']+=1
                continue
            a=re.search(r'kindname\.method, (\w+),',t)
            if (k.startswith('cant.resolve') and a or k.startswith('cant.apply') and a) :
                n=a[1];con=m[p]=='.'
                if n in REN and con and k.startswith('cant.resolve') and REN[n]!=n:
                    q=m.index(n,p);ed(q,q+len(n),REN[n],n);continue
                if n in('x','z') and con and 'ChunkPos' in t:
                    q=m.index('(',p);ed(q,cierra(m,q)+1,'',n);continue
                CLI='net.minecraft.client' in s or 'compat.cliente' in s
                Q='C' if n in PC and CLI else 'P'
                if (n in PUENTE or Q=='C') and not re.search(r'kindname\.variable, \w+, (java\.lang\.)?Object, null',t):
                    q=m.index('(',p);va=m[q+1:cierra(m,q)].strip()==''
                    if con:
                        r=inicio(m,p);rec=m[r:p].strip()
                        if rec=='super':continue
                        if rec and rec[0].isupper() and re.fullmatch(r'\w+',rec):ed(r,q+1,f'{Q}.{n}(',n)
                        else:ed(r,r,f'{Q}.{n}(',n);ed(p,q+1,'' if va else ', ',n)
                    elif m[p:p+len(n)]==n:ed(p,q+1,f'{Q}.{n}(this'+('' if va else ', '),n)
                    imp[Q]='ar.hombrosafio.compat.P' if Q=='P' else 'ar.hombrosafio.compat.cliente.C';continue
            if k=='prob.found.req' and 'possible.loss.of.precision: double, float' in t:
                # el punto es el operador o el parentesis: se envuelve el argumento completo
                n=0;b=p
                if m[p]=='(':b=inicio(m,cierra(m,p)+1)
                elif m[p]=='.':b=inicio(m,p)
                i=b
                while i>0:
                    c=m[i-1]
                    if c==')':n+=1
                    elif c=='(':
                        if n==0:break
                        n-=1
                    elif n==0 and(c in ',;{}=:?' or m[i-6:i]=='return'):break
                    i-=1
                while m[i].isspace():i+=1
                e=p;n=0
                while e<len(m):
                    c=m[e]
                    if c=='(':n+=1
                    elif c==')':
                        if n==0:break
                        n-=1
                    elif n==0 and c in ',;:?':break
                    e+=1
                ed(i,i,'(float)(','float');ed(e,e,')','float');continue
            if k=='prob.found.req' and re.search(r'inconvertible\.types: net\.minecraft\.world\.level\.Level, net\.minecraft\.server\.level\.ServerLevel',t) or k.startswith('cant.apply') and False:
                if m[p]=='(':r=inicio(m,cierra(m,p)+1);e=cierra(m,p)+1
                elif m[p]=='.':r=inicio(m,p);e=re.match(r'\.\s*\w+',m[p:]).end()+p
                else:r=p;e=re.match(r'\w*',m[p:]).end()+p
                if e>r:ed(r,r,'((net.minecraft.server.level.ServerLevel)','nivel');ed(e,e,')','nivel')
        if not ED and not quita and not imp:continue
        for (a,b),x in sorted(ED.items(),key=lambda q:(q[0][0],q[0][1]),reverse=True):s=s[:a]+''.join(reversed(x) if x and x[0]!=')' else x)+s[b:]
        for q in quita:s=s.replace(q+'\n','',1)
        for n,q in imp.items():
            if f'import {q};' not in s and not (q.rsplit('.',1)[0]==re.search(r'^package ([\w.]+);',s,re.M)[1]):s=re.sub(r'^(package [\w.]+;\n)',lambda z:z[1]+f'\nimport {q};',s,count=1,flags=re.M)
        open(S+f,'w').write(s)
    print('arreglos',sum(hechos.values()),hechos.most_common(40))
if __name__=='__main__':main()
