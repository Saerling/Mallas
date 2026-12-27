// Lo que pidió Juan el 27 dic, probado con el dedo en tamaño de celular: recorrido, conexiones y cupos en hoja, y cupos en Libre.
import { chromium } from 'playwright';
import fs from 'fs';
const S = 'salida/c-'; fs.mkdirSync('salida', { recursive: true }); const log = []; const di = (...a) => { const t = a.map(x => typeof x === 'string' ? x : JSON.stringify(x)).join(' '); console.log(t); log.push(t); };
const b = await chromium.launch({ channel: 'chrome', args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
const c = await b.newContext({ locale: 'es-CO', viewport: { width: 1280, height: 1000 }, hasTouch: true }), p = await c.newPage();
p.on('console', m => { if (m.type() === 'error') di('  consola', m.text().slice(0, 300)); }); p.on('pageerror', e => di('  ERROR', String(e).slice(0, 400)));
const f = n => p.locator('#tel').screenshot({ path: S + n + '.png' }), va = async (k, ms = 1600) => { await p.evaluate(k => irA(k), k); await p.waitForTimeout(ms); }, igual = (n, a, x) => di(JSON.stringify(a) === JSON.stringify(x) ? 'BIEN' : 'MAL', n, JSON.stringify(a) === JSON.stringify(x) ? '' : [a, x]);
try {
  await p.goto('http://localhost:8124/'); await p.waitForFunction(() => vivo.app && vivo.listo, null, { timeout: 60000 }); await p.waitForTimeout(3500);
  const caja = await p.locator('#tel').boundingBox(), z = caja.width / 384, en = (x, y) => [caja.x + x * z, caja.y + y * z];
  const busca = q => p.evaluate(q => JSON.parse(vivo.app.appBuscar(q)), q), toca = async q => { const m = (await busca(q))[0]; if (!m) return di('no hallé', q); await p.mouse.click(...en(m.x, m.y)); }, donde = () => p.evaluate(() => vivo.app.appPantalla());
  const arrastra = async (x, y0, y1, n = 12) => { await p.mouse.move(...en(x, y0)); await p.mouse.down(); for (let i = 1; i <= n; i++) { await p.mouse.move(...en(x, y0 + (y1 - y0) * i / n)); await p.waitForTimeout(16); } };
  // 1. Recorrido, paso 2
  await va('recorrido2', 2600); await f('rec-0'); await toca('Opción A'); await p.waitForTimeout(1800); igual('elegir A no salta el paso', await donde(), 'Recorrido, paso 2'); await f('rec-A');
  await toca('Opción B'); await p.waitForTimeout(1500); igual('cambiar a B sigue en el paso', await donde(), 'Recorrido, paso 2'); await f('rec-B'); await toca('Opción A'); await p.waitForTimeout(400); await toca('Siguiente'); await p.waitForTimeout(900); igual('Siguiente pasa al 3', await donde(), 'Recorrido, paso 3');
  igual('quedó en A', await p.evaluate(() => vivo.prefs.presion_modo || vivo.leer('presion_modo')), 'A');
  // 5. Conexiones
  await va('malla', 1200); await p.evaluate(() => vivo.app.appHacer('foco', 'CVV')); for (const t of [60, 90, 120, 500]) { await p.waitForTimeout(t); await f('con-' + t); }
  await arrastra(190, 420, 520); await f('con-arrastra'); await p.mouse.up(); await p.waitForTimeout(700); igual('un tirón corto vuelve', await donde(), 'Conexiones, hoja'); await arrastra(190, 420, 760, 8); await p.mouse.up(); await p.waitForTimeout(700); igual('bajarla la cierra', await donde(), 'Malla');
  await p.evaluate(() => vivo.app.appHacer('foco', 'CVV')); await p.waitForTimeout(900); await p.mouse.click(...en(190, 120)); await p.waitForTimeout(700); igual('tocar fuera la cierra', await donde(), 'Malla');
  // 2. Cupos
  const motor = p.frameLocator('#motor'), hoja = () => p.evaluate(() => { const d = document.getElementById('motor').contentDocument, m = d.getElementById('cupos-modal'), q = m.querySelector('.modal-content').getBoundingClientRect(); return { on: m.classList.contains('active'), clases: m.className, y: Math.round(q.top), h: Math.round(q.height), alto: d.defaultView.innerHeight, ancho: Math.round(q.width) }; });
  await va('programa', 1500); await f('cup-antes'); await p.evaluate(() => { vivo.js("openCuposModal('1000005-B')"); }); for (const t of [80, 120, 200, 500, 900]) { await p.waitForTimeout(t); await f('cup-' + t); di('  ', await hoja()); }
  const F = p.frames().find(x => x !== p.mainFrame()) || null;
  await p.evaluate(() => { const d = document.getElementById('motor').contentDocument, w = d.defaultView, el = d.querySelector('#cupos-modal .modal-header'); const ev = (t, y, ts) => { const T = new w.Touch({ identifier: 1, target: el, clientX: 190, clientY: y }); el.dispatchEvent(new w.TouchEvent(t, { touches: t === 'touchend' ? [] : [T], changedTouches: [T], bubbles: true, cancelable: true })); }; window.__ev = ev; ev('touchstart', 100); ev('touchmove', 115); ev('touchmove', 200); });
  await p.waitForTimeout(100); await f('cup-arrastra'); di('  ', await hoja()); await p.waitForTimeout(150); await p.evaluate(() => __ev('touchend', 200)); await p.waitForTimeout(600); igual('un tirón corto la deja', (await hoja()).on, true);
  await p.evaluate(() => { __ev('touchstart', 100); __ev('touchmove', 115); __ev('touchmove', 200); __ev('touchmove', 420); __ev('touchend', 420); }); await p.waitForTimeout(120); await f('cup-baja'); await p.waitForTimeout(600); igual('bajarla la cierra', (await hoja()).on, false); await f('cup-cerrada');
  await va('cuposcarga', 1300); await f('cup-carga'); await va('cuposfallo', 2200); await f('cup-fallo'); await va('resenas', 1800); await f('cup-resenas'); await va('librepick', 1800); await f('cup-librepick');
  // 4. Libre
  await va('libre', 900); await f('lib-1'); await p.waitForTimeout(2500); await p.evaluate(() => vivo.app.appHacer('bajar', '330')); await p.waitForTimeout(700); await f('lib-2'); await p.waitForTimeout(9000); await f('lib-3');
  di('cupos', await p.evaluate(() => vivo.disco && Object.entries(vivo.disco).filter(([k]) => /libre_cupos/.test(k)).map(x => x[1])));
} catch (e) { di('CORTE', String(e).slice(0, 600)); }
fs.writeFileSync('salida/cambios.txt', log.join('\n')); await b.close();
// 27 dic
