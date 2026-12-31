import ctypes
from ctypes import wintypes as w
from PIL import ImageGrab
u=ctypes.windll.user32;h=u.FindWindowW(None,"Micosafio launcher");u.MoveWindow(h,0,0,1010,660,True)
import time;time.sleep(2);r=w.RECT();ctypes.windll.dwmapi.DwmGetWindowAttribute(h,9,ctypes.byref(r),ctypes.sizeof(r))
ImageGrab.grab().crop((max(0,r.left),max(0,r.top),r.right,r.bottom)).save("captura.png")
