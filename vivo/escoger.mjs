// La página para escoger: que cada forma se deje probar, marcar, guardar y mandar, en computador y en celular.
import { chromium } from 'playwright';
import fs from 'fs';
const S = 'salida/e-', log = [], di = (...a) => { const t = a.map(x => typeof x === 'string' ? x : JSON.stringify(x)).join(' '); console.log(t); log.push(t); }, igual = (n, a, x) => di(JSON.stringify(a) === JSON.stringify(x) ? 'BIEN' : 'MAL', n, JSON.stringify(a) === JSON.stringify(x) ? '' : [a, x]);
const b = await chromium.launch({ channel: 'chrome', args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
const falso = () => { window.MANDADO = []; window.claude = { use: async n => n === 'room' ? { canSendToClaudeSession: async () => 'available', sendToClaudeSession: (d, o) => { window.MANDADO.push([d, o]); return Promise.resolve(); } } : { doc: () => ({ get: async () => ({ exists: false }), set: async v => { window.DB = v; } }) } }; };
async function va(n, vp, movil) {
  const c = await b.newContext({ locale: 'es-CO', viewport: vp, hasTouch: movil, isMobile: movil, deviceScaleFactor: movil ? 2 : 1 }), p = await c.newPage(); await p.addInitScript(falso);
  p.on('console', m => { if (m.type() === 'error') di('  consola', m.text().slice(0, 300)); }); p.on('pageerror', e => di('  ERROR', String(e).slice(0, 400)));
  const W = ms => p.waitForTimeout(ms), f = (x, o) => p.screenshot({ path: `${S}${n}-${x}.png`, ...o }), donde = () => p.evaluate(() => { const d = document.getElementById('motor').contentDocument; return d.querySelector('#fx-cmd.on') ? 'Buscar' : d.querySelector('#prog-modal.active') ? 'Cambiar de carrera' : vivo.app.appPantalla(); }), pulsa = s => movil ? p.locator(s).tap() : p.locator(s).click();
  const cdp = await c.newCDPSession(p), dedo = async (x, y) => { await cdp.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x, y }] }); await W(90); await cdp.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] }); };
  const toca = async q => { const m = (await p.evaluate(q => JSON.parse(vivo.app.appBuscar(q)), q))[0], k = await p.locator('#tel').boundingBox(), z = k.width / 384; if (!m) return di('no hallé', q); movil ? await dedo(k.x + m.x * z, k.y + m.y * z) : await p.mouse.click(k.x + m.x * z, k.y + m.y * z); };
  await p.goto('http://localhost:8124/opciones.html'); await p.waitForFunction(() => vivo.puesto, null, { timeout: 60000 }); await W(3000); await f('inicio');
  igual(n + ' cabe a lo ancho', await p.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
  for (const [t, pan, nom] of [['carrera', 'Cambiar de carrera', 'Industrial'], ['lupa', 'Buscar', '']]) for (const i of [0, 1, 2, 3]) {
    if (movil && i > 1) continue;
    await pulsa(`#tema [data-t=${t}]`); await W(1600); await pulsa(`#cual button:nth-child(${i + 1})`); await W(2600); igual(`${n} ${t} ${i} se abre`, await donde(), pan); await f(`${t}-${i}`);
    if (t === 'carrera' && i !== 2 && i !== 0) { await toca(i === 3 ? 'Industrial' : 'Ingeniería Industrial'); await W(3500); igual(`${n} ${t} ${i} cambia`, await p.evaluate(() => vivo.valor('PROG.id')), 'industrial'); await pulsa('#ver'); await W(6000); igual(`${n} ${t} ${i} «Verla» vuelve a empezar`, [await donde(), await p.evaluate(() => vivo.valor('PROG.id'))], [pan, 'quimica']); }
  }
  igual(n + ' sin escoger no se manda', await p.locator('#manda').isVisible(), false);
  await pulsa('#tema [data-t=carrera]'); await W(400); await pulsa('#cual button:nth-child(2)'); await pulsa('#escoge'); await W(300);
  if (movil) { await pulsa('#o-lupa .op >> nth=0'); } else { await p.locator('#o-lupa .op').nth(0).click(); } await W(1500);
  await p.fill('#nota-t', 'más lento'); igual(n + ' lo que se manda', await p.evaluate(() => ESCOGER.texto()), 'Escogí para Mallas:\n1. Cambiar de carrera: Hoja\n2. Buscar: Se estira\nLe cambiaría: más lento');
  await pulsa('#manda'); await W(400); const m = await p.evaluate(() => MANDADO); di('  mandado', m); igual(n + ' una sola vez', m.length, 1); di('  nota', await p.textContent('#nota')); igual(n + ' guardado', await p.evaluate(() => [DB.carrera, DB.lupa, DB.nota]), [1, 1, 'más lento']);
  await p.evaluate(() => scrollTo(0, 0)); await f('todo', { fullPage: true }); await p.reload(); await p.waitForFunction(() => vivo.puesto, null, { timeout: 60000 }); await W(500); igual(n + ' lo recuerda al volver', await p.evaluate(() => [ESCOGER.el().carrera, ESCOGER.el().lupa]), [1, 1]);
  di('  imágenes rotas', await p.evaluate(() => [...document.images].filter(i => i.getAttribute('src') && i.complete && !i.naturalWidth).length)); await c.close();
}
try { await va('pc', { width: 1280, height: 860 }, false); await va('cel', { width: 390, height: 780 }, true);
  const c = await b.newContext({ viewport: { width: 1280, height: 860 } }), p = await c.newPage(); await p.addInitScript(() => { delete WebAssembly.instantiate; WebAssembly.instantiate = () => Promise.reject(new Error('sin')); }); await p.goto('http://localhost:8124/opciones.html'); await p.waitForTimeout(9000); await p.locator('#o-lupa .op').nth(1).click(); await p.waitForTimeout(600); await p.evaluate(() => scrollTo(0, 0)); await p.screenshot({ path: S + 'sin-app.png' }); di('sin app', await p.evaluate(() => [document.getElementById('foto').getAttribute('src'), document.getElementById('foto').hidden]));
} catch (e) { di('CORTE', String(e).slice(0, 600)); }
fs.writeFileSync('salida/escoger.txt', log.join('\n')); await b.close();
