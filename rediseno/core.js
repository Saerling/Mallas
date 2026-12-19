/* Mallas · núcleo compartido de los prototipos (datos, estado y lógica). */
(() => {
const MD = window.MD, KEY = 'mallas_proto_v1';
/* ids únicos: algunas materias (optativas, libres) no traen código */
MD.progs.forEach(p => p.sem.forEach(s => s.mat.forEach((m, i) => { if (!m.id) m.id = p.id + ':' + s.sem + ':' + i; })));
/* colores de eventos sin violetas ni neón */
Object.assign(MD.ev.induccion, { c: '#5E81AC' }); Object.assign(MD.ev.inicio, { c: '#3E9E6E' }); Object.assign(MD.ev.admisionpos, { c: '#6C8BA6' });
Object.assign(MD.ev.fin, { c: '#C8553D' }); Object.assign(MD.ev.cierre, { c: '#D99A3E' }); Object.assign(MD.ev.semu, { c: '#4E9A8C' });
const base = { prog: null, ap: {}, rep: {}, mov: {}, conex: false, plan: false, theme: 'auto',
  hist: [{ id: 's1', nombre: '2025-1', mats: [{ n: 'Cálculo Diferencial', c: 4, nota: 4.2 }, { n: 'Principios de Química', c: 3, nota: 3.8 }, { n: 'Lab. Técnicas Básicas', c: 3, nota: 4.5 }] }],
  niv: false, nivMats: [], hor: { plan: 'A', A: [], B: [], C: [] }, links: [], coment: [], visto: false };
const obj = v => v && typeof v === 'object' && !Array.isArray(v), arr = Array.isArray;
const nota = v => (v === '' || v == null || isNaN(+v) || +v < 0 || +v > 5) ? '' : +v, cr = v => (Number.isInteger(+v) && +v > 0 && +v < 30) ? +v : '';
const fila = m => obj(m) ? { n: String(m.n ?? ''), c: cr(m.c), nota: nota(m.nota) } : null;
function sanear(d) {
  const o = structuredClone(base); if (!obj(d)) return o;
  if (MD.progs.some(p => p.id === d.prog)) o.prog = d.prog;
  for (const k of ['ap', 'rep', 'mov']) if (obj(d[k])) for (const [i, v] of Object.entries(d[k])) if (i && (k !== 'mov' || (Number.isInteger(v) && v >= 1 && v <= 10))) o[k][i] = k === 'mov' ? v : 1;
  for (const k of ['conex', 'plan', 'niv', 'visto']) o[k] = d[k] === true;
  if (['auto', 'light', 'dark'].includes(d.theme)) o.theme = d.theme;
  if (arr(d.hist)) o.hist = d.hist.filter(obj).map((s, i) => ({ id: String(s.id || 's' + i), nombre: String(s.nombre ?? 'Semestre ' + (i + 1)), mats: arr(s.mats) ? s.mats.map(fila).filter(Boolean) : [] }));
  if (arr(d.nivMats)) o.nivMats = d.nivMats.map(fila).filter(Boolean);
  if (obj(d.hor)) { if (['A', 'B', 'C'].includes(d.hor.plan)) o.hor.plan = d.hor.plan; for (const k of ['A', 'B', 'C']) if (arr(d.hor[k])) o.hor[k] = d.hor[k].filter(x => obj(x) && obj(x.g) && arr(x.g.bloques)).map(x => ({ cod: String(x.cod ?? ''), n: String(x.n ?? ''), c: +x.c || 0, g: x.g })); }
  if (arr(d.links)) o.links = d.links.filter(l => obj(l) && l.t && l.u).map(l => ({ t: String(l.t), u: String(l.u) }));
  if (arr(d.coment)) o.coment = d.coment.filter(obj);
  return o;
}
let S;
try { S = sanear(JSON.parse(localStorage.getItem(KEY) || '{}')); } catch (e) { S = structuredClone(base); }
const save = () => { try { localStorage.setItem(KEY, JSON.stringify(S)); } catch (e) {} };

const prog = () => MD.progs.find(p => p.id === S.prog) || MD.progs[0];
const all = () => prog().sem.flatMap(s => s.mat.map(m => Object.assign({ sem: s.sem }, m)));
const byId = id => all().find(m => m.id === id);
const semOf = m => S.mov[m.id] || m.sem;
const creds = (f = () => true) => all().filter(m => S.ap[m.id] && f(m)).reduce((a, m) => a + m.c, 0);
function reqOk(r) {
  let x;
  if ((x = /^CRED_(\d+)$/.exec(r))) return creds() >= +x[1];
  if ((x = /^DISC_(\d+)$/.exec(r))) return creds(m => m.cat === 'Disciplinar') >= +x[1];
  const m = ref(r); return m ? !!S.ap[m.id] : false;
}
const norm = s => String(s).toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]/g, '');
function ref(r) { const ms = all(); return ms.find(m => m.id === r) || ms.find(m => m.cod && m.cod === r) || ms.find(m => norm(m.n) === norm(r)) || ms.find(m => norm(r).length > 5 && norm(m.n).startsWith(norm(r))); }
function reqTxt(r) {
  let x;
  if ((x = /^CRED_(\d+)$/.exec(r))) return x[1] + ' créditos aprobados';
  if ((x = /^DISC_(\d+)$/.exec(r))) return x[1] + ' créditos disciplinares';
  const m = ref(r); return m ? m.n : r + ' (requisito sin identificar)';
}
function estado(m) {
  if (S.ap[m.id]) return 'ap';
  if (S.rep[m.id]) return 'rep';
  if (!m.r.length) return 'dis';
  const ok = m.r.filter(reqOk).length;
  return ok === m.r.length ? 'dis' : ok ? 'par' : 'blo';
}
const EST = { ap: 'Aprobada', rep: 'Reprobada', dis: 'Disponible', par: 'Parcial', blo: 'Bloqueada' };
const pide = (m, id) => m.r.some(r => { const x = ref(r); return x && x.id === id; });
const desbloquea = id => all().filter(m => pide(m, id));
const CAT = { 'Fundamentación': 'F', 'Disciplinar': 'D', 'Libre': 'L' };
const catK = m => CAT[m.cat] || 'N';

function toggleAp(id) { if (S.ap[id]) delete S.ap[id]; else { S.ap[id] = 1; delete S.rep[id]; } save(); }
function setRep(id) { if (S.rep[id]) delete S.rep[id]; else { S.rep[id] = 1; delete S.ap[id]; } save(); }
function resumen() {
  const ms = all(), tot = prog().creditos || 180, c = creds();
  return { tot, c, pct: Math.min(100, Math.round(c / tot * 100)), ap: ms.filter(m => S.ap[m.id]).length, n: ms.length,
    dis: ms.filter(m => estado(m) === 'dis').length, disc: creds(m => m.cat === 'Disciplinar'),
    discTot: ms.filter(m => m.cat === 'Disciplinar').reduce((a, m) => a + m.c, 0),
    porCat: ['Fundamentación', 'Disciplinar', 'Libre'].map(k => { const t = ms.filter(m => m.cat === k).reduce((a, m) => a + m.c, 0); return { k, t, c: creds(m => m.cat === k) }; }) };
}
function papa() {
  const ms = S.hist.flatMap(s => s.mats).filter(m => typeof m.nota === 'number' && +m.c > 0);
  const c = ms.reduce((a, m) => a + +m.c, 0);
  return { v: c ? ms.reduce((a, m) => a + m.nota * m.c, 0) / c : null, c };
}
function papi(s) { const ms = s.mats.filter(m => typeof m.nota === 'number' && +m.c > 0), c = ms.reduce((a, m) => a + +m.c, 0); return c ? ms.reduce((a, m) => a + m.nota * m.c, 0) / c : null; }

/* SIA de ejemplo: la app real consulta el SIA; aquí los grupos se generan para poder probar la pantalla. */
const hash = s => { let h = 7; for (const ch of String(s)) h = (h * 31 + ch.charCodeAt(0)) >>> 0; return h; };
const PROF = ['Prof. A. Rojas', 'Prof. L. Méndez', 'Prof. C. Ortiz', 'Prof. M. Salazar', 'Prof. D. Herrera', 'Prof. P. Vargas', 'Prof. J. Castaño', 'Prof. N. Peña'];
const DIAS = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb'];
function grupos(cod, n) {
  const h = hash(cod || n), k = 2 + h % 2, out = [];
  for (let g = 0; g < k; g++) {
    const x = hash(h + ':' + g), d1 = x % 5, d2 = (d1 + 2) % 5, ini = 7 + (x >>> 3) % 6 * 2, dur = 2;
    const cupo = 25 + (x >>> 7) % 20, usados = (x >>> 11) % (cupo + 1);
    out.push({ g: g + 1, prof: PROF[(x >>> 5) % PROF.length], bloques: [{ d: d1, h: ini, f: ini + dur }, { d: d2, h: ini, f: ini + dur }], cupo, libres: cupo - usados, aula: (401 + (x >>> 4) % 40) + '-' + (100 + (x >>> 9) % 300) });
  }
  return out;
}
const LIBRE = [['Cátedra de Ciencia y Sociedad', 2], ['Introducción a la Fotografía', 3], ['Taller de Escritura Creativa', 3], ['Inglés Intensivo I', 3], ['Francés I', 3], ['Apreciación Musical', 2], ['Historia del Arte Latinoamericano', 3], ['Emprendimiento e Innovación', 3], ['Ajedrez Formativo', 2], ['Natación Básica', 1], ['Pensamiento Filosófico', 3], ['Economía para No Economistas', 3], ['Programación en Python', 3], ['Ciencia de Datos Básica', 3], ['Teatro y Expresión', 2], ['Energías Renovables', 3], ['Primeros Auxilios', 2], ['Gestión Ambiental', 3], ['Cine y Literatura', 3], ['Yoga y Bienestar', 1]]
  .map(([n, c], i) => { const cod = String(2026000 + hash(n) % 9000); return { cod, n, c, prog: hash(n) % 5 !== 0 }; });

function horPlan() { return S.hor[S.hor.plan]; }
function choques(list = horPlan()) {
  const b = list.flatMap(it => it.g.bloques.map(x => Object.assign({ it }, x))), out = [];
  for (let i = 0; i < b.length; i++) for (let j = i + 1; j < b.length; j++)
    if (b[i].it !== b[j].it && b[i].d === b[j].d && b[i].h < b[j].f && b[j].h < b[i].f) out.push([b[i], b[j]]);
  return out;
}
const hkey = x => x.cod || x.n;
function horAdd(cod, n, c, g) { const p = horPlan(); const i = p.findIndex(x => hkey(x) === (cod || n)); if (i >= 0) p.splice(i, 1); p.push({ cod, n, c, g }); save(); }

/* Calendario académico real del lab. */
const pD = s => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
const hoy = () => { const d = new Date(); d.setHours(0, 0, 0, 0); return d; };
function semActual() {
  const t = hoy(); let s = MD.sems.find(x => t <= pD(x.cierreFin || x.fin)) || MD.sems[MD.sems.length - 1];
  const ini = pD(s.semana1), w = Math.floor((t - ini) / 6048e5) + 1;
  return { s, semana: Math.max(0, Math.min(s.semanas, w)), antes: t < pD(s.inicio), despues: t > pD(s.fin) };
}
function eventos() {
  const out = [];
  MD.sems.forEach(s => { s.eventos.forEach(([d, t]) => out.push({ d: pD(d), t })); s.rangos.forEach(([a, b, t]) => out.push({ d: pD(a), f: pD(b), t })); });
  return out.sort((a, b) => a.d - b.d);
}
const fmt = d => d.toLocaleDateString('es-CO', { day: 'numeric', month: 'short' });

window.C = { sanear, nota, cr, hkey, pide, ref, MD, S, save, prog, all, byId, semOf, estado, EST, reqOk, reqTxt, desbloquea, catK, toggleAp, setRep, resumen, papa, papi,
  grupos, LIBRE, DIAS, horPlan, choques, horAdd, semActual, eventos, fmt, pD, hoy, hash, base,
  reset() { Object.keys(S).forEach(k => delete S[k]); Object.assign(S, structuredClone(base)); save(); } };
})();
