// Las opciones de cambiar de carrera y de buscar, cuadro por cuadro.
import { chromium } from 'playwright';
import fs from 'fs';
const S = 'salida/o-'; fs.mkdirSync('salida', { recursive: true }); const log = []; const di = (...a) => { const t = a.map(x => typeof x === 'string' ? x : JSON.stringify(x)).join(' '); console.log(t); log.push(t); };
const b = await chromium.launch({ channel: 'chrome', args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
const p = await (await b.newContext({ locale: 'es-CO', viewport: { width: 1280, height: 1000 } })).newPage();
p.on('console', m => { if (m.type() === 'error') di('  consola', m.text().slice(0, 300)); }); p.on('pageerror', e => di('  ERROR', String(e).slice(0, 400)));
const f = n => p.locator('#tel').screenshot({ path: S + n + '.png' }), igual = (n, a, x) => di(JSON.stringify(a) === JSON.stringify(x) ? 'BIEN' : 'MAL', n, JSON.stringify(a) === JSON.stringify(x) ? '' : [a, x]);
try {
  await p.goto('http://localhost:8124/'); await p.waitForFunction(() => vivo.app && vivo.listo, null, { timeout: 60000 }); await p.waitForTimeout(3500);
  const caja = await p.locator('#tel').boundingBox(), z = caja.width / 384, en = (x, y) => [caja.x + x * z, caja.y + y * z];
  const busca = q => p.evaluate(q => JSON.parse(vivo.app.appBuscar(q)), q), toca = async (q, u) => { const l = await busca(q), m = u ? l.at(-1) : l[0]; if (!m) return di('no hallé', q); await p.mouse.click(...en(m.x, m.y)); }, donde = () => p.evaluate(() => vivo.app.appPantalla()), W = ms => p.waitForTimeout(ms), prog = () => p.evaluate(() => vivo.valor('PROG.id+(PROG.doble?"+"+PROG.doble.s:"")'));
  for (const o of [1, 2, 3]) {
    await p.evaluate(o => irA('malla').then(() => vivo.app.appOpcion(o, 0)), o); await W(1500); await toca('Carrera: '); for (const t of [90, 110, 160, 700]) { await W(t); await f(`car${o}-a${t}`); }
    igual('abre ' + o, await donde(), 'Cambiar de carrera'); di('  capas', await p.evaluate(() => vivo.app.appBuscar('Ingeniería').length));
    if (o === 2) { await p.mouse.move(...en(300, 420)); await p.mouse.down(); for (let i = 1; i <= 10; i++) { await p.mouse.move(...en(300 - i * 20, 420)); await W(16); } await f('car2-arrastra'); await p.mouse.up(); await W(900); await f('car2-otra'); await toca('entrar', 1); await p.mouse.click(...en(270, 780)); }
    else await toca(o === 1 ? 'Ingeniería Industrial' : 'Industrial', 0);
    for (const t of [120, 150, 200, 250, 300, 400, 700, 1500]) { await W(t); await f(`car${o}-e${t}`); }
    di('  quedó en', await prog(), await donde()); await W(1200); await f(`car${o}-fin`);
    await toca('Carrera: '); await W(1100); await f(`car${o}-otra`); await p.evaluate(() => vivo.app.appAtras()); await W(900); igual('atrás la cierra ' + o, await donde(), 'Malla'); await f(`car${o}-atras`);
    await p.evaluate(() => vivo.abrir('demo')); await W(3500);
  }
  // Doble titulación con la tuya de principal, en las tres
  for (const o of [1, 2, 3]) {
    await p.evaluate(o => irA('malla').then(() => vivo.app.appOpcion(o, 0)), o); await W(1500); await toca('Carrera: '); await W(1200);
    if (o === 2) { await toca('Doble', 1); await W(500); await p.mouse.click(...en(364, 420)); await W(1100); await f('dob2-a'); await p.mouse.click(...en(270, 780)); await W(500); await f('dob2-b'); await p.mouse.click(...en(270, 780)); }
    else { await toca('Doble titulación', 1); await W(500); await toca(o === 1 ? 'Ingeniería Química' : 'Química', o === 1); await W(400); await toca(o === 1 ? 'Ingeniería Industrial' : 'Industrial'); await W(600); await p.mouse.move(...en(190, 600)); await p.mouse.wheel(0, 900); await W(600); await f(`dob${o}-b`); await toca('Entrar con las dos', 1); }
    for (const t of [150, 200, 300, 500, 900]) { await W(t); await f(`dob${o}-e${t}`); } await W(1500); di('  doble', String(o), await prog(), await donde()); await f(`dob${o}-fin`); await p.evaluate(() => vivo.abrir('demo')); await W(3500);
  }
  for (const o of [1, 2, 3]) {
    await p.evaluate(o => irA('malla').then(() => vivo.app.appOpcion(0, o)), o); await W(1500); await toca('Buscar materia'); for (const t of [60, 90, 130, 200, 700]) { await W(t); await f(`lup${o}-a${t}`); }
    igual('abre lupa ' + o, await donde(), 'Buscar'); await p.keyboard.type('calc', { delay: 40 }); await W(500); await f(`lup${o}-q`); await p.evaluate(() => vivo.app.appAtras()); for (const t of [80, 100, 600]) { await W(t); await f(`lup${o}-c${t}`); } igual('cierra lupa ' + o, await donde(), 'Malla');
    await toca('Buscar materia'); await W(900); await p.keyboard.type(o === 1 ? '1000005' : 'integral'); await W(300); await toca('Cálculo Integral'); await W(1200); di('  al elegir', await donde()); await f(`lup${o}-va`);
  }
} catch (e) { di('CORTE', String(e).slice(0, 600)); }
fs.writeFileSync('salida/opciones.txt', log.join('\n')); await b.close();
