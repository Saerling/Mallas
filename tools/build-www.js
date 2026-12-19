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
h = h.split('<strong>sin ánimo de lucro</strong> y con el único fin de ayudar').join('<strong>gratis e independiente</strong>; un anuncio opcional ayuda a pagar los servidores')
  .split('Sin ánimo de lucro, solo para ayudar.').join('Gratis e independiente, solo para ayudar.')
  .split('sin ánimo de lucro.').join('gratis e independiente.');
if (h.includes('ánimo de lucro')) { console.error('Quedó un «sin ánimo de lucro» sin cambiar'); process.exit(1); }
// Al final del body para que gane a los estilos del lab que también viven en el body.
const bodyEnd = h.lastIndexOf('</body>');
h = h.slice(0, bodyEnd) + '<link rel="stylesheet" href="anden.css">\n<script src="app.js"></script>\n' + h.slice(bodyEnd);
fs.writeFileSync(out, h);
console.log('Listo:', path.relative(process.cwd(), out), (h.length / 1024).toFixed(0) + ' KB');
