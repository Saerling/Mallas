// Arma app/src/main/assets/www/index.html a partir de la malla interactiva del lab.
// Uso: ESBUILD=<carpeta de esbuild> node tools/build-www.js <lab>/fuente/index.html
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
h = h.replace(/\s*<script>addEventListener\('load'[^\n]*googletagmanager\.com\/gtm\.js[^\n]*<\/script>/, '');
if (h.includes('googletagmanager.com/gtm.js')) { console.error('No pude quitar la analítica'); process.exit(1); }
// 2. Las mismas letras de la parte nativa en vez de las de la web.
{ const re = /\n[ \t]*if \(S\.font === 'inter'[^\n]*/; if (!re.test(h)) { console.error('No encontré la carga de Inter'); process.exit(1); } h = h.replace(re, ''); }
h = h.replace(/<link rel="preload" href="fuentes\/[^>]*>\s*/g, '').replace(/<style id="letras">[\s\S]*?<\/style>/, '<link href="fonts.css" rel="stylesheet">');
if (h.includes('fuentes/')) { console.error('Quedaron las letras de la web'); process.exit(1); }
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
// 10. La capa «Andén» y la portada de la web no van en la app (trae las suyas). Los íconos sí: reemplazan los emojis en las ventanas.
function quitar(desde, hasta, label) { const a = h.indexOf(desde), b = h.indexOf(hasta, a); if (a < 0 || b < 0) { console.error('No encontré ' + label); process.exit(1); } const x = h.slice(a, b + hasta.length); h = h.slice(0, a) + h.slice(b + hasta.length); return x; }
quitar('<style id="anden-web">', "getElementById('anden-web').remove();</script>", 'la capa Andén');
quitar('<div id="ad-portada"', '</script>', 'la portada');
const capa = quitar('<script id="anden-web-js">', '</script>', 'el código de la capa');
const tramo = (a, b) => { const i = capa.indexOf(a), j = capa.indexOf(b, i); if (i < 0 || j < 0) { console.error('No encontré los íconos'); process.exit(1); } return capa.slice(i, j); };
const iconos = '(function () {\n' + tramo('  var IC = {', '  // El signo de Mallas') + tramo('  // Emojis de la interfaz', '  new MutationObserver(') + '  window.mallasIconos = iconos;\n})();\n';
// 11. Apariencia nativa: la app elige el color de la página (y de la Malla) con las paletas del lab.
rep("window.fxClose = function () { modal().classList.remove('active'); };",
  "window.fxClose = function () { modal().classList.remove('active'); };\n    window.fxColor = function (n) { const p = PRESETS.find(x => x[0] === n); S.preset = p ? n : 'Luz verde'; S.p1 = p ? p[1] : PRESETS[0][1]; S.p2 = p ? p[2] : PRESETS[0][2]; S.acc = p ? p[3] : PRESETS[0][3]; apply(); return S.preset; };\n    window.fxColorActual = function () { return S.preset || 'Blanco y negro'; };", 'color desde la app');
// 12. Sin espacios ni comentarios de más: se lee y se interpreta más rápido (esbuild; si no está instalado, queda igual).
let es = null; try { es = require(process.env.ESBUILD || 'esbuild'); } catch (e) { console.warn('Sin esbuild: no se comprime'); }
const js = c => es ? es.transformSync(c, { loader: 'js', minify: true, charset: 'utf8', legalComments: 'inline' }).code.trim() : c;
const css = c => es ? es.transformSync(c, { loader: 'css', minify: true, charset: 'utf8' }).code.trim() : c;
h = h.split(/(<!--[\s\S]*?-->|<script[^>]*>[\s\S]*?<\/script>|<style[^>]*>[\s\S]*?<\/style>)/).map(x => {
  if (x.startsWith('<!--')) return '';
  const m = x.match(/^<(script|style)([^>]*)>([\s\S]*)<\/\1>$/);
  if (m) return !m[3].trim() || /\b(src|type)=/.test(m[2]) ? x : `<${m[1]}${m[2]}>${(m[1] === 'script' ? js : css)(m[3])}</${m[1]}>`;
  return x.replace(/^[ \t]+/gm, '').replace(/\n{2,}/g, '\n');
}).join('');
// Al final del body para que gane a los estilos del lab que también viven en el body.
const bodyEnd = h.lastIndexOf('</body>');
h = h.slice(0, bodyEnd) + '<link rel="stylesheet" href="anden.min.css">\n<script src="app.min.js"></script>\n' + h.slice(bodyEnd);
fs.writeFileSync(out, h);
const www = path.dirname(out), fuente = path.join(__dirname, '..', 'web'), leer = n => fs.readFileSync(path.join(fuente, n), 'utf8');
fs.writeFileSync(path.join(www, 'app.min.js'), js(iconos + leer('app.js'))); fs.writeFileSync(path.join(www, 'anden.min.css'), css(leer('anden.css'))); fs.writeFileSync(path.join(www, 'migrar.js'), js(leer('migrar.js')));
console.log('Listo:', path.relative(process.cwd(), out), (h.length / 1024).toFixed(0) + ' KB');
