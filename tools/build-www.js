// Arma app/src/main/assets/www/index.html a partir de la malla interactiva del lab.
// Uso: node tools/build-www.js <ruta al index.html del lab>
// Cambios: sin analítica, fuentes locales, categoría en cada materia (para el color) y la capa de la app.
const fs = require('fs'), path = require('path');
const src = process.argv[2];
if (!src) { console.error('Falta la ruta al index.html del lab'); process.exit(1); }
let h = fs.readFileSync(src, 'utf8');
const out = path.join(__dirname, '..', 'app/src/main/assets/www/index.html');
function rep(from, to, label) {
  const n = h.split(from).length - 1;
  if (n !== 1) { console.error(`Esperaba 1 coincidencia para «${label}» y hay ${n}`); process.exit(1); }
  h = h.replace(from, to);
}
// 1. Sin Google Tag Manager (la app no manda analítica). gtag queda como función vacía de dataLayer.
h = h.replace(/\s*<script async src="https:\/\/www\.googletagmanager\.com\/gtm\.js[^"]*"><\/script>/, '');
if (h.includes('googletagmanager.com/gtm.js')) { console.error('No pude quitar la analítica'); process.exit(1); }
// 2. Fuentes empaquetadas en vez de Google Fonts.
h = h.replace(/<link href="https:\/\/fonts\.googleapis\.com\/[^"]*" rel="stylesheet">/, '<link href="fonts.css" rel="stylesheet">');
if (h.includes('fonts.googleapis.com/css')) { console.error('No pude quitar Google Fonts'); process.exit(1); }
// 3. Cada materia lleva su componente para pintarla con su color.
rep('card.className = `materia ${sClass}`;', 'card.className = `materia ${sClass}`; card.dataset.k = m.cat || \'\';', 'categoría de la materia');
// 4. Marca de app (antes del primer pintado) y la capa de la app.
rep('<meta charset="UTF-8">', '<meta charset="UTF-8">\n    <script>document.documentElement.setAttribute("data-app", "1"); if (window.MallasApp) document.documentElement.classList.add("con-nativo")</script>\n    <script src="migrar.js"></script>', 'meta charset');
// 5. Textos legales: con un anuncio opcional ya no se dice «sin ánimo de lucro» (Ley 1480, publicidad engañosa).
h = h.split('<strong>sin ánimo de lucro</strong> y con el único fin de ayudar').join('<strong>gratis e independiente</strong> y con el fin de ayudar')
  .split('Sin ánimo de lucro, solo para ayudar.').join('Gratis e independiente, solo para ayudar.')
  .split('sin ánimo de lucro.').join('gratis e independiente.');
if (h.includes('ánimo de lucro')) { console.error('Quedó un «sin ánimo de lucro» sin cambiar'); process.exit(1); }
// 6. gtag sin efecto (la app no manda analítica): no acumula eventos en memoria.
rep('function gtag(){dataLayer.push(arguments);}', 'function gtag(){}', 'gtag vacío');
// 7. Paleta de búsqueda de la app: sin Personalizar (ahora es Apariencia nativa), sin pomodoro y sin «Comparar planes»
//    (la comparación está en el Horario nativo). Modo día/noche pasa por la app (respeta el modo Automático).
rep("{ ic: '🎨', t: 'Personalizar la página', run: () => fxOpen() },", '', 'paleta: personalizar');
rep("{ ic: '🍅', t: S.pomo ? 'Ocultar pomodoro' : 'Mostrar pomodoro', run: () => { S.pomo = !S.pomo; save(); applyFlags(); } },", '', 'paleta: pomodoro');
{ const re = /\n[ \t]*\{ ic: '⚖️', t: 'Comparar planes de horario'[^\n]*/; if (!re.test(h)) { console.error('No encontré «Comparar planes» en la paleta'); process.exit(1); } h = h.replace(re, ''); }
rep("run: () => window.toggleTheme && toggleTheme({ clientX: innerWidth - 40, clientY: 30 }) }",
  "run: () => (window.MallasApp && window.mallasNativo) ? mallasNativo.ajuste('tema') : (window.toggleTheme && toggleTheme({ clientX: innerWidth - 40, clientY: 30 })) }", 'paleta: modo');
// 8. Con la Malla nativa encima, los adornos de los indicadores de la página no se calculan.
rep('const r = prevKpi.apply(this, arguments); try { fxKpis(); } catch (e) { } return r;',
  "const r = prevKpi.apply(this, arguments); if (!document.documentElement.classList.contains('nativo')) try { fxKpis(); } catch (e) { } return r;", 'kpis en nativo');
// 9. Libre: mientras carga, en la app solo cambian los segundos (antes se rehacía todo cada medio segundo).
rep('const paint = () => { if (seq === libreSeq) libreStatus(',
  "const paint = () => { const _sg = document.querySelector('#libre-status .lib-seg'); if (seq === libreSeq && _sg && document.documentElement.classList.contains('con-nativo')) { _sg.textContent = Math.floor((Date.now() - t0) / 1000) + 's'; return; } if (seq === libreSeq) libreStatus(", 'libre: reloj');
rep('${Math.floor((Date.now() - t0) / 1000)}s</span>', '<span class="lib-seg">${Math.floor((Date.now() - t0) / 1000)}s</span></span>', 'libre: segundos');
// 10. Los orbes de carga no se animan si la Malla nativa está encima y no hay una ventana abierta que los muestre.
rep('function tick() { raf = 0; if (document.hidden || !vivos.size) return;',
  "function tick() { raf = 0; if (document.hidden || !vivos.size) return; if (document.documentElement.classList.contains('nativo') && !document.querySelector('.modal-overlay.active thinking-orb, #app-hoja.on thinking-orb')) { setTimeout(arrancar, 500); return; }", 'orbes en nativo');
// 11. Apariencia nativa: la app elige el color de la página (y de la Malla) con las paletas del lab.
rep("window.fxClose = function () { modal().classList.remove('active'); };",
  "window.fxClose = function () { modal().classList.remove('active'); };\n    window.fxColor = function (n) { const p = PRESETS.find(x => x[0] === n); S.preset = p ? n : 'Blanco y negro'; S.p1 = p ? p[1] : PRESETS[0][1]; S.p2 = p ? p[2] : PRESETS[0][2]; S.acc = p ? p[3] : PRESETS[0][3]; apply(); return S.preset; };\n    window.fxColorActual = function () { return S.preset || 'Blanco y negro'; };", 'color desde la app');
// Al final del body para que gane a los estilos del lab que también viven en el body.
const bodyEnd = h.lastIndexOf('</body>');
h = h.slice(0, bodyEnd) + '<link rel="stylesheet" href="anden.css">\n<script src="app.js"></script>\n' + h.slice(bodyEnd);
fs.writeFileSync(out, h);
console.log('Listo:', path.relative(process.cwd(), out), (h.length / 1024).toFixed(0) + ' KB');
