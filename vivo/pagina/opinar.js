/* Señalar una pieza, escribir qué no cuadra, guardar, editar y mandar. Se guarda en este navegador y, si se puede, también con la página. */
'use strict';
{
const K = 'mallas-opiniones-v1', KV = 'mallas-vistas-v1', lee = (k, d) => { try { return JSON.parse(localStorage.getItem(k)) || d; } catch (e) { return d; } }, pon = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch (e) {} };
let ops = lee(K, []), vistas = lee(KV, {}), actual = 'portada', sel = null, editando = null, on = false, db = null, yo = '', room = null, color = 'Luz verde', noche = true, fallo = false;
const TODAS = G.flatMap(g => g[1]), nombreDe = k => (TODAS.find(x => x[0] === k) || [])[1] || '', vivas = () => ops.filter(o => !o.borrada).sort((a, b) => a.t0 - b.t0);
const el = (t, p, ...h) => { const e = Object.assign(document.createElement(t), p || {}); e.append(...h.filter(x => x != null)); return e; };

/* ---------- Dónde estás ---------- */
const ventana = () => { const d = marco.contentDocument; if (!d) return ''; if (d.querySelector('#app-hoja.on')) return 'Aviso de la app'; if (d.querySelector('#fx-cmd.on')) return 'Buscar';  const m = [...d.querySelectorAll('.modal-overlay.active')].pop(); return m ? VENTANAS[m.id] || 'Ventana' : 'Ventana'; };
const elige = () => { const d = marco.contentDocument; return d && d.documentElement && d.documentElement.matches('.landing.ld-desde-app'); };
const donde = () => { if (fallo) return nombreDe(actual); if (!vivo.app) return ''; const p = vivo.app.appPantalla(); return !p ? ventana() : elige() && !vivo.app.appNativo() && /^(Malla|Promedio|Programa|Libre|Horario|Info)$/.test(p) ? 'Cambiar de carrera' : p; };
setInterval(() => { if (vivo.listo || fallo) $('donde').textContent = on ? 'Toca lo que no te cuadre. Con Opinar apagado la app vuelve a responder.' : donde(); const d = new Date(); $('hora').textContent = d.getHours() % 12 || 12, $('hora').textContent += ':' + String(d.getMinutes()).padStart(2, '0'); }, 400);

/* ---------- Índice ---------- */
let yendo = Promise.resolve();
const ir = (k, y) => yendo = yendo.then(async () => {
  const p = TODAS.find(x => x[0] === k); if (!p) return; soltar(); actual = k; vistas[k] = 1; pon(KV, vistas); guardaVistas(); indice(); cierra();
  if (fallo) return foto();
  if (vivo.deshacer) { const f = vivo.deshacer; vivo.deshacer = null; f(); }
  if ((vivo.tipo === 'nueva' || vivo.doble) && !/^bienvenida/.test(k)) vivo.doble = false, await vivo.abrir('demo');
  A('cerrar'); J('for(var i=0;i<4;i++)if(!document.querySelector("#app-hoja.on,.modal-overlay.active,#fx-cmd.on,html.landing.ld-desde-app")||!mallasBack())break'); if (vivo.app.appPantalla() === 'Portada') await E(650); await E(260);
  await p[2](); if (y) await E(500);
}).catch(e => console.error('ir', k, e));
window.irA = ir;
function indice() {
  const c = {}; vivas().forEach(o => c[o.k] = (c[o.k] || 0) + 1);
  const caja = $('grupos'), y = caja.scrollTop; caja.replaceChildren(...G.flatMap(([g, l]) => [el('h3', { textContent: g }), ...l.map(([k, n]) => { const b = el('button', { textContent: n, className: vistas[k] ? 'v' : '' }); b.dataset.k = k; if (k === actual) b.setAttribute('aria-current', 'true'); if (c[k]) b.append(el('em', { textContent: c[k] })); return b; })]));
  if (!fallo) caja.append(el('h3', { textContent: 'Colores' }), el('div', { className: 'chips' }, ...[['Noche', true], ['Día', false]].map(([t, v]) => { const b = el('button', { textContent: t }); b.dataset.modo = v ? 'noche' : 'dia'; b.setAttribute('aria-pressed', noche === v); return b; })), el('div', { className: 'chips' }, ...COLORES.map(t => { const b = el('button', { textContent: t }); b.dataset.color = t; b.setAttribute('aria-pressed', color === t); return b; })));
  caja.scrollTop = y; $('vistas').textContent = `${TODAS.filter(x => vistas[x[0]]).length} de ${TODAS.length} vistas`;
}
$('grupos').onclick = e => { const b = e.target.closest('button'); if (!b) return; if (b.dataset.k) return ir(b.dataset.k); soltar();
  if (b.dataset.modo) { noche = b.dataset.modo === 'noche'; vivo.app.appModo(b.dataset.modo); } if (b.dataset.color) { color = b.dataset.color; vivo.app.appColor(color); } indice(); };

/* ---------- Señalar ---------- */
const mira = $('mira'), marca = $('marca');
const punto = e => { const r = $('tel').getBoundingClientRect(), z = r.width / $('tel').offsetWidth; return [(e.clientX - r.left) / z, (e.clientY - r.top) / z]; };
function enMotor(x, y) {
  const d = marco.contentDocument; let n = d && d.elementFromPoint(x, y); if (!n || n === d.documentElement || n === d.body) return null;
  if (n.matches('.modal-overlay,#app-hoja,#fx-cmd')) return null;
  n = n.closest('button,a,input,textarea,select,[role=button],[onclick],h1,h2,h3,h4,p,li,label,small') || n;
  while (n.parentElement && !(n.innerText || n.value || n.placeholder || n.getAttribute('aria-label') || '').trim()) n = n.parentElement;
  const r = n.getBoundingClientRect(), t = (n.getAttribute('aria-label') || n.placeholder || n.innerText || '').replace(/\s+/g, ' ').trim();
  return r.height > 560 ? null : { n: t.slice(0, 80) || 'Parte de la ventana', x: r.left, y: r.top, w: r.width, h: r.height };
}
function pieza(x, y) {
  const aqui = { n: 'Este punto', x: x - 26, y: y - 26, w: 52, h: 52 }; if (fallo) return aqui;
  const barras = marco.classList.contains('velo') || (vivo.huecos || []).some(([a, b, c, d]) => x > a && x < a + c && y > b && y < b + d);
  if (!barras && (marco.style.pointerEvents === 'auto' || !vivo.app.appNativo())) { return enMotor(x, y) || aqui; }
  const s = vivo.app.appPieza(x, y); return s ? JSON.parse(s) : aqui;
}
function pinta(p) { if (!p) { marca.hidden = true; return; } const W = 384, H = $('tel').offsetHeight, x = Math.max(2, p.x - 4), y = Math.max(2, p.y - 4), w = Math.min(W - 2, p.x + p.w + 4) - x, h = Math.min(H - 2, p.y + p.h + 4) - y;
  Object.assign(marca.style, { left: x + 'px', top: y + 'px', width: w + 'px', height: h + 'px' }); marca.className = (sel ? 'fija ' : '') + (y < 60 ? 'abajo ' : '') + (x > W / 2 ? 'der' : ''); marca.firstChild.textContent = p.n; marca.hidden = false; }
mira.onpointermove = e => { if (!sel && e.pointerType === 'mouse') pinta(pieza(...punto(e))); };
mira.onpointerleave = () => { if (!sel) pinta(null); };
mira.onclick = e => { const p = pieza(...punto(e)); if (sel && $('texto').value.trim() && !editando) guarda(); editando = null; sel = p; pinta(p); escribir(); };
function soltar() { sel = null; editando = null; pinta(null); sobre(); }
function modo(v) { on = v; mira.hidden = !v; $('opinar').setAttribute('aria-pressed', v); $('opinar').textContent = v ? 'Seguir usando' : 'Opinar'; if (!v) { if (!$('texto').value.trim()) $('lado').classList.remove('on', 'escribe'); sel = null; pinta(null); sobre(); } }
$('opinar').onclick = () => modo(!on);
function sobre() { const s = $('sobre'); if (editando) { const o = ops.find(x => x.id === editando); s.replaceChildren(o.pieza || 'Toda la pantalla', el('small', { textContent: o.pantalla })); } else s.replaceChildren(sel ? sel.n : 'Toda la pantalla', el('small', { textContent: donde() || 'Portada' })); $('quita').hidden = !sel && !editando; $('quita').textContent = editando ? 'Dejar como estaba' : 'Quitar la marca'; $('guarda').textContent = editando ? 'Guardar el cambio' : 'Guardar'; }
setInterval(() => { if (!sel && !editando && document.activeElement !== $('texto')) sobre(); }, 900);
function escribir() { sobre(); $('lado').classList.add('on', 'escribe'); $('texto').focus({ preventScroll: true }); }
const borrador = lee(K + '-borrador', ''); if (borrador) $('texto').value = borrador;
$('texto').oninput = () => { if (!editando) pon(K + '-borrador', $('texto').value); };
$('texto').onkeydown = e => { if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) { e.preventDefault(); guarda(); } };

/* ---------- Guardar ---------- */
function guarda() {
  const t = $('texto').value.trim(); if (!t) { $('texto').focus(); return; }
  if (editando) { const o = ops.find(x => x.id === editando); Object.assign(o, { texto: t, t: Date.now(), enviada: 0 }); sube(o); }
  else { const o = { id: 'o' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6), k: actual, pantalla: donde() || nombreDe(actual), pieza: sel ? sel.n : '', caja: sel ? [sel.x, sel.y, sel.w, sel.h].map(Math.round) : null, color, modo: noche ? 'Noche' : 'Día', texto: t, t0: Date.now(), t: Date.now(), enviada: 0 }; ops.push(o); sube(o); }
  $('texto').value = ''; pon(K + '-borrador', ''); editando = null; sel = null; pinta(null); $('lado').classList.remove('escribe'); if (matchMedia('(max-width:760px)').matches) $('lado').classList.remove('on'); todo();
}
$('nueva').onsubmit = e => { e.preventDefault(); guarda(); };
$('quita').onclick = () => { if (editando) $('texto').value = lee(K + '-borrador', ''); soltar(); $('lado').classList.remove('escribe'); };
function todo() { pon(K, ops); indice(); sobre(); const l = vivas(); document.querySelectorAll('.n').forEach(n => n.textContent = l.length);
  $('lista').replaceChildren(...(l.length ? l.map(o => { const a = el('article', {}, el('b', { textContent: o.pieza || 'Toda la pantalla' }), el('small', { textContent: `${o.pantalla} · ${o.color}, ${o.modo}${o.enviada ? ' · le diste a mandar' : ''}` }), el('p', { textContent: o.texto }), el('div', { className: 'fila' }, ...[['ver', 'Ver'], ['editar', 'Editar'], ['borrar', 'Borrar']].map(([k, t]) => { const b = el('button', { textContent: t, type: 'button' }); b.dataset.a = k; b.dataset.id = o.id; return b; }))); return a; }) : [el('p', { className: 'vacia', textContent: 'Aquí van quedando. Puedes escribir sobre toda la pantalla, o prender Opinar y tocar una pieza.' })]));
  $('plano').value = plano(); botones(); }
$('lista').onclick = async e => { const b = e.target.closest('button'); if (!b) return; const o = ops.find(x => x.id === b.dataset.id);
  if (b.dataset.a === 'borrar') { if (b.textContent === 'Borrar') { b.textContent = '¿Seguro?'; setTimeout(() => { if (b.isConnected) b.textContent = 'Borrar'; }, 3000); return; } Object.assign(o, { borrada: true, t: Date.now() }); sube(o); if (editando === o.id) { editando = null; $('texto').value = ''; } todo(); return; }
  if (b.dataset.a === 'editar') { editando = o.id; sel = null; pinta(null); $('texto').value = o.texto; escribir(); return; }
  await ir(o.k, 1); if (o.caja) { mira.hidden = false; pinta({ n: o.pieza, x: o.caja[0], y: o.caja[1], w: o.caja[2], h: o.caja[3] }); setTimeout(() => { if (!sel) pinta(null); mira.hidden = !on; }, 2600); } };

/* ---------- Mandar ---------- */
const limpio = s => String(s).replace(/[\u0000-\u0008\u000b-\u001f\u007f-\u009f\u00ad\u200b-\u200f\u2028-\u202e\u2060-\u206f\ufeff]/g, ''), plano = () => { const l = vivas(); return `Mis opiniones de la app Mallas 0.1.125 (${l.length})\n\n` + l.map((o, i) => `${i + 1}. ${o.pantalla}${o.pieza ? ' > ' + o.pieza : ' > toda la pantalla'} (${o.color}, ${o.modo})\n${o.texto}`).join('\n\n'); };
const dice = t => { $('nota').textContent = t; };
async function botones() { let c = 'off'; try { c = room ? await room.canSendToClaudeSession() : 'off'; } catch (e) {} vivo.puede = c; $('manda').hidden = !(vivas().length && (c === 'available' || c === 'available_if_opened')); }
$('manda').onclick = () => {
  const l = vivas(), id = 'e' + Date.now().toString(36), bytes = o => new TextEncoder().encode(JSON.stringify(o)).length;
  const d = { label: `Mis opiniones de Mallas (${l.length})`, tipo: 'opiniones-mallas', envio: id, total: l.length, texto: limpio(plano()) };
  while (bytes(d) > 3800) d.texto = d.texto.slice(0, Math.floor(d.texto.length * .92)); if (d.texto.length < limpio(plano()).length) d.texto += db ? '… (siguen; están completas en los datos de la página)' : '… (siguen; las demás van con «Copiar todo»)';
  const entrega = 'userActivation' in MessageEvent.prototype ? 'send' : 'stage'; dice('');
  const listo = () => { l.forEach(o => { o.enviada = Date.now(); sube(o); }); todo(); dice('Mira el canal: ahí deben quedar. Si no las ves, usa «Copiar todo» y pégalas.'); }, mal = () => dice('Puede que no hayan llegado. Usa «Copiar todo» y pégalas en el canal de Mallas.');
  let p; try { p = room.sendToClaudeSession(d, { deliver: entrega, attachPresence: false }); } catch (e) { return mal(); }
  p.then(listo, () => { mal(); });
  if (db) db.doc(ruta('envios') + '/' + id).set({ t: Date.now(), total: l.length, texto: plano() }).catch(() => {});
};
$('copia').onclick = () => { const t = plano(); $('plano').hidden = false; $('plano').value = t; navigator.clipboard.writeText(t).then(() => dice('Copiadas. Pégalas en el canal de Mallas.'), () => { $('plano').focus(); $('plano').select(); dice('Selecciona el texto de abajo, cópialo y pégalo en el canal de Mallas.'); }); };

/* ---------- Que no se pierda ---------- */
const ruta = c => c, subiendo = {};
function sube(o) { pon(K, ops); if (!db) return; const c = JSON.parse(JSON.stringify(o)); subiendo[o.id] = (subiendo[o.id] || Promise.resolve()).then(() => db.doc(ruta('opiniones') + '/' + o.id).set(c)).catch(e => console.warn('guardar', e && e.code)); }
let tv = 0; function guardaVistas() { if (!db) return; clearTimeout(tv); tv = setTimeout(() => db.doc(ruta('estado') + '/vistas').set({ v: vistas }).catch(() => {}), 1500); }
const junta = l => { let cambio = false; for (const r of l) { const i = ops.findIndex(o => o.id === r.id); if (i < 0) { ops.push(r); cambio = true; } else if (r.t > ops[i].t) { ops[i] = r; cambio = true; } } return cambio; };
if (window.claude && claude.use) {
  claude.use('room').then(r => { room = r; botones(); }).catch(() => {});
  claude.use('db').then(async d => { if (!d) return; db = d; const s = await d.collection(ruta('opiniones')).get(); const lejos = s.docs.map(x => ({ ...x.data() })); if (junta(lejos)) todo(); ops.forEach(o => { const r = lejos.find(x => x.id === o.id); if (!r || r.t < o.t) sube(o); });
    const v = await d.doc(ruta('estado') + '/vistas').get(); if (v.exists) { Object.assign(vistas, v.data().v || {}); pon(KV, vistas); indice(); } }).catch(e => console.warn('datos', e && e.code));
}
addEventListener('focus', botones);

/* ---------- La página ---------- */
const abre = i => $(i).classList.add('on'), cierra = () => { $('indice').classList.remove('on'); $('lado').classList.remove('on', 'escribe'); };
document.querySelectorAll('[data-abre]').forEach(b => b.onclick = () => { cierra(); abre(b.dataset.abre); }); document.querySelectorAll('[data-cierra]').forEach(b => b.onclick = cierra);
$('atras').onclick = () => { if (!fallo) vivo.app.appAtras(); }; $('reabrir').onclick = async () => { soltar(); actual = 'portada'; await vivo.abrir('igual'); indice(); };
addEventListener('keydown', e => { if (e.key !== 'Escape') return; if (sel || editando) { $('quita').click(); } else if (on) modo(false); else if (vivo.listo && document.activeElement === document.body) vivo.app.appAtras(); });
function medida() { const h = $('hueco'), H = Math.max(700, Math.min(832, h.clientHeight / Math.min(1, h.clientWidth / 384))); $('tel').style.height = H + 'px'; const e = Math.min(1, (h.clientHeight - 22) / H, (h.clientWidth - (innerWidth < 760 ? 4 : 22)) / 384); document.documentElement.style.setProperty('--e', e); $('tel').style.margin = `${(e - 1) * H / 2}px ${(e - 1) * 192}px`; }
new ResizeObserver(medida).observe($('hueco')); medida();
async function foto() { const f = FOTOS[actual] || FOTOS.malla; vivo.fotos = vivo.fotos || fetch('fotos.json').then(r => r.json()); $('foto').src = (await vivo.fotos)[`${noche ? 'noche' : 'dia'}-${f}`]; $('foto').alt = nombreDe(actual); }
const FOTOS = { portada: 'portada', bienvenida: 'bienvenida', malla: 'malla', estados: 'malla5', menu: 'menu', conexiones: 'conexiones', plan: 'plan', promedio: 'promedio', promedio2: 'promedio2', elegir: 'elegir', programa: 'programa', cupos: 'cupos', libre: 'libre', horario: 'horario', clase: 'clase', horario2: 'horario2', info: 'info', info2: 'info2', info3: 'info3', buscar: 'buscar', ajustes: 'ajustes', respaldo: 'respaldo', novedades: 'novedades', recorrido1: 'recorrido' };
document.addEventListener('app-lista', () => { vistas.portada = 1; indice(); setTimeout(() => { $('carga').classList.add('fuera'); setTimeout(() => $('carga').hidden = true, 450); }, 350); });
document.addEventListener('app-fallo', e => { fallo = true; for (const g of G) g[1] = g[1].filter(p => FOTOS[p[0]]); TODAS.splice(0, TODAS.length, ...G.flatMap(g => g[1])); $('lienzo').hidden = marco.hidden = $('barra').hidden = true; $('foto').hidden = false; $('atras').hidden = $('reabrir').hidden = true; $('mandos2').hidden = false; indice(); foto();
  document.querySelector('header p').textContent = 'Este navegador no pudo correr la app, así que aquí van sus capturas. Igual puedes opinar sobre cada una. En Chrome al día se mueve.'; });
indice(); todo();
window.OPINAR = { ops: () => ops, plano, modo, pieza, ir };
}
