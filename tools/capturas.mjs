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
  await p.evaluate(t => { localStorage.setItem('mallas_programa', 'quimica'); localStorage.setItem('theme_iq', t); localStorage.setItem('malla_iq_novedades_visto', '5.0'); }, tema);
  await p.goto(base); await p.waitForTimeout(1800);
  await p.evaluate(() => mallasInsets(36, 24, 0, 0)); // como un teléfono con barra de estado y de gestos
  const tabs = ['malla', 'calc', 'agrupaciones', 'libre', 'horario', 'info'];
  for (let i = 0; i < tabs.length; i++) {
    await p.evaluate(t => switchTab(t), tabs[i]); await p.waitForTimeout(900);
    await p.screenshot({ path: `capturas/${tema}-${i + 1}-${tabs[i]}.png` });
  }
  await p.evaluate(() => { switchTab('malla'); scrollTo(0, 520); }); await p.waitForTimeout(700);
  await p.screenshot({ path: `capturas/${tema}-12-malla-abajo.png` });
  await p.evaluate(() => scrollTo(0, 0)); await p.waitForTimeout(400);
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
await b.close();
console.log('Errores de la página:', errores.length ? errores.join('\n') : 'ninguno');
if (errores.length) process.exit(1);
