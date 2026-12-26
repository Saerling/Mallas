// Recorre la página como la usaría una persona: cada pantalla del índice, señalar una pieza, escribir, recargar y copiar.
import { chromium } from 'playwright';
import fs from 'fs';
const S = 'salida/'; fs.mkdirSync(S, { recursive: true }); const log = []; const di = (...a) => { const t = a.map(x => typeof x === 'string' ? x : JSON.stringify(x)).join(' '); console.log(t); log.push(t); };
const b = await chromium.launch({ channel: 'chrome', args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] });
const falso = () => { // el puente de Claude, imitado
  const G = JSON.parse(localStorage.getItem('__db') || '{}'), g = () => localStorage.setItem('__db', JSON.stringify(G)); window.__enviado = [];
  const doc = p => ({ set: async v => { G[p] = v; g(); }, get: async () => ({ exists: p in G, data: () => G[p] }) });
  const db = { doc, collection: c => ({ get: async () => ({ docs: Object.keys(G).filter(k => k.startsWith(c + '/')).map(k => ({ data: () => G[k] })) }) }) };
  window.claude = { use: async n => n === 'db' ? db : n === 'room' ? { canSendToClaudeSession: async () => 'available', sendToClaudeSession: async (d, o) => { window.__enviado.push([d, o]); return { to: 'pane' }; } } : null };
};
async function abre(o, conClaude) {
  const c = await b.newContext({ locale: 'es-CO', ...o }); if (conClaude) await c.addInitScript(falso); const p = await c.newPage();
  p.on('console', m => { if (m.type() === 'error' || m.type() === 'warning') { const t = m.text().slice(0, 300); if (!/GPU stall|swiftshader/i.test(t)) di('  consola', m.type(), t); } }); p.on('pageerror', e => di('  ERROR', String(e).slice(0, 400)));
  const t0 = Date.now(); await p.goto('http://localhost:8124/'); await p.evaluate(() => new Promise(r => { document.addEventListener('app-lista', () => r(1)); document.addEventListener('app-fallo', e => r(e.detail)); setTimeout(() => r('tiempo'), 60000); })).then(r => di('arranque', r, (Date.now() - t0) + ' ms')); return p;
}
const tel = (p, n) => p.locator('#tel').screenshot({ path: S + n + '.png' });
try {
  const p = await abre({ viewport: { width: 1440, height: 1000 } }, true);
  await p.waitForTimeout(500); await tel(p, '00-portada-a'); await p.waitForTimeout(2500); await p.screenshot({ path: S + 'pc.png' });
  const ks = await p.evaluate(() => G.flatMap(g => g[1].map(x => x[0])));
  const solo = process.env.SOLO ? process.env.SOLO.split(',') : ks; let i = 0;
  for (const k of ks) { i++; if (!solo.includes(k)) continue; await p.evaluate(k => irA(k), k); await p.waitForTimeout(k.startsWith('portada') ? 2600 : k === 'aldia' ? 1500 : k === 'plan' ? 3000 : k === 'novedades' ? 4500 : 1300); const d = await p.evaluate(() => [vivo.app.appPantalla(), document.querySelector('#donde').textContent, vivo.app.appNativo(), document.querySelector('#motor').style.opacity]); di(k, d); await tel(p, String(i).padStart(2, '0') + '-' + k); if (k === 'plan') { di('barras', await p.evaluate(() => [vivo.app.appBarras(), document.querySelector('#motor').style.clipPath])); await p.evaluate(() => { document.querySelector('#motor').style.display = 'none'; }); await p.waitForTimeout(400); await tel(p, '96-plan-sin-marco'); await p.evaluate(() => { document.querySelector('#motor').style.display = ''; }); } }
  // Color y modo
  await p.evaluate(() => irA('malla')); await p.click('[data-modo=dia]'); await p.waitForTimeout(900); await tel(p, '90-dia'); await p.click('[data-color=Coral]'); await p.waitForTimeout(900); await tel(p, '91-coral'); await p.click('[data-color=Nord]'); await p.waitForTimeout(900); await tel(p, '92-nord'); await p.click('[data-color="Luz verde"]'); await p.click('[data-modo=noche]'); await p.waitForTimeout(900);
  // Usarla con el dedo: tocar una materia, cambiar de pestaña, bajar
  const c = await p.locator('#tel').boundingBox(), z = c.width / 384, en = (x, y) => [c.x + x * z, c.y + y * z];
  const m = await p.evaluate(() => JSON.parse(vivo.app.appBuscar('Horario'))); di('buscar Horario', m); if (m[0]) { await p.mouse.click(...en(m[0].x, m[0].y)); await p.waitForTimeout(900); di('toqué Horario:', await p.evaluate(() => vivo.app.appPantalla())); }
  await p.mouse.move(...en(190, 500)); await p.mouse.wheel(0, 500); await p.waitForTimeout(700); await tel(p, '93-rueda');
  // Opinar
  await p.evaluate(() => irA('malla')); await p.waitForTimeout(600); await p.click('#opinar'); for (const q of [[60, 310], [230, 310], [40, 500], [190, 710], [235, 774], [340, 774], [340, 94], [120, 94], [100, 190], [60, 700]]) di('  en', q, await p.evaluate(q => OPINAR.pieza(...q).n, q));
  await p.mouse.move(...en(60, 310)); await p.waitForTimeout(300); await tel(p, '94-senala'); await p.mouse.click(...en(60, 310)); await p.waitForTimeout(300); di('pieza', await p.textContent('#sobre')); await p.fill('#texto', 'Esta letra la siento muy pegada'); await p.screenshot({ path: S + 'pc-opinar.png' }); await p.click('#guarda');
  await p.click('#opinar'); await p.evaluate(() => irA('novedades')); await p.waitForTimeout(1200); await p.click('#opinar'); for (const q of [[325, 75], [190, 200], [190, 765], [60, 400], [190, 400], [8, 400]]) di('  en ventana', q, await p.evaluate(q => OPINAR.pieza(...q).n, q)); await p.mouse.click(...en(190, 765)); di('pieza en ventana', await p.textContent('#sobre')); await p.fill('#texto', 'Segunda <b>opinión</b> "con" comillas'); await p.click('#guarda'); await p.click('#opinar');
  await p.fill('#texto', 'Borrador sin guardar'); await p.reload(); await p.waitForTimeout(6000); di('tras recargar', await p.textContent('#lado .n'), await p.inputValue('#texto'), await p.textContent('#lista'));
  await p.locator('#lista button[data-a=editar]').first().click(); await p.fill('#texto', 'Texto cambiado'); await p.click('#guarda'); di('editada', await p.textContent('#lista article p')); di('borrador', await p.inputValue('#texto'));
  await p.locator('#lista button[data-a=ver]').first().click(); await p.waitForTimeout(1900); await tel(p, '95-ver'); await p.waitForTimeout(1500);
  await p.waitForTimeout(500); di('mandar visible', await p.isVisible('#manda')); await p.click('#manda'); await p.waitForTimeout(400); di('enviado', await p.evaluate(() => __enviado)); di('nota', await p.textContent('#nota')); await p.click('#copia'); await p.waitForTimeout(300); di('copiado', await p.inputValue('#plano'), '|', await p.textContent('#nota')); await p.screenshot({ path: S + 'pc-lista.png' });
  await p.locator('#lista button[data-a=borrar]').nth(1).click(); await p.locator('#lista button[data-a=borrar]').nth(1).click(); di('quedan', await p.textContent('#lado .n')); di('en la base', await p.evaluate(() => localStorage.__db));
  // Celular, sin Claude al lado
  const q = await abre({ viewport: { width: 384, height: 780 }, deviceScaleFactor: 2.8, isMobile: true, hasTouch: true }, false); await q.waitForTimeout(2500); await q.screenshot({ path: S + 'cel.png' });
  const h = await q.locator('#tel').boundingBox(), w = h.width / 384; await q.click('#mandos2 [data-abre=indice]'); await q.waitForTimeout(400); await q.screenshot({ path: S + 'cel-indice.png' }); await q.click('#grupos [data-k=promedio]'); await q.waitForTimeout(1600); await q.click('#opinar'); await q.touchscreen.tap(h.x + 150 * w, h.y + 300 * w); await q.waitForTimeout(400); await q.screenshot({ path: S + 'cel-opinar.png' }); await q.fill('#texto', 'Desde el celular'); await q.click('#guarda'); await q.click('#mandos2 [data-abre=lado]'); await q.waitForTimeout(300); await q.screenshot({ path: S + 'cel-lista.png' }); di('mandar en celular', await q.isVisible('#manda'), 'ancho', await q.evaluate(() => document.documentElement.scrollWidth));
  // Un navegador que no puede correr la app: quedan las capturas
  const v = await b.newContext({ viewport: { width: 1280, height: 800 } }); await v.route('**/mallas.wasm', r => r.fulfill({ body: 'x' })); const s = await v.newPage(); await s.goto('http://localhost:8124/'); await s.waitForTimeout(6000); await s.click('#grupos [data-k=horario]'); await s.waitForTimeout(500); await s.click('#opinar'); await s.mouse.click(640, 400); di('sin app', await s.textContent('#sobre'), await s.evaluate(() => document.querySelector('#foto').naturalWidth)); await s.screenshot({ path: S + 'pc-fotos.png' });
} catch (e) { di('CORTE', String(e).slice(0, 600)); }
fs.writeFileSync(S + 'informe.txt', log.join('\n')); await b.close();
