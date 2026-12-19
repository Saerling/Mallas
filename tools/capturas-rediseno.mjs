// Capturas de los prototipos de rediseño (rediseno/) a tamaño de teléfono, en claro y oscuro.
import { chromium } from 'playwright';
const b = await chromium.launch(), errores = [], W = ms => new Promise(r => setTimeout(r, ms));
for (const o of ['d', 'a', 'b', 'c']) {
  for (const tema of ['light', 'dark']) {
    const p = await b.newPage({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true, colorScheme: tema });
    p.on('pageerror', e => errores.push(`${o}/${tema}: ${e.message}`));
    const url = `http://127.0.0.1:8124/${o}.html`;
    await p.goto(url); await W(900);
    if (tema === 'light') await p.screenshot({ path: `capturas/${o}-00-portada.png` });
    await p.evaluate(t => {
      const S = C.S; S.prog = 'quimica'; S.theme = t; S.ap = {}; S.rep = {};
      C.all().forEach(m => { if (m.sem <= 3) S.ap[m.id] = 1; }); const l4 = C.all().filter(m => m.sem === 4); if (l4[0]) S.ap[l4[0].id] = 1; if (l4[1]) S.rep[l4[1].id] = 1;
      S.hor = { plan: 'A', A: [], B: [], C: [] }; C.save();
      const ms = C.all().filter(m => m.sem === 4 && m.cod);
      ms.slice(0, 3).forEach((m, i) => C.horAdd(m.cod, m.n, m.c, C.grupos(m.cod, m.n)[0]));
    }, tema);
    await p.evaluate(() => UI.render()); await W(1200);
    const shot = async n => { await W(650); await p.screenshot({ path: `capturas/${o}-${tema}-${n}.png` }); };
    await shot('01-malla');
    await p.evaluate(() => scrollTo(0, 900)); await shot('02-malla-abajo');
    await p.evaluate(() => scrollTo(0, 0));
    await p.evaluate(() => document.querySelector('.mat.e-dis .mat-dots, .mat .mat-dots').click()); await shot('03-detalle');
    await p.evaluate(() => UI.close()); await W(300);
    for (const [i, t] of [['04', 'promedio'], ['05', 'programa'], ['06', 'libre'], ['07', 'horario'], ['08', 'info']]) { await p.evaluate(t => UI.go(t), t); await shot(`${i}-${t}`); }
    await p.evaluate(() => scrollTo(0, 700)); await shot('09-info-abajo');
    await p.evaluate(() => { scrollTo(0, 0); document.querySelector('[data-act=ajustes]').click(); }); await shot('10-ajustes');
    await p.evaluate(() => { UI.close(); document.querySelector('[data-act=ajustes]').click(); document.querySelector('[data-k=upd]').click(); }); await W(1500); await shot('11-actualizacion');
    await p.evaluate(() => { document.querySelectorAll('.sheet-wrap').forEach(() => UI.close()); UI.go('malla'); }); await W(400);
    await p.evaluate(() => document.querySelector('[data-act=reset]').click()); await shot('12-dialogo');
    await p.close();
  }
}
await b.close();
console.log('Errores de la página:', errores.length ? errores.join('\n') : 'ninguno');
if (errores.length) process.exit(1);
