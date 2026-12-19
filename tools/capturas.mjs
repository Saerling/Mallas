// Capturas del contenido de la app en Chrome a tamaño de teléfono (para revisar el diseño en CI).
import { chromium } from 'playwright';
const base = 'http://127.0.0.1:8123/index.html';
const b = await chromium.launch();
const errores = [];
for (const tema of ['dark', 'light']) {
  const p = await b.newPage({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true });
  p.on('pageerror', e => errores.push(tema + ': ' + e.message));
  await p.goto(base);
  await p.screenshot({ path: `capturas/${tema}-0-portada.png` });
  await p.evaluate(t => { localStorage.setItem('mallas_programa', 'quimica'); localStorage.setItem('theme_iq', t); }, tema);
  await p.goto(base); await p.waitForTimeout(1800);
  const tabs = ['malla', 'calc', 'agrupaciones', 'libre', 'horario', 'info'];
  for (let i = 0; i < tabs.length; i++) {
    await p.evaluate(t => switchTab(t), tabs[i]); await p.waitForTimeout(900);
    await p.screenshot({ path: `capturas/${tema}-${i + 1}-${tabs[i]}.png` });
  }
  await p.evaluate(() => switchTab('malla')); await p.waitForTimeout(500);
  await p.click('.materia'); await p.waitForTimeout(700);
  await p.screenshot({ path: `capturas/${tema}-7-materia.png` });
  await p.evaluate(() => mallasBack()); await p.click('#app-gear'); await p.waitForTimeout(500);
  await p.screenshot({ path: `capturas/${tema}-8-ajustes.png` });
  await p.close();
}
await b.close();
console.log('Errores de la página:', errores.length ? errores.join('\n') : 'ninguno');
