// Capturas del contenido de la app en Chrome a tamaño de teléfono (para revisar el diseño en CI).
import { chromium } from 'playwright';
const base = 'http://127.0.0.1:8123/index.html';
const b = await chromium.launch();
const errores = [];
for (const tema of ['dark', 'light']) {
  const p = await b.newPage({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true });
  await p.addInitScript(t => { if (!localStorage.getItem('theme_iq')) localStorage.setItem('theme_iq', t); }, tema);
  p.on('pageerror', e => errores.push(tema + ': ' + e.message));
  await p.goto(base);
  await p.screenshot({ path: `capturas/${tema}-0-portada.png` });
  await p.evaluate(t => {
    localStorage.setItem('mallas_programa', 'quimica'); localStorage.setItem('theme_iq', t); localStorage.setItem('malla_iq_novedades_visto', '5.0');
    // Una clase dentro de 25 minutos para ver la mini barra
    const n = new Date(), m = n.getHours() * 60 + n.getMinutes(), d = ['DOM', 'LUN', 'MAR', 'MIE', 'JUE', 'VIE', 'SAB'][n.getDay()];
    localStorage.setItem('horario_iq_v1', JSON.stringify([{ key: 'x', codigo: '1000004', nombre: 'Cálculo diferencial', grupo: '1', slots: [{ d, s: Math.min(m + 25, 1380), e: Math.min(m + 145, 1439), salon: '404-201' }] }]));
  }, tema);
  await p.goto(base); await p.waitForTimeout(1800);
  await p.evaluate(() => mallasInsets(36, 24, 0, 0)); // como un teléfono con barra de estado y de gestos
  // Semestre 1 aprobado para ver los estados de las tarjetas
  await p.evaluate(() => { document.querySelectorAll('.semestre-col[data-sem="1"] .materia').forEach(c => quickSet(c.dataset.id, 'approved')); });
  await p.waitForTimeout(400);
  const tabs = ['malla', 'calc', 'agrupaciones', 'libre', 'horario', 'info'];
  for (let i = 0; i < tabs.length; i++) {
    await p.evaluate(t => switchTab(t), tabs[i]); await p.waitForTimeout(900);
    await p.screenshot({ path: `capturas/${tema}-${i + 1}-${tabs[i]}.png` });
  }
  await p.evaluate(() => { switchTab('malla'); scrollTo(0, 520); }); await p.waitForTimeout(700);
  await p.screenshot({ path: `capturas/${tema}-12-malla-abajo.png` });
  await p.evaluate(() => scrollTo(0, 0)); await p.waitForTimeout(400);
  await p.evaluate(() => document.getElementById('app-find').click()); await p.waitForTimeout(500);
  await p.screenshot({ path: `capturas/${tema}-13-buscar.png` });
  await p.evaluate(() => mallasBack()); await p.waitForTimeout(300);
  // Dejar presionada una materia: hoja con requisitos y lo que abre
  await p.evaluate(() => scrollTo(0, 520)); await p.waitForTimeout(400);
  const antes = await p.evaluate(() => document.querySelectorAll('.materia.approved').length);
  const bx = await p.locator('.semestre-col[data-sem="2"] .materia').nth(1).boundingBox();
  if (bx) { await p.mouse.move(bx.x + bx.width / 2, bx.y + bx.height / 2); await p.mouse.down(); await p.waitForTimeout(700); await p.mouse.up(); }
  await p.waitForTimeout(600); await p.screenshot({ path: `capturas/${tema}-14-materia-hoja.png` });
  const aprobadas = await p.evaluate(() => document.querySelectorAll('.materia.approved').length);
  if (aprobadas !== antes) errores.push(tema + ': dejar presionada cambió el estado (' + aprobadas + ' aprobadas)');
  await p.evaluate(() => { mallasBack(); scrollTo(0, 0); }); await p.waitForTimeout(300);
  await p.evaluate(() => { const b = document.querySelector('.materia .dots-btn'); if (b) b.click(); }); await p.waitForTimeout(700);
  await p.screenshot({ path: `capturas/${tema}-7-materia.png` });
  await p.evaluate(() => { mallasBack(); document.getElementById('app-gear').click(); }); await p.waitForTimeout(500);
  await p.screenshot({ path: `capturas/${tema}-8-ajustes.png` });
  await p.evaluate(() => mallasUpdate({ state: 'disponible', name: '0.1.9', current: '0.1.8', notes: 'Barras del teléfono respetadas y menús nuevos.', mb: 0.4 }));
  await p.waitForTimeout(500); await p.screenshot({ path: `capturas/${tema}-9-actualizacion.png` });
  await p.evaluate(() => mallasUpdate({ state: 'descargando', name: '0.1.9', pct: 42 }));
  await p.waitForTimeout(500); await p.screenshot({ path: `capturas/${tema}-10-descargando.png` });
  await p.evaluate(() => { mallasBack(); mallasBack(); mallasAviso('Tu respaldo se importó: 12 materias aprobadas.'); });
  await p.waitForTimeout(500); await p.screenshot({ path: `capturas/${tema}-11-aviso.png` });
  await p.close();
}
// Modo nativo simulado (la app pone un puente MallasApp): la página como motor debajo de la Malla nativa
{
  const p = await b.newPage({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true });
  await p.addInitScript(() => {
    localStorage.setItem('mallas_programa', 'quimica'); localStorage.setItem('theme_iq', 'dark'); localStorage.setItem('malla_iq_novedades_visto', '5.0');
    window.__log = [];
    window.MallasApp = { estado: s => { const o = JSON.parse(s); __log.push('estado tab=' + o.tab + ' kpi=' + (o.kpis[0] || {}).v + ' total=' + o.total); },
      capa: x => __log.push('capa ' + x), tab: t => __log.push('tab ' + t), menu() {}, foco: id => __log.push('foco ' + id), ajustes() {}, aviso: a => __log.push('aviso ' + a),
      version: () => '0.0', vibrate() {} };
  });
  p.on('pageerror', e => errores.push('nativo: ' + e.message));
  await p.goto(base); await p.waitForTimeout(1600);
  await p.evaluate(() => mallasNativo.modo(true)); await p.waitForTimeout(400);
  await p.screenshot({ path: 'capturas/nativo-1-motor.png' });
  await p.evaluate(() => { mallasNativo.modo(false); mallasNativo.ir('calc'); }); await p.waitForTimeout(1200);
  await p.screenshot({ path: 'capturas/nativo-2-promedio.png' });
  const info = await p.evaluate(() => { const v = document.getElementById('calc-view'), cs = getComputedStyle(v);
    return ['html: ' + document.documentElement.className, 'calc: ' + v.className + ' display=' + cs.display + ' vis=' + cs.visibility + ' op=' + cs.opacity + ' h=' + v.getBoundingClientRect().height,
      'hijos: ' + v.children.length + ' texto=' + v.textContent.trim().slice(0, 80), ...__log].join('\n'); });
  (await import('fs')).writeFileSync('capturas/nativo-log.txt', info + '\n');
  await p.close();
}
await b.close();
console.log('Errores de la página:', errores.length ? errores.join('\n') : 'ninguno');
if (errores.length) process.exit(1);
