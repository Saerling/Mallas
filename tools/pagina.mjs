import { chromium } from 'playwright';
const b = await chromium.launch({ channel: 'chrome' }), log = (...a) => console.log(...a);
for (const [n, w, h] of [['pc', 1280, 860], ['cel', 390, 844], ['angosto', 320, 640]]) {
  const p = await b.newPage({ viewport: { width: w, height: h }, deviceScaleFactor: 1 });
  p.on('pageerror', e => log(n, 'ERROR', e.message)); p.on('response', r => r.status() >= 400 && log(n, r.status(), r.url()));
  await p.goto('http://127.0.0.1:8123/index.html'); await p.waitForTimeout(1500);
  await p.screenshot({ path: `fotos/${n}-arriba.png` });
  const H = await p.evaluate(() => document.documentElement.scrollHeight);
  for (let y = 0; y < H; y += 700) { await p.evaluate(v => scrollTo(0, v), y); await p.waitForTimeout(120); }
  await p.evaluate(() => scrollTo(0, 0));
  log(n, 'alto', H, 'desborde', await p.evaluate(() => document.documentElement.scrollWidth - innerWidth), 'fuera', await p.evaluate(() => [...document.querySelectorAll('main *')].filter(e => !e.closest('.cs') && !e.closest('.ph') && e.getBoundingClientRect().right > innerWidth + 1).slice(0, 5).map(e => e.tagName + ' ' + e.textContent.slice(0, 30))));
  log(n, 'imágenes sin cargar', await p.evaluate(() => [...document.images].filter(i => !i.complete || !i.naturalWidth).length), 'botones bajos', await p.evaluate(() => [...document.querySelectorAll('button')].filter(e => !e.closest('.ph') && e.offsetHeight < 44).length));
  if (n !== 'angosto') await p.screenshot({ path: `fotos/${n}-todo.png`, fullPage: true });
  const ver = async t => { await p.waitForTimeout(450); const e = await p.evaluate(() => ['fv', 'fm', 'fs'].map(i => document.querySelector(`#${i} [aria-pressed=true]`)?.textContent).join(' / ') + ' | ' + document.querySelectorAll('#ph img').length + ' img, foco en ' + (document.activeElement.getAttribute('aria-label') || document.activeElement.tagName)); log(n, t, '→', e); };
  if (n === 'pc') {
    await p.screenshot({ path: 'fotos/pc-video.png' });
    await ver('inicio');
    for (const l of ['Entrar a la malla', 'Promedio', 'Programa', 'Libre', 'Horario', 'Info', 'Buscar', 'Volver', 'Ajustes', 'Volver', 'Malla']) { await p.click(`#ph [aria-label="${l}"]`); await ver('toque ' + l); }
    for (const [i, l] of [['fv', 'De día, luz clara'], ['fm', 'Noche'], ['fv', 'Como hoy'], ['fs', 'Una clase']]) { await p.click(`#${i} button:text-is("${l}")`); await ver('botón ' + l); }
    await p.locator('#ph').screenshot({ path: 'fotos/telefono.png' });
    await p.click('#gv button:nth-child(2)'); await p.click('#gm button:nth-child(2)'); await p.click('#cv button:nth-child(3)'); await p.click('#ev button:nth-child(2)'); await p.waitForTimeout(500);
    for (const s of ['#all', '#cc', '#est']) await p.locator(s).screenshot({ path: `fotos/pc-${s.slice(1)}.png` });
    log('video', await p.evaluate(() => [...document.querySelectorAll('video')].map(v => v.paused + ' ' + v.duration.toFixed(1)))); await p.click('#play'); log('video tras pausar', await p.evaluate(() => [...document.querySelectorAll('video')].map(v => v.paused)), await p.textContent('#play'));
  }
  await p.close();
}
await b.close();
