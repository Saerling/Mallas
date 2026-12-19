/* Opción B · Hoy: oscuro primero, tarjetas tipo bento y cápsulas en línea de tiempo (Structured, Gentler Streak). */
(() => {
const ini = n => n.replace(/^(Lab\.|Laboratorio)\s*/, 'L ').split(/\s+/).filter(w => w.length > 2 || /^L$/.test(w)).slice(0, 2).map(w => w[0]).join('').toUpperCase();
const ring = (p, s = 120, w = 12) => { const r = (s - w) / 2, c = 2 * Math.PI * r; return `<svg viewBox="0 0 ${s} ${s}" width="${s}" height="${s}" class="ring"><circle cx="${s / 2}" cy="${s / 2}" r="${r}" stroke-width="${w}" class="rt"/><circle cx="${s / 2}" cy="${s / 2}" r="${r}" stroke-width="${w}" class="rv" stroke-dasharray="${c}" stroke-dashoffset="${c * (1 - p / 100)}" transform="rotate(-90 ${s / 2} ${s / 2})"/></svg>`; };
window.SKIN = {
  logo: () => `<span class="b-logo">${ring(68, 72, 9)}</span>`,
  head(tab) {
    const d = UI.cap(new Date().toLocaleDateString('es-CO', { weekday: 'long', day: 'numeric', month: 'long' }));
    return `<div class="top-l"><span class="top-k">${d}</span><h1>${UI.TITLES[tab].replace('Calculadora histórica', 'Promedio').replace('Programa por agrupaciones', 'Programa').replace(' y calendario', '')}</h1></div><button class="icon-btn glass" data-act="ajustes" aria-label="Ajustes">${UI.ic('gear', 20)}</button>`;
  },
  card(m) {
    const e = C.estado(m), k = C.catK(m);
    return `<div role="button" tabindex="0" class="mat k-${k} e-${e}" data-act="mat" data-id="${m.id}" aria-label="${UI.esc(m.n)}, ${C.EST[e]}. Toca para marcar aprobada"><span class="b-ic">${e === 'ap' ? UI.ic('check', 18) : e === 'blo' ? UI.ic('x', 14) : ini(m.n)}</span><span class="mat-n">${UI.esc(m.n)}<small>${m.c} créditos · ${C.EST[e]}</small></span><button class="mat-dots" data-act="det" data-id="${m.id}" aria-label="Detalle de ${UI.esc(m.n)}">${UI.ic('dots', 16)}</button></div>`;
  },
  semTxt: s => `${s.ap}/${s.l.length}`,
  patch(v) { const c = document.querySelector('.b-main .rv'); if (c) c.style.strokeDashoffset = c.getAttribute('stroke-dasharray') * (1 - v.pc); },
  malla() {
    const { R, n2, ic } = UI, r = C.resumen(), p = C.papa(), a = C.semActual(), hp = C.horPlan();
    return `<section class="b-bento">
      <div class="b-t b-main">${ring(r.pct, 132, 14)}<div class="b-rc"><b data-b="pct">${r.pct}%</b><span><span data-b="c">${r.c}</span> de ${r.tot} créditos</span></div></div>
      <div class="b-t"><span>PAPA</span><b data-b="papa">${n2(p.v)}</b><small>${p.c} créditos cursados</small></div>
      <div class="b-t acc"><span>Disponibles</span><b data-b="dis">${r.dis}</b><small>puedes inscribirlas</small></div>
      <div class="b-t wide"><span>${a.antes ? 'Semestre ' + a.s.nombre + ' empieza el ' + C.fmt(C.pD(a.s.inicio)) : a.despues ? 'Semestre ' + a.s.nombre + ' terminado' : 'Semana ' + a.semana + ' de ' + a.s.semanas}</span><div class="b-weeks">${Array.from({ length: a.s.semanas }, (_, i) => `<i class="${i < a.semana ? 'on' : ''}"></i>`).join('')}</div><small>${hp.length ? hp.length + ' materias en tu plan ' + C.S.hor.plan : 'Tu horario está vacío'}</small></div>
    </section>
    ${R.mallaTools()}${R.leyenda()}${R.hint}
    ${R.sems().map(s => `<section class="sem b-sem"><header><span class="b-n">${s.i}</span><h3>Semestre ${s.i}</h3><span class="b-sp" data-sem="${s.i}">${s.ap}/${s.l.length}</span></header><div class="mats">${s.l.map(SKIN.card).join('')}</div></section>`).join('')}`;
  }
};
})();
