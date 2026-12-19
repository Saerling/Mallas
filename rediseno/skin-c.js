/* Opción C · Nord: paleta Nord, bloques redondos que se hunden al tocar (Duolingo, Mako) y malla por semestre deslizable. */
(() => {
let cur = null;
window.SKIN = {
  logo: () => '<span class="c-logo"><i></i><i></i><i></i><i></i></span>',
  head(tab) {
    return `<div class="top-l"><h1>${UI.TITLES[tab].replace('Calculadora histórica', 'Promedio').replace('Programa por agrupaciones', 'Programa').replace(' y calendario', '').replace(' curricular', '')}</h1><span class="top-k">${UI.esc(C.prog().nombre)}</span></div><button class="icon-btn c-gear" data-act="ajustes" aria-label="Ajustes">${UI.ic('gear', 22)}</button>`;
  },
  malla() {
    const { R, n2 } = UI, r = C.resumen(), p = C.papa(), ss = R.sems();
    if (cur == null) { const f = ss.find(s => s.ap < s.l.length); cur = f ? f.i : 1; }
    return `<section class="c-sum"><div class="c-big"><b>${r.c}</b><span>/${r.tot} créditos</span></div>
      <div class="c-bars">${r.porCat.map(x => `<div class="k-${x.k[0]}"><span>${x.k}</span><div class="c-pb"><i style="width:${x.t ? x.c / x.t * 100 : 0}%"></i></div><b>${x.c}/${x.t}</b></div>`).join('')}</div>
      <div class="c-kp"><div><b>${r.ap}</b><span>aprobadas</span></div><div><b>${r.dis}</b><span>disponibles</span></div><div><b>${n2(p.v)}</b><span>PAPA</span></div></div></section>
      ${R.mallaTools()}
      <div class="c-tabs" role="tablist">${ss.map(s => `<button role="tab" class="c-st ${s.i === cur ? 'on' : ''} ${s.ap === s.l.length ? 'done' : ''}" data-act="csem" data-s="${s.i}" aria-label="Semestre ${s.i}"><b>${s.i}</b><i style="--p:${s.ap / s.l.length * 100}%"></i></button>`).join('')}</div>
      <div class="c-pager" id="cpg">${ss.map(s => `<section class="c-page" data-s="${s.i}"><header><h3>Semestre ${s.i}</h3><span>${s.ap}/${s.l.length} · ${s.c} cr</span></header><div class="mats">${s.l.map(R.cardMat).join('')}</div></section>`).join('')}</div>
      ${R.leyenda()}<p class="hint">Desliza para cambiar de semestre · toca = aprobada · ⋮ = detalle</p>`;
  },
  after(tab) {
    if (tab !== 'malla') return;
    const pg = document.getElementById('cpg'); if (!pg) return;
    const el = pg.querySelector(`[data-s="${cur}"]`); if (el) pg.scrollLeft = el.offsetLeft - pg.offsetLeft;
    let t; pg.onscroll = () => { clearTimeout(t); t = setTimeout(() => { const w = pg.clientWidth, i = Math.round(pg.scrollLeft / w); const s = +pg.children[i]?.dataset.s; if (s && s !== cur) { cur = s; document.querySelectorAll('.c-st').forEach(b => b.classList.toggle('on', +b.dataset.s === s)); document.querySelector('.c-st.on')?.scrollIntoView({ inline: 'center', block: 'nearest', behavior: 'smooth' }); } }, 90); };
  }
};
document.addEventListener('click', e => { const b = e.target.closest('[data-act=csem]'); if (!b) return; cur = +b.dataset.s; const pg = document.getElementById('cpg'), el = pg.querySelector(`[data-s="${cur}"]`); pg.scrollTo({ left: el.offsetLeft - pg.offsetLeft, behavior: 'smooth' }); document.querySelectorAll('.c-st').forEach(x => x.classList.toggle('on', x === b)); });
})();
