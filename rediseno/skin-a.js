/* Opción A · Lámina: editorial en blanco y negro, tipografía grande y bloques de color plano por componente. */
window.SKIN = {
  logo: () => '<span class="a-logo">M</span>',
  head(tab) {
    const t = { malla: 'Malla', promedio: 'Promedio', programa: 'Programa', libre: 'Libre elección', horario: 'Horario', info: 'Info' }[tab];
    return `<div class="top-l"><span class="top-k">${UI.esc(C.prog().nombre)}</span><h1>${t}</h1></div><button class="icon-btn" data-act="ajustes" aria-label="Ajustes">${UI.ic('gear', 22)}</button>`;
  },
  semTxt: s => `${s.ap} de ${s.l.length} · ${s.c} créditos`,
  malla() {
    const { R, ic, esc, n2 } = UI, r = C.resumen(), p = C.papa();
    return `<section class="a-sum"><div class="a-num"><b data-b="c">${r.c}</b><span>créditos<br>de ${r.tot}</span></div>
    <div class="a-seg">${r.porCat.map(x => `<i class="k-${x.k[0]}" style="flex:${x.t}"><u data-bp="${x.k[0]}p" style="--p:${x.t ? x.c / x.t : 0}"></u></i>`).join('')}</div>
    <div class="a-cats">${r.porCat.map(x => `<span class="k-${x.k[0]}"><i></i>${x.k} <b data-b="${x.k[0]}c">${x.c}/${x.t}</b></span>`).join('')}</div>
    <dl class="a-kpi"><div><dt>Aprobadas</dt><dd><span data-b="ap">${r.ap}</span><small>/${r.n}</small></dd></div><div><dt>Disponibles</dt><dd data-b="dis">${r.dis}</dd></div><div><dt>Disciplinares</dt><dd data-b="disc">${r.disc}</dd></div><div><dt>PAPA</dt><dd data-b="papa">${n2(p.v)}</dd></div></dl></section>
    ${R.mallaTools()}${R.leyenda()}${R.hint}
    ${R.sems().map(s => `<section class="sem a-sem"><header><h3>Semestre ${s.i}</h3><span data-sem="${s.i}">${SKIN.semTxt(s)}</span></header><div class="mats">${s.l.map(R.cardMat).join('')}</div></section>`).join('')}`;
  }
};
