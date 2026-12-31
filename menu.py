import subprocess,sys,time,os,glob,shutil
import MicosafioLauncher as L
from PIL import ImageGrab
log=[];t0=time.time();G=os.path.expanduser('~/.micosafio_mc')
def d(x):log.append(f'{time.time()-t0:.0f}s {x}')
L.messagebox.showerror=lambda *a,**k:d('ERROR '+str(a))
inst=L.mll.fabric.install_fabric
def i2(*a,**k):
    r=inst(*a,**k)
    for j in glob.glob(G+'/runtime/**/bin/java.exe',recursive=True):
        for f in glob.glob('mesa/x64/*.dll'):shutil.copy(f,os.path.dirname(j))
    d('mesa puesto');return r
L.mll.fabric.install_fabric=i2
os.environ.update(GALLIUM_DRIVER='llvmpipe',MESA_GL_VERSION_OVERRIDE='4.6COMPAT')
for f in glob.glob('mesa/x64/lvp_icd*.json'):os.environ['VK_ICD_FILENAMES']=os.path.abspath(f)
P=[];P0=subprocess.Popen.__init__
def p1(self,*a,**k):
    P0(self,*a,**k)
    c=a[0] if a else k.get('args')
    if isinstance(c,list) and any('KnotClient' in str(x) for x in c):P.append(self);d('minecraft lanzado; con servidor: '+str('--server' in c))
subprocess.Popen.__init__=p1
root=L.tk.Tk();app=L.LauncherApp(root);app.name_var.set('Prueba');app._select_memory(6)
def jugar():
    if app._updating:root.after(1000,jugar);return
    d(app.status_var.get());app.server_var.set('');app._on_play()   # sin servidor: solo el menu
root.after(3000,jugar);n=[0,0]
def fin(m):
    d(m);ImageGrab.grab().save('menu_fin.png')
    f=G+'/logs/latest.log'
    if os.path.exists(f):log.append(open(f,encoding='utf-8',errors='replace').read()[-9000:])
    for f in glob.glob(G+'/crash-reports/*'):log.append('CRASH '+open(f,encoding='utf-8',errors='replace').read()[:5000])
    open('menu.txt','w',encoding='utf-8').write('\n'.join(log));os._exit(0)
def mira():
    if P:
        n[0]=n[0] or time.time();e=time.time()-n[0]
        if P[0].poll() is not None:fin(f'minecraft cerrado codigo {P[0].poll()} a los {e:.0f}s')
        k=int(e//45)
        if k!=n[1]:n[1]=k;ImageGrab.grab().save(f'menu_{k}.png')
        if e>600:fin('sigue abierto')
    elif time.time()-t0>420:fin('no lanzo')
    root.after(500,mira)
mira();root.mainloop()
