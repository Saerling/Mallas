/* Mallas app · corre antes que la página del lab.
   1) Pasa el avance de la versión anterior de la app (mallasapp_v1) al formato del lab, sin pisar nada.
   2) La primera vez, las líneas entre materias empiezan apagadas (se prenden con «Conexiones»). */
(function () {
  try {
    var ls = window.localStorage, raw = ls.getItem('mallasapp_v1');
    if (raw && !ls.getItem('mallasapp_v1_migrado')) {
      var S = JSON.parse(raw) || {}, on = S.on || {}, n = 0;
      Object.keys(on).forEach(function (car) {
        if (!/^[a-z]+$/.test(car) || !on[car] || typeof on[car] !== 'object') return;
        var key = car === 'quimica' ? 'malla_iq_visual_v7' : car + ':malla_iq_visual_v7', vis = {};
        try { vis = JSON.parse(ls.getItem(key) || '{}') || {}; } catch (e) { vis = {}; }
        Object.keys(on[car]).forEach(function (id) { if (on[car][id] && !vis[id]) { vis[id] = 'approved'; n++; } });
        ls.setItem(key, JSON.stringify(vis));
      });
      if (S.car && /^[a-z]+$/.test(S.car) && !ls.getItem('mallas_programa')) ls.setItem('mallas_programa', S.car);
      ls.setItem('mallasapp_v1_migrado', String(n));
    }
    if (!ls.getItem('mallasapp_lineas')) { if (ls.getItem('links_iq') === null) ls.setItem('links_iq', '0'); ls.setItem('mallasapp_lineas', '1'); }
  } catch (e) { /* sin almacenamiento: la página sigue igual */ }
  // 3) Medidas de las barras del teléfono antes del primer pintado (sin salto al abrir).
  try {
    var v = window.MallasApp && MallasApp.insets ? String(MallasApp.insets()).split(',') : null;
    if (v && v.length === 4) ['--sat', '--sab', '--sal', '--sar'].forEach(function (k, i) { document.documentElement.style.setProperty(k, (parseInt(v[i], 10) || 0) + 'px'); });
  } catch (e) {}
})();
