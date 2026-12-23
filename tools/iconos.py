# Genera el ícono de la app: el signo («un lado del hexágono, seis veces»), sin ojos, sobre la luz de puntos.
# Uso: python3 tools/iconos.py   (necesita numpy y Pillow). El fondo es una imagen de 432 px; el signo, un vector.
import math, os
import numpy as np
from PIL import Image
RES = os.path.join(os.path.dirname(__file__), '..', 'app/src/main/res')
A, B, C = [np.array([int(c[i:i+2], 16) / 255 for i in (1, 3, 5)]) for c in ('#04140e', '#0c7d52', '#cdf08a')]
fr = lambda x: x - np.floor(x)
def h(x, y):
    x, y = fr(x * 123.34), fr(y * 456.21); d = x * (x + 45.32) + y * (y + 45.32); return fr((x + d) * (y + d))
def n(x, y):
    ix, iy = np.floor(x), np.floor(y); fx, fy = x - ix, y - iy; fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    return (h(ix, iy) * (1 - fx) + h(ix + 1, iy) * fx) * (1 - fy) + (h(ix, iy + 1) * (1 - fx) + h(ix + 1, iy + 1) * fx) * fy
s3 = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
mix = lambda a, b, t: a + (b - a) * t[..., None]
def flow(x, y, q): return n(x * .8 + n(x * .9 + q, y * .9 + q) * 2.6 + q * 1.7, y * .8 + n(x * .9 + q + 5.2, y * .9 + q + 5.2) * 2.6 + q * 1.7)
def luz(px, vis=72 / 108, q=41.3, k=2, z=.9):
    """La luz de puntos (se enciende abajo a la derecha) en un cuadrado de px: 84 puntos por lado visible (lo que recorta el lanzador)."""
    N = px * k; yy, xx = np.mgrid[0:N, 0:N] + .5; yy = N - yy; V = N * vis; o = (N - V) / 2
    fx, fy = xx - o, yy - o; s = V / 84; ix, iy = np.floor(fx / s), np.floor(fy / s)
    qx, qy = ((ix + .5) * s - V / 2) / V, ((iy + .5) * s - V / 2) / V
    v = flow(qx * z, qy * z, q) + .42 * s3(.3, .95, qx - qy); r = s3(.28, .82, v) * .54; l = np.hypot(fr(fx / s) - .5, fr(fy / s) - .5)
    m = 1 - np.clip((l - (r - .06)) / .12, 0, 1); m = m * m * (3 - 2 * m)
    img = mix(np.broadcast_to(A, (N, N, 3)), mix(np.broadcast_to(B, (N, N, 3)), np.broadcast_to(C, (N, N, 3)), s3(.55, .9, v)), m)
    return Image.fromarray((img * 255 + .5).astype('uint8')).resize((px, px), Image.LANCZOS)
def piezas(R, cx, cy, extra=0.0):
    a, b, s = .95, .47, math.sqrt(3) / 2; r = lambda y, c: (c - .5 * y) / s
    P = [(-r(a, b - .12), -a), (r(a, a), -a), (r(b, a), -b), (-r(b, b - .12), -b)]; out = []
    for i in range(6):
        t = i * math.pi / 3; ct, st = math.cos(t), math.sin(t)
        out.append('M' + 'L'.join(f'{cx + R * (x * ct - y * st):.2f},{cy + R * (x * st + y * ct):.2f}' for x, y in P) + 'Z')
    return ''.join(out)
def vector(nombre, R, nota):
    open(f'{RES}/drawable/{nombre}.xml', 'w').write(f'''<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <!-- {nota} -->
    <path android:fillColor="#FFFFFFFF" android:strokeColor="#FFFFFFFF" android:strokeWidth="{.05 * R:.2f}" android:strokeLineJoin="round" android:pathData="{piezas(R, 54, 54)}" />
</vector>
''')
if __name__ == '__main__':
    R = 72 * .58 / 2 / 1.04   # 58 % del ancho visible
    vector('ic_launcher_fg', R, 'El signo de Mallas: un lado del hexágono, seis veces')
    vector('ic_launcher_mono', R * 1.06, 'Versión monocromo (íconos temáticos)')
    os.makedirs(f'{RES}/drawable-nodpi', exist_ok=True)
    luz(432).save(f'{RES}/drawable-nodpi/ic_launcher_luz.webp', quality=82, method=6)
    print(os.path.getsize(f'{RES}/drawable-nodpi/ic_launcher_luz.webp'))
