// Cambiar de carrera (hoja, doble titulación con «Tu camino») y la lupa que se estira, cuadro por cuadro y con el dedo.
import { chromium } from 'playwright';
import fs from 'fs';
const S = 'salida/g-'; fs.mkdirSync('salida', { recursive: true }); const log = [], di = (...a) => { const t = a.map(x => typeof x === 'string' ? x : JSON.stringify(x)).join(' '); console.log(t); log.push(t); }, igual = (n, a, x) => di(JSON.stringify(a) === JSON.stringify(x) ? 'BIEN' : 'MAL', n, JSON.stringify(a) === JSON.stringify(x) ? '' : [a, x]);
const b = await chromium.launch({ channel: 'chrome', args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
async function abre(op) {
  const c = await b.newContext({ locale: 'es-CO', viewport: { width: 1280, height: 1000 }, ...op }), p = await c.newPage(); p.on('console', m => { if (m.type() === 'error') di('  consola', m.text().slice(0, 300)); }); p.on('pageerror', e => di('  ERROR', String(e).slice(0, 400)));
  await p.goto('http://localhost:8124/'); await p.waitForFunction(() => vivo.app && vivo.listo, null, { timeout: 60000 }); await p.waitForTimeout(3500);
  const W = ms => p.waitForTimeout(ms), cdp = await c.newCDPSession(p), T = (t, x, y) => cdp.send('Input.dispatchTouchEvent', { type: t, touchPoints: t === 'touchEnd' ? [] : [{ x, y }] });
  const en = async (x, y) => { const k = await p.locator('#tel').boundingBox(), z = k.width / 384; return [k.x + x * z, k.y + y * z]; }, clic = async (x, y) => { const [X, Y] = await en(x, y); if (op.hasTouch) { await T('touchStart', X, Y); await W(90); await T('touchEnd'); } else await p.mouse.click(X, Y); };
  const busca = q => p.evaluate(q => JSON.parse(vivo.app.appBuscar(q)), q), toca = async (q, u) => { const l = await busca(q), m = u ? l.at(-1) : l[0]; if (!m) return di('MAL no hallé', q); await clic(m.x, m.y); };
  return { c, p, W, T, en, clic, busca, toca, f: n => p.locator('#tel').screenshot({ path: S + n + '.png' }), donde: () => p.evaluate(() => vivo.app.appPantalla()), prog: () => p.evaluate(() => vivo.valor('PROG.id+(PROG.doble?"+"+PROG.doble.s:"")')), malla: () => p.evaluate(() => irA('malla')), js: c => p.evaluate(c => vivo.js(c), c) };
}
try {
  let { c, p, W, T, en, clic, busca, toca, f, donde, prog, malla, js } = await abre({});
  await malla(); await W(1200); await toca('Carrera: '); for (const t of [60, 90, 130, 700]) { await W(t); await f('car-a' + t); } igual('abre', await donde(), 'Cambiar de carrera');
  await toca('Ingeniería Industrial', 1); for (const t of [120, 180, 200, 200, 250, 400, 900]) { await W(t); await f('car-e' + t); } await W(1200); igual('cambia', [await prog(), await donde()], ['industrial', 'Malla']); await f('car-fin');
  await toca('Carrera: '); await W(900); await p.evaluate(() => vivo.app.appAtras()); await W(700); igual('atrás la cierra', await donde(), 'Malla');
  await toca('Carrera: '); await W(900); await toca('Ingeniería Industrial', 1); await W(900); igual('la misma solo cierra', [await prog(), await donde()], ['industrial', 'Malla']);
  await toca('Carrera: '); await W(900); await clic(190, 20); await W(700); igual('tocar fuera la cierra', await donde(), 'Malla');
  // Doble titulación
  await p.evaluate(() => vivo.abrir('demo')); await W(3000); await malla(); await W(1200); await toca('Carrera: '); await W(900); await toca('Doble titulación', 1); await W(700); await f('dob-1'); igual('dice cuántas comparte', (await busca('EN COMÚN')).length > 5, true);
  await toca('Ingeniería Industrial', 1); await W(900); await f('dob-2'); igual('sale Tu camino', [(await busca('Entrar con las dos')).length > 0, (await busca('materias en común')).length > 0], [true, true]);
  await toca('Pídela en el SIA'); await W(600); await f('dob-3'); await toca('Cambiar', 1); await W(700); igual('cambiar la segunda', (await busca('EN COMÚN')).length > 5, true); await toca('Ingeniería de Sistemas', 1); await W(900);
  await toca('Entrar con las dos', 1); for (const t of [200, 300, 500, 900]) { await W(t); await f('dob-e' + t); } await W(1500); igual('entra con las dos', [await prog(), await donde()], ['quimica+sistemas', 'Malla']); await f('dob-fin');
  await toca('Carrera: '); await W(1000); await f('dob-abre'); igual('vuelve a las dos', (await busca('Entrar con las dos')).length > 0, true); await toca('Una carrera', 1); await W(500); await toca('Ingeniería Química', 1); await W(3500); igual('sale de doble', await prog(), 'quimica');
  // Desde Info, Ajustes y la búsqueda
  await js('openLanding(true)'); await W(900); igual('desde Info', await donde(), 'Cambiar de carrera'); await p.evaluate(() => vivo.app.appAtras()); await W(700); await js("mallasNativo.ajuste('carrera')"); await W(900); igual('desde Ajustes', await donde(), 'Cambiar de carrera'); await p.evaluate(() => vivo.app.appAtras()); await W(700);
  // La lupa
  await toca('Buscar materia'); for (const t of [50, 70, 100, 150, 700]) { await W(t); await f('lup-a' + t); } igual('abre la lupa', await donde(), 'Buscar'); for (const q of ['modo', 'cambiar de', 'cupos', 'copiar', 'imprimir', 'exportar', 'importar', 'novedades', 'comentarios', 'café']) { await p.keyboard.type(q); await W(200); if ((await busca('Nada con')).length) di('MAL la búsqueda no halla la acción', q); await toca('Borrar'); await W(120); }
  await p.keyboard.type('1000005', { delay: 30 }); await W(400); await f('lup-codigo'); igual('halla por código', (await busca('Cálculo Integral')).length > 0, true); await toca('Borrar'); await W(300); await p.keyboard.type('termo', { delay: 30 }); await W(400); await f('lup-termo');
  await p.keyboard.press('Enter'); await W(1200); di('  Enter lleva a', await donde()); await f('lup-enter'); await p.evaluate(() => vivo.app.appAtras()); await W(700);
  await toca('Buscar materia'); await W(900); await p.keyboard.type('zzz'); await W(300); await f('lup-nada'); await p.evaluate(() => vivo.app.appAtras()); for (const t of [60, 80, 120, 600]) { await W(t); await f('lup-c' + t); } igual('atrás la cierra', await donde(), 'Malla');
  await toca('Buscar materia'); await W(900); await toca('Cambiar de carrera', 1); await W(1300); igual('de la búsqueda a la hoja', await donde(), 'Cambiar de carrera'); await p.evaluate(() => vivo.app.appAtras()); await W(700);
  await toca('Buscar materia'); await W(900); await toca('Promedio', 1); await W(1300); igual('de la búsqueda a una pestaña', await donde(), 'Promedio');
  await js("mallasNativo.aparModo('dia')"); await malla(); await W(900); await toca('Carrera: '); await W(1000); await f('dia-car'); await p.evaluate(() => vivo.app.appAtras()); await W(600); await toca('Buscar materia'); await W(1000); await f('dia-lup'); await c.close();
  // Con el dedo
  ({ c, p, W, T, en, clic, busca, toca, f, donde, prog, malla, js } = await abre({ viewport: { width: 390, height: 844 }, hasTouch: true, isMobile: true, deviceScaleFactor: 2 }));
  await malla(); await W(1200); await toca('Carrera: '); await W(1000); const baja = async (a, z) => { const [x, y] = await en(190, a), [, y2] = await en(190, z); await T('touchStart', x, y); for (let i = 1; i <= 8; i++) { await T('touchMove', x, y + (y2 - y) * i / 8); await W(20); } await W(120); await T('touchEnd'); };
  await baja(90, 130); await W(600); igual('un tirón corto la deja', await donde(), 'Cambiar de carrera'); await baja(90, 420); await W(700); igual('bajarla la cierra', await donde(), 'Malla');
  await toca('Carrera: '); await W(1000); await toca('Ingeniería Civil', 1); await W(4000); igual('con el dedo cambia', await prog(), 'civil'); await toca('Buscar materia'); await W(900); igual('con el dedo busca', await donde(), 'Buscar'); await clic(190, 60); await W(700); igual('tocar fuera la cierra', await donde(), 'Malla');
} catch (e) { di('CORTE', String(e).slice(0, 600)); }
fs.writeFileSync('salida/elegir.txt', log.join('\n')); await b.close();
