/* Mallas · capa de interfaz compartida. Cada opción la viste con su CSS y reemplaza las piezas que cambian (window.SKIN). */
(() => {
const { S, save } = C, SK = window.SKIN || {};
const $ = (s, r = document) => r.querySelector(s), $$ = (s, r = document) => [...r.querySelectorAll(s)];
const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const P = {
  malla: 'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
  promedio: 'M4 20V10M10 20V4M16 20v-7M22 20H2',
  programa: 'M12 2 2 7l10 5 10-5-10-5zM2 17l10 5 10-5M2 12l10 5 10-5',
  libre: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm4.2 5.8-2.1 6.3-6.3 2.1 2.1-6.3 6.3-2.1z',
  horario: 'M3 5h18v16H3zM3 10h18M8 3v4M16 3v4',
  info: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zM12 16v-5M12 8h.01',
  gear: 'M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z',
  search: 'M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM21 21l-4.3-4.3', x: 'M18 6 6 18M6 6l12 12', check: 'M20 6 9 17l-5-5', plus: 'M12 5v14M5 12h14',
  trash: 'M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6', copy: 'M9 9h11v11H9zM5 15H4V4h11v1', refresh: 'M21 12a9 9 0 1 1-3-6.7L21 8M21 3v5h-5',
  moon: 'M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z', palette: 'M12 2a10 10 0 0 0 0 20c1 0 1.6-.8 1.6-1.6 0-.5-.2-.8-.4-1.1-.3-.3-.4-.7-.4-1.1 0-.9.7-1.6 1.6-1.6H16a6 6 0 0 0 6-6c0-4.9-4.5-8.6-10-8.6zM7 12h.01M9 7.5h.01M15 7.5h.01',
  swap: 'M16 3l4 4-4 4M20 7H4M8 21l-4-4 4-4M4 17h16', save: 'M5 3h11l5 5v13H3V3zM8 3v5h8M7 21v-7h10v7', bell: 'M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9M13.7 21a2 2 0 0 1-3.4 0',
  msg: 'M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z', coffee: 'M17 8h1a4 4 0 0 1 0 8h-1M3 8h14v9a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4zM6 2v3M10 2v3M14 2v3',
  down: 'M12 3v12M6 11l6 6 6-6M4 21h16', chev: 'M9 6l6 6-6 6', link: 'M10 13a5 5 0 0 0 7.5.5l3-3a5 5 0 0 0-7-7l-1.7 1.7M14 11a5 5 0 0 0-7.5-.5l-3 3a5 5 0 0 0 7 7l1.7-1.7',
  phone: 'M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.1.9.4 1.8.7 2.7a2 2 0 0 1-.5 2.1L8 9.8a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 2.1-.4c.9.3 1.8.6 2.7.7a2 2 0 0 1 1.7 2z',
  alert: 'M12 9v4M12 17h.01M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z', dots: 'M12 5h.01M12 12h.01M12 19h.01', heart: 'M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21.2l8.8-8.8a5.5 5.5 0 0 0 0-7.8z',
  route: 'M6 19a2 2 0 1 0 0-4 2 2 0 0 0 0 4zM18 9a2 2 0 1 0 0-4 2 2 0 0 0 0 4zM6 15V9a4 4 0 0 1 4-4h4M18 9v6a4 4 0 0 1-4 4h-4', star: 'M12 2l3 6.5 7 .8-5.2 4.8 1.5 7L12 17.5 5.7 21l1.5-7L2 9.3l7-.8z'
};
const ic = (k, s = 20) => `<svg class="ic" width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${P[k] || ''}"/></svg>`;
const TABS = [['malla', 'Malla'], ['promedio', 'Promedio'], ['programa', 'Programa'], ['libre', 'Libre'], ['horario', 'Horario'], ['info', 'Info']];
const TITLES = { malla: 'Malla curricular', promedio: 'Calculadora histórica', programa: 'Programa por agrupaciones', libre: 'Libre elección', horario: 'Horario semanal', info: 'Info y calendario' };
const cap = s => s.charAt(0).toUpperCase() + s.slice(1);
const n2 = v => v == null ? '—' : v.toFixed(2);
const vib = (ms = 8) => { try { navigator.vibrate && navigator.vibrate(ms); } catch (e) {} };
const EJ = '<p class="ej">Datos de ejemplo: en la app salen del SIA.</p>';

/* ---------- capas: hoja, diálogo, aviso ---------- */
let sheets = [];
function sheet(html, o = {}) {
  const w = document.createElement('div');
  w.className = 'sheet-wrap ' + (o.cls || '');
  w.innerHTML = `<div class="scrim" data-act="close"></div><section class="sheet" role="dialog" aria-modal="true" aria-label="${esc(o.title || 'Hoja')}"><div class="grab" aria-hidden="true"></div>${o.title ? `<header class="sh-head"><h2>${esc(o.title)}</h2><button class="icon-btn" data-act="close" aria-label="Cerrar">${ic('x')}</button></header>` : ''}<div class="sh-body">${html}</div></section>`;
  w._prev = document.activeElement;
  $('#layer').appendChild(w); sheets.push(w);
  requestAnimationFrame(() => w.classList.add('on'));
  drag(w); document.documentElement.classList.add('has-sheet');
  try { history.pushState({ sh: sheets.length }, ''); } catch (e) {}
  setTimeout(() => { const f = $('.sh-body input, .sh-body textarea, .sh-body button, .sheet button', w); if (f && !f.matches('.sh-body input,.sh-body textarea')) $('.sheet', w).focus({ preventScroll: true }); }, 60);
  $('.sheet', w).tabIndex = -1;
  return w;
}
let skipPop = 0;
function close(w = sheets[sheets.length - 1], fromPop) {
  if (!w || !sheets.includes(w)) return; sheets = sheets.filter(x => x !== w);
  if (!fromPop) { try { if (history.state && history.state.sh) { skipPop++; history.back(); } } catch (e) {} }
  w._onclose && w._onclose(); try { w._prev && w._prev.focus && w._prev.focus({ preventScroll: true }); } catch (e) {}
  w.classList.remove('on'); w.classList.add('off');
  setTimeout(() => w.remove(), 260);
  if (!sheets.length) document.documentElement.classList.remove('has-sheet');
}
function drag(w) {
  const sh = $('.sheet', w); let y0 = null, t0 = 0, dy = 0;
  sh.addEventListener('pointerdown', e => { if (!e.target.closest('.grab,.sh-head') || y0 !== null) return; y0 = e.clientY; t0 = Date.now(); sh.setPointerCapture(e.pointerId); sh.style.transition = 'none'; });
  sh.addEventListener('pointermove', e => { if (y0 === null) return; dy = e.clientY - y0; sh.style.transform = `translateY(${dy > 0 ? dy : dy / 6}px)`; });
  const end = () => { if (y0 === null) return; const v = Math.abs(dy) / (Date.now() - t0); sh.style.transition = ''; sh.style.transform = ''; if (dy > 120 || (dy > 0 && v > 0.11)) close(w); y0 = null; dy = 0; };
  sh.addEventListener('pointerup', end); sh.addEventListener('pointercancel', end);
}
function confirmar(txt, ok = 'Aceptar', peligro = false) {
  return new Promise(res => {
    const w = sheet(`<p class="dlg-txt">${esc(txt)}</p><div class="dlg-row"><button class="btn ghost" data-r="0">Cancelar</button><button class="btn ${peligro ? 'danger' : 'solid'}" data-r="1">${esc(ok)}</button></div>`, { cls: 'dlg', title: 'Mallas' });
    let done = false; const fin = v => { if (!done) { done = true; res(v); } };
    w._onclose = () => fin(false);
    w.addEventListener('click', e => { const b = e.target.closest('[data-r]'); if (b) { fin(b.dataset.r === '1'); close(w); } });
  });
}
let tt;
function toast(t) { const el = $('#toast'); el.textContent = t; el.classList.add('on'); clearTimeout(tt); tt = setTimeout(() => el.classList.remove('on'), 2200); }

/* ---------- pantallas ---------- */
const R = {};
R.portada = () => `<div class="portada">
  <div class="po-mark">${SK.logo ? SK.logo() : 'M'}</div>
  <h1 class="po-t">Mallas</h1>
  <p class="po-s">Tu malla, tu promedio y tu horario. Elige tu carrera para empezar.</p>
  <div class="po-list">${C.MD.progs.map(p => `<button class="po-item" data-act="prog" data-id="${p.id}"><span>${esc(p.nombre)}</span><small>${p.sem.reduce((a, s) => a + s.mat.length, 0)} materias</small>${ic('chev', 18)}</button>`).join('')}</div>
  <p class="po-note">Hecha por estudiantes para estudiantes. No es una app oficial de la universidad y no tiene ánimo de lucro.</p><a class="opts-link" href="index.html">Ver las 3 opciones de diseño</a></div>`;

R.cardMat = m => { const e = C.estado(m); return `<div role="button" tabindex="0" class="mat k-${C.catK(m)} e-${e}" data-act="mat" data-id="${m.id}" aria-label="${esc(m.n)}, ${C.EST[e]}. Toca para marcar aprobada"><span class="mat-n">${esc(m.n)}</span><span class="mat-m"><b>${m.c} cr</b><i>${C.EST[e]}</i></span><button class="mat-dots" data-act="det" data-id="${m.id}" aria-label="Detalle de ${esc(m.n)}">${ic('dots', 16)}</button></div>`; };
R.semTxt = s => `${s.ap}/${s.l.length} · ${s.c} cr`;
R.vals = () => { const r = C.resumen(), p = C.papa(), v = { c: r.c, pct: r.pct + '%', ap: r.ap, dis: r.dis, disc: r.disc, papa: n2(p.v), n: r.n, pc: r.pct / 100 }; r.porCat.forEach(x => { v[x.k[0] + 'c'] = x.c + '/' + x.t; v[x.k[0] + 'p'] = x.t ? x.c / x.t : 0; }); return v; };
R.sems = () => { const ms = C.all(), out = []; for (let i = 1; i <= 10; i++) { const l = ms.filter(m => C.semOf(m) === i); if (l.length) out.push({ i, l, c: l.reduce((a, m) => a + m.c, 0), ap: l.filter(m => S.ap[m.id]).length }); } return out; };
R.mallaTools = () => `<div class="tools"><button class="chip" data-act="buscar">${ic('search', 16)} Buscar</button><button class="chip ${S.plan ? 'on' : ''}" data-act="plan">${ic('route', 16)} Planificar</button><button class="chip ${S.conex ? 'on' : ''}" data-act="conex">${ic('link', 16)} Conexiones</button><button class="chip" data-act="reset">${ic('refresh', 16)} Reiniciar</button></div>`;
R.leyenda = () => `<div class="ley">${['dis', 'par', 'blo', 'rep', 'ap'].map(k => `<span class="ley-i e-${k}"><i></i>${C.EST[k]}</span>`).join('')}</div>`;
R.hint = '<p class="hint">Toca una materia para marcarla como aprobada; usa ⋮ para ver requisitos, cupos o marcarla reprobada.</p>';

R.detalle = id => {
  const m = C.byId(id); if (!m) return '<p class="mut">No se encontró la materia.</p>'; const e = C.estado(m), des = C.desbloquea(id), gs = C.grupos(m.cod, m.n);
  return `<div class="det k-${C.catK(m)} e-${e}"><div class="det-top"><span class="tag">${esc(m.cat)}</span><h2>${esc(m.n)}</h2><p>${m.cod ? 'Código ' + esc(m.cod) + ' · ' : ''}${m.c} créditos · Semestre ${C.semOf(m)}</p><span class="pill e-${e}">${C.EST[e]}</span></div>
  <div class="det-act"><button class="btn solid" data-act="ap" data-id="${id}">${ic('check', 18)} ${S.ap[id] ? 'Quitar aprobada' : 'Marcar aprobada'}</button><button class="btn ghost" data-act="rep" data-id="${id}">${S.rep[id] ? 'Quitar reprobada' : 'Marcar reprobada'}</button></div>
  ${S.plan ? `<h4>Mover a semestre</h4><div class="seg">${Array.from({ length: 10 }, (_, i) => `<button class="${C.semOf(m) === i + 1 ? 'on' : ''}" data-act="mover" data-id="${id}" data-s="${i + 1}">${i + 1}</button>`).join('')}</div>` : ''}
  <h4>Requisitos</h4>${m.r.length ? `<ul class="reqs">${m.r.map(r => `<li class="${C.reqOk(r) ? 'ok' : ''}">${ic(C.reqOk(r) ? 'check' : 'x', 16)}${esc(C.reqTxt(r))}</li>`).join('')}</ul>` : '<p class="mut">No tiene requisitos.</p>'}
  <h4>Desbloquea</h4>${des.length ? `<div class="mini">${des.map(d => `<button class="chip" data-act="det" data-id="${d.id}">${esc(d.n)}</button>`).join('')}</div>` : '<p class="mut">No es requisito de otra materia.</p>'}
  <h4>Grupos y cupos</h4>${gs.map(g => R.grupo(m.cod, m.n, m.c, g)).join('')}${EJ}
  <h4>Reseñas de profesores</h4>${R.resenas(m)}</div>`;
};
R.grupo = (cod, n, c, g) => `<div class="grp"><div><b>Grupo ${g.g}</b><span>${esc(g.prof)}</span><small>${g.bloques.map(b => `${C.DIAS[b.d]} ${b.h}–${b.f}`).join(' · ')} · Aula ${esc(g.aula)}</small></div><div class="grp-r"><span class="cupo ${g.libres < 4 ? 'poco' : ''}">${g.libres}/${g.cupo}</span><button class="btn small" data-act="horadd" data-cod="${esc(cod)}" data-n="${esc(n)}" data-c="${c}" data-g="${g.g}">${ic('plus', 16)} Horario</button></div></div>`;
R.resenas = m => { const h = C.hash(m.n), st = 3 + h % 3; return `<div class="rev"><div class="rev-h"><b>${esc(C.grupos(m.cod, m.n)[0].prof)}</b><span>${'★'.repeat(st)}${'☆'.repeat(5 - st)}</span></div><p>${['Explica con calma y los parciales se parecen a los talleres.', 'Exigente, pero responde dudas por correo.', 'Las clases van rápido; conviene leer antes.'][h % 3]}</p></div><p class="ej">Reseñas de ejemplo: en la app son anónimas y vienen del servidor.</p>`; };

R.promedio = () => { const p = C.papa(); return `<section class="sum"><div class="sum-big"><b data-pb="papa">${n2(p.v)}</b><span>PAPA acumulado</span></div><div class="kpis two"><div><b data-pb="c">${p.c}</b><span>créditos cursados</span></div><div><b>${S.hist.length}</b><span>semestres</span></div></div></section>
  <section class="card"><label class="row-t"><span>¿Te tocó hacer nivelación?</span><input type="checkbox" class="sw" data-act="niv" ${S.niv ? 'checked' : ''}></label>${S.niv ? `<p class="mut">Se guardan aparte y no cuentan en el PAPA.</p>${R.filas('niv', S.nivMats)}` : ''}</section>
  ${S.hist.map((s, i) => `<section class="card hs"><header><input class="h-name" data-f="sem" data-i="${i}" value="${esc(s.nombre)}" aria-label="Nombre del semestre"><span class="papi" data-papi="${i}">PAPI ${n2(C.papi(s))}</span><button class="icon-btn" data-act="delsem" data-i="${i}" aria-label="Eliminar semestre">${ic('trash', 18)}</button></header>${R.filas(i, s.mats)}</section>`).join('')}
  <button class="btn add" data-act="addsem">${ic('plus', 18)} Añadir semestre</button>`; };
R.filas = (i, ms) => `<div class="filas"><div class="fila th"><span>Materia</span><span>Cr</span><span>Nota</span><span></span></div>${ms.map((m, j) => `<div class="fila"><input data-f="n" data-i="${i}" data-j="${j}" value="${esc(m.n)}" placeholder="Materia" aria-label="Materia"><input data-f="c" data-i="${i}" data-j="${j}" value="${esc(m.c)}" inputmode="numeric" aria-label="Créditos"><input data-f="nota" data-i="${i}" data-j="${j}" value="${esc(m.nota)}" inputmode="decimal" placeholder="0–5" aria-label="Nota de 0 a 5"><button class="icon-btn" data-act="delmat" data-i="${i}" data-j="${j}" aria-label="Quitar">${ic('x', 16)}</button></div>`).join('')}<button class="btn ghost small" data-act="addmat" data-i="${i}">${ic('plus', 16)} Materia</button></div>`;

R.agr = () => {
  const ms = C.all();
  if (S.prog === 'quimica' || !S.prog) return C.MD.agrIQ.filter(a => a.materias).map(a => ({ t: a.title, type: a.type, req: a.req, mats: a.materias.map(x => { const mm = ms.find(m => m.cod === x.id); return { id: mm ? mm.id : 'o:' + x.id, n: x.n, c: x.c, ob: x.ob, ap: mm ? !!S.ap[mm.id] : !!S.ap['o:' + x.id] }; }) }));
  const g = {}; ms.filter(m => m.cat !== 'Libre').forEach(m => { (g[m.agr || m.cat] = g[m.agr || m.cat] || { t: m.agr || m.cat, type: m.cat === 'Disciplinar' ? 'disciplinar' : 'fundamentacion', mats: [] }).mats.push({ id: m.id, n: m.n, c: m.c, ob: true, ap: !!S.ap[m.id] }); });
  return Object.values(g).map(a => Object.assign(a, { req: a.mats.reduce((s, m) => s + m.c, 0) }));
};
R.programa = () => `<p class="lead">Cuánto llevas de cada agrupación del plan. Toca una materia para marcarla.</p>${R.agr().map(a => { const c = a.mats.filter(m => m.ap).reduce((s, m) => s + m.c, 0), pc = Math.min(100, Math.round(c / (a.req || 1) * 100)); return `<section class="card agr t-${a.type}"><header><h3>${esc(a.t.charAt(0) + a.t.slice(1).toLowerCase())}</h3><span>${c}/${a.req} cr</span></header><div class="bar"><i style="--p:${pc / 100}"></i></div><ul class="agr-l">${a.mats.map(m => `<li><button class="agr-m ${m.ap ? 'ap' : ''}" data-act="agrm" data-id="${m.id}"><i>${ic('check', 14)}</i><span>${esc(m.n)}</span><small>${m.c} cr${m.ob ? '' : ' · optativa'}</small></button></li>`).join('')}</ul></section>`; }).join('')}${S.prog === 'quimica' ? `<section class="card agr"><h3>Profundización</h3><p class="mut">Estas asignaturas están en la Tabla 19 del Proyecto Educativo del Programa. Se sugiere cursarlas como parte de la libre elección, y en ellas existe la opción de práctica estudiantil.</p></section>` : ''}`;

let lq = '', lsolo = false, lf = 0;
R.libList = () => C.LIBRE.filter(x => (!lsolo || x.prog) && (lf === 0 || C.hash(x.n) % 2 === lf - 1) && (x.n + x.cod).toLowerCase().includes(lq.toLowerCase()));
R.libItems = l => l.map(x => `<button class="lib-i ${x.prog ? '' : 'np'}" data-act="libi" data-cod="${x.cod}"><b>${esc(x.n)}</b><span>${x.cod} · ${x.c} cr${x.prog ? '' : ' · sin programar'}</span>${ic('chev', 18)}</button>`).join('');
R.libre = () => { const l = R.libList(); return `<div class="lib-bar"><select id="lf" aria-label="Catálogo">${['Sede Bogotá · todas', '2CLE · Componente de libre elección', '4CLE · Componente de libre elección'].map((t, i) => `<option value="${i}" ${lf === i ? 'selected' : ''}>${t}</option>`).join('')}</select><div class="field">${ic('search', 18)}<input id="lq" value="${esc(lq)}" placeholder="Buscar por nombre o código" data-act="lq"></div><label class="row-t small"><span>Ocultar sin programar</span><input type="checkbox" class="sw" data-act="lsolo" ${lsolo ? 'checked' : ''}></label></div>
  <p class="mut cnt">${l.length} materias</p><div class="lib">${R.libItems(l)}</div>${EJ}`; };

R.horario = () => { const p = C.horPlan(), ch = C.choques(), cr = p.reduce((a, x) => a + +x.c, 0), H0 = 6, H1 = 22;
  const blk = p.flatMap((it, k) => it.g.bloques.map(b => { const cl = ch.some(([a, c]) => (a.it === it && a.d === b.d && a.h === b.h) || (c.it === it && c.d === b.d && c.h === b.h)); return `<div class="blk c${k % 6} ${cl ? 'clash' : ''}" style="--d:${b.d};--h:${b.h - H0};--l:${b.f - b.h}"><b>${esc(it.n)}</b><small>${b.h}–${b.f}</small></div>`; })).join('');
  return `<div class="plans">${['A', 'B', 'C'].map(k => `<button class="${S.hor.plan === k ? 'on' : ''}" data-act="hplan" data-k="${k}">Plan ${k}<small>${S.hor[k].length}</small></button>`).join('')}</div>
  <div class="field">${ic('search', 18)}<input id="hq" placeholder="Agregar materia por nombre o código" data-act="hq" autocomplete="off"></div><div id="hsug" class="sug"></div>
  <div class="h-sum"><span>${p.length} materias · ${cr} créditos</span><span class="h-tools"><button class="icon-btn" data-act="hcopy" aria-label="Copiar">${ic('copy', 18)}</button><button class="icon-btn" data-act="hclear" aria-label="Vaciar">${ic('trash', 18)}</button></span></div>
  ${ch.length ? `<div class="warn">${ic('alert', 18)} ${ch.length} choque${ch.length > 1 ? 's' : ''}: ${ch.map(([a, b]) => `${esc(a.it.n)} y ${esc(b.it.n)} el ${C.DIAS[a.d]}`).join('; ')}</div>` : ''}
  <div class="cal" style="--rows:${H1 - H0}"><div class="cal-h"><span></span>${C.DIAS.map(d => `<span>${d}</span>`).join('')}</div><div class="cal-b"><div class="cal-t">${Array.from({ length: H1 - H0 }, (_, i) => `<span>${H0 + i}</span>`).join('')}</div><div class="cal-g">${blk}</div></div></div>
  ${p.length ? `<ul class="h-list">${p.map((it, k) => `<li class="c${k % 6}"><i></i><div><b>${esc(it.n)}</b><small>Grupo ${it.g.g} · ${esc(it.g.prof)} · ${it.c} cr</small></div><button class="icon-btn" data-act="hdel" data-cod="${esc(C.hkey(it))}" aria-label="Quitar ${esc(it.n)}">${ic('x', 16)}</button></li>`).join('')}</ul>` : '<p class="empty">Busca una materia arriba o toca «Horario» en el detalle de una materia de la malla.</p>'}${EJ}`; };

let calM = null;
R.info = () => { const a = C.semActual(), ev = C.eventos(), t = C.hoy(); if (!calM) calM = new Date(t.getFullYear(), t.getMonth(), 1);
  const y = calM.getFullYear(), mo = calM.getMonth(), dim = new Date(y, mo + 1, 0).getDate(), off = (new Date(y, mo, 1).getDay() + 6) % 7;
  const evd = d => ev.filter(e => e.f ? d >= e.d && d <= e.f : +e.d === +d);
  const prox = ev.filter(e => (e.f || e.d) >= t).slice(0, 6);
  const pct = Math.round(a.semana / a.s.semanas * 100);
  return `<section class="hero-sem"><span class="tag">Semestre ${esc(a.s.nombre)}</span><h2>${a.antes ? 'Empieza el ' + C.fmt(C.pD(a.s.inicio)) : a.despues ? 'Clases terminadas' : 'Semana ' + a.semana + ' de ' + a.s.semanas}</h2><div class="bar"><i style="--p:${a.antes ? 0 : a.despues ? 1 : pct / 100}"></i></div><p>${a.despues ? 'Notas al 100% hasta el ' + C.fmt(C.pD(a.s.cierreFin)) : 'Clases hasta el ' + C.fmt(C.pD(a.s.fin))}</p></section>
  <section class="card"><header class="cal-nav"><button class="icon-btn" data-act="mes" data-d="-1" aria-label="Mes anterior">${ic('chev', 18)}</button><h3>${cap(calM.toLocaleDateString('es-CO', { month: 'long', year: 'numeric' }))}</h3><button class="icon-btn" data-act="mes" data-d="1" aria-label="Mes siguiente">${ic('chev', 18)}</button></header>
  <div class="month">${['L', 'M', 'M', 'J', 'V', 'S', 'D'].map(d => `<b>${d}</b>`).join('')}${'<span></span>'.repeat(off)}${Array.from({ length: dim }, (_, i) => { const d = new Date(y, mo, i + 1), es = evd(d); return `<span class="${+d === +t ? 'hoy' : ''} ${es.length ? 'ev' : ''}" style="${es.length ? '--ev:' + C.MD.ev[es[0].t].c : ''}" title="${esc(es.map(e => C.MD.ev[e.t].n).join(', '))}">${i + 1}</span>`; }).join('')}</div></section>
  <section class="card"><h3>Próximas fechas</h3><ul class="evs">${prox.map(e => `<li><i style="background:${C.MD.ev[e.t].c}"></i><span>${esc(C.MD.ev[e.t].n)}</span><small>${C.fmt(e.d)}${e.f ? ' – ' + C.fmt(e.f) : ''}</small></li>`).join('')}</ul></section>
  <section class="card emerg"><h3>${ic('alert', 18)} En caso de emergencia</h3><p>Dentro del campus: Servicio de Atención Prioritaria, Edificio de Genética.</p><ul class="tel"><li><span>Salud mental · CPRAE</span><a href="tel:6013165000,88888">(601) 316 5000 ext. 88888</a></li><li><span>Póliza estudiantil · Positiva</span><a href="tel:018000111170">#533 · 018000 111170</a></li><li><span>Emergencias Bogotá</span><a href="tel:123">123</a></li><li><span>Línea 106 · salud mental</span><a href="tel:106">106</a></li></ul><p class="mut">Verifica siempre en los canales oficiales.</p></section>
  <section class="card"><h3>Trámites</h3><a class="lnk" href="https://procesofibog.unal.edu.co" target="_blank" rel="noopener"><div><b>Cupo FIBOG · sobrecupo</b><span>procesofibog.unal.edu.co</span></div>${ic('chev', 18)}</a></section>
  <section class="card"><header class="row-t"><h3>Mis enlaces</h3><button class="btn small" data-act="addlink">${ic('plus', 16)} Guardar</button></header>${S.links.length ? S.links.map((l, i) => `<div class="lnk"><a href="${esc(/^https?:\/\//.test(l.u) ? l.u : 'https://' + l.u)}" target="_blank" rel="noopener"><b>${esc(l.t)}</b><span>${esc(l.u)}</span></a><button class="icon-btn" data-act="dellink" data-i="${i}" aria-label="Quitar">${ic('x', 16)}</button></div>`).join('') : '<p class="mut">Guarda aquí los enlaces que más usas.</p>'}</section>
  <section class="card"><h3>${ic('save', 18)} Respaldo</h3><p class="mut">Tu avance vive en este teléfono. Guárdalo para pasarlo a otro o no perderlo.</p><div class="dlg-row"><button class="btn solid" data-act="export">Copiar respaldo</button><button class="btn ghost" data-act="import">Restaurar</button></div></section>
  <section class="card thanks"><h3>${ic('heart', 18)} Gracias</h3><p>A los amigos que probaron cada versión y encontraron los errores que nadie más vio.</p></section><p class="po-note">Mallas es hecha por estudiantes para estudiantes, sin ánimo de lucro. No es una app oficial de la universidad.</p>`; };

R.ajustes = () => `<div class="set">
  <div class="set-g">${[['theme', 'moon', 'Tema', { auto: 'Automático', light: 'Claro', dark: 'Oscuro' }[S.theme]], ['personal', 'palette', 'Personalizar', ''], ['cambiar', 'swap', 'Cambiar de carrera', C.prog().nombre.replace('Ingeniería ', 'Ing. ')], ['respaldo', 'save', 'Respaldo', '']].map(R.setRow).join('')}</div>
  <div class="set-g">${[['novedades', 'bell', 'Novedades', ''], ['coment', 'msg', 'Comentarios', ''], ['cafe', 'coffee', 'Invítame un café', '']].map(R.setRow).join('')}</div>
  <div class="set-g">${[['upd', 'down', 'Buscar actualizaciones', ''], ['ver', 'info', 'Versión', '0.2.0 · prototipo']].map(R.setRow).join('')}</div>
  <a class="opts-link" href="index.html">Ver las 3 opciones de diseño</a><p class="po-note">Mallas es hecha por estudiantes para estudiantes, sin ánimo de lucro. No es una app oficial de la universidad.</p></div>`;
R.setRow = ([k, i, t, v]) => `<button class="set-r" data-act="set" data-k="${k}"><span class="set-i si-${k}">${ic(i, 18)}</span><span class="set-t">${t}</span><span class="set-v">${esc(v)}</span>${ic('chev', 16)}</button>`;

/* ---------- actualizador (simulado) ---------- */
function upd() {
  const w = sheet('<div class="upd" id="upd"></div>', { title: 'Actualizaciones', cls: 'up' }), box = $('#upd', w);
  const st = (h) => { box.innerHTML = h; };
  st(`<div class="upd-ic spin">${ic('refresh', 28)}</div><h3>Buscando…</h3><p class="mut">Simulación: en la app revisa las versiones publicadas en GitHub.</p>`);
  setTimeout(() => { if (!box.isConnected) return; st(`<div class="upd-ic">${ic('down', 28)}</div><h3>Versión 0.2.1 disponible</h3><ul class="notes"><li>Pantallas más rápidas al cambiar de pestaña</li><li>Arreglo en el horario con choques de sábado</li><li>Fechas del semestre 2027-1</li></ul><p class="mut">Pesa 3,1 MB. Tus datos se quedan como están.</p><div class="dlg-row"><button class="btn ghost" data-act="close">Más tarde</button><button class="btn solid" id="dl">Descargar</button></div>`);
    $('#dl', box).onclick = () => { let p = 0; st(`<div class="upd-ic">${ic('down', 28)}</div><h3>Descargando</h3><div class="bar big"><i id="pg" style="--p:0"></i></div><p class="mut" id="pt">0 %</p>`);
      const iv = setInterval(() => { p = Math.min(100, p + 7 + Math.random() * 9); const g = $('#pg', box); if (!g) return clearInterval(iv); g.style.setProperty('--p', p / 100); $('#pt', box).textContent = Math.round(p) + ' %'; if (p >= 100) { clearInterval(iv); st(`<div class="upd-ic ok">${ic('check', 28)}</div><h3>Lista para instalar</h3><p class="mut">Android te pedirá confirmar la instalación. En este prototipo no se instala nada.</p><div class="dlg-row"><button class="btn solid" data-act="close">Instalar</button></div>`); } }, 220); };
  }, 1300);
}

/* ---------- navegación ---------- */
let tab = 'malla';
function head() { return SK.head ? SK.head(tab) : `<div class="top-l"><span class="top-k">${esc(C.prog().nombre)}</span><h1>${TITLES[tab]}</h1></div><button class="icon-btn glass" data-act="ajustes" aria-label="Ajustes">${ic('gear')}</button>`; }
function dock() { return TABS.map(([k, l]) => `<button class="tab ${k === tab ? 'on' : ''}" data-act="tab" data-k="${k}" aria-label="${l}" ${k === tab ? 'aria-current="page"' : ''}><span class="tab-i">${ic(k, 22)}</span><span class="tab-l">${l}</span></button>`).join('') + '<span class="lens" aria-hidden="true"></span>'; }
function render(dir = 0) {
  const app = $('#app'); applyTheme();
  if (!S.prog) { app.classList.add('first'); $('#view').innerHTML = R.portada(); $('#top').innerHTML = ''; return; }
  app.classList.remove('first');
  $('#top').innerHTML = head(); const dk = $('#dock'); if (!dk.children.length) dk.innerHTML = dock(); else $$('.tab', dk).forEach(t => { const on = t.dataset.k === tab; t.classList.toggle('on', on); on ? t.setAttribute('aria-current', 'page') : t.removeAttribute('aria-current'); }); lens(); setTimeout(lens, 480);
  const v = $('#view'); v.innerHTML = (SK[tab] || R[tab])(); v.dataset.tab = tab;
  if (dir) { v.classList.remove('in'); v.style.setProperty('--dir', dir); void v.offsetWidth; v.classList.add('in'); }
  document.documentElement.dataset.tab = tab;
  SK.after && SK.after(tab);
}
function lens() { const on = $('#dock .tab.on'), L = $('#dock .lens'); if (on && L) { L.style.width = on.offsetWidth + 'px'; L.style.transform = `translateX(${on.offsetLeft}px)`; } }
function go(k) { if (k === tab) { top0(); return; } const d = TABS.findIndex(t => t[0] === k) > TABS.findIndex(t => t[0] === tab) ? 1 : -1; tab = k; history.replaceState(null, '', '#' + k); vib(6); scrollTo(0, 0); render(d); }
function rerender() { const y = scrollY; render(); scrollTo(0, y); }
function applyTheme() { const d = S.theme === 'dark' || (S.theme === 'auto' && matchMedia('(prefers-color-scheme: dark)').matches); document.documentElement.classList.toggle('dark', d); const m = $('meta[name=theme-color]'); if (m) m.content = getComputedStyle(document.body).getPropertyValue('--bg').trim() || (d ? '#111' : '#fff'); }
const calm = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
const top0 = () => scrollTo({ top: 0, behavior: calm() ? 'auto' : 'smooth' });

/* ---------- acciones ---------- */
const A = {
  tab: b => go(b.dataset.k), close: () => close(), ajustes: () => sheet(R.ajustes(), { title: 'Ajustes', cls: 'aj' }),
  prog: b => { S.prog = b.dataset.id; S.mov = {}; save(); SK.onProg && SK.onProg(); tab = 'malla'; render(1); if (sheets.length) sheets.slice().forEach(w => close(w)); toast(C.prog().nombre); },
  mat: (b, e) => { if (e.target.closest('.mat-dots')) return A.det(b); if (S.conex) return conex(b.dataset.id); C.toggleAp(b.dataset.id); vib(); patchMalla(); },
  det: b => { const s = sheets.find(w => w.classList.contains('dt')); if (s) close(s); sheet((SK.detalle || R.detalle)(b.dataset.id), { cls: 'dt', title: ' ' }); },
  ap: b => { C.toggleAp(b.dataset.id); vib(); refreshDet(b.dataset.id); patchMalla(); },
  rep: b => { C.setRep(b.dataset.id); vib(); refreshDet(b.dataset.id); patchMalla(); },
  mover: b => { const m = C.byId(b.dataset.id), s = +b.dataset.s; if (s === m.sem) delete S.mov[m.id]; else S.mov[m.id] = s; save(); refreshDet(m.id); rerender(); toast('Movida al semestre ' + s); },
  plan: () => { S.plan = !S.plan; save(); rerender(); toast(S.plan ? 'Planificar: abre una materia para moverla de semestre' : 'Planificar apagado'); },
  conex: () => { S.conex = !S.conex; save(); rerender(); toast(S.conex ? 'Conexiones: toca una materia para ver qué pide y qué abre' : 'Conexiones apagadas'); },
  reset: async () => { if (await confirmar('¿Reiniciar el estado manual de la malla? Se quitan aprobadas, reprobadas y movimientos.', 'Reiniciar', true)) { S.ap = {}; S.rep = {}; S.mov = {}; save(); rerender(); toast('Malla reiniciada'); } },
  buscar: () => { const w = sheet(`<div class="field">${ic('search', 18)}<input id="sq" placeholder="Nombre o código" autocomplete="off"></div><div id="sr" class="sr"></div>`, { title: 'Buscar materia', cls: 'bs' }); const i = $('#sq', w), out = $('#sr', w); const f = () => { const q = i.value.toLowerCase(); out.innerHTML = C.all().filter(m => !q || (m.n + m.cod).toLowerCase().includes(q)).slice(0, 40).map(m => `<button class="sr-i" data-act="det" data-id="${m.id}"><span class="dot k-${C.catK(m)}"></span><b>${esc(m.n)}</b><small>Sem ${C.semOf(m)} · ${C.EST[C.estado(m)]}</small></button>`).join(''); }; i.oninput = f; f(); setTimeout(() => i.focus(), 280); },
  horadd: b => { const g = C.grupos(b.dataset.cod, b.dataset.n).find(x => x.g === +b.dataset.g); C.horAdd(b.dataset.cod, b.dataset.n, b.dataset.c, g); vib(); toast(`Agregada al plan ${S.hor.plan}`); if (tab === 'horario') rerender(); if (sheets.length && !sheets[sheets.length - 1].classList.contains('dt')) close(); },
  niv: b => { S.niv = b.checked; if (S.niv && !S.nivMats.length) S.nivMats.push({ n: 'Matemáticas Básicas', c: 4, nota: '' }); save(); rerender(); },
  addsem: () => { const n = S.hist.length; S.hist.push({ id: 's' + Date.now(), nombre: `Semestre ${n + 1}`, mats: [{ n: '', c: 3, nota: '' }] }); save(); rerender(); scrollTo({ top: document.body.scrollHeight, behavior: calm() ? 'auto' : 'smooth' }); },
  delsem: async b => { if (await confirmar('¿Eliminar este semestre y todas sus notas?', 'Eliminar', true)) { S.hist.splice(+b.dataset.i, 1); save(); rerender(); } },
  addmat: b => { lista(b.dataset.i).push({ n: '', c: 3, nota: '' }); save(); rerender(); },
  delmat: b => { lista(b.dataset.i).splice(+b.dataset.j, 1); save(); rerender(); },
  agrm: b => { C.toggleAp(b.dataset.id); vib(); rerender(); },
  lsolo: b => { lsolo = b.checked; libPatch(); },
  libi: b => { const x = C.LIBRE.find(l => l.cod === b.dataset.cod); sheet(`<div class="det k-L"><div class="det-top"><span class="tag">Libre elección</span><h2>${esc(x.n)}</h2><p>Código ${x.cod} · ${x.c} créditos</p></div>${x.prog ? `<h4>Grupos</h4>${C.grupos(x.cod, x.n).map(g => R.grupo(x.cod, x.n, x.c, g)).join('')}` : '<p class="mut">Esta materia no está programada este semestre.</p>'}${EJ}</div>`, { cls: 'dt', title: ' ' }); },
  hplan: b => { S.hor.plan = b.dataset.k; save(); rerender(); },
  hdel: b => { const p = C.horPlan(), i = p.findIndex(x => C.hkey(x) === b.dataset.cod); if (i < 0) return; p.splice(i, 1); save(); rerender(); },
  hclear: async () => { if (C.horPlan().length && await confirmar(`¿Vaciar el plan ${S.hor.plan}?`, 'Vaciar', true)) { S.hor[S.hor.plan] = []; save(); rerender(); } },
  hcopy: () => { const t = C.horPlan().map(x => `${x.n} (G${x.g.g}): ${x.g.bloques.map(b => `${C.DIAS[b.d]} ${b.h}-${b.f}`).join(', ')}`).join('\n') || 'Plan vacío'; copiar(t, 'Horario copiado'); },
  hsel: b => { const it = b.dataset; sheet(`<div class="det"><div class="det-top"><h2>${esc(it.n)}</h2><p>${it.cod ? 'Código ' + esc(it.cod) + ' · ' : ''}${it.c} créditos</p></div><h4>Elige un grupo</h4>${C.grupos(it.cod, it.n).map(g => R.grupo(it.cod, it.n, it.c, g)).join('')}${EJ}</div>`, { cls: 'gs', title: ' ' }); },
  mes: b => { calM = new Date(calM.getFullYear(), calM.getMonth() + +b.dataset.d, 1); rerender(); },
  addlink: () => { const w = sheet(`<form id="lf" class="form"><label>Nombre<input id="lt" required placeholder="Ej. Moodle"></label><label>Dirección<input id="lu" required placeholder="ejemplo.com" inputmode="url"></label><button class="btn solid">Guardar</button></form>`, { title: 'Guardar enlace' }); $('#lf', w).onsubmit = e => { e.preventDefault(); S.links.push({ t: $('#lt', w).value.trim(), u: $('#lu', w).value.trim() }); save(); close(w); rerender(); toast('Enlace guardado'); }; },
  dellink: b => { S.links.splice(+b.dataset.i, 1); save(); rerender(); },
  export: () => copiar(JSON.stringify({ app: 'mallas', v: 1, datos: S }), 'Respaldo copiado. Pégalo en una nota o un chat contigo.'),
  import: () => { const w = sheet(`<form id="if" class="form"><label>Pega aquí tu respaldo<textarea id="it" rows="5" required></textarea></label><button class="btn solid">Restaurar</button></form>`, { title: 'Restaurar respaldo' }); $('#if', w).onsubmit = async e => { e.preventDefault(); try { const j = JSON.parse($('#it', w).value); if (j.app !== 'mallas') throw 0; if (!(await confirmar('Esto reemplaza lo que tienes ahora en el teléfono.', 'Restaurar', true))) return; const n = C.sanear(j.datos); Object.keys(S).forEach(k => delete S[k]); Object.assign(S, n); save(); close(w); SK.onProg && SK.onProg(); render(); toast('Respaldo restaurado'); } catch (x) { toast('Ese texto no es un respaldo de Mallas'); } }; },
  set: b => SET[b.dataset.k](),
  theme: b => { S.theme = b.dataset.v; save(); applyTheme(); $$('.seg [data-act=theme]').forEach(x => x.classList.toggle('on', x === b)); rerender(); },
  opt: b => { location.href = b.dataset.href; }
};
const SET = {
  theme: () => sheet(`<div class="seg big">${[['auto', 'Automático'], ['light', 'Claro'], ['dark', 'Oscuro']].map(([v, l]) => `<button class="${S.theme === v ? 'on' : ''}" data-act="theme" data-v="${v}">${l}</button>`).join('')}</div>`, { title: 'Tema' }),
  personal: () => sheet(`<label class="row-t"><span>Conexiones entre materias</span><input type="checkbox" class="sw" data-act="conex2" ${S.conex ? 'checked' : ''}></label><label class="row-t"><span>Modo planificar</span><input type="checkbox" class="sw" data-act="plan2" ${S.plan ? 'checked' : ''}></label>${SK.personal ? SK.personal() : ''}<p class="mut">Las conexiones no dibujan líneas: al tocar una materia se resalta lo que pide y lo que abre.</p>`, { title: 'Personalizar' }),
  cambiar: () => sheet(`<div class="po-list">${C.MD.progs.map(p => `<button class="po-item ${p.id === S.prog ? 'on' : ''}" data-act="prog" data-id="${p.id}"><span>${esc(p.nombre)}</span>${p.id === S.prog ? ic('check', 18) : ic('chev', 18)}</button>`).join('')}</div>`, { title: 'Cambiar de carrera' }),
  respaldo: () => sheet(`<p class="mut">Copia tu avance como texto para guardarlo o pasarlo a otro teléfono.</p><div class="dlg-row"><button class="btn solid" data-act="export">Copiar respaldo</button><button class="btn ghost" data-act="import">Restaurar</button></div>`, { title: 'Respaldo' }),
  novedades: () => sheet(`<div class="nov"><span class="tag">0.2.0</span><h3>Diseño nuevo</h3><ul class="notes"><li>Pantallas rehechas de cero</li><li>Conexiones sin líneas: resalta lo que pide y abre</li><li>Hojas que se cierran deslizando hacia abajo</li></ul><span class="tag">0.1.13</span><h3>Barra flotante</h3><ul class="notes"><li>Barra de pestañas de vidrio</li><li>Actualizador dentro de la app</li></ul></div>`, { title: 'Novedades' }),
  coment: () => { const w = sheet(`<form id="cf" class="form"><label>¿Qué mejorarías?<textarea id="ct" rows="4" required placeholder="Escribe sin miedo, es anónimo"></textarea></label><button class="btn solid">Enviar</button><p class="mut">En este prototipo el comentario se queda en tu teléfono.</p></form>`, { title: 'Comentarios' }); $('#cf', w).onsubmit = e => { e.preventDefault(); S.coment.push({ t: $('#ct', w).value, d: Date.now() }); save(); close(w); toast('Gracias, comentario guardado'); }; },
  cafe: () => sheet(`<div class="upd"><div class="upd-ic">${ic('coffee', 28)}</div><h3>Invítame un café</h3><p class="mut">Mallas es gratis y sin anuncios. Si te sirvió, un café ayuda a pagar el servidor. En la app este botón abre la página para apoyar.</p></div>`, { title: 'Café' }),
  upd, ver: () => toast('Mallas 0.2.0 · prototipo de diseño')
};
A.conex2 = b => { S.conex = b.checked; save(); rerender(); }; A.plan2 = b => { S.plan = b.checked; save(); rerender(); };
const lista = i => i === 'niv' ? S.nivMats : S.hist[+i].mats;
function copiar(t, msg) { const ok = () => toast(msg), no = () => { sheet(`<p class="mut">Mantén presionado para copiar.</p><textarea class="cp" rows="6" readonly>${esc(t)}</textarea>`, { title: 'Copiar' }); }; try { navigator.clipboard.writeText(t).then(ok, no); } catch (e) { no(); } }
function refreshDet(id) { const w = sheets.find(s => s.classList.contains('dt')); if (w) $('.sh-body', w).innerHTML = (SK.detalle || R.detalle)(id); }
/* al marcar: solo cambian las tarjetas afectadas y los números, así se ven sus transiciones */
function patchMalla() {
  if (tab !== 'malla') return; const card = SK.card || R.cardMat, t = document.createElement('div');
  $$('#view .mat').forEach(el => { const m = C.byId(el.dataset.id); if (!m) return; t.innerHTML = card(m); const n = t.firstElementChild; if (n.className !== el.className || n.innerHTML !== el.innerHTML) { el.className = n.className; el.innerHTML = n.innerHTML; el.setAttribute('aria-label', n.getAttribute('aria-label')); } });
  const v = R.vals(); $$('#view [data-b]').forEach(el => { el.textContent = v[el.dataset.b]; }); $$('#view [data-bp]').forEach(el => el.style.setProperty('--p', v[el.dataset.bp]));
  const ss = R.sems(); $$('#view [data-sem]').forEach(el => { const s = ss.find(x => x.i === +el.dataset.sem); if (s) el.textContent = (SK.semTxt || R.semTxt)(s); }); $$('#view [data-semp]').forEach(el => { const s = ss.find(x => x.i === +el.dataset.semp); if (s) { el.style.setProperty('--p', s.ap / s.l.length * 100 + '%'); el.parentElement.classList.toggle('done', s.ap === s.l.length); } });
  SK.patch && SK.patch(v);
}
function conex(id) { const m = C.byId(id), req = m.r.map(C.ref).filter(Boolean).map(x => x.id); $$('.mat').forEach(el => { const x = el.dataset.id, xm = C.byId(x), r = req.includes(x), d = xm && C.pide(xm, id); el.classList.toggle('cx-self', x === id); el.classList.toggle('cx-req', r); el.classList.toggle('cx-des', !!d); el.classList.toggle('cx-dim', x !== id && !r && !d); }); toast(`${m.n}: pide ${m.r.length}, abre ${C.desbloquea(id).length}`); vib(); }

document.addEventListener('click', e => { const b = e.target.closest('[data-act]'); if (!b) { if (S.conex && !e.target.closest('.sheet')) $$('.mat').forEach(el => el.className = el.className.replace(/ ?cx-\w+/g, '')); return; } const a = A[b.dataset.act]; if (a && b.type !== 'checkbox' && b.tagName !== 'INPUT') { e.preventDefault(); a(b, e); } });
document.addEventListener('change', e => { const b = e.target; if (b.matches('input[type=checkbox][data-act]')) return A[b.dataset.act](b);
  if (b.id === 'lf') { lf = +b.value; libPatch(); return; }
  if (b.dataset.f) { const v = b.value.trim(), f = b.dataset.f; if (f === 'sem') S.hist[+b.dataset.i].nombre = v; else { const m = lista(b.dataset.i)[+b.dataset.j]; if (f === 'n') m.n = v; else { const x = f === 'nota' ? C.nota(v.replace(',', '.')) : C.cr(v); m[f] = x; b.classList.toggle('bad', v !== '' && x === ''); if (v !== '' && x === '') toast(f === 'nota' ? 'La nota va de 0 a 5' : 'Los créditos son un número entero'); } }
    save(); const p = C.papa(); $$('[data-pb=papa]').forEach(x => x.textContent = n2(p.v)); $$('[data-pb=c]').forEach(x => x.textContent = p.c); $$('[data-papi]').forEach(x => { const s = S.hist[+x.dataset.papi]; if (s) x.textContent = 'PAPI ' + n2(C.papi(s)); }); } });
function libPatch() { const l = R.libList(), box = $('.lib'), c = $('.cnt'); if (box) box.innerHTML = R.libItems(l); if (c) c.textContent = l.length + ' materias'; }
document.addEventListener('input', e => { const b = e.target;
  if (b.id === 'lq') { lq = b.value; libPatch(); }
  if (b.id === 'hq') { const q = b.value.toLowerCase(), box = $('#hsug'); if (!q) { box.innerHTML = ''; return; } const src = C.all().filter(m => m.cat !== 'Libre').map(m => ({ cod: m.cod, n: m.n, c: m.c })).concat(C.LIBRE.filter(x => x.prog)); box.innerHTML = src.filter(x => (x.n + x.cod).toLowerCase().includes(q)).slice(0, 6).map(x => `<button data-act="hsel" data-cod="${esc(x.cod)}" data-n="${esc(x.n)}" data-c="${x.c}">${esc(x.n)}<small>${esc(x.cod)}</small></button>`).join(''); } });
addEventListener('keydown', e => { if (e.key === 'Escape' && sheets.length) return close(); const b = e.target.closest && e.target.closest('[role=button][data-act]'); if (b && e.target === b && (e.key === 'Enter' || e.key === ' ')) { e.preventDefault(); A[b.dataset.act](b, e); } });
addEventListener('popstate', () => { if (skipPop) { skipPop--; return; } if (sheets.length) close(sheets[sheets.length - 1], true); });
addEventListener('resize', lens);
document.fonts && document.fonts.ready.then(lens);
try { const roDock = new ResizeObserver(lens); roDock.observe($('#dock')); } catch (e) {}
matchMedia('(prefers-color-scheme: dark)').addEventListener('change', applyTheme);
const h = location.hash.slice(1); if (TABS.some(t => t[0] === h)) tab = h;
window.UI = { cap, R, ic, esc, sheet, close, toast, confirmar, render, go, get tab() { return tab; }, n2, TABS, TITLES };
render();
})();
