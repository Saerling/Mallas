/* Lo que en el teléfono hace Android, aquí en una página: carga la interfaz de la app (compilada de su propio código),
   abre su página-motor en un marco aparte y pasa los recados entre las dos. */
'use strict';
const $ = i => document.getElementById(i), VERSION = '0.1.131', ARRIBA = 34, ABAJO = 18;
const vivo = window.vivo = { app: null, listo: false, prefs: {}, disco: {}, sesion: {}, sinRed: false, datos: {}, cssApp: '', letras: {}, respuestas: [], reintento: null };
const marco = $('motor'), cola = f => queueMicrotask(() => { try { f(); } catch (e) { console.error('recado', e); } }), espera = ms => new Promise(r => setTimeout(r, ms));

globalThis.dedo = (v, e) => { const l = $('lienzo'), r = l.getBoundingClientRect(), o = e === 'X' ? r.left : r.top; return o + (v - o) * (l.offsetWidth / r.width || 1); };

/* ---------- De la app hacia la página-motor ---------- */
vivo.js = c => cola(() => vivo.correr(c, () => vivo.js(c)));
vivo.correr = (c, otra) => { const d = marco.contentDocument; if (!d || !d.head) return; vivo.reintento = otra || null; const s = d.createElement('script'); s.textContent = 'try{' + c + '}catch(e){if(e!=="espera")console.error(e)}'; d.head.append(s); s.remove(); };
vivo.valor = c => { vivo.correr('window.__r=(function(){return ' + c + '})()'); const w = marco.contentWindow, r = w.__r; w.__r = undefined; return r; };
vivo.alfa = (v, ms) => { marco.style.transition = ms ? `opacity ${ms}ms linear` : 'none'; marco.style.opacity = v; };
vivo.pasar = p => { marco.style.pointerEvents = p ? 'none' : 'auto'; };
vivo.baja = y => { marco.style.transform = y ? `translateY(${y}px)` : ''; };
vivo.css = c => { vivo.cssApp = c; vivo.pintar(); };
vivo.pintar = () => { const d = marco.contentDocument; if (!d || !d.head || !vivo.cssApp) return; let s = d.getElementById('app-fondo'); if (!s) { s = d.createElement('style'); s.id = 'app-fondo'; d.head.append(s); } s.textContent = vivo.cssApp + ':root{color-scheme:dark!important}#plan-toast{backdrop-filter:none!important}html[data-app]:not(.con-tab) :focus-visible{outline:none!important}'; d.documentElement.setAttribute('data-fondo', '1'); };
vivo.guardar = (k, v) => { vivo.prefs[k] = v; };
vivo.leer = k => k === 'version' ? VERSION : vivo.prefs[k] || '';
vivo.oscuro = () => matchMedia('(prefers-color-scheme: dark)').matches;
vivo.letraLargo = n => vivo.letras[n].length;
vivo.letraDato = (n, i) => vivo.letras[n][i];

/* Las carreras con su avance, para las formas nuevas de cambiar de carrera (lo mismo que app.js arma en la bienvenida) */
vivo.codigos = () => vivo.valor('JSON.stringify(data.flatMap(function(s){return s.mat}).reduce(function(o,m){if(m.siaId)o[m.id]=String(m.siaId);return o},{}))') || '{}';
vivo.carreras = () => vivo.valor(`(function(){var P=window.PROG,L=P.lista||{},o=[];['quimica','sistemas','industrial','civil','mecanica','mecatronica','electrica','electronica','agricola'].forEach(function(k){try{var s=k==='quimica'?dataIQ:L[k].semestres,cr=s.map(function(x){return x.mat.reduce(function(a,m){return a+(+m.c||0)},0)}),av=P.avance?P.avance(k):{pct:0};o.push({k:k,n:P.nombreDe(k),c:P.corto(k),cr:k==='quimica'?180:(L[k].creditos||cr.reduce(function(a,b){return a+b},0)),m:s.reduce(function(a,x){return a+x.mat.length},0),s:cr,p:Math.round(av.pct||0)})}catch(e){}});return JSON.stringify({id:P.id,dp:P.doble?P.doble.p:'',ds:P.doble?P.doble.s:'',l:o})})()`) || '{}';

/* ---------- Ventanas que en el teléfono pone Android ---------- */
vivo.preguntar = (texto, campo, valor) => cola(() => vivo.app.appPreguntar(String(texto), campo, String(valor || '')));
vivo.respuesta = (ok, v) => { const f = vivo.reintento; vivo.reintento = null; if (!ok || !f) return; vivo.respuestas = [v]; cola(() => { f(); setTimeout(() => { vivo.respuestas = []; vivo.importando = null; }, 900); }); };
vivo.video = () => { $('video').hidden = false; };
$('video').addEventListener('click', e => { const k = e.target.dataset && e.target.dataset.v; if (!k) return; $('video').hidden = true; vivo.app.appVideo(k === 'gana', k !== 'falla'); });
vivo.importar = () => $('archivo').click();
vivo.importaTexto = t => { vivo.importando = () => vivo.importaTexto(t);
  vivo.correr('(function(){try{var f=new File([' + JSON.stringify(t).replace(/</g, '\\u003c') + "],'respaldo.json',{type:'application/json'});var d=new DataTransfer();d.items.add(f);var i=document.getElementById('respaldo-file');i.files=d.files;respaldoImportar(i);}catch(e){mallasToast('No pude importar ese archivo')}})()"); };
$('archivo').addEventListener('change', async e => { const f = e.target.files[0]; e.target.value = ''; if (f) vivo.importaTexto(await f.text()); });
const upd = (state, x) => vivo.correr('window.mallasUpdate&&mallasUpdate(' + JSON.stringify(Object.assign({ state, current: VERSION }, x || {})) + ')');
const NUEVA = { name: '0.1.126', mb: 2.9, notes: 'Aquí salen las novedades de la versión nueva.' };
let bajando = 0;
vivo.actualizar = async e => {
  if (e === 0) { vivo.app.appActualizador('Buscando…', false); await espera(1100); vivo.app.appActualizador('', false); upd('al-dia'); return; }
  if (e === 1) { vivo.app.appActualizador('Nueva', true); upd('disponible', NUEVA); return; }
  const n = ++bajando; for (let p = 0; p <= 100 && n === bajando; p += 4) { vivo.app.appActualizador(p + ' %', false); upd('descargando', { name: NUEVA.name, pct: p }); await espera(170); }
  if (n === bajando) { upd('instalando'); vivo.app.appActualizador('', false); }
};
vivo.upd = upd;

/* ---------- Del motor hacia la app (el puente MallasApp del teléfono) ---------- */
const aviso = t => vivo.correr('window.mallasToast&&mallasToast(' + JSON.stringify(t) + ')');
const app = f => cola(() => vivo.app && f(vivo.app));
vivo.puente = {
  estado: j => app(a => a.appEstado(j)), capa: b => app(a => a.appCapa(!!b)), tab: t => app(a => a.appTab(t)), menu: j => app(a => a.appMenu(j)), foco: i => app(a => a.appFoco(String(i))),
  ancla: i => app(a => a.appAncla(String(i))), ajustes: () => app(a => a.appAjustes()), aviso: j => app(a => { const o = JSON.parse(j); a.appAviso(o.t || '', o.s || ''); }),
  version: () => VERSION, checkUpdate: () => vivo.actualizar(0), downloadUpdate: () => vivo.actualizar(2), insets: () => `${ARRIBA},${ABAJO},0,0`, vibrate() {}, setDark: d => { vivo.prefs.oscuro = String(!!d); app(a => a.appOscuro(!!d)); },
  copy: t => { try { navigator.clipboard.writeText(t).catch(() => {}); } catch (e) {} }, print: () => aviso('En el celular se abre la ventana de imprimir'), saveFile: n => aviso('En el celular eliges dónde guardar ' + n),
  http: async (id, metodo, url, cab, cuerpo, cb) => {
    const w = marco.contentWindow, u = new URL(url), da = (s, o) => cb ? cb(s, typeof o === 'string' ? o : JSON.stringify(o)) : w.__mallasHttp && w.__mallasHttp(id, s, 'application/json', typeof o === 'string' ? o : JSON.stringify(o));
    if (vivo.lento) return; await espera(vivo.sinRed ? 500 : 650);
    if (vivo.sinRed) return da(0, 'Sin conexión');
    if (metodo !== 'GET') return da(200, { ok: true });
    if (/resenas\/resumen/.test(url)) return da(200, { resumenes: {} });
    if (/resenas/.test(url)) return da(200, { total: 0, resenas: [], profesor: u.searchParams.get('profesor'), resumen: { n: 0 } });
    const k = (/libre/.test(url) ? 'L' : 'M') + (u.searchParams.get('codigo') || ''), r = vivo.datos[k] || vivo.datos['L' + k.slice(1)] || vivo.datos['M' + k.slice(1)];
    r ? da(200, r) : da(503, { error: 'Esta materia no está entre las que traje para esta página.' });
  }
};
/** Se llama desde el motor antes que cualquier otro código suyo. */
vivo.preparar = w => {
  // Memoria propia, con la misma forma que la del navegador: la página la separa por carrera cambiando Storage.prototype
  const O = Symbol('datos'); class Storage { getItem(k) { return k in this[O] ? this[O][k] : null; } setItem(k, v) { this[O][k] = String(v); } removeItem(k) { delete this[O][k]; } clear() { for (const k in this[O]) delete this[O][k]; } key(i) { return Object.keys(this[O])[i] ?? null; } get length() { return Object.keys(this[O]).length; } }
  const caja = o => { const s = new Storage(); Object.defineProperty(s, O, { value: o }); return s; }, pone = (k, v) => Object.defineProperty(w, k, { value: v, configurable: true, writable: true });
  pone('Storage', Storage); pone('localStorage', caja(vivo.disco)); pone('sessionStorage', caja(vivo.sesion));
  w.MallasApp = vivo.puente;
  const red = w.fetch.bind(w); let n = 0; // lo que la página pide antes de tener el puente también sale de lo grabado
  w.fetch = (i, o) => { const u = typeof i === 'string' ? i : i.url; if (!/onrender\.com/.test(u)) return red(i, o); return new Promise((si, no) => vivo.puente.http('p' + (++n), (o && o.method) || 'GET', u, '', '', (s, b) => s ? si(new w.Response(b, { status: s, headers: { 'Content-Type': 'application/json' } })) : no(new w.TypeError(b)))); };
  // Como en un teléfono: se toca con el dedo, y el borde de foco sale solo si se navega con el teclado
  const mm = w.matchMedia.bind(w); w.matchMedia = q => mm(/pointer: ?coarse|hover: ?none/.test(q) ? 'all' : /pointer: ?fine|hover: ?hover/.test(q) ? 'not all' : q);
  w.addEventListener('keydown', e => { if (e.key === 'Tab') w.document.documentElement.classList.add('con-tab'); }, true); w.addEventListener('pointerdown', () => w.document.documentElement.classList.remove('con-tab'), true);
  const preg = campo => (m, v) => { if (vivo.respuestas.length) { const r = vivo.respuestas.shift(); return campo ? r : true; }
    if (vivo.importando) { vivo.reintento = vivo.importando; vivo.importando = null; } else if (!vivo.reintento) { const t = w.__ultimo; vivo.reintento = () => t && t.isConnected && t.click(); } vivo.preguntar(m, campo, v); throw 'espera'; };
  w.confirm = preg(false); w.prompt = preg(true);
  w.addEventListener('click', e => { if (e.isTrusted) { w.__ultimo = e.target; vivo.reintento = null; } }, true);
  w.addEventListener('error', e => { if (e.error === 'espera') e.preventDefault(); });
  w.addEventListener('unhandledrejection', e => { if (e.reason === 'espera') e.preventDefault(); });
  w.open = () => { aviso('En el celular se abre en el navegador'); return null; };
  w.addEventListener('click', e => { const a = e.target.closest && e.target.closest('a[href]'); if (a && !a.hasAttribute('download') && !/^(#|javascript:)/.test(a.getAttribute('href'))) { e.preventDefault(); aviso('En el celular se abre en otra app'); } }, true);
  app(a => a.appCarga());
  w.addEventListener('DOMContentLoaded', () => { vivo.pintar(); });
};

/* ---------- Arranque ---------- */
const DEMO = () => ({ mallas_programa: 'quimica', malla_iq_novedades_visto: '5.0', malla_iq_visual_v7: JSON.stringify({ PQ: 'approved', LTB: 'approved', OHI: 'approved', PAQ: 'approved', AL: 'approved', CI: 'approved', FM: 'failed', LPAQ: 'approved', BIO: 'approved', L1: 'approved' }),
  calc_iq_history_v7: JSON.stringify([{ id: 1, materias: [{ materiaId: 'CD', nombre: 'Cálculo Diferencial', nota: 4.1, creds: 4 }, { materiaId: 'IIQ', nombre: 'Intro. Ing. Química', nota: 4.6, creds: 3 }] }, { id: 2, materias: [{ materiaId: 'ED', nombre: 'Ecuaciones Diferenciales', nota: 3.8, creds: 4 }] }]),
  horario_iq_v1: JSON.stringify([{ key: 'a', codigo: '2015714', nombre: 'Fluidos', grupo: '1', slots: [{ d: 'MAR', s: 420, e: 540, salon: '453-201' }, { d: 'JUE', s: 420, e: 540, salon: '453-201' }] }, { key: 'b', codigo: '1000017', nombre: 'Fundamentos de electricidad y magnetismo', grupo: '4', slots: [{ d: 'LUN', s: 660, e: 780, salon: '404-105' }, { d: 'MIE', s: 660, e: 780, salon: '404-105' }] }]) });
/** Abre la app como si tocaras su ícono. tipo: demo (con avance de ejemplo), igual (lo que llevas) o nueva (recién instalada). */
vivo.tema = () => { const d = vivo.disco.mallas_modo; return { color: vivo.prefs.nord === 'true' ? 'Nord' : vivo.prefs.color || 'Luz verde', modo: d === 'dia' || (d === 'auto' && !vivo.oscuro()) ? 'Día' : 'Noche' }; };
vivo.abrir = tipo => new Promise(r => {
  const antes = vivo.listo && vivo.tipo ? vivo.tema() : null;
  if (tipo !== 'igual') { for (const k in vivo.disco) delete vivo.disco[k]; for (const k in vivo.sesion) delete vivo.sesion[k]; const m = vivo.prefs.modoPagina; vivo.prefs = m ? { modoPagina: m } : {}; }
  if (tipo === 'demo') { Object.assign(vivo.disco, DEMO()); Object.assign(vivo.prefs, { ult_pct: '22,2%', ult_cr: '40 de 180 créditos', recorrido_pendiente: 'false', bienvenida_ok: 'true', pista_vista: 'false' }); }
  vivo.tipo = tipo === 'igual' ? vivo.tipo : tipo; vivo.sinRed = false; vivo.lento = false; bajando++;
  marco.onload = () => setTimeout(() => { if (antes && tipo !== 'igual') { if (antes.modo === 'Día') vivo.app.appModo('dia'); if (antes.color !== 'Luz verde') vivo.app.appColor(antes.color); } r(); }, 350);
  vivo.app.appAbrir(); marco.src = 'motor/index.html?' + (vivo.n = (vivo.n || 0) + 1);
});
vivo.lista = () => { vivo.listo = true; cola(async () => { vivo.app.appMargenes(ARRIBA, ABAJO); if (matchMedia('(prefers-reduced-motion:reduce)').matches) vivo.app.appReducir(true); await vivo.abrir('demo'); document.dispatchEvent(new Event('app-lista')); }); };
vivo.hueco = () => { // al planificar, la página va encima: se le abren huecos donde asoma la app
  requestAnimationFrame(vivo.hueco); if (!vivo.listo) return; const b = vivo.app.appBarras(); if (b === vivo.barras) return; vivo.barras = b;
  marco.style.visibility = b === 'x' ? 'hidden' : ''; const velo = b[0] === 'v'; marco.style.filter = velo ? 'brightness(.42)' : ''; marco.classList.toggle('velo', velo);
  const l = !b || b === 'x' ? [] : JSON.parse(velo ? b.slice(1) : b); vivo.huecos = l; if (!l.length) { marco.style.clipPath = ''; return; } const w = marco.offsetWidth, h = marco.offsetHeight;
  marco.style.clipPath = `path(evenodd,"M0 0H${w}V${h}H0Z` + l.map(([x, y, a, c]) => { const q = velo ? 28 : c / 2; return `M${x + q} ${y}H${x + a - q}A${q} ${q} 0 0 1 ${x + a} ${y + q}V${y + c - q}A${q} ${q} 0 0 1 ${x + a - q} ${y + c}H${x + q}A${q} ${q} 0 0 1 ${x} ${y + c - q}V${y + q}A${q} ${q} 0 0 1 ${x + q} ${y}Z`; }).join('') + '")';
};
(async () => {
  const avance = {}, total = TAMANOS.reduce((a, x) => a + x[1], 0), pinta = () => { const p = Math.min(99, Math.round(Object.values(avance).reduce((a, b) => a + b, 0) / total * 100)); $('carga-n').textContent = p + ' %'; $('carga-b').style.width = p + '%'; };
  const baja = async (u, n) => { const r = await fetch(u); if (!r.ok) throw new Error(u + ' ' + r.status); const l = r.body.getReader(), t = []; let s = 0; for (;;) { const { done, value } = await l.read(); if (done) break; t.push(value); s += value.length; avance[u] = Math.min(s, n); pinta(); } const o = new Uint8Array(s); let i = 0; for (const x of t) { o.set(x, i); i += x.length; } return o; };
  try {
    const todo = await Promise.all(TAMANOS.map(([u, n]) => baja(u, n)));
    TAMANOS.forEach(([u], i) => { const b = todo[i]; if (/\.wasm$/.test(u)) (window.WASM = window.WASM || {})[u.split('/').pop()] = b; else if (/\.json$/.test(u)) vivo.datos = JSON.parse(new TextDecoder().decode(b)); else { const q = new Uint8Array(Math.ceil(b.length / 4) * 4); q.set(b); vivo.letras[u.split('/').pop().replace('.ttf', '')] = new Int32Array(q.buffer); } });
    vivo.bajo = Date.now(); vivo.app = window.MALLAS = await import('./app/mallas.js');
    vivo.hueco();
  } catch (e) { console.error(e); vivo.fallo(e); }
})();
vivo.fallo = e => { document.body.classList.add('fotos'); $('carga').hidden = true; document.dispatchEvent(new CustomEvent('app-fallo', { detail: String(e) })); };
setInterval(() => { const n = vivo.bajo && !(vivo.listo && $('carga').matches('.fuera,[hidden]')) && Date.now() - vivo.bajo > 30000; if (n && !document.body.classList.contains('fotos')) vivo.fallo('no arrancó'); }, 3000);
setTimeout(() => { if (!vivo.listo) $('carga-t').textContent = 'Sigue cargando. La primera vez pesa como un video corto.'; }, 15000);
