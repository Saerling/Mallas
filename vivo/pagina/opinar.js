/* Señalar una pieza, escribir qué no cuadra, guardar, editar y mandar. Se guarda en este navegador y, si se puede, también con la página. */
'use strict';
{
const K = 'mallas-opiniones-v1', KV = 'mallas-vistas-v1', lee = (k, d) => { try { return JSON.parse(localStorage.getItem(k)) || d; } catch (e) { return d; } }, pon = (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); } catch (e) {} };
let ops = lee(K, []), vistas = lee(KV, {}), actual = 'portada', sel = null, editando = null, on = false, db = null, room = null, noche = true, fallo = false, esperada = null, bor = null, mandando = false;
const TODAS = G.flatMap(g => g[1]), nombreDe = k => (TODAS.find(x => x[0] === k) || [])[1] || '', vivas = () => ops.filter(o => !o.borrada).sort((a, b) => a.t0 - b.t0);
const el = (t, p, ...h) => { const e = Object.assign(document.createElement(t), p || {}); e.append(...h.filter(x => x != null)); return e; };

/* ---------- Dónde estás ---------- */
const ventana = () => { const d = marco.contentDocument; if (!d) return ''; if (d.querySelector('#app-hoja.on')) return 'Aviso de la app'; if (d.querySelector('#fx-cmd.on')) return 'Buscar';  const m = [...d.querySelectorAll('.modal-overlay.active')].pop(); return m ? VENTANAS[m.id] || 'Ventana' : 'Ventana'; };
const elige = () => { const d = marco.contentDocument; return d && d.documentElement && d.documentElement.matches('.landing.ld-desde-app'); };
const donde = () => { if (fallo) return nombreDe(actual); if (!vivo.app) return ''; const p = vivo.app.appPantalla(); return !p ? ventana() : elige() && !vivo.app.appNativo() && /^(Malla|Promedio|Programa|Libre|Horario|Info)$/.test(p) ? 'Cambiar de carrera' : p; };
const POR = { Portada: 'portada', Bienvenida: 'bienvenida', 'Cambiando de malla': 'cambiando', 'Menú de una materia': 'menu', 'Conexiones, tarjeta flotante': 'conexiones', 'Conexiones, hoja': 'conexiones', 'Conexiones, en la malla': 'conexionesA', Planificar: 'plan', Malla: 'malla', Promedio: 'promedio', 'Elegir materia': 'elegir', Programa: 'programa', Cupos: 'cupos', 'Reseñas': 'resenas', Libre: 'libre', 'Elegir tu libre elección': 'librepick', Horario: 'horario', 'Una clase': 'clase', Info: 'info', Buscar: 'buscar', Ajustes: 'ajustes', 'Cambiar de carrera': 'carrera', Respaldo: 'respaldo', Novedades: 'novedades', Comentarios: 'comentarios', 'Invítame un café': 'cafe', 'Tema Nord con video': 'nord', 'Estado de una materia': 'connota', 'Aviso de la app': 'nueva' };
const lugar = () => { const d = donde(); if (fallo || esperada === null || d === esperada) return { k: actual, pantalla: nombreDe(actual) }; const r = /^Recorrido, paso (\d)/.exec(d); return { k: r ? 'recorrido' + r[1] : POR[d] || actual, pantalla: d || nombreDe(actual) }; };
const tema = () => fallo ? { color: 'Luz verde', modo: noche ? 'Noche' : 'Día' } : vivo.app && vivo.tipo ? vivo.tema() : { color: 'Luz verde', modo: 'Noche' };
const aqui = () => { const l = lugar(); return { ...l, pieza: sel ? sel.n : '', caja: sel ? [sel.x, sel.y, sel.w, sel.h].map(Math.round) : null, baja: !fallo && vivo.listo ? Math.round(vivo.app.appBajada()) : 0, ...tema() }; };
setInterval(() => { if (vivo.listo || fallo) $('donde').textContent = on ? 'Toca lo que no te cuadre. Con Opinar apagado la app vuelve a responder.' : lugar().pantalla; const d = new Date(); $('hora').textContent = d.getHours() % 12 || 12, $('hora').textContent += ':' + String(d.getMinutes()).padStart(2, '0'); }, 400);

/* ---------- Índice ---------- */
let yendo = Promise.resolve();
const ir = (k, y) => yendo = yendo.then(async () => {
  const p = TODAS.find(x => x[0] === k); if (!p || !(vivo.listo || fallo)) return; quitaMarca(); actual = k; esperada = null; vistas[k] = 1; pon(KV, vistas); guardaVistas(); indice(); cierra();
  if (fallo) return foto();
  if (vivo.deshacer) { const f = vivo.deshacer; vivo.deshacer = null; f(); }
  if ((vivo.tipo === 'nueva' || vivo.doble) && !/^bienvenida/.test(k)) vivo.doble = false, await vivo.abrir('demo');
  A('cerrar'); J('for(var i=0;i<4;i++)if(!document.querySelector("#app-hoja.on,.modal-overlay.active,#fx-cmd.on,html.landing.ld-desde-app")||!mallasBack())break'); if (vivo.app.appPantalla() === 'Portada') await E(650); await E(260);
  await p[2](); const v = ++ida; setTimeout(() => { if (v === ida && actual === k) esperada = donde(); }, 900); if (y !== undefined) { await E(700); if (!fallo) { A('bajar', y); await E(250); } }
}).catch(e => console.error('ir', k, e));
let ida = 0; window.irA = ir;
function indice() {
  const c = {}; vivas().forEach(o => c[o.k] = (c[o.k] || 0) + 1);
  const caja = $('grupos'), y = caja.scrollTop; caja.replaceChildren(...G.flatMap(([g, l]) => [el('h3', { textContent: g }), ...l.map(([k, n]) => { const b = el('button', { textContent: n, className: vistas[k] ? 'v' : '' }); b.dataset.k = k; if (k === actual) b.setAttribute('aria-current', 'true'); if (c[k]) b.append(el('em', { textContent: c[k] })); return b; })]));
  if (!fallo) caja.append(el('h3', { textContent: 'Colores' }), el('div', { className: 'chips' }, ...[['Noche', true], ['Día', false]].map(([t, v]) => { const b = el('button', { textContent: t }); b.dataset.modo = v ? 'noche' : 'dia'; b.setAttribute('aria-pressed', (tema().modo === 'Noche') === v); return b; })), el('div', { className: 'chips' }, ...COLORES.map(t => { const b = el('button', { textContent: t }); b.dataset.color = t; b.setAttribute('aria-pressed', tema().color === t); return b; })), el('h3', { textContent: 'Avance de ejemplo' }), el('div', { className: 'chips' }, Object.assign(el('button', { textContent: 'Dejarlo como al principio' }), { onclick: async e => { e.stopPropagation(); quitaMarca(); await vivo.abrir('demo'); ir('malla'); } })));
  caja.scrollTop = y; $('vistas').textContent = `${TODAS.filter(x => vistas[x[0]]).length} de ${TODAS.length} vistas`;
}
$('grupos').onclick = e => { const b = e.target.closest('button'); if (!b) return; if (b.dataset.k) return ir(b.dataset.k); if (!vivo.listo) return; quitaMarca();
  if (b.dataset.modo) vivo.app.appModo(b.dataset.modo); if (b.dataset.color) vivo.app.appColor(b.dataset.color); };
let temaV = ''; setInterval(() => { const x = JSON.stringify(tema()); if (x !== temaV) { temaV = x; if (vivo.listo) indice(); } }, 500);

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
  const punto0 = { n: 'Este punto', x: x - 26, y: y - 26, w: 52, h: 52 }; if (fallo) return punto0;
  const barras = marco.classList.contains('velo') || (vivo.huecos || []).some(([a, b, c, d]) => x > a && x < a + c && y > b && y < b + d);
  if (!barras && (marco.style.pointerEvents === 'auto' || !vivo.app.appNativo())) { return enMotor(x, y) || punto0; }
  for (const [a, b] of [[0, 0], [0, -9], [0, 9], [-9, 0], [9, 0]]) { const s = vivo.app.appPieza(x + a, y + b); if (s) return JSON.parse(s); }
  return punto0;
}
function pinta(p) { if (!p) { marca.hidden = true; return; } const W = 384, H = $('tel').offsetHeight, x = Math.max(2, p.x - 4), y = Math.max(2, p.y - 4), w = Math.min(W - 2, p.x + p.w + 4) - x, h = Math.min(H - 2, p.y + p.h + 4) - y;
  Object.assign(marca.style, { left: x + 'px', top: y + 'px', width: w + 'px', height: h + 'px' }); marca.className = (sel ? 'fija ' : '') + (y < 60 ? 'abajo ' : '') + (x > W / 2 ? 'der' : ''); marca.firstChild.textContent = p.n; marca.hidden = false; }
mira.onpointermove = e => { if (!sel && e.pointerType === 'mouse') pinta(pieza(...punto(e))); };
mira.onpointerleave = () => { if (!sel) pinta(null); };
mira.onclick = e => { const p = pieza(...punto(e)); asientaTodo(); sel = p; pinta(p); escribir(); };
/** Antes de pasar a otra cosa, lo que está escrito queda guardado donde iba. */
function asienta() { if (editando) { if ($('texto').value.trim()) guarda(true); else { editando = null; $('texto').value = bor ? bor.texto : ''; } } }
function asientaTodo() { asienta(); if (bor) { $('texto').value = bor.texto; guarda(true); } }
function quitaMarca() { sel = null; pinta(null); mira.hidden = !on; }
function modo(v) { on = v; $('opinar').setAttribute('aria-pressed', v); $('opinar').textContent = v ? 'Seguir usando' : 'Opinar'; quitaMarca(); if (!v && !$('texto').value.trim()) cierraLado(); sobre(); }
$('opinar').onclick = () => modo(!on);
/** De qué es lo que se está escribiendo: una opinión que se edita, un borrador (se queda en su pantalla) o lo que se ve ahora. */
const cosa = () => editando ? ops.find(x => x.id === editando) : bor || aqui();
function sobre() { const o = cosa(); $('sobre').replaceChildren(o.pieza || 'Toda la pantalla', el('small', { textContent: `${o.pantalla}${bor && !editando && bor.k !== lugar().k ? ', donde empezaste a escribir' : ''}` }));
  $('quita').hidden = !editando && !(sel || (bor && bor.pieza)); $('quita').textContent = editando ? 'Dejar como estaba' : 'Opinar de toda la pantalla'; $('guarda').textContent = editando ? 'Guardar el cambio' : 'Guardar'; }
setInterval(sobre, 900);
function escribir() { sobre(); $('lado').classList.add('on', 'escribe'); $('texto').focus({ preventScroll: true }); }
const cierraLado = () => $('lado').classList.remove('on', 'escribe'), KB = K + '-borrador', ponB = () => pon(KB, bor);
bor = lee(KB, null); if (bor && !bor.texto) bor = null; if (bor) $('texto').value = bor.texto;
$('texto').oninput = () => { if (editando) return; const v = $('texto').value; bor = v.trim() ? { ...(bor || aqui()), texto: v } : null; ponB(); };
$('texto').onkeydown = e => { if (e.key === 'Enter' && (e.ctrlKey || e.metaKey)) { e.preventDefault(); guarda(); } };

/* ---------- Guardar ---------- */
function guarda(sigue) {
  const v = $('texto').value.trim(); if (!v) { $('texto').focus(); return; }
  if (editando) { const o = ops.find(x => x.id === editando); if (o.texto !== v) { Object.assign(o, { texto: v, t: Date.now(), enviada: 0 }); sube(o); } }
  else { const o = { ...(bor || aqui()), id: 'o' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6), texto: v, t0: Date.now(), t: Date.now(), enviada: 0 }; ops.push(o); sube(o); bor = null; ponB(); }
  editando = null; $('texto').value = bor ? bor.texto : ''; quitaMarca(); $('lado').classList.remove('escribe'); if (!sigue && matchMedia('(max-width:760px)').matches) cierraLado(); todo();
}
$('nueva').onsubmit = e => { e.preventDefault(); guarda(); };
$('quita').onclick = () => { if (editando) { editando = null; $('texto').value = bor ? bor.texto : ''; $('lado').classList.remove('escribe'); } else if (bor) { Object.assign(bor, { pieza: '', caja: null }); ponB(); } quitaMarca(); sobre(); };
function todo() { pon(K, ops); indice(); sobre(); const l = vivas(); document.querySelectorAll('.n').forEach(n => n.textContent = l.length);
  $('lista').replaceChildren(...(l.length ? l.map(o => { const a = el('article', {}, el('b', { textContent: o.pieza || 'Toda la pantalla' }), el('small', { textContent: `${o.pantalla} · ${o.color}, ${o.modo}${o.enviada ? ' · le diste a mandar' : ''}` }), el('p', { textContent: o.texto }), el('div', { className: 'fila' }, ...[['ver', 'Ver'], ['editar', 'Editar'], ['borrar', 'Borrar']].map(([k, t]) => { const b = el('button', { textContent: t, type: 'button' }); b.dataset.a = k; b.dataset.id = o.id; return b; }))); return a; }) : [el('p', { className: 'vacia', textContent: 'Aquí van quedando. Puedes escribir sobre toda la pantalla, o prender Opinar y tocar una pieza.' })]));
  $('plano').value = plano(); botones(); }
$('lista').onclick = async e => { const b = e.target.closest('button'); if (!b) return; const o = ops.find(x => x.id === b.dataset.id);
  if (b.dataset.a === 'borrar') { if (b.textContent === 'Borrar') { b.textContent = '¿Seguro?'; setTimeout(() => { if (b.isConnected) b.textContent = 'Borrar'; }, 3000); return; } Object.assign(o, { borrada: true, t: Date.now() }); sube(o); if (editando === o.id) { editando = null; $('texto').value = bor ? bor.texto : ''; } todo(); return; }
  if (b.dataset.a === 'editar') { if (editando !== o.id) asienta(); editando = o.id; quitaMarca(); $('texto').value = o.texto; escribir(); return; }
  cierraLado(); if (!fallo && vivo.listo) { const x = tema(); if (o.modo !== x.modo) vivo.app.appModo(o.modo === 'Día' ? 'dia' : 'noche'); if (o.color !== x.color) vivo.app.appColor(o.color); } await ir(o.k, o.baja); if (o.caja && (!fallo || o.k === actual)) { mira.hidden = false; pinta({ n: o.pieza, x: o.caja[0], y: o.caja[1], w: o.caja[2], h: o.caja[3] }); setTimeout(() => { if (!sel) pinta(null); mira.hidden = !on; }, 2600); } };

/* ---------- Mandar ---------- */
const limpio = s => String(s).replace(/[\uD800-\uDBFF](?![\uDC00-\uDFFF])|(?<![\uD800-\uDBFF])[\uDC00-\uDFFF]|[\uE000-\uF8FF]|[\u0000-\u0008\u000b-\u001f\u007f-\u009f\u00ad\u200b\u200c\u200e\u200f\u2028-\u202e\u2060-\u206f\ufeff]/g, '');
const plano = () => { const l = vivas(); return `Mis opiniones de la app Mallas 0.1.125 (${l.length})\n\n` + l.map((o, i) => `${i + 1}. ${o.pantalla}${o.pieza ? ' > ' + o.pieza : ' > toda la pantalla'} (${o.color}, ${o.modo})\n${o.texto}`).join('\n\n'); };
const dice = t => { $('nota').textContent = t; };
async function botones() { let c = 'off'; try { c = room ? await room.canSendToClaudeSession() : 'off'; } catch (e) {} vivo.puede = c; $('manda').hidden = !(vivas().length && (c === 'available' || c === 'available_if_opened')); }
$('manda').onclick = () => {
  asientaTodo();
  const l = vivas(), id = 'e' + Date.now().toString(36), bytes = o => new TextEncoder().encode(JSON.stringify(o)).length;
  if (mandando || !room) return; const todoT = limpio(plano()), d = { label: `Mis opiniones de Mallas (${l.length})`, tipo: 'opiniones-mallas', envio: id, total: l.length, texto: todoT };
  if (bytes(d) > 3800) { const a = Array.from(todoT); let n = a.length; const fin = db && l.every(o => subidas[o.id] === o.t) ? '\n(Sigue. Están completas en los datos de la página.)' : '\n(Sigue. Faltan las del final: pídemelas o te las copio.)'; do { n = Math.floor(n * .93); d.texto = a.slice(0, n).join('') + fin; } while (bytes(d) > 3800); }
  const directo = vivo.puede === 'available' && 'userActivation' in MessageEvent.prototype; mandando = true; $('manda').disabled = true; dice('');
  const listo = () => { const ya = Date.now(); l.forEach(o => { o.enviada = ya; if (db) db.doc('opiniones/' + o.id).update({ enviada: ya }).catch(() => {}); }); todo(); dice(directo ? 'Mira el canal: ahí deben quedar. Si no las ves, usa «Copiar todo» y pégalas.' : 'Quedaron listas en tu conversación con Claude. Falta que tú las envíes ahí.'); }, mal = () => dice('Puede que no hayan llegado. Usa «Copiar todo» y pégalas en el canal de Mallas.');
  let p; try { p = room.sendToClaudeSession(d, { deliver: directo ? 'send' : 'stage', attachPresence: false }); } catch (e) { p = Promise.reject(e); }
  p.then(listo, mal).finally(() => { mandando = false; $('manda').disabled = false; });
  if (db) db.doc('envios/' + id).set({ t: Date.now(), total: l.length, texto: plano() }).catch(() => {});
};
$('copia').onclick = () => { asientaTodo(); const t = plano(); $('plano').hidden = false; $('plano').value = t; navigator.clipboard.writeText(t).then(() => dice('Copiadas. Pégalas en el canal de Mallas.'), () => { $('plano').focus(); $('plano').select(); dice('Selecciona el texto de abajo, cópialo y pégalo en el canal de Mallas.'); }); };

/* ---------- Que no se pierda ---------- */
const ruta = c => c, subiendo = {}, subidas = {};
function sube(o) { pon(K, ops); if (!db) return; const c = JSON.parse(JSON.stringify(o)); subiendo[o.id] = (subiendo[o.id] || Promise.resolve()).then(() => db.doc(ruta('opiniones') + '/' + o.id).set(c)).then(() => { subidas[o.id] = c.t; }).catch(e => { console.warn('guardar', e && e.code); dice('Esta quedó guardada solo en este navegador. Mándala o cópiala antes de cambiar de equipo.'); }); }
let tv = 0; function guardaVistas() { if (!db) return; clearTimeout(tv); tv = setTimeout(() => db.doc(ruta('estado') + '/vistas').set({ v: vistas }).catch(() => {}), 1500); }
const junta = l => { let cambio = false; for (const r of l) { const i = ops.findIndex(o => o.id === r.id); if (i < 0) { ops.push(r); cambio = true; } else if (r.t > ops[i].t) { ops[i] = r; cambio = true; } else if (r.t === ops[i].t && (r.enviada || 0) > (ops[i].enviada || 0)) { ops[i].enviada = r.enviada; cambio = true; } } return cambio; };
if (window.claude && claude.use) {
  claude.use('room').then(r => { room = r; botones(); }).catch(() => {});
  claude.use('db').then(async d => { if (!d) return dice('Quedan guardadas en este navegador. Mándalas o cópialas antes de cambiar de equipo.'); db = d; const s = await d.collection(ruta('opiniones')).get(); const lejos = s.docs.map(x => ({ ...x.data() })); if (junta(lejos)) todo(); ops.forEach(o => { const r = lejos.find(x => x.id === o.id); if (!r || r.t < o.t) sube(o); else subidas[o.id] = r.t; });
    if (d.collection(ruta('opiniones')).onSnapshot) d.collection(ruta('opiniones')).onSnapshot(s => { if (junta(s.docs.map(x => ({ ...x.data() })))) todo(); }, () => {});
    const v = await d.doc(ruta('estado') + '/vistas').get(); if (v.exists) { Object.assign(vistas, v.data().v || {}); pon(KV, vistas); indice(); } }).catch(e => console.warn('datos', e && e.code));
}
addEventListener('focus', botones);

/* ---------- La página ---------- */
const abre = i => $(i).classList.add('on'), cierra = () => { $('indice').classList.remove('on'); $('lado').classList.remove('on', 'escribe'); };
document.querySelectorAll('[data-abre]').forEach(b => b.onclick = () => { cierra(); abre(b.dataset.abre); }); document.querySelectorAll('[data-cierra]').forEach(b => b.onclick = cierra);
$('atras').onclick = () => { if (!fallo) vivo.app.appAtras(); }; $('reabrir').onclick = async () => { if (!vivo.listo) return; quitaMarca(); actual = 'portada'; esperada = null; await vivo.abrir('igual'); setTimeout(() => { if (actual === 'portada') esperada = donde(); }, 900); indice(); };
addEventListener('keydown', e => { if (e.key !== 'Escape') return; if (editando) $('quita').click(); else if (sel) { quitaMarca(); sobre(); } else if (on) modo(false); else if (vivo.listo && document.activeElement === document.body) vivo.app.appAtras(); });
if (window.visualViewport) visualViewport.addEventListener('resize', () => { const v = visualViewport; $('lado').style.bottom = matchMedia('(max-width:760px)').matches ? Math.max(0, innerHeight - v.height - v.offsetTop) + 'px' : ''; });
function medida() { const h = $('hueco'), H = fallo ? 853 : Math.max(700, Math.min(832, h.clientHeight / Math.min(1, h.clientWidth / 384))); $('tel').style.height = H + 'px'; const e = Math.min(1, (h.clientHeight - 22) / H, (h.clientWidth - (innerWidth < 760 ? 4 : 22)) / 384); document.documentElement.style.setProperty('--e', e); $('tel').style.margin = `${(e - 1) * H / 2}px ${(e - 1) * 192}px`; }
new ResizeObserver(medida).observe($('hueco')); medida();
async function foto() { const f = FOTOS[actual] || FOTOS.malla; vivo.fotos = vivo.fotos || fetch('fotos.json').then(r => r.json()); $('foto').src = (await vivo.fotos)[`${noche ? 'noche' : 'dia'}-${f}`]; $('foto').alt = nombreDe(actual); }
const FOTOS = { portada: 'portada', bienvenida: 'bienvenida', malla: 'malla', estados: 'malla5', menu: 'menu', conexiones: 'conexiones', plan: 'plan', promedio: 'promedio', promedio2: 'promedio2', elegir: 'elegir', programa: 'programa', cupos: 'cupos', libre: 'libre', horario: 'horario', clase: 'clase', horario2: 'horario2', info: 'info', info2: 'info2', info3: 'info3', buscar: 'buscar', ajustes: 'ajustes', respaldo: 'respaldo', novedades: 'novedades', recorrido1: 'recorrido' };
document.addEventListener('app-lista', () => { vistas.portada = 1; setTimeout(() => { if (actual === 'portada' && esperada === null) esperada = donde(); }, 900); indice(); setTimeout(() => { $('carga').classList.add('fuera'); setTimeout(() => $('carga').hidden = true, 450); }, 350); });
document.addEventListener('app-fallo', e => { fallo = true; for (const g of G) g[1] = g[1].filter(p => FOTOS[p[0]]); TODAS.splice(0, TODAS.length, ...G.flatMap(g => g[1])); $('lienzo').hidden = marco.hidden = $('barra').hidden = true; $('foto').hidden = false; actual = 'malla'; medida(); $('atras').hidden = $('reabrir').hidden = true; $('mandos2').hidden = false; indice(); foto();
  document.querySelector('header p').textContent = 'Este navegador no pudo correr la app, así que aquí van sus capturas. Igual puedes opinar sobre cada una. En Chrome al día se mueve.'; });
indice(); todo();
window.OPINAR = { ops: () => ops, plano, modo, pieza, ir };
}
