import asyncio
import ctypes
import fnmatch
import hashlib
import json
import math
import os
import shutil
import subprocess
import sys
import threading
import time
import tkinter as tk
import types
import urllib.error
import urllib.request
import uuid
from tkinter import messagebox

import minecraft_launcher_lib as mll

try:
    from pypresence import Presence as DiscordPresence
except ImportError:
    DiscordPresence = None


def hide_console_windows() -> None:
    """Evita las ventanas negras de cmd que abren Java y el instalador de Fabric."""
    if sys.platform != "win32":
        return
    original_init = subprocess.Popen.__init__

    def _init(self, *args, **kwargs):
        kwargs["creationflags"] = kwargs.get("creationflags", 0) | subprocess.CREATE_NO_WINDOW
        original_init(self, *args, **kwargs)

    subprocess.Popen.__init__ = _init

    # Al instalar Java, la librería lanza "chmod" por cada archivo; en Windows no sirve para nada.
    mll.runtime.subprocess = types.SimpleNamespace(run=lambda *_a, **_k: None)


hide_console_windows()


def get_script_dir() -> str:
    if getattr(sys, "frozen", False) and hasattr(sys, "_MEIPASS"):
        return os.path.abspath(sys._MEIPASS)
    return os.path.dirname(os.path.abspath(__file__))


def get_resources_dir(base_dir: str) -> str:
    for folder_name in ("resources", "resource", "Resources", "Resource", "Resurces", "resurces"):
        candidate = os.path.join(base_dir, folder_name)
        if os.path.isdir(candidate):
            return candidate
    return os.path.join(base_dir, "resources")


def get_data_dir() -> str:
    """El .exe se abre desde una carpeta temporal que se borra: los ajustes van a la del usuario."""
    if not getattr(sys, "frozen", False):
        return SCRIPT_DIR
    data_dir = os.path.join(os.path.expanduser("~"), ".micosafio_launcher")
    try:
        os.makedirs(data_dir, exist_ok=True)
    except OSError:
        return os.path.dirname(sys.executable)
    return data_dir


SCRIPT_DIR = get_script_dir()
DATA_DIR = get_data_dir()
BASE_DIR = SCRIPT_DIR
RESOURCES_DIR = get_resources_dir(SCRIPT_DIR)
CONFIG_PATH = os.path.join(DATA_DIR, "launcher_config.json")
USER_TXT_PATH = os.path.join(DATA_DIR, "user.txt")
MAIN_LOGO_PATH = os.path.join(RESOURCES_DIR, "LogoMicosafio.png")
WINDOW_LOGO_PATH = os.path.join(RESOURCES_DIR, "LogoVentana.png")
WINDOW_ICO_PATH = os.path.join(RESOURCES_DIR, "LogoVentana.ico")
BACKGROUND_PATH = os.path.join(RESOURCES_DIR, "Fondo.png")
BUNDLED_MODS_DIR = os.path.join(RESOURCES_DIR, "mods")
APP_USER_MODEL_ID = "Micosafio.Launcher.App"
DISCORD_CLIENT_ID = "1578581663259172956"

# Lista de mods en internet. Al abrir el launcher se lee y se descarga lo que haya cambiado.
MANIFEST_URL = "https://raw.githubusercontent.com/WhoIsBlanczs/dedsafio-project/launcher/manifest.json"

# Los mods se controlan desde la lista de internet; esto queda vacío a propósito.
DIRECT_MOD_DOWNLOADS = []

DEFAULT_MC_VERSION = "26.3"
DEFAULT_LOADER_VERSION = "0.20.1"

# TODO: REEMPLAZAR TEXTO DE NOTICIAS AQUÍ
NEWS_ITEMS = [

]

# TODO: REEMPLAZAR MOMENTOS REVEAL Y CAMBIOS DE DIFICULTAD AQUÍ
TWISTS_ITEMS = [
    
        
            
]

DEFAULT_CONFIG = {
    "player_name": "",
    "memory_gb": 8,
    "server_address": "",
    "update_url": MANIFEST_URL,
    "close_on_launch": False,
    "logo_path": MAIN_LOGO_PATH,
    "game_dir": os.path.join(os.path.expanduser("~"), ".micosafio_mc"),
}


def resolve_resource_file(path_value: str | None, fallback_filename: str) -> str:
    fallback_path = os.path.join(RESOURCES_DIR, fallback_filename)
    if path_value:
        if os.path.isabs(path_value) and os.path.exists(path_value):
            return path_value
        rel_to_script = os.path.join(SCRIPT_DIR, path_value)
        if os.path.exists(rel_to_script):
            return rel_to_script
        rel_to_resources = os.path.join(RESOURCES_DIR, os.path.basename(path_value))
        if os.path.exists(rel_to_resources):
            return rel_to_resources
    return fallback_path


def set_windows_app_id(app_id: str = APP_USER_MODEL_ID) -> None:
    if sys.platform == "win32":
        try:
            ctypes.windll.shell32.SetCurrentProcessExplicitAppUserModelID(app_id)
        except Exception:
            pass


def load_user_txt() -> str:
    if os.path.exists(USER_TXT_PATH):
        try:
            with open(USER_TXT_PATH, "r", encoding="utf-8") as f:
                return f.read().strip()
        except OSError:
            pass
    return ""


def save_user_txt(player_name: str) -> None:
    clean_name = str(player_name or "").strip()
    try:
        with open(USER_TXT_PATH, "w", encoding="utf-8") as f:
            f.write(clean_name)
    except OSError:
        pass


def load_config() -> dict:
    cfg = dict(DEFAULT_CONFIG)
    if os.path.exists(CONFIG_PATH):
        try:
            with open(CONFIG_PATH, "r", encoding="utf-8") as f:
                data = json.load(f)
                if isinstance(data, dict):
                    cfg.update(data)
        except (OSError, json.JSONDecodeError):
            pass
    user_txt_name = load_user_txt()
    if user_txt_name:
        cfg["player_name"] = user_txt_name
    cfg["logo_path"] = resolve_resource_file(cfg.get("logo_path"), "LogoMicosafio.png")
    if not str(cfg.get("update_url") or "").strip():
        cfg["update_url"] = MANIFEST_URL
    if not cfg.get("game_dir"):
        cfg["game_dir"] = DEFAULT_CONFIG["game_dir"]
    return cfg


def save_config(cfg: dict) -> None:
    try:
        with open(CONFIG_PATH, "w", encoding="utf-8") as f:
            json.dump(cfg, f, indent=2, ensure_ascii=False)
    except OSError:
        pass
    save_user_txt(str(cfg.get("player_name", "")))


def file_sha1(path: str) -> str:
    h = hashlib.sha1()
    with open(path, "rb") as f:
        while True:
            chunk = f.read(65536)
            if not chunk:
                break
            h.update(chunk)
    return h.hexdigest()


def is_safe_mod_name(name: str) -> bool:
    return (
        name.lower().endswith(".jar")
        and name == os.path.basename(name)
        and not any(ch in name for ch in '/\\:*?"<>|')
    )


def download_file(url: str, dest: str, expected_sha1: str = "", on_progress=None) -> None:
    """Descarga a un .tmp, comprueba que llegó entero y solo entonces reemplaza el archivo."""
    if not url.lower().startswith("https://"):
        raise ValueError("El enlace de descarga debe empezar por https://")
    tmp_path = dest + ".tmp"
    last_error: Exception | None = None
    for attempt in range(3):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "MicosafioLauncher/1.0"})
            h = hashlib.sha1()
            done = 0
            with urllib.request.urlopen(req, timeout=60) as resp, open(tmp_path, "wb") as out_f:
                total = int(resp.headers.get("Content-Length") or 0)
                while True:
                    chunk = resp.read(262144)
                    if not chunk:
                        break
                    out_f.write(chunk)
                    h.update(chunk)
                    done += len(chunk)
                    if on_progress is not None:
                        on_progress(done, total)
            if total and done != total:
                raise OSError("La descarga se cortó.")
            if expected_sha1 and h.hexdigest() != expected_sha1:
                raise OSError("El archivo descargado no coincide con el publicado.")
            os.replace(tmp_path, dest)
            return
        except OSError as exc:
            last_error = exc
            try:
                os.remove(tmp_path)
            except OSError:
                pass
            if attempt < 2:
                time.sleep(2)
    raise last_error or OSError("No se pudo descargar.")


def _apply_win32_taskbar_icon(win: tk.Misc, ico_path: str) -> None:
    if sys.platform != "win32" or not os.path.exists(ico_path):
        return
    try:
        user32 = ctypes.windll.user32
        user32.GetParent.argtypes = [ctypes.c_void_p]
        user32.GetParent.restype = ctypes.c_void_p
        user32.GetAncestor.argtypes = [ctypes.c_void_p, ctypes.c_uint]
        user32.GetAncestor.restype = ctypes.c_void_p
        user32.LoadImageW.argtypes = [
            ctypes.c_void_p,
            ctypes.c_wchar_p,
            ctypes.c_uint,
            ctypes.c_int,
            ctypes.c_int,
            ctypes.c_uint,
        ]
        user32.LoadImageW.restype = ctypes.c_void_p
        user32.SendMessageW.argtypes = [
            ctypes.c_void_p,
            ctypes.c_uint,
            ctypes.c_size_t,
            ctypes.c_void_p,
        ]
        user32.SendMessageW.restype = ctypes.c_size_t

        wm_seticon = 0x0080
        icon_small = 0
        icon_big = 1
        image_icon = 1
        lr_loadfromfile = 0x0010
        ga_root = 2

        h_big = user32.LoadImageW(None, ico_path, image_icon, 48, 48, lr_loadfromfile)
        h_small = user32.LoadImageW(None, ico_path, image_icon, 16, 16, lr_loadfromfile)
        if not h_big and not h_small:
            return
        win._win32_hicon_refs = (h_big, h_small)

        def _send() -> None:
            try:
                if not win.winfo_exists():
                    return
                child_hwnd = win.winfo_id()
                root_hwnd = user32.GetAncestor(child_hwnd, ga_root)
                parent_hwnd = user32.GetParent(child_hwnd)
                targets = []
                for hwnd in (root_hwnd, parent_hwnd, child_hwnd):
                    if hwnd and hwnd not in targets:
                        targets.append(hwnd)
                for target in targets:
                    if h_big:
                        user32.SendMessageW(target, wm_seticon, icon_big, h_big)
                    if h_small:
                        user32.SendMessageW(target, wm_seticon, icon_small, h_small)
            except Exception:
                pass

        win.update_idletasks()
        _send()
        win.after(60, _send)
        win.after(150, _send)
    except Exception:
        pass


class DiscordRPCManager:
    def __init__(self, client_id: str) -> None:
        self.client_id = str(client_id).strip()
        self._lock = threading.Lock()
        self._wake_event = threading.Event()
        self._stop_event = threading.Event()
        self._payload: dict | None = None
        self._dirty = False
        self._started = False
        self.available = DiscordPresence is not None

    def start(self) -> None:
        if not self.client_id or not self.available:
            return
        with self._lock:
            if self._started:
                return
            self._started = True
        threading.Thread(target=self._worker_loop, daemon=True).start()

    def set_activity(
        self,
        details: str,
        state: str,
        start_ts: int | None = None,
        large_text: str | None = None,
    ) -> None:
        if not self.client_id or not self.available:
            return
        payload = {
            "details": str(details)[:128],
            "state": str(state)[:128],
        }
        if start_ts is not None:
            payload["start"] = int(start_ts)
        if large_text:
            payload["large_text"] = str(large_text)[:128]
        with self._lock:
            if payload == self._payload and not self._dirty:
                return
            self._payload = payload
            self._dirty = True
        if not self._started:
            self.start()
        self._wake_event.set()

    def close(self) -> None:
        self._stop_event.set()
        self._wake_event.set()

    def _worker_loop(self) -> None:
        loop = asyncio.new_event_loop()
        asyncio.set_event_loop(loop)
        rpc = None
        last_connect_attempt = 0.0
        try:
            while not self._stop_event.is_set():
                now = time.monotonic()
                if rpc is None and (now - last_connect_attempt >= 5.0 or last_connect_attempt == 0.0):
                    last_connect_attempt = now
                    try:
                        client = DiscordPresence(self.client_id, loop=loop, connection_timeout=3)
                        client.connect()
                        rpc = client
                        with self._lock:
                            self._dirty = self._payload is not None
                    except Exception:
                        rpc = None

                if rpc is not None:
                    payload_to_send = None
                    with self._lock:
                        if self._dirty and self._payload is not None:
                            payload_to_send = dict(self._payload)
                            self._dirty = False
                    if payload_to_send is not None:
                        try:
                            rpc.update(**payload_to_send)
                        except Exception:
                            try:
                                rpc.close()
                            except Exception:
                                pass
                            rpc = None
                            with self._lock:
                                self._dirty = True

                self._wake_event.wait(timeout=5.0)
                self._wake_event.clear()
        finally:
            if rpc is not None:
                try:
                    rpc.clear()
                except Exception:
                    pass
                try:
                    rpc.close()
                except Exception:
                    pass
            try:
                loop.close()
            except Exception:
                pass


def apply_window_icon(win: tk.Misc) -> None:
    set_windows_app_id(APP_USER_MODEL_ID)
    icon_path = resolve_resource_file(WINDOW_LOGO_PATH, "LogoVentana.png")
    if os.path.exists(icon_path):
        try:
            icon_img = tk.PhotoImage(file=icon_path)
            win.iconphoto(True, icon_img)
            win._window_icon_ref = icon_img
        except tk.TclError:
            pass

    ico_path = resolve_resource_file(WINDOW_ICO_PATH, "LogoVentana.ico")
    if os.path.exists(ico_path):
        try:
            if isinstance(win, tk.Tk):
                win.iconbitmap(default=ico_path)
            else:
                win.iconbitmap(ico_path)
        except tk.TclError:
            pass
        _apply_win32_taskbar_icon(win, ico_path)


_ARC_COS = (1.0, 0.9239, 0.7071, 0.3827, 0.0)
_ARC_SIN = (0.0, 0.3827, 0.7071, 0.9239, 1.0)


def draw_rounded_rect(canvas: tk.Canvas, x1: int, y1: int, x2: int, y2: int, r: int, **kwargs):
    w = x2 - x1
    h = y2 - y1
    r = max(0, min(r, w // 2, h // 2))
    if r <= 0:
        return canvas.create_rectangle(x1, y1, x2, y2, **kwargs)

    points = []
    for i in range(5):
        points.extend((x2 - r + r * _ARC_SIN[i], y1 + r - r * _ARC_COS[i]))
    for i in range(5):
        points.extend((x2 - r + r * _ARC_COS[i], y2 - r + r * _ARC_SIN[i]))
    for i in range(5):
        points.extend((x1 + r - r * _ARC_SIN[i], y2 - r + r * _ARC_COS[i]))
    for i in range(5):
        points.extend((x1 + r - r * _ARC_COS[i], y1 + r - r * _ARC_SIN[i]))
    return canvas.create_polygon(points, smooth=False, **kwargs)


def center_window(win: tk.Toplevel | tk.Tk, width: int, height: int, parent: tk.Misc | None = None) -> None:
    win.update_idletasks()
    if parent is not None and parent.winfo_ismapped():
        px = parent.winfo_rootx()
        py = parent.winfo_rooty()
        pw = parent.winfo_width()
        ph = parent.winfo_height()
        x = px + max(0, (pw - width) // 2)
        y = py + max(0, (ph - height) // 2)
    else:
        sw = win.winfo_screenwidth()
        sh = win.winfo_screenheight()
        x = max(0, (sw - width) // 2)
        y = max(0, (sh - height) // 2)
    win.geometry(f"{width}x{height}+{x}+{y}")


class RoundedButton(tk.Canvas):
    def __init__(
        self,
        parent,
        text: str,
        command=None,
        bg="#151922",
        hover_bg="#1E2430",
        active_bg: str | None = None,
        fg="#DCE2EE",
        border="#232938",
        hover_border: str | None = None,
        radius: int = 8,
        height: int = 34,
        width: int | None = None,
        font=("Segoe UI", 9, "bold"),
        parent_bg: str | None = None,
    ):
        super().__init__(
            parent,
            bg=parent_bg or parent.cget("bg"),
            highlightthickness=0,
            bd=0,
            height=height,
            width=width or 120,
            cursor="hand2",
        )
        self._auto_width = width is None
        self.text = text
        self.command = command
        self._bg = bg
        self._hover_bg = hover_bg
        self._active_bg = active_bg or hover_bg
        self._fg = fg
        self._border = border
        self._hover_border = hover_border or border
        self._radius = radius
        self._height = height
        self._font = font
        self._hovered = False
        self._pressed = False
        self._disabled = False

        if self._auto_width:
            probe = tk.Label(self, text=text, font=font)
            est_w = probe.winfo_reqwidth() + 28
            probe.destroy()
            self.configure(width=max(est_w, 64))

        self.bind("<Configure>", lambda _e: self._redraw())
        self.bind("<Enter>", self._on_enter)
        self.bind("<Leave>", self._on_leave)
        self.bind("<ButtonPress-1>", self._on_press)
        self.bind("<ButtonRelease-1>", self._on_release)
        self._redraw()

    def set_text(self, text: str) -> None:
        if self.text != text:
            self.text = text
            if self._auto_width:
                probe = tk.Label(self, text=text, font=self._font)
                est_w = probe.winfo_reqwidth() + 28
                probe.destroy()
                self.configure(width=max(est_w, 64))
            self._redraw()

    def set_enabled(self, enabled: bool) -> None:
        self._disabled = not enabled
        if self._disabled:
            self._hovered = False
            self._pressed = False
        self.configure(cursor="hand2" if enabled else "arrow")
        self._redraw()

    def set_style(
        self,
        bg: str,
        hover_bg: str,
        fg: str,
        border: str,
        active_bg: str | None = None,
        hover_border: str | None = None,
    ) -> None:
        self._bg = bg
        self._hover_bg = hover_bg
        self._active_bg = active_bg or hover_bg
        self._fg = fg
        self._border = border
        self._hover_border = hover_border or border
        self._redraw()

    def _on_enter(self, _e) -> None:
        if self._disabled:
            return
        self._hovered = True
        self._redraw()

    def _on_leave(self, _e) -> None:
        self._hovered = False
        self._pressed = False
        self._redraw()

    def _on_press(self, _e) -> None:
        if self._disabled:
            return
        self._pressed = True
        self._redraw()

    def _on_release(self, event) -> None:
        was_pressed = self._pressed
        self._pressed = False
        self._redraw()
        if not self._disabled and was_pressed and callable(self.command):
            if 0 <= event.x <= self.winfo_width() and 0 <= event.y <= self.winfo_height():
                self.command()

    def _redraw(self) -> None:
        if not self.winfo_exists():
            return
        self.delete("all")
        w = max(self.winfo_width(), int(self.cget("width")))
        h = max(self.winfo_height(), self._height)
        if self._disabled:
            fill = "#182030"
            fg = "#69758B"
            border = "#242E44"
        elif self._pressed:
            fill = self._active_bg
            fg = self._fg
            border = self._hover_border
        elif self._hovered:
            fill = self._hover_bg
            fg = self._fg
            border = self._hover_border
        else:
            fill = self._bg
            fg = self._fg
            border = self._border
        draw_rounded_rect(
            self,
            1,
            1,
            w - 1,
            h - 1,
            self._radius,
            fill=fill,
            outline=border,
            width=1,
        )
        y_offset = 1 if self._pressed and not self._disabled else 0
        self.create_text(w // 2, (h // 2) + y_offset, text=self.text, fill=fg, font=self._font)


class RoundedEntry(tk.Canvas):
    def __init__(
        self,
        parent,
        textvariable: tk.StringVar,
        bg="#171D2B",
        fg="#F2F5FA",
        border="#283146",
        focus_border="#4B6396",
        radius: int = 8,
        height: int = 36,
        font=("Segoe UI", 10),
        parent_bg: str | None = None,
        show: str = "",
    ):
        super().__init__(
            parent,
            bg=parent_bg or parent.cget("bg"),
            highlightthickness=0,
            bd=0,
            height=height,
        )
        self._bg = bg
        self._fg = fg
        self._border = border
        self._focus_border = focus_border
        self._radius = radius
        self._height = height
        self._focused = False

        self.entry = tk.Entry(
            self,
            textvariable=textvariable,
            bg=bg,
            fg=fg,
            insertbackground=fg,
            selectbackground="#2563EB",
            selectforeground="#FFFFFF",
            relief="flat",
            bd=0,
            highlightthickness=0,
            font=font,
            show=show,
        )
        self.entry.bind("<FocusIn>", self._on_focus_in)
        self.entry.bind("<FocusOut>", self._on_focus_out)
        self.bind("<Configure>", self._on_resize)
        self.bind("<Button-1>", lambda _e: self.entry.focus_set())

    def _on_focus_in(self, _e) -> None:
        self._focused = True
        self._redraw()

    def _on_focus_out(self, _e) -> None:
        self._focused = False
        self._redraw()

    def _on_resize(self, _e) -> None:
        if not self.winfo_exists():
            return
        w = self.winfo_width()
        h = self.winfo_height()
        self._redraw()
        pad_x = max(12, self._radius + 2)
        entry_h = max(18, h - 10)
        self.entry.place(x=pad_x, y=(h - entry_h) // 2, width=max(20, w - pad_x * 2), height=entry_h)

    def _redraw(self) -> None:
        if not self.winfo_exists():
            return
        self.delete("all")
        w = self.winfo_width()
        h = self.winfo_height()
        if w <= 2 or h <= 2:
            return
        outline = self._focus_border if self._focused else self._border
        draw_rounded_rect(
            self,
            1,
            1,
            w - 1,
            h - 1,
            self._radius,
            fill=self._bg,
            outline=outline,
            width=1,
        )


class RoundedToggle(tk.Canvas):
    def __init__(
        self,
        parent,
        variable: tk.BooleanVar,
        on_bg: str = "#F2B84B",
        off_bg: str = "#1F283B",
        knob_color: str = "#FFFFFF",
        border_on: str = "#F5C86C",
        border_off: str = "#2C3852",
        width: int = 44,
        height: int = 24,
        parent_bg: str | None = None,
    ):
        super().__init__(
            parent,
            bg=parent_bg or parent.cget("bg"),
            highlightthickness=0,
            bd=0,
            width=width,
            height=height,
            cursor="hand2",
        )
        self.variable = variable
        self._on_bg = on_bg
        self._off_bg = off_bg
        self._knob_color = knob_color
        self._border_on = border_on
        self._border_off = border_off
        self._toggle_w = width
        self._toggle_h = height
        self._trace_id: str | None = None

        self.bind("<Button-1>", lambda _e: self.toggle())
        try:
            self._trace_id = self.variable.trace_add("write", self._on_var_write)
        except tk.TclError:
            self._trace_id = None
        self.bind("<Destroy>", self._on_destroy, add="+")
        self._redraw()

    def _on_var_write(self, *_args) -> None:
        if self.winfo_exists():
            self._redraw()

    def _on_destroy(self, _e=None) -> None:
        if self._trace_id is not None:
            try:
                self.variable.trace_remove("write", self._trace_id)
            except tk.TclError:
                pass
            self._trace_id = None

    def toggle(self) -> None:
        self.variable.set(not bool(self.variable.get()))

    def _redraw(self) -> None:
        if not self.winfo_exists():
            return
        self.delete("all")
        checked = bool(self.variable.get())
        bg = self._on_bg if checked else self._off_bg
        border = self._border_on if checked else self._border_off
        r = (self._toggle_h - 2) // 2
        draw_rounded_rect(
            self,
            1,
            1,
            self._toggle_w - 1,
            self._toggle_h - 1,
            r,
            fill=bg,
            outline=border,
            width=1,
        )
        pad = 4
        d = self._toggle_h - pad * 2
        kx = (self._toggle_w - pad - d) if checked else pad
        self.create_oval(
            kx,
            pad,
            kx + d,
            pad + d,
            fill="#11141C" if checked else self._knob_color,
            outline="",
        )


class LauncherApp:
    def __init__(self, root: tk.Tk) -> None:
        self.root = root
        self.root.title("Micosafio launcher")
        center_window(self.root, 1120, 640)
        self.root.minsize(980, 600)
        self.root.configure(bg="#0B0E14")
        apply_window_icon(self.root)

        self.cfg = load_config()
        save_config(self.cfg)

        self.name_var = tk.StringVar(value=self.cfg.get("player_name", ""))
        self.mem_var = tk.IntVar(value=int(self.cfg.get("memory_gb", 8)))
        self.server_var = tk.StringVar(value=self.cfg.get("server_address", ""))
        self.status_var = tk.StringVar(value="")
        self._active_tab = "profile"
        self._tab_anim_id: str | None = None
        self._tab_bar_x = 0.0
        self._tab_bar_w = 0.0
        self._laying_out_news = False
        self._raw_bg = None
        self.bg_photo = None
        self._raw_logo = None
        self.logo_photo = None
        self._news_logo_photo = None
        self._twists_logo_photo = None
        self._brand_icon_photo = None
        self._launching = False
        self._updating = False
        self._remote_manifest: dict | None = None
        self._progress_value: float | None = None
        self._copy_reset_after_id: str | None = None
        self._rpc_debounce_id: str | None = None
        self._session_start_ts = int(time.time())
        self._rpc = DiscordRPCManager(DISCORD_CLIENT_ID)

        self.root.protocol("WM_DELETE_WINDOW", self._on_close)
        self.name_var.trace_add("write", self._on_name_changed)
        self.server_var.trace_add("write", self._on_server_changed)
        self.root.bind("<Configure>", self._on_root_resize)
        self._build_ui()
        self._load_background()
        self._load_logo()
        self._refresh_visual_state()
        self._rpc.start()
        self._update_rpc_menu()
        self._start_update_check()

    def _get_pack_meta(self) -> tuple[str, str]:
        pack_name = "Micosafio 1"
        mc_ver = DEFAULT_MC_VERSION
        if isinstance(self._remote_manifest, dict):
            pack_name = str(self._remote_manifest.get("pack_name") or pack_name).strip()
            mc_ver = str(self._remote_manifest.get("game_version") or mc_ver).strip()
        return pack_name, mc_ver

    def _update_rpc_menu(self) -> None:
        if self._updating or self._launching:
            return
        pack_name, mc_ver = self._get_pack_meta()
        nickname = self.name_var.get().strip()
        tab_states = {
            "news": "Noticias",
            "twists": "Giros",
        }
        if self._active_tab in tab_states:
            state = tab_states[self._active_tab]
        else:
            state = f"Jugador: {nickname}" if nickname else "Configuración de usuario"
        self._rpc.set_activity(
            details=f"{pack_name} · En el launcher",
            state=state,
            start_ts=self._session_start_ts,
            large_text=f"Minecraft {mc_ver} · Fabric",
        )

    def _on_close(self) -> None:
        save_user_txt(self.name_var.get().strip())
        self._rpc.close()
        try:
            self.root.destroy()
        except tk.TclError:
            pass

    def _set_status(self, msg: str) -> None:
        def _apply() -> None:
            if not self.root.winfo_exists():
                return
            self.status_var.set(msg)
            self._refresh_visual_state()

        if self.root.winfo_exists():
            self.root.after(0, _apply)

    def _set_progress(self, value: float | None) -> None:
        def _apply() -> None:
            if not self.root.winfo_exists():
                return
            self._progress_value = value
            self._redraw_progress()

        if self.root.winfo_exists():
            self.root.after(0, _apply)

    def _set_play_enabled(self, enabled: bool) -> None:
        def _apply() -> None:
            if not self.root.winfo_exists():
                return
            self.play_btn.set_enabled(enabled)
            self._refresh_visual_state()

        if self.root.winfo_exists():
            self.root.after(0, _apply)

    def _get_status_tone(self) -> tuple[str, str]:
        msg = self.status_var.get().strip().lower()
        if self._updating:
            return "#3B82F6", "Actualizando"
        if self._launching:
            return "#F2B84B", "Iniciando"
        if "actualizado" in msg or "copiada" in msg or "listos" in msg:
            return "#34D399", "Listo"
        if "modo local" in msg or "no se pudo" in msg:
            return "#94A3B8", "Modo local"
        if "iniciado" in msg:
            return "#34D399", "En juego"
        return "#60A5FA", "Listo"

    def _refresh_visual_state(self) -> None:
        if not self.root.winfo_exists():
            return
        if self._updating:
            self.play_btn.set_text("ACTUALIZANDO...")
        elif self._launching:
            self.play_btn.set_text("INICIANDO...")
        else:
            self.play_btn.set_text("JUGAR")

        dot_color, badge_label = self._get_status_tone()
        if hasattr(self, "status_dot_canvas") and self.status_dot_canvas.winfo_exists():
            self.status_dot_canvas.delete("all")
            self.status_dot_canvas.create_oval(1, 1, 7, 7, fill=dot_color, outline="")

        if hasattr(self, "top_badge_label") and self.top_badge_label.winfo_exists():
            self.top_badge_label.configure(text=badge_label, fg=dot_color)
        if hasattr(self, "top_badge_dot") and self.top_badge_dot.winfo_exists():
            self.top_badge_dot.delete("all")
            self.top_badge_dot.create_oval(1, 1, 7, 7, fill=dot_color, outline="")

        if hasattr(self, "left_canvas") and self.left_canvas.winfo_exists():
            self._draw_hero_overlays()

    def _redraw_progress(self) -> None:
        if not hasattr(self, "progress_canvas") or not self.progress_canvas.winfo_exists():
            return
        c = self.progress_canvas
        c.delete("all")
        w = c.winfo_width()
        h = c.winfo_height()
        if w <= 4 or h <= 2:
            return
        draw_rounded_rect(c, 0, 0, w, h, 2, fill="#192133", outline="")
        if self._progress_value is not None:
            pct = max(0.0, min(1.0, float(self._progress_value)))
            fill_w = max(8, int(w * pct)) if pct > 0 else 0
            if fill_w > 0:
                color = "#F2B84B" if self._launching else "#3B82F6"
                draw_rounded_rect(c, 0, 0, fill_w, h, 2, fill=color, outline="")

    def _redraw_mem_bar(self) -> None:
        if not hasattr(self, "mem_bar_canvas") or not self.mem_bar_canvas.winfo_exists():
            return
        c = self.mem_bar_canvas
        c.delete("all")
        w = c.winfo_width()
        h = c.winfo_height()
        if w <= 4 or h <= 2:
            return
        draw_rounded_rect(c, 0, 0, w, h, 2, fill="#192133", outline="")
        gb = max(4, min(12, int(self.mem_var.get())))
        pct = 0.28 + 0.72 * ((gb - 4) / 8.0)
        fill_w = max(12, int(w * pct))
        draw_rounded_rect(c, 0, 0, fill_w, h, 2, fill="#F2B84B", outline="")

    def _on_name_changed(self, *_args) -> None:
        clean_name = self.name_var.get().strip()
        self.cfg["player_name"] = clean_name
        save_user_txt(clean_name)
        save_config(self.cfg)
        if self._rpc_debounce_id is not None:
            try:
                self.root.after_cancel(self._rpc_debounce_id)
            except tk.TclError:
                pass
        if self.root.winfo_exists():
            self._rpc_debounce_id = self.root.after(1500, self._update_rpc_menu)

    def _on_server_changed(self, *_args) -> None:
        self.cfg["server_address"] = self.server_var.get().strip()
        save_config(self.cfg)

    def _select_memory(self, gb: int) -> None:
        self.mem_var.set(gb)
        self.cfg["memory_gb"] = gb
        save_config(self.cfg)
        if hasattr(self, "mem_badge_label") and self.mem_badge_label.winfo_exists():
            self.mem_badge_label.configure(text=f"{gb} GB")
        for val, btn in self.mem_buttons.items():
            if val == gb:
                btn.set_style(
                    bg="#2B2419",
                    hover_bg="#372D1E",
                    active_bg="#231D14",
                    fg="#F7CA72",
                    border="#8C6828",
                    hover_border="#A77D32",
                )
            else:
                btn.set_style(
                    bg="#151A26",
                    hover_bg="#1D2435",
                    active_bg="#121620",
                    fg="#96A1B6",
                    border="#242C3F",
                    hover_border="#323D57",
                )
        self._redraw_mem_bar()

    def _load_brand_icon(self) -> None:
        icon_path = resolve_resource_file(WINDOW_LOGO_PATH, "LogoVentana.png")
        if os.path.exists(icon_path):
            try:
                raw = tk.PhotoImage(file=icon_path)
                step = max(1, raw.width() // 22)
                self._brand_icon_photo = raw.subsample(step, step) if step > 1 else raw
            except tk.TclError:
                self._brand_icon_photo = None

    def _format_short_dir(self, path: str) -> str:
        home = os.path.expanduser("~")
        display = path
        if path.lower().startswith(home.lower()):
            display = "~" + path[len(home):]
        if len(display) > 56:
            return "..." + display[-53:]
        return display

    def _get_tab_underline_rect(self, tab_key: str) -> tuple[float, float]:
        if not self.root.winfo_exists():
            return 0.0, 60.0
        self.root.update_idletasks()
        lbl = self.tab_labels.get(tab_key)
        if lbl is None or not lbl.winfo_exists():
            return 0.0, 60.0
        x = float(lbl.winfo_x())
        w = float(lbl.winfo_width())
        return x, max(24.0, w)

    def _draw_tab_indicator(self) -> None:
        if not hasattr(self, "nav_tabs_canvas") or not self.nav_tabs_canvas.winfo_exists():
            return
        c = self.nav_tabs_canvas
        c.delete("underline")
        if self._tab_bar_w <= 0:
            target_x, target_w = self._get_tab_underline_rect(self._active_tab)
            self._tab_bar_x = target_x
            self._tab_bar_w = target_w
        y1 = float(c.winfo_height()) - 3.0
        y2 = float(c.winfo_height()) - 1.0
        if y1 <= 0:
            return
        x1 = self._tab_bar_x
        x2 = self._tab_bar_x + self._tab_bar_w
        c.create_rectangle(x1, y1, x2, y2, fill="#FFFFFF", outline="", tags="underline")

    def _get_top_bar_height(self) -> int:
        if hasattr(self, "top_bar") and self.top_bar.winfo_exists():
            self.top_bar.update_idletasks()
            h = self.top_bar.winfo_height()
            if h > 10:
                return h + self.top_bar.winfo_y()
        return 56

    def _position_overlay_tabs(self) -> None:
        if not self.root.winfo_exists():
            return
        top_h = self._get_top_bar_height()
        total_h = max(120, self.root.winfo_height() - top_h)

        overlay_map = (
            ("news", "news_below_topbar"),
            ("twists", "twists_below_topbar"),
        )
        for key, attr in overlay_map:
            frame = getattr(self, attr, None)
            if frame is None or not frame.winfo_exists():
                continue
            if self._active_tab == key:
                frame.place(x=0, y=top_h, relwidth=1.0, height=total_h)
                frame.lift()
            else:
                frame.place_forget()

        if hasattr(self, "top_bar") and self.top_bar.winfo_exists():
            self.top_bar.lift()

    def _on_root_resize(self, _event=None) -> None:
        if not self.root.winfo_exists():
            return
        if self._active_tab in ("news", "twists"):
            self._position_overlay_tabs()
            if self._active_tab == "news" and hasattr(self, "_relayout_news_squares"):
                self._relayout_news_squares()

    def _select_tab(self, tab_key: str) -> None:
        if tab_key not in ("profile", "news", "twists"):
            return
        self._active_tab = tab_key

        for key, lbl in self.tab_labels.items():
            if not lbl.winfo_exists():
                continue
            if key == tab_key:
                lbl.configure(fg="#FFFFFF")
            else:
                lbl.configure(fg="#7E899E")

        self._position_overlay_tabs()

        if tab_key == "news":
            self._refresh_section_logo("news_logo_label", "_news_logo_photo")
            if hasattr(self, "_relayout_news_squares"):
                self.root.after(20, self._relayout_news_squares)
        elif tab_key == "twists":
            self._refresh_section_logo("twists_logo_label", "_twists_logo_photo")

        self._animate_tab_underline(tab_key)
        self._update_rpc_menu()

    def _animate_tab_underline(self, tab_key: str) -> None:
        if self._tab_anim_id is not None:
            try:
                self.root.after_cancel(self._tab_anim_id)
            except tk.TclError:
                pass
            self._tab_anim_id = None

        target_x, target_w = self._get_tab_underline_rect(tab_key)
        if self._tab_bar_w <= 0:
            self._tab_bar_x = target_x
            self._tab_bar_w = target_w
            self._draw_tab_indicator()
            return

        def _step() -> None:
            if not self.root.winfo_exists():
                return
            dx = target_x - self._tab_bar_x
            dw = target_w - self._tab_bar_w
            if abs(dx) < 0.8 and abs(dw) < 0.8:
                self._tab_bar_x = target_x
                self._tab_bar_w = target_w
                self._draw_tab_indicator()
                self._tab_anim_id = None
                return
            self._tab_bar_x += dx * 0.28
            self._tab_bar_w += dw * 0.28
            self._draw_tab_indicator()
            self._tab_anim_id = self.root.after(12, _step)

        _step()

    def _refresh_section_logo(self, label_attr: str, photo_attr: str) -> None:
        lbl = getattr(self, label_attr, None)
        if lbl is None or not lbl.winfo_exists():
            return
        raw = self._raw_logo
        if raw is None:
            logo_path = self.cfg.get("logo_path") or MAIN_LOGO_PATH
            if not os.path.exists(logo_path):
                logo_path = resolve_resource_file(WINDOW_LOGO_PATH, "LogoVentana.png")
            if os.path.exists(logo_path):
                try:
                    raw = tk.PhotoImage(file=logo_path)
                    self._raw_logo = raw
                except tk.TclError:
                    raw = None
        if raw is None:
            lbl.configure(text="MICOSAFIO", fg="#F2B84B", font=("Segoe UI", 18, "bold"))
            return
        step = 1
        while (raw.width() // step) > 220 or (raw.height() // step) > 74:
            step += 1
        photo = raw.subsample(step, step) if step > 1 else raw
        setattr(self, photo_attr, photo)
        lbl.configure(image=photo, text="")

    def _build_news_below_topbar(self) -> None:
        self.news_below_topbar = tk.Frame(self.root, bg="#0B0E14")

        news_header = tk.Frame(self.news_below_topbar, bg="#0B0E14")
        news_header.pack(fill="x", padx=28, pady=(8, 6))

        self.news_logo_label = tk.Label(news_header, bg="#0B0E14", bd=0)
        self.news_logo_label.pack(side="left")
        self._refresh_section_logo("news_logo_label", "_news_logo_photo")

        scroll_canvas = tk.Canvas(
            self.news_below_topbar,
            bg="#0B0E14",
            highlightthickness=0,
            bd=0,
        )
        scroll_canvas.pack(fill="both", expand=True, padx=28, pady=(4, 18))

        square_cards = []

        for item in NEWS_ITEMS:
            title_text = str(item.get("title") or "Actualización")
            img_text = str(item.get("image_placeholder") or "imagen")
            raw_added = item.get("added", "")
            raw_removed = item.get("removed", "")

            parts = []
            if isinstance(raw_added, list):
                added_clean = "\n".join(str(x).strip() for x in raw_added if str(x).strip())
            else:
                added_clean = str(raw_added or "").strip()
            if added_clean:
                parts.append(added_clean)

            if isinstance(raw_removed, list):
                removed_clean = "\n".join(str(x).strip() for x in raw_removed if str(x).strip())
            else:
                removed_clean = str(raw_removed or "").strip()
            if removed_clean:
                parts.append(f"Quitamos: {removed_clean}")

            full_changes_text = "\n".join(parts).strip()

            card = tk.Canvas(scroll_canvas, bg="#0B0E14", highlightthickness=0, bd=0)

            title_lbl = tk.Label(
                card,
                text=title_text,
                bg="#111622",
                fg="#F4F7FC",
                font=("Segoe UI", 11, "bold"),
                anchor="w",
                justify="left",
            )
            title_win = card.create_window(0, 0, window=title_lbl, anchor="nw")

            img_box = tk.Canvas(card, bg="#151C2B", highlightthickness=0, bd=0)
            img_win = card.create_window(0, 0, window=img_box, anchor="nw")

            changes_lbl = tk.Label(
                card,
                text=full_changes_text,
                bg="#111622",
                fg="#DCE3F0",
                font=("Segoe UI", 9),
                anchor="nw",
                justify="left",
            )
            changes_win = card.create_window(0, 0, window=changes_lbl, anchor="nw")

            read_more_lbl = tk.Label(
                card,
                text="",
                bg="#111622",
                fg="#F2B84B",
                font=("Segoe UI", 8, "bold"),
                cursor="hand2",
                anchor="w",
            )
            read_more_win = card.create_window(-200, -200, window=read_more_lbl, anchor="nw")

            entry_ref = {
                "card": card,
                "title_lbl": title_lbl,
                "title_win": title_win,
                "img_box": img_box,
                "img_win": img_win,
                "img_text": img_text,
                "changes_lbl": changes_lbl,
                "changes_win": changes_win,
                "full_text": full_changes_text,
                "read_more_lbl": read_more_lbl,
                "read_more_win": read_more_win,
                "expanded": False,
            }

            def _toggle_read_more(_e=None, ent=entry_ref):
                ent["expanded"] = not ent["expanded"]
                if hasattr(self, "_relayout_news_squares"):
                    self.root.after(10, self._relayout_news_squares)

            read_more_lbl.bind("<Button-1>", _toggle_read_more)
            square_cards.append(entry_ref)

        def _estimate_lines(text: str, inner_w: int, avg_char_w: float = 6.6) -> int:
            chars_per_line = max(14, int(inner_w / avg_char_w))
            total_lines = 0
            for paragraph in (text or "").split("\n"):
                total_lines += max(1, math.ceil(len(paragraph) / chars_per_line))
            return total_lines

        def _truncate_to_lines(text: str, max_lines: int, inner_w: int) -> str:
            chars_per_line = max(14, int(inner_w / 6.6))
            max_chars = max(24, max_lines * chars_per_line - 4)
            if len(text) <= max_chars:
                return text
            cut = text[:max_chars].rsplit(" ", 1)[0].strip()
            if not cut:
                cut = text[:max_chars].strip()
            return cut + "..."

        def _render_single_square(entry: dict, side: int) -> tuple[int, int]:
            side = max(210, side)
            card = entry["card"]
            title_lbl = entry["title_lbl"]
            title_win = entry["title_win"]
            img_box = entry["img_box"]
            img_win = entry["img_win"]
            img_text = entry["img_text"]
            changes_lbl = entry["changes_lbl"]
            changes_win = entry["changes_win"]
            full_text = entry["full_text"]
            read_more_lbl = entry["read_more_lbl"]
            read_more_win = entry["read_more_win"]
            expanded = bool(entry["expanded"])

            pad = 14
            inner_w = max(140, side - pad * 2)
            title_lines = _estimate_lines(entry["title_lbl"].cget("text"), inner_w, avg_char_w=8.2)
            title_h = max(22, title_lines * 18)

            img_h = max(62, min(92, int(side * 0.28)))
            img_box.configure(width=inner_w, height=img_h)
            img_box.delete("all")
            draw_rounded_rect(
                img_box, 0, 0, inner_w, img_h, 8,
                fill="#151C2B", outline="#28344D", width=1,
            )
            img_box.create_text(
                inner_w // 2,
                img_h // 2,
                text=img_text,
                fill="#8A96AE",
                font=("Segoe UI", 9, "bold"),
            )

            line_h = 15
            more_h = 18
            avail_text_h = max(30, side - pad * 2 - title_h - 8 - img_h - 8 - more_h - 4)
            max_lines_fit = max(1, avail_text_h // line_h)

            total_text_lines = _estimate_lines(full_text, inner_w)
            needs_more = total_text_lines > max_lines_fit

            if needs_more and not expanded:
                shown_text = _truncate_to_lines(full_text, max_lines_fit, inner_w)
                read_more_lbl.configure(text="Leer más")
            elif needs_more and expanded:
                shown_text = full_text
                read_more_lbl.configure(text="Leer menos")
            else:
                shown_text = full_text
                read_more_lbl.configure(text="")

            shown_lines = _estimate_lines(shown_text, inner_w)
            actual_text_h = max(24, shown_lines * line_h + 4)
            actual_more_h = more_h if read_more_lbl.cget("text") else 0

            if expanded and needs_more:
                card_h = max(side, pad * 2 + title_h + 8 + img_h + 8 + actual_text_h + 6 + actual_more_h)
            else:
                card_h = side

            card.configure(width=side, height=card_h)
            card.delete("bg_box")
            bg_id = draw_rounded_rect(
                card, 1, 1, side - 1, card_h - 1, 12,
                fill="#111622", outline="#222B40", width=1,
            )
            card.itemconfigure(bg_id, tags="bg_box")
            card.tag_lower("bg_box")

            title_lbl.configure(wraplength=inner_w)
            changes_lbl.configure(text=shown_text, wraplength=inner_w)

            y_cur = pad
            card.coords(title_win, pad, y_cur)
            card.itemconfigure(title_win, width=inner_w, height=title_h)
            y_cur += title_h + 8

            card.coords(img_win, pad, y_cur)
            card.itemconfigure(img_win, width=inner_w, height=img_h)
            y_cur += img_h + 8

            card.coords(changes_win, pad, y_cur)
            card.itemconfigure(changes_win, width=inner_w, height=actual_text_h)
            y_cur += actual_text_h + 6

            if actual_more_h > 0:
                card.coords(read_more_win, pad, y_cur)
                card.itemconfigure(read_more_win, width=inner_w, height=actual_more_h)
            else:
                card.coords(read_more_win, -200, -200)

            return side, card_h

        def _relayout_news_squares(_e=None) -> None:
            if self._laying_out_news:
                return
            self._laying_out_news = True
            try:
                if not scroll_canvas.winfo_exists():
                    return
                avail_w = scroll_canvas.winfo_width()
                if avail_w <= 20:
                    avail_w = max(300, self.root.winfo_width() - 56)

                view_h = scroll_canvas.winfo_height()
                if view_h <= 20:
                    view_h = max(240, self.root.winfo_height() - 150)

                gap = 14
                cols = 3
                if avail_w < 680:
                    cols = 2
                if avail_w < 440:
                    cols = 1

                max_by_cols = (avail_w - gap * (cols - 1)) // cols
                side = max(210, min(310, max_by_cols))

                row_w = cols * side + max(0, cols - 1) * gap
                start_x = max(0, (avail_w - row_w) // 2)

                scroll_canvas.delete("news_square")
                row_y = 0
                max_row_h = 0

                for idx, entry in enumerate(square_cards):
                    c_idx = idx % cols
                    if c_idx == 0 and idx > 0:
                        row_y += max_row_h + gap
                        max_row_h = 0

                    x = start_x + c_idx * (side + gap)
                    w_box, h_box = _render_single_square(entry, side)
                    max_row_h = max(max_row_h, h_box)

                    scroll_canvas.create_window(
                        x,
                        row_y,
                        window=entry["card"],
                        width=w_box,
                        height=h_box,
                        anchor="nw",
                        tags="news_square",
                    )

                content_bottom = row_y + max_row_h + gap if square_cards else 0
                total_h = max(view_h, content_bottom)
                scroll_canvas.configure(scrollregion=(0, 0, avail_w, total_h))
            finally:
                self._laying_out_news = False

        self._relayout_news_squares = _relayout_news_squares
        scroll_canvas.bind("<Configure>", _relayout_news_squares)

        def _on_wheel(event):
            if self._active_tab != "news" or not scroll_canvas.winfo_exists():
                return
            region = scroll_canvas.cget("scrollregion")
            if not region:
                return
            parts = region.split()
            if len(parts) == 4:
                content_h = float(parts[3])
                view_h = float(scroll_canvas.winfo_height())
                if content_h <= view_h:
                    return
            delta = int(-1 * (event.delta / 120) * 36)
            scroll_canvas.yview_scroll(delta, "units")

        scroll_canvas.bind_all("<MouseWheel>", _on_wheel, add="+")

    def _build_twists_below_topbar(self) -> None:
        self.twists_below_topbar = tk.Frame(self.root, bg="#0B0E14")

        header = tk.Frame(self.twists_below_topbar, bg="#0B0E14")
        header.pack(fill="x", padx=28, pady=(8, 6))

        self.twists_logo_label = tk.Label(header, bg="#0B0E14", bd=0)
        self.twists_logo_label.pack(side="left")
        self._refresh_section_logo("twists_logo_label", "_twists_logo_photo")

        tk.Label(
            header,
            text="Giros y dificultad · Basado en el servidor de el desafío",
            bg="#0B0E14",
            fg="#8792A6",
            font=("Segoe UI", 9, "bold"),
        ).pack(side="left", padx=(16, 0))

        cards_wrap = tk.Frame(self.twists_below_topbar, bg="#0B0E14")
        cards_wrap.pack(fill="both", expand=True, padx=28, pady=(6, 20))

        for idx, twist in enumerate(TWISTS_ITEMS):
            tag_text = str(twist.get("tag") or "GIRO").strip()
            title_text = str(twist.get("title") or "Evento").strip()
            desc_text = str(twist.get("description") or "").strip()

            card = tk.Canvas(cards_wrap, bg="#0B0E14", highlightthickness=0, bd=0, height=120)
            card.pack(fill="x", pady=(0 if idx == 0 else 12, 0))

            inner = tk.Frame(card, bg="#111622")
            win_id = card.create_window(18, 14, window=inner, anchor="nw")

            top_row = tk.Frame(inner, bg="#111622")
            top_row.pack(fill="x")

            badge_color = "#F2B84B" if tag_text.upper() == "REVEAL" else "#60A5FA"
            tk.Label(
                top_row,
                text=tag_text.upper(),
                bg="#192133",
                fg=badge_color,
                font=("Segoe UI", 8, "bold"),
                padx=8,
                pady=2,
            ).pack(side="left", padx=(0, 10))

            tk.Label(
                top_row,
                text=title_text,
                bg="#111622",
                fg="#F4F7FC",
                font=("Segoe UI", 11, "bold"),
                anchor="w",
            ).pack(side="left", fill="x")

            desc_lbl = tk.Label(
                inner,
                text=desc_text,
                bg="#111622",
                fg="#C7D0E0",
                font=("Segoe UI", 9),
                anchor="w",
                justify="left",
                wraplength=820,
            )
            desc_lbl.pack(fill="x", pady=(8, 0))

            def _redraw_twist(e, c=card, wid=win_id, dlbl=desc_lbl):
                if not c.winfo_exists():
                    return
                w = e.width
                h = e.height
                if w <= 2 or h <= 2:
                    return
                c.delete("card_bg")
                rid = draw_rounded_rect(
                    c, 1, 1, w - 1, h - 1, 12,
                    fill="#111622", outline="#222B40", width=1,
                )
                c.itemconfigure(rid, tags="card_bg")
                c.tag_lower("card_bg")
                c.itemconfigure(wid, width=max(100, w - 36))
                dlbl.configure(wraplength=max(120, w - 40))

            card.bind("<Configure>", _redraw_twist)

    def _build_ui(self) -> None:
        self._load_brand_icon()

        self.top_bar = tk.Frame(self.root, bg="#0B0E14")
        self.top_bar.pack(fill="x", padx=28, pady=(16, 8))

        brand_left = tk.Frame(self.top_bar, bg="#0B0E14")
        brand_left.pack(side="left")

        if self._brand_icon_photo is not None:
            tk.Label(
                brand_left,
                image=self._brand_icon_photo,
                bg="#0B0E14",
                bd=0,
            ).pack(side="left", padx=(0, 10))

        tk.Label(
            brand_left,
            text="MICOSAFIO",
            bg="#0B0E14",
            fg="#F4F7FC",
            font=("Segoe UI", 10, "bold"),
        ).pack(side="left")

        tk.Label(
            brand_left,
            text="LAUNCHER",
            bg="#0B0E14",
            fg="#F2B84B",
            font=("Segoe UI", 10, "bold"),
        ).pack(side="left", padx=(5, 0))

        self.nav_tabs_canvas = tk.Canvas(
            brand_left,
            bg="#0B0E14",
            highlightthickness=0,
            bd=0,
            height=28,
            width=460,
        )
        self.nav_tabs_canvas.pack(side="left", padx=(18, 0))

        tabs_row = tk.Frame(self.nav_tabs_canvas, bg="#0B0E14")
        self.nav_tabs_canvas.create_window(0, 0, window=tabs_row, anchor="nw")

        self.tab_labels = {}
        tab_defs = (
            ("profile", "Configuración de usuario"),
            ("news", "Noticias"),
            ("twists", "Giros"),
        )
        for idx, (key, label_text) in enumerate(tab_defs):
            lbl = tk.Label(
                tabs_row,
                text=label_text,
                bg="#0B0E14",
                fg="#FFFFFF" if key == self._active_tab else "#7E899E",
                font=("Segoe UI", 9, "bold"),
                cursor="hand2",
                padx=2,
                pady=3,
            )
            lbl.pack(side="left", padx=(0 if idx == 0 else 14, 0))
            lbl.bind("<Button-1>", lambda _e, k=key: self._select_tab(k))
            self.tab_labels[key] = lbl

        def _sync_tabs_width(_e=None):
            if not self.root.winfo_exists() or not tabs_row.winfo_exists():
                return
            self.root.update_idletasks()
            req_w = max(120, tabs_row.winfo_reqwidth())
            self.nav_tabs_canvas.configure(width=req_w)
            target_x, target_w = self._get_tab_underline_rect(self._active_tab)
            if self._tab_anim_id is None:
                self._tab_bar_x = target_x
                self._tab_bar_w = target_w
            self._draw_tab_indicator()

        tabs_row.bind("<Configure>", _sync_tabs_width)
        self.nav_tabs_canvas.bind("<Configure>", lambda _e: self._draw_tab_indicator())

        badge_pill = tk.Frame(brand_left, bg="#131926", padx=9, pady=3)
        badge_pill.pack(side="left", padx=(12, 0))

        self.top_badge_dot = tk.Canvas(
            badge_pill,
            width=8,
            height=8,
            bg="#131926",
            highlightthickness=0,
            bd=0,
        )
        self.top_badge_dot.pack(side="left", padx=(0, 6))

        self.top_badge_label = tk.Label(
            badge_pill,
            text="Listo",
            bg="#131926",
            fg="#60A5FA",
            font=("Segoe UI", 8, "bold"),
        )
        self.top_badge_label.pack(side="left")

        top_right = tk.Frame(self.top_bar, bg="#0B0E14")
        top_right.pack(side="right")

        RoundedButton(
            top_right,
            text="⚙  Preferencias",
            command=self._open_preferences,
            bg="#141925",
            hover_bg="#1C2334",
            active_bg="#101520",
            fg="#DCE3F0",
            border="#252E42",
            hover_border="#364361",
            radius=8,
            height=32,
            font=("Segoe UI", 9, "bold"),
            parent_bg="#0B0E14",
        ).pack(side="left")

        main_frame = tk.Frame(self.root, bg="#0B0E14")
        main_frame.pack(fill="both", expand=True, padx=28, pady=(4, 10))
        main_frame.columnconfigure(0, weight=7)
        main_frame.columnconfigure(1, weight=3, minsize=340)
        main_frame.rowconfigure(0, weight=1)

        self.left_canvas = tk.Canvas(main_frame, bg="#0B0E14", highlightthickness=0, bd=0)
        self.left_canvas.grid(row=0, column=0, sticky="nsew", padx=(0, 14))
        self.left_canvas.bind("<Configure>", lambda _e: self._redraw_left_card())

        self.right_canvas = tk.Canvas(main_frame, bg="#0B0E14", highlightthickness=0, bd=0)
        self.right_canvas.grid(row=0, column=1, sticky="nsew")
        self.right_canvas.bind("<Configure>", self._on_right_resize)

        r_pad = tk.Frame(self.right_canvas, bg="#111622")
        self.right_inner_id = self.right_canvas.create_window(22, 18, window=r_pad, anchor="nw")

        header_row = tk.Frame(r_pad, bg="#111622")
        header_row.pack(fill="x")

        tk.Frame(header_row, bg="#F2B84B", width=4, height=22).pack(side="left", padx=(0, 10), pady=2)

        tk.Label(
            header_row,
            text="Acceso al servidor",
            bg="#111622",
            fg="#F4F7FC",
            font=("Segoe UI", 15, "bold"),
            anchor="w",
        ).pack(side="left", fill="x")

        tk.Label(
            r_pad,
            text="Configurá tu perfil y la memoria asignada.",
            bg="#111622",
            fg="#838EA3",
            font=("Segoe UI", 9),
            anchor="w",
        ).pack(fill="x", pady=(2, 14))

        tk.Label(
            r_pad,
            text="Nombre de jugador",
            bg="#111622",
            fg="#E1E7F2",
            font=("Segoe UI", 10, "bold"),
            anchor="w",
        ).pack(fill="x", pady=(0, 6))

        RoundedEntry(
            r_pad,
            textvariable=self.name_var,
            bg="#161C2B",
            fg="#F4F7FC",
            border="#283249",
            focus_border="#4F74C9",
            radius=8,
            height=36,
            font=("Segoe UI", 10),
            parent_bg="#111622",
        ).pack(fill="x", pady=(0, 4))

        tk.Label(
            r_pad,
            text="Se guarda automáticamente.",
            bg="#111622",
            fg="#6B758A",
            font=("Segoe UI", 8),
            anchor="w",
        ).pack(fill="x", pady=(0, 14))

        mem_header = tk.Frame(r_pad, bg="#111622")
        mem_header.pack(fill="x", pady=(0, 6))

        tk.Label(
            mem_header,
            text="Memoria asignada",
            bg="#111622",
            fg="#E1E7F2",
            font=("Segoe UI", 10, "bold"),
            anchor="w",
        ).pack(side="left")

        self.mem_badge_label = tk.Label(
            mem_header,
            text=f"{self.mem_var.get()} GB",
            bg="#262016",
            fg="#F7CA72",
            font=("Segoe UI", 8, "bold"),
            padx=8,
            pady=1,
        )
        self.mem_badge_label.pack(side="right")

        mem_row = tk.Frame(r_pad, bg="#111622")
        mem_row.pack(fill="x")
        self.mem_buttons = {}
        for idx, gb in enumerate((4, 6, 8, 10, 12)):
            btn = RoundedButton(
                mem_row,
                text=f"{gb} GB",
                command=lambda v=gb: self._select_memory(v),
                radius=7,
                height=30,
                width=52,
                font=("Segoe UI", 8, "bold"),
                parent_bg="#111622",
            )
            btn.pack(side="left", expand=True, fill="x", padx=(0 if idx == 0 else 5, 0))
            self.mem_buttons[gb] = btn

        self.mem_bar_canvas = tk.Canvas(r_pad, bg="#111622", highlightthickness=0, bd=0, height=4)
        self.mem_bar_canvas.pack(fill="x", pady=(6, 4))
        self.mem_bar_canvas.bind("<Configure>", lambda _e: self._redraw_mem_bar())

        self._select_memory(self.mem_var.get())

        tk.Label(
            r_pad,
            text="RAM dedicada para Minecraft.",
            bg="#111622",
            fg="#6B758A",
            font=("Segoe UI", 8),
            anchor="w",
        ).pack(fill="x", pady=(0, 14))

        srv_canvas = tk.Canvas(r_pad, bg="#111622", highlightthickness=0, bd=0, height=78)
        srv_canvas.pack(fill="x")

        srv_inner = tk.Frame(srv_canvas, bg="#151B28")
        srv_win_id = srv_canvas.create_window(12, 9, window=srv_inner, anchor="nw")

        srv_top = tk.Frame(srv_inner, bg="#151B28")
        srv_top.pack(fill="x", pady=(0, 5))

        tk.Label(
            srv_top,
            text="SERVIDOR",
            bg="#151B28",
            fg="#78839B",
            font=("Segoe UI", 7, "bold"),
            anchor="w",
        ).pack(side="left")

        self.copy_btn = RoundedButton(
            srv_top,
            text="Copiar",
            command=self._copy_server,
            bg="#1B2334",
            hover_bg="#253048",
            active_bg="#161C2A",
            fg="#DCE2EE",
            border="#2B3750",
            hover_border="#3E4E70",
            radius=6,
            height=23,
            width=66,
            font=("Segoe UI", 8, "bold"),
            parent_bg="#151B28",
        )
        self.copy_btn.pack(side="right")

        RoundedEntry(
            srv_inner,
            textvariable=self.server_var,
            bg="#101521",
            fg="#E7EDF8",
            border="#242E43",
            focus_border="#4F74C9",
            radius=7,
            height=30,
            font=("Consolas", 9),
            parent_bg="#151B28",
        ).pack(fill="x")

        def _redraw_srv(_e=None):
            if not srv_canvas.winfo_exists():
                return
            w = srv_canvas.winfo_width()
            h = srv_canvas.winfo_height()
            if w <= 2 or h <= 2:
                return
            srv_canvas.delete("bg_rect")
            rect_id = draw_rounded_rect(
                srv_canvas,
                1,
                1,
                w - 1,
                h - 1,
                9,
                fill="#151B28",
                outline="#252F45",
                width=1,
            )
            srv_canvas.itemconfigure(rect_id, tags="bg_rect")
            srv_canvas.tag_lower("bg_rect")
            srv_canvas.itemconfigure(srv_win_id, width=max(40, w - 24))

        srv_canvas.bind("<Configure>", _redraw_srv)

        bottom_cta = tk.Frame(r_pad, bg="#111622")
        bottom_cta.pack(fill="x", side="bottom")

        status_row = tk.Frame(bottom_cta, bg="#111622")
        status_row.pack(fill="x", pady=(0, 5))

        self.status_dot_canvas = tk.Canvas(
            status_row,
            width=8,
            height=8,
            bg="#111622",
            highlightthickness=0,
            bd=0,
        )
        self.status_dot_canvas.pack(side="left", padx=(0, 7), pady=(2, 0), anchor="n")

        self.status_label = tk.Label(
            status_row,
            textvariable=self.status_var,
            bg="#111622",
            fg="#9AA5B9",
            font=("Segoe UI", 8),
            anchor="w",
            justify="left",
            wraplength=260,
        )
        self.status_label.pack(side="left", fill="x", expand=True)

        self.progress_canvas = tk.Canvas(
            bottom_cta,
            bg="#111622",
            highlightthickness=0,
            bd=0,
            height=4,
        )
        self.progress_canvas.pack(fill="x", pady=(0, 9))
        self.progress_canvas.bind("<Configure>", lambda _e: self._redraw_progress())

        self.play_btn = RoundedButton(
            bottom_cta,
            text="JUGAR",
            command=self._on_play,
            bg="#2563EB",
            hover_bg="#3B82F6",
            active_bg="#1D4ED8",
            fg="#FFFFFF",
            border="#4F86F7",
            hover_border="#7AA5FA",
            radius=10,
            height=44,
            width=260,
            font=("Segoe UI", 12, "bold"),
            parent_bg="#111622",
        )
        self.play_btn.pack(fill="x")

        bottom_bar = tk.Frame(self.root, bg="#0B0E14")
        bottom_bar.pack(fill="x", padx=28, pady=(0, 14))

        game_dir_display = self._format_short_dir(self.cfg.get("game_dir", ""))
        self.footer_dir_label = tk.Label(
            bottom_bar,
            text=f"Carpeta del juego: {game_dir_display}",
            bg="#0B0E14",
            fg="#5D677B",
            font=("Segoe UI", 8),
            anchor="w",
        )
        self.footer_dir_label.pack(side="left")

        RoundedButton(
            bottom_bar,
            text="Abrir carpeta del juego ↗",
            command=self._open_game_dir,
            bg="#10141E",
            hover_bg="#171D2B",
            active_bg="#0D1018",
            fg="#8D98AD",
            border="#1F2636",
            hover_border="#2F3950",
            radius=7,
            height=27,
            font=("Segoe UI", 8, "bold"),
            parent_bg="#0B0E14",
        ).pack(side="right")

        self._build_news_below_topbar()
        self._build_twists_below_topbar()

    def _on_right_resize(self, _e) -> None:
        if not self.right_canvas.winfo_exists():
            return
        w = self.right_canvas.winfo_width()
        h = self.right_canvas.winfo_height()
        if w <= 2 or h <= 2:
            return
        self.right_canvas.delete("card_bg")
        rid = draw_rounded_rect(
            self.right_canvas,
            1,
            1,
            w - 1,
            h - 1,
            14,
            fill="#111622",
            outline="#20283B",
            width=1,
        )
        self.right_canvas.itemconfigure(rid, tags="card_bg")
        self.right_canvas.tag_lower("card_bg")
        inner_w = max(120, w - 44)
        inner_h = max(120, h - 34)
        self.right_canvas.itemconfigure(self.right_inner_id, width=inner_w, height=inner_h)
        self.play_btn.configure(width=inner_w)
        self.status_label.configure(wraplength=max(140, inner_w - 20))
        self._redraw_progress()
        self._redraw_mem_bar()

    def _load_background(self) -> None:
        if BACKGROUND_PATH and os.path.exists(BACKGROUND_PATH):
            try:
                self._raw_bg = tk.PhotoImage(file=BACKGROUND_PATH)
            except tk.TclError:
                self._raw_bg = None
        else:
            self._raw_bg = None
        self._redraw_left_card()

    def _update_scaled_background(self, cw: int, ch: int) -> None:
        if self._raw_bg is None or cw <= 2 or ch <= 2:
            self.bg_photo = None
            return

        img_w = self._raw_bg.width()
        img_h = self._raw_bg.height()
        if img_w <= 0 or img_h <= 0:
            self.bg_photo = None
            return

        scale_down = min(img_w / cw, img_h / ch)
        if scale_down >= 2:
            step = int(scale_down)
            self.bg_photo = self._raw_bg.subsample(step, step)
        else:
            up_x = max(1, (cw + img_w - 1) // img_w)
            up_y = max(1, (ch + img_h - 1) // img_h)
            up = max(up_x, up_y)
            self.bg_photo = self._raw_bg.zoom(up, up) if up > 1 else self._raw_bg

    def _load_logo(self) -> None:
        logo_path = self.cfg.get("logo_path") or MAIN_LOGO_PATH
        if logo_path and os.path.exists(logo_path):
            try:
                self._raw_logo = tk.PhotoImage(file=logo_path)
            except tk.TclError:
                self._raw_logo = None
        else:
            self._raw_logo = None
        self._update_scaled_logo()
        self._refresh_section_logo("news_logo_label", "_news_logo_photo")
        self._refresh_section_logo("twists_logo_label", "_twists_logo_photo")

    def _update_scaled_logo(self) -> None:
        if self._raw_logo is None:
            self.logo_photo = None
            return

        cw = self.left_canvas.winfo_width()
        ch = self.left_canvas.winfo_height()
        if cw <= 2 or ch <= 2:
            self.logo_photo = self._raw_logo
            return

        max_w = max(80, int(cw * 0.54))
        max_h = max(80, int(ch * 0.34))
        img_w = self._raw_logo.width()
        img_h = self._raw_logo.height()

        scale = 1
        while (img_w // scale) > max_w or (img_h // scale) > max_h:
            scale += 1

        self.logo_photo = self._raw_logo.subsample(scale, scale) if scale > 1 else self._raw_logo

    def _draw_hero_corner_masks(self, w: int, h: int, r: int = 14) -> None:
        c = self.left_canvas
        bg = "#0B0E14"
        tl = [0, 0, 1 + r, 0]
        for i in range(5):
            tl.extend((1 + r - r * _ARC_SIN[i], 1 + r - r * _ARC_COS[i]))
        tl.extend((0, 1 + r))
        c.create_polygon(tl, fill=bg, outline="", tags="hero_overlay")

        tr = [w, 0, w, 1 + r]
        for i in range(5):
            tr.extend((w - 1 - r + r * _ARC_COS[i], 1 + r - r * _ARC_SIN[i]))
        tr.extend((w - 1 - r, 0))
        c.create_polygon(tr, fill=bg, outline="", tags="hero_overlay")

        br = [w, h, w - 1 - r, h]
        for i in range(5):
            br.extend((w - 1 - r + r * _ARC_SIN[i], h - 1 - r + r * _ARC_COS[i]))
        br.extend((w, h - 1 - r))
        c.create_polygon(br, fill=bg, outline="", tags="hero_overlay")

        bl = [0, h, 0, h - 1 - r]
        for i in range(5):
            bl.extend((1 + r - r * _ARC_COS[i], h - 1 - r + r * _ARC_SIN[i]))
        bl.extend((1 + r, h))
        c.create_polygon(bl, fill=bg, outline="", tags="hero_overlay")

    def _draw_hero_overlays(self) -> None:
        if not self.left_canvas.winfo_exists():
            return
        c = self.left_canvas
        c.delete("hero_overlay")
        w = c.winfo_width()
        h = c.winfo_height()
        if w <= 80 or h <= 80:
            return

        self._draw_hero_corner_masks(w, h, r=14)

        pack_name = "Micosafio 1"
        pack_ver = ""
        mc_ver = DEFAULT_MC_VERSION
        if isinstance(self._remote_manifest, dict):
            pack_name = str(self._remote_manifest.get("pack_name") or pack_name).strip()
            pack_ver = str(self._remote_manifest.get("pack_version") or "").strip()
            mc_ver = str(self._remote_manifest.get("game_version") or mc_ver).strip()

        title_text = f"{pack_name}  ·  v{pack_ver}" if pack_ver else pack_name
        sub_text = f"Minecraft {mc_ver}  ·  Fabric Loader"

        bar_h = 54
        bx1, by1, bx2, by2 = 16, h - 16 - bar_h, w - 16, h - 16
        bar_bg = draw_rounded_rect(
            c,
            bx1,
            by1,
            bx2,
            by2,
            10,
            fill="#0D121D",
            outline="#253048",
            width=1,
        )
        c.itemconfigure(bar_bg, tags="hero_overlay")

        c.create_text(
            bx1 + 16,
            by1 + 18,
            text=title_text,
            fill="#F3F6FC",
            font=("Segoe UI", 10, "bold"),
            anchor="w",
            tags="hero_overlay",
        )
        c.create_text(
            bx1 + 16,
            by1 + 37,
            text=sub_text,
            fill="#8C98B0",
            font=("Segoe UI", 8),
            anchor="w",
            tags="hero_overlay",
        )

        dot_color, state_label = self._get_status_tone()
        probe = tk.Label(c, text=state_label, font=("Segoe UI", 8, "bold"))
        lbl_w = probe.winfo_reqwidth()
        probe.destroy()

        pill_w = lbl_w + 30
        px2 = bx2 - 14
        px1 = px2 - pill_w
        py1 = by1 + 14
        py2 = by2 - 14
        p_id = draw_rounded_rect(
            c,
            px1,
            py1,
            px2,
            py2,
            7,
            fill="#141C2B",
            outline="#26334C",
            width=1,
        )
        c.itemconfigure(p_id, tags="hero_overlay")
        c.create_oval(
            px1 + 10,
            (py1 + py2) // 2 - 3,
            px1 + 16,
            (py1 + py2) // 2 + 3,
            fill=dot_color,
            outline="",
            tags="hero_overlay",
        )
        c.create_text(
            px1 + 22,
            (py1 + py2) // 2,
            text=state_label,
            fill="#E2E8F4",
            font=("Segoe UI", 8, "bold"),
            anchor="w",
            tags="hero_overlay",
        )

        border_id = draw_rounded_rect(
            c,
            1,
            1,
            w - 1,
            h - 1,
            14,
            fill="",
            outline="#242F46",
            width=1,
        )
        c.itemconfigure(border_id, tags="hero_overlay")

    def _redraw_left_card(self) -> None:
        if not self.left_canvas.winfo_exists():
            return
        self.left_canvas.delete("all")
        w = self.left_canvas.winfo_width()
        h = self.left_canvas.winfo_height()
        if w <= 2 or h <= 2:
            return

        cx = w // 2

        draw_rounded_rect(
            self.left_canvas,
            1,
            1,
            w - 1,
            h - 1,
            14,
            fill="#0F131C",
            outline="#20283B",
            width=1,
        )

        self._update_scaled_background(w, h)
        if self.bg_photo is not None:
            self.left_canvas.create_image(cx, h // 2, image=self.bg_photo)

        self._update_scaled_logo()
        if self.logo_photo is not None:
            top_margin = max(20, int(h * 0.055))
            logo_y = top_margin + (self.logo_photo.height() // 2)
            self.left_canvas.create_image(cx, logo_y, image=self.logo_photo)

        self._draw_hero_overlays()

    def _copy_server(self) -> None:
        addr = self.server_var.get().strip()
        if not addr:
            self.status_var.set("No hay dirección de servidor configurada.")
            self._refresh_visual_state()
            return
        self.root.clipboard_clear()
        self.root.clipboard_append(addr)
        self.status_var.set("Dirección del servidor copiada.")
        self._refresh_visual_state()

        if self._copy_reset_after_id is not None:
            try:
                self.root.after_cancel(self._copy_reset_after_id)
            except tk.TclError:
                pass
        self.copy_btn.set_text("¡Copiado!")
        self.copy_btn.set_style(
            bg="#153226",
            hover_bg="#1B3F30",
            active_bg="#11291F",
            fg="#5CE09B",
            border="#285E45",
            hover_border="#347A59",
        )

        def _restore_copy() -> None:
            self._copy_reset_after_id = None
            if hasattr(self, "copy_btn") and self.copy_btn.winfo_exists():
                self.copy_btn.set_text("Copiar")
                self.copy_btn.set_style(
                    bg="#1B2334",
                    hover_bg="#253048",
                    active_bg="#161C2A",
                    fg="#DCE2EE",
                    border="#2B3750",
                    hover_border="#3E4E70",
                )

        self._copy_reset_after_id = self.root.after(1400, _restore_copy)

    def _open_game_dir(self) -> None:
        game_dir = self.cfg.get("game_dir", "")
        os.makedirs(game_dir, exist_ok=True)
        os.startfile(game_dir)

    def _sync_bundled_mods(self, game_dir: str) -> None:
        if str(self.cfg.get("update_url") or "").strip():
            # Con la lista de internet activa no se copian los mods que traiga el .exe,
            # porque volverían a aparecer versiones viejas.
            return
        target_mods_dir = os.path.join(game_dir, "mods")
        os.makedirs(target_mods_dir, exist_ok=True)
        if not os.path.isdir(BUNDLED_MODS_DIR):
            return
        for entry in os.listdir(BUNDLED_MODS_DIR):
            if entry.lower().endswith(".jar"):
                src = os.path.join(BUNDLED_MODS_DIR, entry)
                dst = os.path.join(target_mods_dir, entry)
                if not os.path.exists(dst):
                    shutil.copy2(src, dst)

    def _download_direct_mods(self, game_dir: str, update_progress_ui: bool = True) -> None:
        target_mods_dir = os.path.join(game_dir, "mods")
        os.makedirs(target_mods_dir, exist_ok=True)

        pending = []
        for item in DIRECT_MOD_DOWNLOADS:
            if not isinstance(item, dict):
                continue
            mod_name = str(item.get("name") or "").strip()
            mod_url = str(item.get("url") or "").strip()
            expected_sha1 = str(item.get("sha1") or "").strip().lower()
            if not mod_name or not mod_url or "TU-ENLACE-DIRECTO" in mod_url:
                continue

            local_path = os.path.join(target_mods_dir, mod_name)
            needs_download = True
            if os.path.exists(local_path):
                if expected_sha1:
                    if file_sha1(local_path).lower() == expected_sha1:
                        needs_download = False
                else:
                    needs_download = False

            if needs_download:
                pending.append((mod_name, mod_url, local_path))

        total = len(pending)
        if total == 0:
            self._sync_bundled_mods(game_dir)
            return

        pack_name, mc_ver = self._get_pack_meta()
        for idx, (mod_name, mod_url, local_path) in enumerate(pending, start=1):
            if update_progress_ui:
                self._set_progress((idx - 0.5) / total)
            self._set_status(f"Descargando mod ({idx}/{total}): {mod_name}")
            self._rpc.set_activity(
                details=f"{pack_name} · Descargando mods",
                state=f"Descargando ({idx}/{total})",
                start_ts=self._session_start_ts,
                large_text=f"Minecraft {mc_ver} · Fabric",
            )
            tmp_path = local_path + ".tmp"
            dl_req = urllib.request.Request(mod_url, headers={"User-Agent": "MicosafioLauncher/1.0"})
            with urllib.request.urlopen(dl_req, timeout=60) as dl_resp, open(tmp_path, "wb") as out_f:
                shutil.copyfileobj(dl_resp, out_f)
            os.replace(tmp_path, local_path)
            if update_progress_ui:
                self._set_progress(idx / total)

        self._sync_bundled_mods(game_dir)

    def _start_update_check(self) -> None:
        if self._updating or self._launching:
            return
        self._updating = True
        self._set_progress(0.05)
        self._set_play_enabled(False)
        threading.Thread(target=self._update_worker, daemon=True).start()

    def _update_worker(self) -> None:
        game_dir = self.cfg.get("game_dir") or DEFAULT_CONFIG["game_dir"]
        target_mods_dir = os.path.join(game_dir, "mods")
        os.makedirs(target_mods_dir, exist_ok=True)
        update_url = self.cfg.get("update_url", "").strip()

        try:
            self._download_direct_mods(game_dir, update_progress_ui=True)

            if not update_url:
                self._set_status("Mods listos")
                return

            self._set_status("Verificando actualizaciones...")
            pack_name, mc_ver = self._get_pack_meta()
            self._rpc.set_activity(
                details=f"{pack_name} · Actualizando mods",
                state="Verificando archivos...",
                start_ts=self._session_start_ts,
                large_text=f"Minecraft {mc_ver} · Fabric",
            )
            req = urllib.request.Request(update_url, headers={"User-Agent": "MicosafioLauncher/1.0"})
            with urllib.request.urlopen(req, timeout=15) as resp:
                raw_data = resp.read().decode("utf-8")
            manifest = json.loads(raw_data)
            if not isinstance(manifest, dict):
                raise ValueError("El manifiesto remoto no tiene un formato válido.")

            self._remote_manifest = manifest
            if self.root.winfo_exists():
                self.root.after(0, self._draw_hero_overlays)

            remote_ip = str(manifest.get("server_ip", "")).strip()
            if remote_ip and not self.cfg.get("server_address", "").strip():
                self.cfg["server_address"] = remote_ip
                save_config(self.cfg)
                if self.root.winfo_exists():
                    self.root.after(0, lambda ip=remote_ip: self.server_var.set(ip))

            mods_list = manifest.get("mods", [])
            if isinstance(mods_list, list):
                expected_names = set()
                to_download = []
                for mod in mods_list:
                    if not isinstance(mod, dict):
                        continue
                    mod_name = str(mod.get("name", "")).strip()
                    mod_url = str(mod.get("url", "")).strip()
                    expected_sha1 = str(mod.get("sha1", "")).strip().lower()
                    if not mod_url or not is_safe_mod_name(mod_name):
                        continue
                    expected_names.add(mod_name.lower())
                    local_path = os.path.join(target_mods_dir, mod_name)
                    if os.path.exists(local_path):
                        if not expected_sha1 or file_sha1(local_path) == expected_sha1:
                            continue
                    to_download.append((mod_name, mod_url, expected_sha1, local_path))

                total = len(to_download)
                pack_name, mc_ver = self._get_pack_meta()
                for idx, (mod_name, mod_url, expected_sha1, local_path) in enumerate(to_download, start=1):
                    self._rpc.set_activity(
                        details=f"{pack_name} · Actualizando mods",
                        state=f"Descargando ({idx}/{total})",
                        start_ts=self._session_start_ts,
                        large_text=f"Minecraft {mc_ver} · Fabric",
                    )
                    last_ui = [0.0]

                    def _on_progress(done, size, i=idx, name=mod_name, last=last_ui) -> None:
                        now = time.monotonic()
                        if now - last[0] < 0.2 and done != size:
                            return
                        last[0] = now
                        mb = done / 1048576
                        if size:
                            self._set_progress((i - 1 + done / size) / total)
                            self._set_status(f"Descargando ({i}/{total}): {name} · {mb:.0f} de {size / 1048576:.0f} MB")
                        else:
                            self._set_status(f"Descargando ({i}/{total}): {name} · {mb:.0f} MB")

                    download_file(mod_url, local_path + ".new", expected_sha1, _on_progress)

                # Primero se descarga todo; recién ahora se cambian los archivos de verdad.
                for _name, _url, _sha1, local_path in to_download:
                    os.replace(local_path + ".new", local_path)

                # Las versiones viejas se quitan al final, cuando ya está todo lo nuevo.
                # Solo se borra lo que diga la lista: los mods propios del jugador no se tocan.
                patterns = manifest.get("remove_old", [])
                if expected_names and isinstance(patterns, list):
                    clean_patterns = [str(p).strip().lower() for p in patterns if str(p).strip()]
                    for existing in os.listdir(target_mods_dir):
                        low = existing.lower()
                        if not low.endswith(".jar") or low in expected_names:
                            continue
                        if any(fnmatch.fnmatchcase(low, p) for p in clean_patterns):
                            os.remove(os.path.join(target_mods_dir, existing))

                pack_ver = str(manifest.get("pack_version", "")).strip()
                if total > 0:
                    msg = f"Pack actualizado ({total} mod{'s' if total != 1 else ''})"
                else:
                    msg = "Todo actualizado"
                if pack_ver:
                    msg += f" · v{pack_ver}"
                self._set_status(msg)
        except PermissionError:
            self._set_status("No se pudo actualizar: cerrá Minecraft y abrí el launcher de nuevo.")
        except (urllib.error.URLError, json.JSONDecodeError, ValueError, OSError):
            self._set_status("No se pudo actualizar. Revisá tu internet y abrí el launcher de nuevo.")
        finally:
            self._updating = False
            self._set_progress(None)
            if not self._launching:
                self._set_play_enabled(True)
                if self.root.winfo_exists():
                    self.root.after(0, self._update_rpc_menu)

    def _get_game_java(self, mc_version: str, game_dir: str) -> str | None:
        """El Java que descarga el launcher, para no depender de que el jugador tenga uno instalado."""
        try:
            info = mll.runtime.get_version_runtime_information(mc_version, game_dir)
            if info:
                return mll.runtime.get_executable_path(info["name"], game_dir)
        except Exception:
            pass
        return None

    def _launch_worker(self, nickname: str, mem_gb: int, server_addr: str, game_dir: str, close_after: bool) -> None:
        proc = None
        try:
            self._set_progress(0.25)
            self._set_status("Preparando Minecraft y Fabric...")
            pack_name, mc_ver = self._get_pack_meta()
            self._rpc.set_activity(
                details=f"{pack_name} · Iniciando Minecraft",
                state=f"Jugador: {nickname}",
                start_ts=self._session_start_ts,
                large_text=f"Minecraft {mc_ver} · Fabric · {mem_gb} GB RAM",
            )
            os.makedirs(game_dir, exist_ok=True)
            self._download_direct_mods(game_dir, update_progress_ui=False)

            mc_version = DEFAULT_MC_VERSION
            loader_version = DEFAULT_LOADER_VERSION
            if isinstance(self._remote_manifest, dict):
                mc_version = str(self._remote_manifest.get("game_version") or DEFAULT_MC_VERSION).strip()
                loader_version = str(self._remote_manifest.get("loader_version") or DEFAULT_LOADER_VERSION).strip()

            mll.install.install_minecraft_version(mc_version, game_dir)
            self._set_progress(0.6)
            if not loader_version:
                loader_version = mll.fabric.get_latest_loader_version()
            mll.fabric.install_fabric(
                mc_version,
                game_dir,
                loader_version=loader_version,
                java=self._get_game_java(mc_version, game_dir),
            )
            fabric_version_id = f"fabric-loader-{loader_version}-{mc_version}"

            self._sync_bundled_mods(game_dir)

            self._set_progress(0.85)
            player_uuid = str(uuid.uuid3(uuid.NAMESPACE_DNS, f"OfflinePlayer:{nickname}"))
            jvm_args = [f"-Xms{mem_gb}G", f"-Xmx{mem_gb}G"]
            options = {
                "username": nickname,
                "uuid": player_uuid,
                "token": "0",
                "jvmArguments": jvm_args,
            }
            if server_addr:
                host, _, port = server_addr.partition(":")
                options["server"] = host
                if port.isdigit():
                    options["port"] = port

            cmd = mll.command.get_minecraft_command(fabric_version_id, game_dir, options)

            self._set_progress(1.0)
            self._set_status("minecraft iniciado nos vemos adentro")
            self._rpc.set_activity(
                details=f"Jugando {pack_name}",
                state=f"Jugador: {nickname}",
                start_ts=int(time.time()),
                large_text=f"Minecraft {mc_version} · Fabric · {mem_gb} GB RAM",
            )
            proc = subprocess.Popen(
                cmd,
                cwd=game_dir,
                stdin=subprocess.DEVNULL,
                stdout=subprocess.DEVNULL,
                stderr=subprocess.DEVNULL,
            )

            if close_after:
                if self.root.winfo_exists():
                    self.root.after(200, self._on_close)
                return

            proc.wait()
        except Exception as exc:
            if self.root.winfo_exists():
                self.root.after(0, lambda err=exc: messagebox.showerror("Error al lanzar", str(err)))
        finally:
            self._launching = False
            self._set_progress(None)
            if not close_after:
                self._set_status("")
                self._set_play_enabled(True)
                if self.root.winfo_exists():
                    self.root.after(0, self._update_rpc_menu)

    def _open_preferences(self) -> None:
        win = tk.Toplevel(self.root)
        win.title("Preferencias · Micosafio launcher")
        center_window(win, 720, 520, parent=self.root)
        win.minsize(620, 480)
        win.configure(bg="#0C1018")
        win.transient(self.root)
        apply_window_icon(win)

        def _close_prefs() -> None:
            try:
                win.grab_release()
            except tk.TclError:
                pass
            try:
                win.destroy()
            except tk.TclError:
                pass

        win.protocol("WM_DELETE_WINDOW", _close_prefs)
        win.bind("<Escape>", lambda _e: _close_prefs())

        container = tk.Frame(win, bg="#0C1018")
        container.pack(fill="both", expand=True, padx=32, pady=24)

        tk.Label(
            container,
            text="Preferencias",
            bg="#0C1018",
            fg="#F5F7FB",
            font=("Segoe UI", 20, "bold"),
            anchor="w",
        ).pack(fill="x")

        tk.Label(
            container,
            text="Conexión y comportamiento del launcher.",
            bg="#0C1018",
            fg="#8792A6",
            font=("Segoe UI", 9),
            anchor="w",
        ).pack(fill="x", pady=(2, 18))

        conn_card = tk.Canvas(container, bg="#0C1018", highlightthickness=0, bd=0, height=232)
        conn_card.pack(fill="x", pady=(0, 14))
        conn_inner = tk.Frame(conn_card, bg="#121825")
        conn_win_id = conn_card.create_window(18, 16, window=conn_inner, anchor="nw")

        def _redraw_conn(_e=None):
            if not conn_card.winfo_exists():
                return
            w = conn_card.winfo_width()
            h = conn_card.winfo_height()
            if w <= 2 or h <= 2:
                return
            conn_card.delete("card_bg")
            rid = draw_rounded_rect(
                conn_card, 1, 1, w - 1, h - 1, 12,
                fill="#121825", outline="#20293E", width=1,
            )
            conn_card.itemconfigure(rid, tags="card_bg")
            conn_card.tag_lower("card_bg")
            conn_card.itemconfigure(conn_win_id, width=max(80, w - 36))

        conn_card.bind("<Configure>", _redraw_conn)

        tk.Label(
            conn_inner,
            text="CONEXIÓN",
            bg="#121825",
            fg="#F2B84B",
            font=("Segoe UI", 8, "bold"),
            anchor="w",
        ).pack(fill="x", pady=(0, 10))

        tk.Label(
            conn_inner,
            text="Dirección del servidor",
            bg="#121825",
            fg="#E6EBF3",
            font=("Segoe UI", 10, "bold"),
            anchor="w",
        ).pack(fill="x", pady=(0, 6))

        server_input_var = tk.StringVar(value=self.cfg.get("server_address", ""))
        RoundedEntry(
            conn_inner,
            textvariable=server_input_var,
            bg="#171E2E",
            fg="#F5F7FB",
            border="#27324A",
            focus_border="#F2B84B",
            radius=8,
            height=36,
            font=("Consolas", 10),
            parent_bg="#121825",
        ).pack(fill="x", pady=(0, 3))

        tk.Label(
            conn_inner,
            text="Dirección o dominio, con puerto si es necesario.",
            bg="#121825",
            fg="#6E788C",
            font=("Segoe UI", 8),
            anchor="w",
        ).pack(fill="x", pady=(0, 14))

        tk.Label(
            conn_inner,
            text="Origen de las actualizaciones",
            bg="#121825",
            fg="#E6EBF3",
            font=("Segoe UI", 10, "bold"),
            anchor="w",
        ).pack(fill="x", pady=(0, 6))

        url_input_var = tk.StringVar(value=self.cfg.get("update_url", ""))
        RoundedEntry(
            conn_inner,
            textvariable=url_input_var,
            bg="#171E2E",
            fg="#F5F7FB",
            border="#27324A",
            focus_border="#F2B84B",
            radius=8,
            height=36,
            font=("Segoe UI", 9),
            parent_bg="#121825",
        ).pack(fill="x", pady=(0, 3))

        tk.Label(
            conn_inner,
            text="URL del manifiesto del pack. Modificala solo si cambia su origen.",
            bg="#121825",
            fg="#6E788C",
            font=("Segoe UI", 8),
            anchor="w",
        ).pack(fill="x")

        close_var = tk.BooleanVar(value=bool(self.cfg.get("close_on_launch", False)))

        beh_card = tk.Canvas(container, bg="#0C1018", highlightthickness=0, bd=0, height=62)
        beh_card.pack(fill="x")
        beh_inner = tk.Frame(beh_card, bg="#121825", cursor="hand2")
        beh_win_id = beh_card.create_window(18, 13, window=beh_inner, anchor="nw")

        def _redraw_beh(_e=None):
            if not beh_card.winfo_exists():
                return
            w = beh_card.winfo_width()
            h = beh_card.winfo_height()
            if w <= 2 or h <= 2:
                return
            beh_card.delete("card_bg")
            rid = draw_rounded_rect(
                beh_card, 1, 1, w - 1, h - 1, 12,
                fill="#121825", outline="#20293E", width=1,
            )
            beh_card.itemconfigure(rid, tags="card_bg")
            beh_card.tag_lower("card_bg")
            beh_card.itemconfigure(beh_win_id, width=max(80, w - 36))

        beh_card.bind("<Configure>", _redraw_beh)

        beh_text_col = tk.Frame(beh_inner, bg="#121825", cursor="hand2")
        beh_text_col.pack(side="left", fill="x", expand=True)

        beh_title = tk.Label(
            beh_text_col,
            text="Cerrar el launcher al iniciar Minecraft",
            bg="#121825",
            fg="#E6EBF3",
            font=("Segoe UI", 10, "bold"),
            anchor="w",
            cursor="hand2",
        )
        beh_title.pack(fill="x")

        beh_sub = tk.Label(
            beh_text_col,
            text="Oculta esta ventana automáticamente cuando el juego arranque.",
            bg="#121825",
            fg="#6E788C",
            font=("Segoe UI", 8),
            anchor="w",
            cursor="hand2",
        )
        beh_sub.pack(fill="x")

        toggle = RoundedToggle(beh_inner, variable=close_var, parent_bg="#121825")
        toggle.pack(side="right", padx=(12, 0), pady=4)

        for w_click in (beh_inner, beh_text_col, beh_title, beh_sub):
            w_click.bind("<Button-1>", lambda _e: toggle.toggle())

        footer = tk.Frame(container, bg="#0C1018")
        footer.pack(fill="x", side="bottom", pady=(14, 0))

        def save_and_close() -> None:
            try:
                old_url = str(self.cfg.get("update_url", "") or "").strip()
                new_url = str(url_input_var.get() or "").strip()
                new_server = str(server_input_var.get() or "").strip()
                new_close = bool(close_var.get())

                self.cfg["server_address"] = new_server
                self.cfg["update_url"] = new_url
                self.cfg["close_on_launch"] = new_close
                save_config(self.cfg)
                save_user_txt(self.name_var.get().strip())

                if self.root.winfo_exists() and self.server_var.get() != new_server:
                    self.server_var.set(new_server)
            except Exception as exc:
                messagebox.showerror("Error al guardar", str(exc), parent=win)
                return

            _close_prefs()
            if new_url and new_url != old_url and not self._updating and not self._launching:
                self._start_update_check()

        RoundedButton(
            footer,
            text="Guardar cambios",
            command=save_and_close,
            bg="#F2B84B",
            hover_bg="#F6C667",
            active_bg="#DBA239",
            fg="#11141C",
            border="#F5C86C",
            hover_border="#F9DA95",
            radius=9,
            height=36,
            width=146,
            font=("Segoe UI", 9, "bold"),
            parent_bg="#0C1018",
        ).pack(side="right", padx=(10, 0))

        RoundedButton(
            footer,
            text="Cancelar",
            command=_close_prefs,
            bg="#151B27",
            hover_bg="#1E2638",
            active_bg="#111620",
            fg="#DCE2EE",
            border="#252E42",
            hover_border="#364361",
            radius=9,
            height=36,
            width=104,
            font=("Segoe UI", 9, "bold"),
            parent_bg="#0C1018",
        ).pack(side="right")

        win.wait_visibility()
        try:
            win.grab_set()
        except tk.TclError:
            pass

    def _on_play(self) -> None:
        if self._launching or self._updating:
            return
        nickname = self.name_var.get().strip()
        if not nickname:
            messagebox.showwarning("Nombre faltante", "Escribí un nombre de jugador antes de jugar.")
            return

        save_user_txt(nickname)
        save_config(self.cfg)
        self._launching = True
        self._set_play_enabled(False)

        mem_gb = int(self.mem_var.get())
        server_addr = self.server_var.get().strip()
        game_dir = self.cfg.get("game_dir") or DEFAULT_CONFIG["game_dir"]
        close_after = bool(self.cfg.get("close_on_launch", False))

        threading.Thread(
            target=self._launch_worker,
            args=(nickname, mem_gb, server_addr, game_dir, close_after),
            daemon=True,
        ).start()


if __name__ == "__main__":
    set_windows_app_id()
    root = tk.Tk()
    # Se muestra recién con el icono ya puesto; si no, la barra de tareas se queda con el de Tk.
    root.withdraw()
    app = LauncherApp(root)
    root.deiconify()
    apply_window_icon(root)
    root.after(400, lambda: apply_window_icon(root))
    root.after(500, lambda: app._select_tab("profile"))
    root.mainloop()