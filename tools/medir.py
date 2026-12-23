# Mide en el emulador cuánto gasta cada versión de la app: tamaño, arranque en frío, memoria, procesador en reposo y cuadros lentos.
# Uso: python3 tools/medir.py v0.1.99=viejo.apk nueva=nuevo.apk
import json, os, re, statistics as st, subprocess, sys, time
PK = 'com.saerling.mallas'
def sh(c): return subprocess.run(['adb', 'shell', c], capture_output=True, text=True).stdout
def nodos():
    for _ in range(3):
        sh('uiautomator dump /sdcard/v.xml'); x = sh('cat /sdcard/v.xml')
        if '<node' in x: break
        time.sleep(1)
    r = []
    for m in re.finditer(r'<node [^>]*>', x):
        g = lambda k: (re.search(k + r'="([^"]*)"', m.group(0)) or [None, ''])[1]
        b = [int(v) for v in re.findall(r'\d+', g('bounds'))]
        if len(b) == 4: r.append((g('text') + ' | ' + g('content-desc'), b))
    return r
def tocar(rx, t=12):
    for _ in range(t):
        for s, b in reversed(nodos()):
            if re.search(rx, s, re.I) and b[2] > b[0] and b[3] > b[1]: sh(f'input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}'); return True
        time.sleep(1)
    print('no encontré', rx); return False
def procesos():
    # La app y el proceso aparte donde corre su página (WebView)
    return [l.split()[0] for l in sh('ps -A -o PID,NAME').splitlines() if PK in l or 'webview:sandboxed' in l or 'webview_service' in l]
def cpu(): # segundos de procesador gastados hasta ahora por esos procesos
    s = 0
    for p in procesos():
        f = sh(f'cat /proc/{p}/stat').rsplit(')', 1)[-1].split()
        if len(f) > 13: s += int(f[11]) + int(f[12])
    return s / 100
def reposo(seg=20): a, t = cpu(), time.time(); time.sleep(seg); return round((cpu() - a) / (time.time() - t) * 100, 1)
def hilos():
    r = {}
    for p in procesos():
        for l in sh(f'for t in /proc/{p}/task/*; do cat $t/stat; done').splitlines():
            m = re.match(r'(\d+) \((.*)\) (.*)', l)
            if m: f = m[3].split(); r[(p, m[1], m[2])] = int(f[11]) + int(f[12])
    return r
def quien(seg=20): # qué hilos gastan sin tocar nada y cuántos cuadros se dibujan
    sh(f'dumpsys gfxinfo {PK} reset'); a = hilos(); time.sleep(seg); b = hilos()
    d = sorted(((v - a.get(k, 0), k[2], k[0]) for k, v in b.items()), reverse=True)[:9]
    g = re.search(r'Total frames rendered: (\d+)', sh(f'dumpsys gfxinfo {PK}'))
    print('  en reposo, centésimas de segundo por hilo en', seg, 's:', d, 'cuadros:', g and g[1], flush=True)
def memoria():
    r = {}
    for p in procesos():
        m = re.search(r'TOTAL PSS:\s+(\d+)', sh(f'dumpsys meminfo {p}')) or re.search(r'TOTAL\s+(\d+)', sh(f'dumpsys meminfo {p}'))
        n = sh(f'cat /proc/{p}/cmdline').replace('\0', ' ').split(':')[0].strip()
        if m: k = 'app' if n.startswith(PK) else 'página'; r[k] = r.get(k, 0) + int(m[1]) // 1024
    r['total'] = sum(r.values()); return r
def arranque(n):
    v = []
    for _ in range(n):
        sh(f'am force-stop {PK}'); time.sleep(2)
        m = re.search(r'TotalTime: (\d+)', sh(f'am start -W -n {PK}/.MainActivity'))
        if m: v.append(int(m[1]))
        time.sleep(6)
    return v
subprocess.run(['adb', 'root'], capture_output=True); time.sleep(3); subprocess.run(['adb', 'wait-for-device'])   # para leer también la memoria de la página
sh('settings put global hide_error_dialogs 1'); res = {}
def entrar():
    # La portada (desde el diseño del 23 dic) va antes de la malla
    for _ in range(3):
        if any('Portada:' in s for s, _ in nodos()): tocar('Portada:', 2); time.sleep(3)
for a in sys.argv[1:]:
    n, apk = a.split('='); subprocess.run(['adb', 'uninstall', PK], capture_output=True)
    print(subprocess.run(['adb', 'install', '-r', apk], capture_output=True, text=True).stdout.strip())
    sh(f'cmd package compile -m speed-profile -f {PK}')   # como queda tras unos días de uso, igual para las dos
    sh(f'am start -n {PK}/.MainActivity'); time.sleep(12)
    tocar(r'Ingenier[ií]a Qu[ií]mica, '); time.sleep(4); tocar(r'^Saltar'); time.sleep(3)
    r = {'apk_kb': os.path.getsize(apk) // 1024}
    t = arranque(9); r['arranque_ms'] = int(st.median(t[1:])); r['arranques'] = t
    time.sleep(8); r['memoria_al_abrir_mb'] = memoria(); entrar(); time.sleep(5); r['cpu_reposo_malla_%'] = reposo()
    quien(); r['memoria_mb'] = memoria()
    sh(f'dumpsys gfxinfo {PK} reset')
    for _ in range(4): sh('input swipe 540 1700 540 700 250'); time.sleep(.6); sh('input swipe 540 700 540 1700 250'); time.sleep(.6)
    for _ in range(3): sh('input swipe 900 1300 200 1300 250'); time.sleep(.6); sh('input swipe 200 1300 900 1300 250'); time.sleep(.6)
    g = sh(f'dumpsys gfxinfo {PK}'); q = lambda p: (re.search(p, g) or [0, '?'])[1]
    r['cuadros'] = {'total': q(r'Total frames rendered: (\d+)'), 'lentos_%': q(r'Janky frames: \d+ \(([\d.]+)%'), 'p50': q(r'50th percentile: (\d+)'), 'p90': q(r'90th percentile: (\d+)'), 'p99': q(r'99th percentile: (\d+)')}
    r['cpu_por_pestaña_%'] = {}
    for tab in ['Promedio', 'Programa', 'Libre', 'Horario', 'Info']:
        if tocar(r'\| ' + tab + '$', 3): time.sleep(8); r['cpu_por_pestaña_%'][tab] = reposo(8)
    r['memoria_tras_pestañas_mb'] = memoria()
    sh('input keyevent 3'); time.sleep(8); r['cpu_en_segundo_plano_%'] = reposo(15)
    res[n] = r; print(n, json.dumps(r, ensure_ascii=False), flush=True)
json.dump(res, open('consumo.json', 'w'), ensure_ascii=False, indent=1)
