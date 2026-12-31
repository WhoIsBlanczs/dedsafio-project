import subprocess,sys,time,threading,os,ctypes,json
import MicosafioLauncher as L
from PIL import ImageGrab
L.messagebox.showerror=lambda *a,**k:log.append('ERROR '+str(a))
log=[]
os.environ['PATH']=os.pathsep.join(x for x in os.environ['PATH'].split(os.pathsep) if not os.path.exists(os.path.join(x,'java.exe')))
import shutil;log.append('java en PATH: '+str(shutil.which('java')))
def consolas():
    u=ctypes.windll.user32;r=[]
    @ctypes.WINFUNCTYPE(ctypes.c_bool,ctypes.c_void_p,ctypes.c_void_p)
    def f(h,_):
        if u.IsWindowVisible(ctypes.c_void_p(h)):
            b=ctypes.create_unicode_buffer(200);u.GetClassNameW(ctypes.c_void_p(h),b,200);t=ctypes.create_unicode_buffer(200);u.GetWindowTextW(ctypes.c_void_p(h),t,200)
            if 'Console' in b.value or 'CASCADIA' in b.value:r.append(t.value)
        return True
    u.EnumWindows(f,0);return r
root=L.tk.Tk();app=L.LauncherApp(root);antes=consolas();nuevas=set()
P0=subprocess.Popen.__init__
def P(self,*a,**k):log.append('PROCESO '+str(a[0] if a else k.get('args'))[:160]);P0(self,*a,**k);self._t=time.time()
subprocess.Popen.__init__=P
app.name_var.set('Prueba');app.mem_var.set(4)
os.makedirs(os.path.expanduser('~/.micosafio_mc/mods'),exist_ok=True);open(os.path.expanduser('~/.micosafio_mc/mods/xray_ajeno.jar'),'wb').write(b'x')
def jugar():
    if app._updating:root.after(1000,jugar);return
    app._on_play();log.append('JUGAR')
root.after(3000,jugar);t0=time.time();last=[None,0]
def mira():
    for c in consolas():
        if c not in antes:nuevas.add(c)
    s=app.status_var.get()
    if s!=last[0]:last[0]=s;log.append(f'{time.time()-t0:.0f}s {s}')
    if 'iniciado' in s and not last[1]:last[1]=time.time()
    if (last[1] and time.time()-last[1]>45) or time.time()-t0>420:
        ImageGrab.grab().save('juego.png')
        lg=os.path.expanduser('~/.micosafio_mc/logs/latest.log')
        log.append('CONSOLAS NUEVAS '+str(nuevas));g=os.path.expanduser('~/.micosafio_mc');log.append('MODS '+str(os.listdir(g+'/mods'))+' APARTADOS '+str(os.listdir(g+'/mods_no_permitidos') if os.path.isdir(g+'/mods_no_permitidos') else None)+' OCULTA '+str(bool(ctypes.windll.kernel32.GetFileAttributesW(g+'/mods')&2)))
        if os.path.exists(lg):log.append(open(lg,encoding='utf-8',errors='replace').read()[-3500:])
        open('prueba.txt','w',encoding='utf-8').write('\n'.join(log));os._exit(0)
    root.after(100,mira)
mira();root.mainloop()
