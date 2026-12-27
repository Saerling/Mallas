/* Probar cada forma en el celular en vivo, marcar cuál y mandarla. Lo escogido se guarda en este navegador y con la página. */
'use strict';
{
const OPS = {
  carrera: { t: 'Cambiar de carrera', hoy: 'Como hoy: se abre una pantalla aparte y la malla salta a la nueva.', l: [
    ['Hoja', 'Sube una hoja con las nueve carreras. La que tocas se llena de luz, la malla vieja sale por un lado y la nueva entra por el otro.', 'Ves las nueve de una vez, y es la misma hoja de Cupos y Conexiones.'],
    ['Baraja', 'Tu malla se encoge y queda como una carta entre las otras. Deslizas, y la que escoges crece hasta llenar la pantalla.', 'Es la más viva, pero para llegar a la última carrera hay que deslizar varias.'],
    ['Índice', 'El nombre de tu carrera se abre en una lista grande. La que tocas sube a su sitio y la malla nueva baja al suyo.', 'Es la más sobria: solo letras sobre la luz.']] },
  lupa: { t: 'Buscar', hoy: 'Como hoy: la ventana crece desde la lupa y queda arriba.', l: [
    ['Se estira', 'La lupa se alarga hasta volverse el campo, en su mismo sitio, y los resultados crecen hacia arriba.', 'Todo queda cerca del pulgar y nunca pierdes de vista el botón.'],
    ['Hoja', 'Sube una hoja y la lupa viaja del botón al campo.', 'Se siente igual que Cupos, y se baja con el dedo.'],
    ['Luz', 'Una onda de luz sale de la lupa y abre una pantalla entera para buscar.', 'Es la más vistosa y la que más tapa la app.']] } };
const REC = { carrera: 1, lupa: 1 }, K = 'mallas-eleccion-v1', lee = () => { try { return JSON.parse(localStorage.getItem(K)) || {}; } catch (e) { return {}; } };
let el = lee(), alAbrir = el.t || 0, tema = 'carrera', cual = el.carrera ?? 1, fallo = false, db = null, room = null, fotos = {}, turno = 0; const tocado = {};
const espera2 = ms => new Promise(r => setTimeout(r, ms)), nombre = t => el[t] === 0 ? 'Como hoy' : el[t] ? OPS[t].l[el[t] - 1][0] : '';
const nodo = (t, p, ...h) => { const e = Object.assign(document.createElement(t), p || {}); e.append(...h.filter(x => x != null)); return e; };

function pinta() {
  $('tema').querySelectorAll('button').forEach(b => { b.setAttribute('aria-selected', b.dataset.t === tema); b.classList.toggle('es', el[b.dataset.t] != null); });
  $('cual').replaceChildren(...['Hoy', ...OPS[tema].l.map(x => x[0])].map((n, i) => { const b = nodo('button', { textContent: n, onclick: () => pon(tema, i, true) }); b.setAttribute('aria-pressed', i === cual); b.classList.toggle('es', el[tema] === i); return b; }));
  $('escoge').textContent = el[tema] === cual ? 'Escogida' : cual ? 'Escoger esta' : 'Dejar la de hoy'; $('escoge').setAttribute('aria-pressed', el[tema] === cual);
  for (const t in OPS) document.querySelectorAll(`#o-${t} .op`).forEach((b, i) => b.setAttribute('aria-pressed', el[t] === i + 1));
  const f = Object.keys(OPS).filter(t => el[t] == null);
  $('llevas').replaceChildren(...Object.keys(OPS).flatMap((t, i) => [i ? '. ' : '', OPS[t].t + ': ', nodo('b', { textContent: el[t] == null ? 'sin escoger' : nombre(t) })]), '.');
  $('copia').disabled = f.length === 2; botones();
}
function guarda() { el.t = Date.now(); el.nota = $('nota-t').value; try { localStorage.setItem(K, JSON.stringify(el)); } catch (e) {} if (db) db.doc('eleccion/ultima').set(JSON.parse(JSON.stringify(el))).catch(() => {}); }
/** ¿El ejemplo ya no está en Química sola? */
const movida = () => vivo.valor('PROG.id+(PROG.doble?"+":"")') !== 'quimica';
/** Deja puesta una forma en el celular y, si se pide, la muestra andando. */
async function pon(t, i, corre) {
  const yo = ++turno; tema = t; cual = i; $('esto').textContent = ''; pinta();
  if (fallo) { $('foto').src = fotos[`${t}-${i}`] || ''; return; } if (!vivo.listo || !vivo.puesto) return;
  if (vivo.app.appPantalla() !== 'Malla' || movida()) { await vivo.abrir('demo'); vivo.app.appHacer('cerrar', ''); await espera2(500); }
  if (yo !== turno) return; vivo.app.appOpcion(t === 'carrera' ? i : el.carrera || 0, t === 'lupa' ? i : el.lupa || 0); if (corre) { await espera2(420); if (yo !== turno) return; if (movida()) return pon(t, i, corre); muestra(yo); }
}
async function muestra(yo) {
  if (cual === 0) vivo.js(tema === 'carrera' ? 'openProgramas()' : 'mallasNativo.buscar()'); else { vivo.app.appProbar(tema); }
  $('esto').textContent = tema === 'carrera' ? cual === 2 ? 'Desliza hasta otra carrera y entra.' : 'Toca otra carrera para ver el cambio completo.' : 'Escribe algo, o ciérrala para verla volver.';
}
$('ver').onclick = () => fallo ? 0 : pon(tema, cual, true);
$('escoge').onclick = () => { tocado[tema] = 1; el[tema] = el[tema] === cual ? undefined : cual; guarda(); pinta(); };
$('tema').onclick = e => { const b = e.target.closest('button'); if (b) pon(b.dataset.t, el[b.dataset.t] ?? 1, true); };
for (const t in OPS) document.querySelector(`#o-${t} .ops`).append(...OPS[t].l.map(([n, a, b], i) => { const x = nodo('button', { className: 'op', type: 'button', onclick: () => { tocado[t] = 1; el[t] = el[t] === i + 1 ? undefined : i + 1; guarda(); if (matchMedia('(min-width:761px)').matches) pon(t, i + 1, true); else pinta(); } }, nodo('div', {}, nodo('h3', {}, n, REC[t] === i + 1 ? nodo('small', { textContent: 'La que yo pondría' }) : null), nodo('p', { textContent: a }), nodo('p', { textContent: b })), nodo('div', { className: 'tira' })); x.dataset.o = `${t}-${i + 1}`; return x; }));
$('nota-t').value = el.nota || ''; $('nota-t').addEventListener('input', () => { tocado.nota = 1; guarda(); });

/* ---------- Mandar ---------- */
const limpio = s => String(s).replace(/[\u0000-\u0008\u000b-\u001f\u007f-\u009f\u00ad\u200b\u200c\u200e\u200f\u2028-\u202e\u2060-\u206f\ufeff]/g, '').slice(0, 1500);
const texto = () => `Escogí para Mallas:\n1. Cambiar de carrera: ${nombre('carrera') || 'sin escoger'}\n2. Buscar: ${nombre('lupa') || 'sin escoger'}${$('nota-t').value.trim() ? '\nLe cambiaría: ' + limpio($('nota-t').value.trim()) : ''}`;
const dice = t => { $('nota').textContent = t; };
async function botones() { let c = 'off'; try { c = room ? await room.canSendToClaudeSession() : 'off'; } catch (e) {} vivo.puede = c; $('manda').hidden = !((el.carrera != null || el.lupa != null) && (c === 'available' || c === 'available_if_opened')); }
$('manda').onclick = () => {
  if (!room) return; const directo = vivo.puede === 'available' && 'userActivation' in MessageEvent.prototype; let p; dice('');
  try { p = room.sendToClaudeSession({ label: 'Lo que escogí para Mallas', tipo: 'eleccion-mallas', carrera: el.carrera ?? null, lupa: el.lupa ?? null, texto: texto() }, { deliver: directo ? 'send' : 'stage', attachPresence: false }); } catch (e) { p = Promise.reject(e); }
  p.then(() => dice(directo ? 'Mira el canal: ahí debe quedar.' : 'Quedó lista en tu conversación con Claude. Falta que tú la envíes ahí.'), () => dice('Puede que no haya llegado. Usa «Copiar» y pégala en el canal.')); guarda();
};
$('copia').onclick = () => { const t = texto(); (navigator.clipboard ? navigator.clipboard.writeText(t) : Promise.reject()).then(() => dice('Copiada. Pégala en el canal de Mallas.'), () => { $('plano').hidden = false; $('plano').value = t; $('plano').focus(); $('plano').select(); dice('Copia el texto de abajo y pégalo en el canal de Mallas.'); }); };
if (window.claude && claude.use) {
  claude.use('room').then(r => { room = r; botones(); }).catch(() => {});
  claude.use('db').then(async d => { if (!d) return; db = d; const v = await d.doc('eleccion/ultima').get(); if (v.exists && (v.data().t || 0) > alAbrir) { const g = v.data(); for (const t in OPS) if (!tocado[t]) el[t] = g[t] ?? undefined; if (!tocado.nota) $('nota-t').value = el.nota = g.nota || ''; pinta(); } }).catch(() => {});
}
addEventListener('focus', botones);

/* ---------- La página ---------- */
function medida() { const h = $('hueco'), H = Math.max(700, Math.min(832, h.clientHeight / Math.min(1, h.clientWidth / 384))); $('tel').style.height = H + 'px'; const e = Math.min(1, (h.clientHeight - 22) / H, (h.clientWidth - 22) / 384); document.documentElement.style.setProperty('--e', e); $('tel').style.margin = `${(e - 1) * H / 2}px ${(e - 1) * 192}px`; }
new ResizeObserver(medida).observe($('hueco')); medida();
setInterval(() => { const d = new Date(); $('hora').textContent = (d.getHours() % 12 || 12) + ':' + String(d.getMinutes()).padStart(2, '0'); }, 1000);
document.addEventListener('app-lista', async () => { await espera2(500); vivo.app.appHacer('cerrar', ''); vivo.puesto = true; await espera2(900); $('carga').classList.add('fuera'); setTimeout(() => $('carga').hidden = true, 450); pon(tema, cual, false); $('esto').textContent = tema === 'carrera' ? 'Toca «Verla» o el nombre de tu carrera, arriba.' : 'Toca «Verla» o la lupa.'; });
document.addEventListener('app-fallo', () => { fallo = true; $('lienzo').hidden = marco.hidden = $('barra').hidden = true; $('foto').hidden = false; $('ver').hidden = true; $('foto').src = fotos['carrera-1'] || ''; document.querySelector('#hoja header p').textContent = 'Este navegador no pudo correr la app, así que aquí van capturas de cada forma. En Chrome al día se mueven.'; });
fetch('muestras.json').then(r => r.json()).then(m => { fotos = m.foto; for (const k in m.tira) { const d = document.querySelector(`[data-o="${k}"] .tira`); if (d) d.append(...m.tira[k].map(s => nodo('img', { src: s, alt: '' }))); }
  $('ver-n').textContent = m.version; $('pares').append(...m.pares.map(([t, p, a, b]) => nodo('article', {}, nodo('h3', { textContent: t }), nodo('p', { textContent: p }), nodo('div', {}, nodo('img', { src: a, alt: 'Antes: ' + t }), nodo('img', { src: b, alt: 'Ahora: ' + t }))))); if (fallo) $('foto').src = fotos[`${tema}-${cual}`] || ''; }).catch(e => console.warn('muestras', e));
pinta(); window.ESCOGER = { pon, el: () => el, texto };
}
