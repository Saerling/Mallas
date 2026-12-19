/* Opción D · Andén: la voz de Paradero (Geist, etiquetas en mono, insignias con marca de color, puntos de estado),
   la forma de iOS (título grande que se encoge, hojas, barra flotante) y la estética de Mochy (negro puro, tarjetas muy redondas, mini barra). */
(() => {
const { esc } = { esc: s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c])) };
const ic = (k, s) => UI.ic(k, s);
let semF = 0; // 0 = todas
const code = m => /^[A-Z0-9]{1,6}$/.test(m.id) ? m.id : m.cod ? m.cod : m.n.split(/\s+/).filter(w => w.length > 2).slice(0, 2).map(w => w[0]).join('').toUpperCase();
const CATN = { F: 'Fundamentación', D: 'Disciplinar', L: 'Libre elección', N: 'Otra' };
const badge = (m, cls = '') => `<span class="bdg ${cls}"><i class="mk k-${C.catK(m)}"></i>${esc(code(m))}</span>`;
const DOT = { ap: 'ok', dis: 'ink', par: 'late', rep: 'alert', blo: 'off' };
const estado = e => `<span class="st st-${e}"><i class="sd ${DOT[e]}"></i>${C.EST[e]}</span>`;
const TT = { malla: 'Tu malla', promedio: 'Promedio', programa: 'Programa', libre: 'Libre elección', horario: 'Horario', info: 'Info' };
const EB = { malla: () => C.prog().nombre, promedio: () => 'Calculadora histórica', programa: () => 'Por agrupaciones', libre: () => 'Catálogo del SIA', horario: () => 'Plan ' + C.S.hor.plan, info: () => 'Semestre ' + C.semActual().s.nombre };
const saludo = () => { const h = new Date().getHours(); return h < 12 ? 'Buenos días' : h < 19 ? 'Buenas tardes' : 'Buenas noches'; };

window.SKIN = {
  logo: () => `<span class="d-mark"><svg viewBox="0 0 48 48" width="56" height="56" aria-hidden="true"><rect width="48" height="48" rx="14" fill="currentColor"/>${Array.from({ length: 24 }, (_, i) => { const a = i / 24 * Math.PI * 2; return `<line x1="${24 + Math.cos(a) * 17}" y1="${24 + Math.sin(a) * 17}" x2="${24 + Math.cos(a) * (i % 6 ? 18.5 : 20)}" y2="${24 + Math.sin(a) * (i % 6 ? 18.5 : 20)}" stroke="var(--bg)" stroke-width="1.2" stroke-linecap="round"/>`; }).join('')}<rect x="17" y="17" width="6" height="6" rx="1" fill="var(--bg)"/><circle cx="28" cy="20" r="3" fill="var(--bg)"/><rect x="16.5" y="26.5" width="6" height="6" rx="1" transform="rotate(45 19.5 29.5)" fill="var(--bg)"/><rect x="26" y="27" width="6" height="5" rx="2.5" fill="var(--bg)" opacity=".5"/></svg></span>`,
  head: tab => `<span class="nav-t" aria-hidden="true">${TT[tab]}</span><button class="icon-btn round" data-act="ajustes" aria-label="Ajustes">${ic('gear', 20)}</button>`,
  title: tab => `<header class="lt"><span class="eb">${esc(tab === 'malla' ? saludo() + ' · ' + C.prog().nombre : EB[tab]())}</span><h1>${TT[tab]}</h1></header>`,
  card(m) {
    const e = C.estado(m);
    const hint = C.S.conex ? 'Toca para ver qué pide y qué abre' : e === 'ap' ? 'Toca para quitarla de aprobadas' : 'Toca para marcarla aprobada';
    return `<div role="button" tabindex="0" class="mat row k-${C.catK(m)} e-${e}" data-act="mat" data-id="${m.id}" aria-label="${esc(m.n)}, ${m.c} créditos, ${C.EST[e]}. ${hint}"><span class="mat-n">${badge(m)}<b>${esc(m.n)}</b><small>${m.c} créditos</small></span>${estado(e)}<button class="mat-dots" data-act="det" data-id="${m.id}" aria-label="Detalle de ${esc(m.n)}">${ic('chev', 18)}</button></div>`;
  },
  semTxt: s => `${s.ap}/${s.l.length}`,
  malla() {
    const R = UI.R, r = C.resumen(), p = C.papa(), ss = R.sems();
    return `<section class="box avance"><div class="av-h"><span>Avance</span><b><span data-b="c">${r.c}</span><small> / ${r.tot} créditos</small></b></div>
      <div class="av-bar">${r.porCat.map(x => `<i class="k-${x.k[0]}" style="flex:${x.t}"><u data-bp="${x.k[0]}p" style="--p:${x.t ? x.c / x.t : 0}"></u></i>`).join('')}</div>
      <ul class="av-l">${r.porCat.map(x => `<li><i class="mk k-${x.k[0]}"></i><span>${x.k}</span><b data-b="${x.k[0]}c">${x.c}/${x.t}</b></li>`).join('')}</ul></section>
    <section class="stat3 strip"><div><span class="eb">Aprobadas</span><b data-b="ap">${r.ap}</b></div><div><span class="eb">Disponibles</span><b data-b="dis">${r.dis}</b></div><div><span class="eb">PAPA</span><b data-b="papa">${UI.n2(p.v)}</b></div></section>
    <div class="chips" role="group" aria-label="Filtrar por semestre"><button class="ch ${semF ? '' : 'on'}" aria-pressed="${!semF}" data-act="dsem" data-s="0">Todas</button>${ss.map(s => `<button class="ch ${semF === s.i ? 'on' : ''}" aria-pressed="${semF === s.i}" data-act="dsem" data-s="${s.i}" aria-label="Semestre ${s.i}${s.ap === s.l.length ? ', completo' : ''}"><i class="sd ${s.ap === s.l.length ? 'ok' : 'off'}" data-semd="${s.i}"></i>S${s.i}</button>`).join('')}</div>
    ${R.mallaTools()}
    ${ss.map(s => `<section class="sem d-sem" data-s="${s.i}" ${semF && s.i !== semF ? 'hidden' : ''}><header class="eb-row"><span class="eb">Semestre ${s.i} · ${s.c} créditos</span><span class="eb" data-sem="${s.i}">${s.ap}/${s.l.length}</span></header><div class="box list mats">${s.l.map(SKIN.card).join('')}</div></section>`).join('')}
    <div class="ley">${['dis', 'par', 'blo', 'rep', 'ap'].map(e => estado(e)).join('')}</div>
    <p class="hint">Toca una materia para marcarla como aprobada; usa › para ver requisitos, grupos y cupos.</p>`;
  },
  detalle(id) {
    const m = C.byId(id); if (!m) return '<p class="mut">No se encontró la materia.</p>';
    const S = C.S, e = C.estado(m), des = C.desbloquea(id), gs = C.grupos(m.cod, m.n), g0 = gs[0], k = C.catK(m), b0 = g0 && g0.bloques[0];
    return `<div class="det d-det k-${k}">
      <div class="dd-top"><span class="tile"><i class="mk big k-${k}"></i></span><div><h2>${esc(m.n)}</h2><p>${CATN[k]} · Semestre ${C.semOf(m)}${m.cod ? ' · ' + esc(m.cod) : ''}</p></div></div>
      <div class="stat3"><div><span class="eb">Créditos</span><b>${m.c}</b></div><div><span class="eb">Estado</span>${estado(e)}</div><div><span class="eb">Abre</span><b>${des.length}</b></div></div>
      <div class="det-act"><button class="btn solid" data-act="ap" data-id="${id}">${S.ap[id] ? 'Quitar aprobada' : 'Marcar aprobada'}</button><button class="btn ghost" data-act="rep" data-id="${id}">${S.rep[id] ? 'Quitar reprobada' : 'Reprobada'}</button></div>
      ${S.plan ? `<span class="eb sec">Mover a semestre</span><div class="seg">${Array.from({ length: 10 }, (_, i) => `<button class="${C.semOf(m) === i + 1 ? 'on' : ''}" data-act="mover" data-id="${id}" data-s="${i + 1}">${i + 1}</button>`).join('')}</div>` : ''}
      ${g0 && b0 ? `<div class="box next"><div class="eb-row"><span class="eb">Grupo ${g0.g}</span><span class="eb">${C.DIAS[b0.d]} ${b0.h}:00</span></div>${badge(m, 'solid lg')}<h3>${esc(g0.prof)}</h3><div class="nx-f"><span class="st"><i class="sd ok live"></i>Cupos de ejemplo</span><b class="nx-big">${g0.libres}<small> libres</small></b></div></div>` : ''}
      <span class="eb sec">Requisitos</span>${m.r.length ? `<div class="box list">${m.r.map(r => { const x = C.ref(r), ok = C.reqOk(r); return `<div class="row">${x ? badge(x) : '<span class="bdg"><i class="mk k-N"></i>CR</span>'}<span class="mat-n">${esc(C.reqTxt(r))}</span>${estado(ok ? 'ap' : 'blo').replace(ok ? 'Aprobada' : 'Bloqueada', ok ? 'Cumplido' : 'Falta')}</div>`; }).join('')}</div>` : '<p class="mut">No tiene requisitos.</p>'}
      <span class="eb sec">Abre estas materias</span>${des.length ? `<div class="mini">${des.map(d => `<button class="ch" data-act="det" data-id="${d.id}"><i class="mk k-${C.catK(d)}"></i>${esc(d.n)}</button>`).join('')}</div>` : '<p class="mut">No es requisito de otra materia.</p>'}
      <span class="eb sec">Grupos</span><div class="box list">${gs.map(g => `<div class="row grp2"><span class="bdg">G${g.g}</span><span class="mat-n">${esc(g.prof)}<small>${g.bloques.map(b => `${C.DIAS[b.d]} ${b.h}–${b.f}`).join(' · ')} · Aula ${esc(g.aula)}</small></span><span class="cup ${g.libres < 4 ? 'poco' : ''}"><b>${g.libres}</b><small>/${g.cupo}</small></span><button class="icon-btn add" data-act="horadd" data-cod="${esc(m.cod)}" data-n="${esc(m.n)}" data-c="${m.c}" data-g="${g.g}" aria-label="Agregar grupo ${g.g} al horario">${ic('plus', 18)}</button></div>`).join('')}</div>
      <p class="ej">Grupos, cupos y reseñas de ejemplo: en la app salen del SIA y del servidor.</p>
      <span class="eb sec">Reseñas</span>${UI.R.resenas(m)}</div>`;
  },
  mini() {
    const hp = C.horPlan(), a = C.semActual();
    let best = null; const d = new Date(), now = ((d.getDay() + 6) % 7) * 24 + d.getHours() + d.getMinutes() / 60;
    hp.forEach(it => (it.g.bloques || []).forEach(x => { const ini = x.d * 24 + x.h, fin = x.d * 24 + x.f; const ya = now >= ini && now < fin, dl = ya ? 0 : (ini - now + 168) % 168; if (!best || dl < best.dl) best = { it, x, dl, ya }; }));
    if (best) { const { it, x: b } = best, m = C.all().find(z => z.cod && z.cod === it.cod);
      const cuando = best.ya ? 'Ahora' : best.dl < 1 ? 'En ' + Math.max(1, Math.round(best.dl * 60)) + ' min' : best.dl < 24 ? 'En ' + Math.round(best.dl) + ' h' : C.DIAS[b.d] + ' ' + b.h + ':00';
      return `<button class="mini-p" data-act="tab" data-k="horario" aria-label="Próxima clase: ${esc(it.n)}, ${cuando}"><span class="mp-art"><span class="bdg"><i class="mk k-${m ? C.catK(m) : 'L'}"></i>${esc(m ? code(m) : 'LE')}</span></span><span class="mp-t"><b>${esc(it.n)}</b><small><i class="sd ${best.ya ? 'ok live' : 'ink'}"></i>${cuando} · Aula ${esc(it.g.aula || '')}</small></span><span class="mp-go">${ic('chev', 18)}</span></button>`; }
    return `<button class="mini-p" data-act="tab" data-k="info"><span class="mp-art"><i class="sd ${a.despues ? 'off' : 'ok live'}"></i></span><span class="mp-t"><b>${a.antes ? 'Clases desde el ' + C.fmt(C.pD(a.s.inicio)) : a.despues ? 'Clases terminadas' : 'Semana ' + a.semana + ' de ' + a.s.semanas}</b><small>Semestre ${esc(a.s.nombre)}</small></span><span class="mp-go">${ic('chev', 18)}</span></button>`;
  },
  after(tab) {
    const v = document.getElementById('view');
    if (!v.querySelector('.lt')) v.insertAdjacentHTML('afterbegin', SKIN.title(tab));
    let mp = document.getElementById('mini'); if (!mp) { mp = document.createElement('div'); mp.id = 'mini'; document.getElementById('app').appendChild(mp); }
    mp.innerHTML = SKIN.mini();
    const dk = document.getElementById('dock'); if (dk && !dk.querySelector('.dk-s')) dk.insertAdjacentHTML('afterend', `<button class="dk-s" data-act="buscar" aria-label="Buscar materia">${ic('search', 22)}</button>`);
  },
  personal: () => ''
};
// título grande que se encoge al bajar, como en iOS
let sc = false; addEventListener('scroll', () => { const y = scrollY; if (!sc && y > 44) { sc = true; document.documentElement.classList.add('scrolled'); } else if (sc && y < 30) { sc = false; document.documentElement.classList.remove('scrolled'); } }, { passive: true });
document.addEventListener('click', e => {
  if (e.target.closest('[data-act=horadd],[data-act=hdel],[data-act=hclear],[data-act=hplan]')) setTimeout(() => { const mp = document.getElementById('mini'); if (mp) mp.innerHTML = SKIN.mini(); }, 0);
  const b = e.target.closest('[data-act=dsem]'); if (!b) return; semF = +b.dataset.s;
  document.querySelectorAll('.chips .ch').forEach(c => { const on = c === b; c.classList.toggle('on', on); c.setAttribute('aria-pressed', on); });
  document.querySelectorAll('.d-sem').forEach(s => { s.hidden = !!semF && +s.dataset.s !== semF; });
});
SKIN.patch = () => UI.R.sems().forEach(s => { const d = document.querySelector(`[data-semd="${s.i}"]`); if (d) d.className = 'sd ' + (s.ap === s.l.length ? 'ok' : 'off'); });
})();
