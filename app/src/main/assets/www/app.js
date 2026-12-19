/* Mallas app · capa de la app encima de la malla interactiva del lab.
   Une la página con el teléfono (puente MallasApp) y arma la navegación de app:
   pestañas abajo en el mismo orden, búsqueda redonda, mini barra con tu próxima clase,
   hoja de Ajustes con el actualizador, y atrás del sistema. Diseño «Andén» en anden.css. */
(function () {
  'use strict';
  var A = window.MallasApp || null;
  var $ = function (id) { return document.getElementById(id); };
  var H = document.documentElement;

  /* ---------- Puente con el teléfono ---------- */
  if (A) {
    // La API del SIA, las reseñas y los comentarios van por el teléfono: así no dependen del CORS del servidor.
    var API = 'https://proxy-sia.onrender.com/';
    var nativeFetch = window.fetch.bind(window), waiting = {}, seq = 0;
    window.__mallasHttp = function (id, status, type, body) {
      var w = waiting[id]; if (!w) return; delete waiting[id];
      if (status === 0) { w.reject(new TypeError(body || 'Sin conexión')); return; }
      try {
        var vacio = status === 204 || status === 205 || status === 304;
        w.resolve(new Response(vacio ? null : body, { status: status, headers: { 'Content-Type': type || 'application/json' } }));
      } catch (e) { w.reject(new TypeError('Respuesta inválida del servidor')); }
    };
    window.fetch = function (input, init) {
      var url = typeof input === 'string' ? input : (input && input.url) || '';
      if (url.indexOf(API) !== 0) return nativeFetch(input, init);
      init = init || {};
      var method = String(init.method || 'GET').toUpperCase();
      var headers = {};
      if (init.headers) {
        if (typeof Headers !== 'undefined' && init.headers instanceof Headers) init.headers.forEach(function (v, k) { headers[k] = v; });
        else Object.keys(init.headers).forEach(function (k) { headers[k] = String(init.headers[k]); });
      }
      var body = typeof init.body === 'string' ? init.body : '';
      return new Promise(function (resolve, reject) {
        var id = 'h' + (++seq);
        var sig = init.signal;
        if (sig) {
          if (sig.aborted) { reject(new DOMException('Cancelado', 'AbortError')); return; }
          sig.addEventListener('abort', function () { if (waiting[id]) { delete waiting[id]; reject(new DOMException('Cancelado', 'AbortError')); } });
        }
        waiting[id] = { resolve: resolve, reject: reject };
        try { A.http(id, method, url, JSON.stringify(headers), body); }
        catch (e) { delete waiting[id]; reject(new TypeError('Sin conexión')); }
      });
    };
    try { navigator.vibrate = function (p) { var ms = Array.isArray(p) ? p[0] : p; A.vibrate(Math.max(1, Math.min(60, ms | 0))); return true; }; } catch (e) {}
    try {
      var copy = function (t) { A.copy(String(t)); return Promise.resolve(); };
      if (navigator.clipboard) navigator.clipboard.writeText = copy;
      else Object.defineProperty(navigator, 'clipboard', { value: { writeText: copy } });
    } catch (e) {}
    window.print = function () { A.print(); };
    // Descargas de la página (respaldo, estilo): el teléfono pregunta dónde guardar el archivo.
    var aClick = HTMLAnchorElement.prototype.click, leyendo = 0, revoke = URL.revokeObjectURL ? URL.revokeObjectURL.bind(URL) : function () {};
    // El lab suelta el archivo al segundo; mientras el teléfono lo lee, se espera.
    URL.revokeObjectURL = function (u) { if (leyendo) setTimeout(function () { revoke(u); }, 15000); else revoke(u); };
    HTMLAnchorElement.prototype.click = function () {
      var href = this.href || '';
      if (this.hasAttribute('download') && href.indexOf('blob:') === 0) {
        var name = this.getAttribute('download') || 'mallas.json';
        leyendo++;
        nativeFetch(href).then(function (r) { return r.text(); })
          .then(function (t) { A.saveFile(name, 'application/json', t); })
          .catch(function () { window.mallasToast && mallasToast('No pude exportar el archivo'); })
          .then(function () { leyendo--; });
        return;
      }
      return aClick.call(this);
    };
    var syncBars = function () { try { A.setDark(H.getAttribute('data-theme') !== 'light'); } catch (e) {} if ($('app-set') && $('app-set').classList.contains('on')) pintarAjustes(); };
    new MutationObserver(syncBars).observe(H, { attributes: true, attributeFilter: ['data-theme'] });
    syncBars();
  }

  /* ---------- Aviso corto ---------- */
  var toastT;
  window.mallasToast = function (msg) {
    var t = $('app-toast');
    if (!t) { t = document.createElement('div'); t.id = 'app-toast'; t.setAttribute('role', 'status'); document.body.appendChild(t); }
    t.textContent = msg; t.classList.add('on');
    clearTimeout(toastT); toastT = setTimeout(function () { t.classList.remove('on'); }, 2600);
  };

  /* ---------- Pestañas abajo, mismo orden que el lab ---------- */
  var ICON = {
    malla: '<path d="M4 6h4v4H4zM10 14h4v4h-4zM16 6h4v4h-4z"/><path d="M8 8h8M12 10v4"/>',
    calc: '<rect x="5" y="3" width="14" height="18" rx="3"/><path d="M8 7h8M8 12h2M14 12h2M8 16h2M14 16h2"/>',
    agrupaciones: '<rect x="4" y="4" width="7" height="7" rx="2"/><rect x="13" y="4" width="7" height="7" rx="2"/><rect x="4" y="13" width="7" height="7" rx="2"/><rect x="13" y="13" width="7" height="7" rx="2"/>',
    libre: '<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="4"/><circle cx="12" cy="12" r=".6"/>',
    horario: '<rect x="4" y="5" width="16" height="15" rx="3"/><path d="M4 10h16M9 3v4M15 3v4"/>',
    info: '<circle cx="12" cy="12" r="8.5"/><path d="M12 11v5M12 8h.01"/>'
  };
  var CORTO = { malla: 'Malla', calc: 'Promedio', agrupaciones: 'Programa', libre: 'Libre', horario: 'Horario', info: 'Info' };
  function armarPestanas() {
    var tabs = document.querySelector('header .tabs'); if (!tabs) return;
    tabs.id = 'app-tabs';
    tabs.setAttribute('role', 'tablist');
    Object.keys(CORTO).forEach(function (k) {
      var b = $('tab-' + k); if (!b) return;
      b.setAttribute('aria-label', b.textContent.replace(/^[^\wÁÉÍÓÚáéíóúñ]+/, '').trim());
      b.setAttribute('role', 'tab');
      b.innerHTML = '<span class="pill"><svg viewBox="0 0 24 24" aria-hidden="true">' + ICON[k] + '</svg></span><span>' + CORTO[k] + '</span>';
    });
    document.body.appendChild(tabs);
    var fade = document.createElement('div'); fade.id = 'app-fade'; fade.setAttribute('aria-hidden', 'true');
    document.body.insertBefore(fade, tabs);
    var lens = document.createElement('span'); lens.className = 'lens'; lens.setAttribute('aria-hidden', 'true'); tabs.prepend(lens);
    var orden = Object.keys(CORTO);
    var activa = function () { var a = document.querySelector('.tab-btn.active'); return a ? a.id.replace('tab-', '') : 'malla'; };
    // El lente de vidrio se desliza hasta la pestaña activa.
    var moverLente = function () {
      var b = $('tab-' + activa()); if (!b) return;
      lens.style.width = b.offsetWidth + 'px'; lens.style.transform = 'translateX(' + b.offsetLeft + 'px)';
    };
    // La pestaña activa queda marcada en <html> (t-malla, t-info…) para mostrar u ocultar cosas por pestaña.
    var marcar = function () { var k = activa(); orden.forEach(function (t) { H.classList.toggle('t-' + t, t === k); var b = $('tab-' + t); if (b) b.setAttribute('aria-selected', t === k ? 'true' : 'false'); }); if (tabs.offsetWidth) moverLente(); };
    var sw = window.switchTab;
    if (typeof sw === 'function') window.switchTab = function (t) {
      var antes = activa(), r = sw.apply(this, arguments), v = $(t + '-view');
      if (v && t !== antes) {
        v.style.setProperty('--dir', orden.indexOf(t) > orden.indexOf(antes) ? 1 : -1);
        v.classList.remove('app-in'); void v.offsetWidth; v.classList.add('app-in');
        setTimeout(function () { v.classList.remove('app-in'); }, 500);
      }
      marcar(); actualizarMini(); return r;
    };
    // Toque en una pestaña: vibración corta (solo cuando la tocas tú).
    tabs.addEventListener('click', function (e) { if (A && e.target.closest('.tab-btn')) try { A.vibrate(8); } catch (x) {} });
    // Recoloca el lente cuando la barra cambia de tamaño o vuelve a verse (portada, teclado, giro); la primera vez sin deslizar.
    var primera = true;
    var colocar = function () {
      if (!tabs.offsetWidth) return;
      if (primera) { primera = false; lens.style.transition = 'none'; moverLente(); requestAnimationFrame(function () { requestAnimationFrame(function () { lens.style.transition = ''; }); }); }
      else moverLente();
    };
    if (window.ResizeObserver) new ResizeObserver(colocar).observe(tabs);
    addEventListener('resize', colocar);
    marcar(); colocar();
    // Búsqueda redonda aparte: abre la paleta del lab (materias, pestañas y acciones).
    var f = document.createElement('button');
    f.id = 'app-find'; f.type = 'button'; f.setAttribute('aria-label', 'Buscar materia, pestaña o acción');
    f.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/></svg>';
    f.onclick = function () {
      if (A) try { A.vibrate(8); } catch (x) {}
      // La lupa abre la paleta de búsqueda de la página (materias, pestañas y acciones).
      // En el celular la página la deja apagada para el atajo Ctrl+K; la lupa la abre igual, sin tocar ese ajuste.
      if (typeof window.fxCmd !== 'function') return;
      var c = H.classList.contains('fxo-cmdk');
      if (!c) H.classList.add('fxo-cmdk');
      try { window.fxCmd(true); } finally { if (!c) H.classList.remove('fxo-cmdk'); }
    };
    document.body.appendChild(f);
    var mini = document.createElement('button');
    mini.id = 'app-mini'; mini.type = 'button';
    mini.onclick = function () { if (window.switchTab) switchTab('horario'); scrollTo(0, 0); };
    document.body.insertBefore(mini, tabs);
    actualizarMini();
  }

  /* ---------- Fecha arriba en mono (como el andén) ---------- */
  var DIAS_L = ['Domingo', 'Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado'];
  var MESES = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];
  function pintarFecha() {
    var h1 = document.querySelector('header h1'); if (!h1) return;
    var eb = $('app-eb');
    if (!eb) { eb = document.createElement('p'); eb.id = 'app-eb'; eb.setAttribute('aria-hidden', 'true'); h1.before(eb); }
    var d = new Date(); eb.textContent = DIAS_L[d.getDay()] + ' ' + d.getDate() + ' ' + MESES[d.getMonth()];
  }

  /* ---------- Mini barra: tu próxima clase del horario de la página ---------- */
  var COD = ['DOM', 'LUN', 'MAR', 'MIE', 'JUE', 'VIE', 'SAB'];
  function hhmm(m) { return String(Math.floor(m / 60)).padStart(2, '0') + ':' + String(m % 60).padStart(2, '0'); }
  function proxima() {
    var lista = [];
    try { if (typeof horario !== 'undefined' && Array.isArray(horario)) lista = horario; } catch (e) {}
    var now = new Date(), hoy = now.getDay(), m = now.getHours() * 60 + now.getMinutes();
    for (var k = 0; k <= 7; k++) {
      var dia = COD[(hoy + k) % 7], best = null;
      lista.forEach(function (h) {
        ((h && h.slots) || []).forEach(function (s) {
          if (!s || s.d !== dia || !isFinite(s.s) || !isFinite(s.e) || s.e <= s.s) return;
          if (k === 0 && s.e <= m) return;
          if (!best || s.s < best.s.s) best = { h: h, s: s };
        });
      });
      if (best) { best.k = k; best.m = m; return best; }
    }
    return null;
  }
  function actualizarMini() {
    var mini = $('app-mini'); if (!mini) return;
    var p = proxima();
    H.classList.toggle('has-mini', !!p);
    if (!p) { mini.innerHTML = ''; mini.className = ''; return; }
    var s = p.s, cuando, cls = '';
    if (p.k === 0 && s.s <= p.m) { cuando = 'Ahora · hasta ' + hhmm(s.e); cls = 'now'; }
    else if (p.k === 0 && s.s - p.m < 60) { cuando = 'En ' + (s.s - p.m) + ' min'; cls = 'soon'; }
    else if (p.k === 0) cuando = 'Hoy';
    else if (p.k === 1) cuando = 'Mañana';
    else if (p.k === 7) cuando = 'Próximo ' + DIAS_L[new Date().getDay()].toLowerCase();
    else cuando = DIAS_L[(new Date().getDay() + p.k) % 7];
    var nombre = p.h.nombre || p.h.codigo || 'Clase';
    mini.className = cls;
    mini.setAttribute('aria-label', 'Próxima clase: ' + nombre + ', ' + cuando + ' a las ' + hhmm(s.s) + (s.salon ? ', salón ' + s.salon : '') + '. Abre el horario');
    mini.innerHTML = '<span class="t" aria-hidden="true">' + hhmm(s.s) + '</span><span class="x" aria-hidden="true"><span class="eb"><i></i>' + esc(cuando) + (s.salon ? ' · ' + esc(s.salon) : '') +
      '</span><span class="n">' + esc(nombre) + '</span></span>' + CHEV;
  }
  // El horario se guarda en el teléfono: cuando cambia (agregar, quitar, cambiar de plan), la mini barra se pone al día.
  try {
    var setItem = Storage.prototype.setItem, removeItem = Storage.prototype.removeItem, miniT;
    var tocar = function (k) { if (String(k).indexOf('horario_iq') === 0) { clearTimeout(miniT); miniT = setTimeout(actualizarMini, 60); } };
    Storage.prototype.setItem = function (k) { var r = setItem.apply(this, arguments); tocar(k); return r; };
    Storage.prototype.removeItem = function (k) { var r = removeItem.apply(this, arguments); tocar(k); return r; };
  } catch (e) {}
  setInterval(function () { actualizarMini(); pintarFecha(); }, 30000);
  document.addEventListener('visibilitychange', function () { if (!document.hidden) { actualizarMini(); pintarFecha(); } });

  /* ---------- Colores propios: si los cambias en Personalizar, la app los respeta ---------- */
  // Los colores por defecto de la página (blanco y negro) no cuentan como cambio: ahí manda el diseño de la app.
  var PRIM_DEF = ['#f2f2f2', '#141414'], ACC_DEF = '#8e8e93';
  function vigilarPersonalizar() {
    var u = $('fx-user');
    var leer = function () {
      var c = u ? u.textContent : '', m, prim = false;
      var re = /--primary:\s*([^;}]+)/g;
      while ((m = re.exec(c))) if (PRIM_DEF.indexOf(m[1].trim().toLowerCase()) < 0) prim = true;
      var acc = /--accent:\s*([^;}]+)/.exec(c);
      H.classList.toggle('fx-p', prim);
      H.classList.toggle('fx-a', !!acc && acc[1].trim().toLowerCase() !== ACC_DEF);
      H.classList.toggle('fx-r', /--radius:/.test(c));
      H.classList.toggle('fx-s', /html\{font-size:/.test(c));
      H.classList.toggle('fx-g', /backdrop-filter:blur/.test(c));
      var f = /font-family:([^!;}]+)!important/.exec(c);
      if (f) H.style.setProperty('--ui', f[1].trim()); else H.style.removeProperty('--ui');
    };
    leer(); if (u) new MutationObserver(leer).observe(u, { childList: true, characterData: true, subtree: true });
  }

  /* ---------- Ajustes (con el actualizador) ---------- */
  var GEAR = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></svg>';
  var SVG = {
    tema: '<path d="M12 3a9 9 0 1 0 9 9 7 7 0 0 1-9-9z"/>',
    estilo: '<circle cx="13.5" cy="6.5" r="1.5"/><circle cx="17.5" cy="10.5" r="1.5"/><circle cx="8.5" cy="7.5" r="1.5"/><circle cx="6.5" cy="12.5" r="1.5"/><path d="M12 2a10 10 0 0 0 0 20c1.1 0 2-.9 2-2 0-.5-.2-1-.5-1.3-.3-.4-.5-.8-.5-1.3 0-1.1.9-2 2-2h2.4A5.6 5.6 0 0 0 22 9.8C22 5.5 17.5 2 12 2z"/>',
    carrera: '<path d="M22 10 12 5 2 10l10 5 10-5z"/><path d="M6 12v5c3 2 9 2 12 0v-5"/>',
    respaldo: '<path d="M4 7v12a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1V7"/><path d="M2 4h20v3H2zM10 11h4"/>',
    novedades: '<path d="M12 3l1.9 5.6L19.5 10l-5.6 1.9L12 17.5l-1.9-5.6L4.5 10l5.6-1.4z"/>',
    comentarios: '<path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z"/>',
    cafe: '<path d="M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM17 10h1.5a2.5 2.5 0 0 1 0 5H17M8 2v3M12 2v3"/>',
    upd: '<path d="M12 4v11M7 10l5 5 5-5M5 20h14"/>',
    ver: '<rect x="7" y="2" width="10" height="20" rx="3"/><path d="M11 18h2"/>'
  };
  var CHEV = '<svg class="chev" viewBox="0 0 8 13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M1.5 1.5 6.5 6.5 1.5 11.5"/></svg>';
  function fila(icono, texto, accion, valor, sinFlecha) {
    return '<button type="button" class="row" data-a="' + accion + '"><span class="ic"><svg viewBox="0 0 24 24" aria-hidden="true">' + SVG[icono] + '</svg></span><span>' + texto + '</span>' +
      (valor != null ? '<span class="v">' + valor + '</span>' : '') + (sinFlecha ? '' : CHEV) + '</button>';
  }
  function temaTexto() { return H.getAttribute('data-theme') === 'light' ? 'Día' : 'Noche'; }
  function armarAjustes() {
    var header = document.querySelector('header'); if (!header || $('app-gear')) return;
    var g = document.createElement('button');
    g.id = 'app-gear'; g.type = 'button'; g.setAttribute('aria-label', 'Ajustes'); g.innerHTML = GEAR;
    g.onclick = abrirAjustes;
    var h1 = header.querySelector('h1');
    if (h1) h1.after(g); else header.appendChild(g);
    var s = document.createElement('div');
    s.id = 'app-set'; s.setAttribute('role', 'dialog'); s.setAttribute('aria-modal', 'true'); s.setAttribute('aria-label', 'Ajustes');
    s.onclick = function (e) { if (e.target === s) cerrarAjustes(); };
    document.body.appendChild(s);
    s.addEventListener('click', function (e) {
      var b = e.target.closest('[data-a]'); if (!b) return;
      var a = b.getAttribute('data-a');
      if (a === 'tema') { if (window.toggleTheme) toggleTheme(); setTimeout(pintarAjustes, 700); return; }
      if (a === 'upd') { if (A) A.checkUpdate(); return; }
      if (a === 'ver') return;
      cerrarAjustes();
      if (a === 'respaldo') { if (window.switchTab) switchTab('info'); setTimeout(function () { var r = document.querySelector('.respaldo'); if (r) r.scrollIntoView({ block: 'center' }); }, 120); return; }
      var fn = { estilo: 'fxOpen', carrera: 'openProgramas', novedades: 'openNovedades', comentarios: 'openFeedback', cafe: 'openCoffeeModal' }[a];
      if (fn && typeof window[fn] === 'function') setTimeout(function () { window[fn](); }, 60);
    });
  }
  var LOGO = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="5" cy="6" r="2.2"/><circle cx="12" cy="18" r="2.2"/><circle cx="19" cy="6" r="2.2"/><path d="M6.4 7.8 10.6 16M13.4 16l4.2-8.2"/></svg>';
  function pintarAjustes(abriendo) {
    var s = $('app-set'); if (!s) return;
    var v = A ? A.version() : '';
    s.innerHTML = '<div class="s"><div class="grab"></div>' +
      '<div class="top"><div class="logo">' + LOGO + '</div><div><span class="eb">Mallas' + (v ? ' ' + esc(v) : '') + ' · no oficial</span><h2>Ajustes</h2></div></div>' +
      '<div class="lbl">Apariencia</div><div class="grp">' +
        fila('tema', 'Modo día o noche', 'tema', temaTexto(), true) +
        fila('estilo', 'Personalizar', 'estilo') + '</div>' +
      '<div class="lbl">Tu carrera</div><div class="grp">' +
        fila('carrera', 'Cambiar de carrera', 'carrera') +
        fila('respaldo', 'Respaldo de tu avance', 'respaldo') + '</div>' +
      '<div class="lbl">Mallas</div><div class="grp">' +
        fila('novedades', 'Novedades', 'novedades') +
        fila('comentarios', 'Comentarios', 'comentarios') +
        fila('cafe', 'Invítame un café', 'cafe') + '</div>' +
      (A ? '<div class="lbl">App</div><div class="grp">' +
        fila('upd', 'Buscar actualizaciones', 'upd', '', true) +
        fila('ver', 'Versión', 'ver', esc(v), true) + '</div>' : '') +
      '<p class="note">Mallas no es oficial: la hacen estudiantes para estudiantes, sin ánimo de lucro. No es un sitio de la Universidad Nacional de Colombia. Tu avance se guarda en este teléfono.</p></div>';
    if (!abriendo) { var ps = s.querySelector('.s'); if (ps) ps.style.animation = 'none'; }
  }
  function abrirAjustes() { var s = $('app-set'); clearTimeout(cierreT); s.classList.remove('cerrando'); pintarAjustes(true); s.classList.add('on'); }
  var cierreT;
  function cerrarAjustes() {
    var s = $('app-set'); if (!s || !s.classList.contains('on') || s.classList.contains('cerrando')) return;
    // Sale desde donde la dejó el dedo, sin saltar.
    var p = s.querySelector('.s');
    if (p) { p.style.animation = 'none'; p.style.transition = 'transform .22s cubic-bezier(.23,1,.32,1)'; void p.offsetWidth; p.style.transform = 'translateX(100%)'; }
    s.classList.add('cerrando');
    clearTimeout(cierreT); cierreT = setTimeout(function () { s.classList.remove('on', 'cerrando'); }, 220);
  }
  // El panel de Ajustes se cierra deslizándolo hacia la derecha (un toque rápido basta).
  function arrastreAjustes() {
    var s = $('app-set'); if (!s) return;
    var d = null;
    s.addEventListener('pointerdown', function (e) {
      var p = e.target.closest('.s'); if (!p || e.pointerType === 'mouse') return;
      d = { p: p, x: e.clientX, y: e.clientY, t: Date.now(), dx: 0, on: false };
    });
    s.addEventListener('pointermove', function (e) {
      if (!d) return;
      var dx = e.clientX - d.x, dy = e.clientY - d.y;
      if (!d.on) { if (Math.abs(dy) > 10 && Math.abs(dy) > Math.abs(dx)) { d = null; return; } if (dx < 8) return; d.on = true; d.p.style.transition = 'none'; }
      d.dx = Math.max(0, dx); d.p.style.transform = 'translateX(' + d.dx + 'px)';
    });
    var soltar = function () {
      if (!d) return; var x = d; d = null; if (!x.on) return;
      var v = x.dx / Math.max(1, Date.now() - x.t);
      if (x.dx > 90 || v > 0.5) { cerrarAjustes(); return; }
      x.p.style.transition = 'transform .25s cubic-bezier(.23,1,.32,1)'; x.p.style.transform = '';
    };
    s.addEventListener('pointerup', soltar); s.addEventListener('pointercancel', soltar);
  }

  /* ---------- Si hay una ventana abierta, la barra de abajo se esconde (sin selectores pesados) ---------- */
  function vigilarVentanas() {
    var sync = function () { H.classList.toggle('app-modal', !!document.querySelector('.modal-overlay.active, #app-set.on, #app-hoja.on, #fx-cmd.on')); };
    new MutationObserver(function (recs) {
      for (var i = 0; i < recs.length; i++) {
        var t = recs[i].target;
        if (t.id === 'app-set' || t.id === 'app-hoja' || t.id === 'fx-cmd' || (t.classList && t.classList.contains('modal-overlay'))) { sync(); return; }
      }
    }).observe(document.body, { subtree: true, attributes: true, attributeFilter: ['class'] });
    sync();
  }

  /* ---------- Materias: toque = acción principal de la página; dejar presionado = hoja con requisitos y lo que abre ---------- */
  var tactil = false;
  document.addEventListener('pointerdown', function (e) { tactil = e.pointerType !== 'mouse'; }, true);
  // En el celular, el "pasar el cursor" de la página (que oscurece la malla) no se dispara al tocar.
  document.addEventListener('mouseover', function (e) { if (tactil && e.target.closest && e.target.closest('#grid')) e.stopImmediatePropagation(); }, true);
  var lp = null, tragarClic = 0;
  document.addEventListener('pointerdown', function (e) {
    if (e.pointerType === 'mouse' && e.button > 0) return;
    var c = e.target.closest && e.target.closest('#grid .materia[data-id]');
    if (!c || e.target.closest('button') || $('grid').classList.contains('plan')) return;
    lp = { c: c, x: e.clientX, y: e.clientY, t: setTimeout(function () {
      if (!lp) return; var id = lp.c.dataset.id; lp = null; tragarClic = Date.now();
      if (A) try { A.vibrate(14); } catch (x) {}
      hojaMateria(id);
    }, 360) };
  }, true);
  var cancelarLp = function () { if (lp) { clearTimeout(lp.t); lp = null; } };
  document.addEventListener('pointermove', function (e) { if (lp && Math.hypot(e.clientX - lp.x, e.clientY - lp.y) > 9) cancelarLp(); }, true);
  ['pointerup', 'pointercancel'].forEach(function (ev) { document.addEventListener(ev, cancelarLp, true); });
  addEventListener('scroll', cancelarLp, { passive: true, capture: true });
  // El toque que soltaste después de dejarla presionada no marca la materia.
  document.addEventListener('click', function (e) {
    // (cualquier clic justo al soltar: así tampoco cierra la hoja que acaba de abrirse)
    if (tragarClic && Date.now() - tragarClic < 700) { e.preventDefault(); e.stopImmediatePropagation(); }
    tragarClic = 0;
  }, true);
  document.addEventListener('contextmenu', function (e) { if (e.target.closest && e.target.closest('#grid .materia')) e.preventDefault(); }, true);

  function fn(n) { return typeof window[n] === 'function' ? window[n] : null; }
  function estadoDe(id) {
    var gc = fn('getCombinedState'), cp = fn('checkProgress');
    var st = gc ? gc(id) : '';
    if (st === 'approved') return 'ok';
    if (st === 'failed') return 'failed';
    var p = cp ? cp(id) : null;
    return p && p.status === 'ready' ? 'ready' : p && p.status === 'partial' ? 'partial' : 'locked';
  }
  function todas() {
    var out = [];
    try { if (typeof nivelacionMaterias !== 'undefined' && Array.isArray(nivelacionMaterias)) nivelacionMaterias.forEach(function (m) { out.push({ m: m, sem: 0 }); }); } catch (e) {}
    try { if (typeof data !== 'undefined' && Array.isArray(data)) data.forEach(function (s) { (s.mat || []).forEach(function (m) { out.push({ m: m, sem: s.sem }); }); }); } catch (e) {}
    return out;
  }
  var hojaRO = null;
  function hojaMateria(id) {
    var gm = fn('getMatInfo'), ar = fn('allReqs'), rn = fn('reqNombre'), ro = fn('reqOk'), vs = fn('getVisualStats');
    var m = gm ? gm(id) : null; if (!m) return;
    var lista = todas(), aqui = null;
    lista.forEach(function (x) { if (x.m.id === id) aqui = x; });
    var stats = vs ? vs() : null;
    var val = function (mm, r) { return (mm.rv || []).indexOf(r) >= 0 && (mm.r || []).indexOf(r) < 0; };
    var nombre = function (x) { var g = gm ? gm(x) : null; return g ? g.n : (rn ? rn(x, m) : x); };
    // Requisitos: materias (con "A o B"), y créditos aprobados o disciplinares
    var conNiv = function (mm) { var rs = (ar ? ar(mm) : []).filter(function (r, i, a) { return a.indexOf(r) === i; });
      var niv = false; try { niv = typeof hasNivelacion !== 'undefined' && hasNivelacion; } catch (e) {}
      if ((mm.id === 'CD' || mm.siaId === '1000004') && niv && rs.indexOf('niv_mat') < 0) rs.push('niv_mat');
      return rs; };
    var reqs = conNiv(m).map(function (r) {
      var v = val(m, r), k = /^(CRED|DISC)_(\d+)$/.exec(r);
      if (k) return { t: rn ? rn(r, m) : r, cls: (stats && ro && ro(r, stats)) ? 'ok' : 'locked', v: v, nv: true };
      var alt = r.split('|');
      if (alt.length > 1) return { t: alt.map(nombre).join(' o '), cls: (ro && stats && ro(r, stats)) ? 'ok' : 'locked', v: v };
      return { id: r, t: nombre(r), cls: estadoDe(r), v: v };
    });
    // Lo que abre: materias que la piden
    var abre = [];
    lista.forEach(function (x) {
      var rs = conNiv(x.m);
      for (var i = 0; i < rs.length; i++) if (rs[i].split('|').indexOf(id) >= 0) { abre.push({ id: x.m.id, t: x.m.n, cls: estadoDe(x.m.id), v: val(x.m, rs[i]) }); break; }
    });
    var chip = function (c, lado, i) {
      var tag = c.id ? 'button type="button" data-mx="' + esc(c.id) + '"' : 'span';
      return '<' + tag + ' class="mx-c ' + c.cls + (c.v ? ' val' : '') + '" data-l="' + lado + i + '"><i aria-hidden="true"></i>' + esc(c.t) + (c.v && !c.nv && c.id ? ' · por validar' : '') + '</' + (c.id ? 'button' : 'span') + '>';
    };
    var est = estadoDe(id), ESTT = { ok: 'Aprobada', failed: 'Reprobada', ready: 'Disponible', partial: 'Parcial', locked: 'Bloqueada' };
    var eb = (aqui ? (aqui.sem === 0 ? 'Nivelación' : 'Semestre ' + aqui.sem) + ' · ' : '') + m.c + ' créditos' + (m.cat && !(aqui && aqui.sem === 0 && m.cat === 'Nivelación') ? ' · ' + m.cat : '');
    var html = '<p class="mx-eb">' + esc(eb) + '</p>' +
      '<div class="mx-g">' +
        '<svg aria-hidden="true"></svg>' +
        '<p class="mx-l">Necesitas</p>' +
        (reqs.length ? '<div class="mx-row">' + reqs.map(function (c, i) { return chip(c, 'q', i); }).join('') + '</div>' : '<p class="mx-none">Sin requisitos registrados</p>') +
        '<div class="mx-gap"></div>' +
        '<div class="mx-me" data-l="me"><small>' + ESTT[est] + '</small><b>' + esc(m.n) + '</b></div>' +
        '<div class="mx-gap"></div>' +
        '<p class="mx-l">Abre</p>' +
        (abre.length ? '<div class="mx-row">' + abre.map(function (c, i) { return chip(c, 'a', i); }).join('') + '</div>' : '<p class="mx-none">No abre otras materias</p>') +
      '</div>' +
      '<div class="mx-foot"><button type="button" class="b sec" data-mx-ver>Ver en la malla</button></div>';
    var h = hoja(html);
    h.setAttribute('aria-label', 'Requisitos y lo que abre ' + m.n);
    h.querySelectorAll('[data-mx]').forEach(function (b) { b.onclick = function () { hojaMateria(b.getAttribute('data-mx')); }; });
    h.querySelector('[data-mx-ver]').onclick = function () { cerrarHoja(false); var pf = fn('pinFocus'); if (pf) { if (window.switchTab) switchTab('malla'); setTimeout(function () { pf(id); }, 60); } };
    var dibujar = function () { lineasMateria(h, reqs.length, abre.length, reqs, abre); };
    requestAnimationFrame(function () { requestAnimationFrame(dibujar); });
    if (window.ResizeObserver) { if (hojaRO) hojaRO.disconnect(); hojaRO = new ResizeObserver(dibujar); hojaRO.observe(h.querySelector('.mx-g')); }
  }
  // Líneas como un recorrido de paradero: un tronco a la izquierda que baja de los requisitos a la materia
  // y de la materia a lo que abre, con una parada por cada una.
  function lineasMateria(h, nq, na, reqs, abre) {
    var g = h.querySelector('.mx-g'), svg = g && g.querySelector('svg'), me = g && g.querySelector('[data-l="me"]'); if (!svg || !me) return;
    var R = g.getBoundingClientRect(), M = me.getBoundingClientRect(), X = 12, out = '';
    var mid = function (el) { var b = el.getBoundingClientRect(); return { y: b.top + b.height / 2 - R.top, x: b.left - R.left }; };
    var nodo = mid(me), qs = [], as = [], i;
    for (i = 0; i < nq; i++) { var q = g.querySelector('[data-l="q' + i + '"]'); if (q) qs.push({ p: mid(q), v: reqs[i].v }); }
    for (i = 0; i < na; i++) { var a = g.querySelector('[data-l="a' + i + '"]'); if (a) as.push({ p: mid(a), v: abre[i].v }); }
    if (qs.length) out += '<path class="in" d="M' + X + ' ' + qs[0].p.y + ' V' + nodo.y + '"/>';
    if (as.length) out += '<path class="out" d="M' + X + ' ' + nodo.y + ' V' + as[as.length - 1].p.y + '"/>';
    qs.forEach(function (c) { out += '<path class="in' + (c.v ? ' val' : '') + '" d="M' + X + ' ' + c.p.y + ' H' + (c.p.x - 2) + '"/><circle class="in" cx="' + X + '" cy="' + c.p.y + '" r="4"/>'; });
    as.forEach(function (c) { out += '<path class="out' + (c.v ? ' val' : '') + '" d="M' + X + ' ' + c.p.y + ' H' + (c.p.x - 2) + '"/><circle class="out" cx="' + X + '" cy="' + c.p.y + '" r="4"/>'; });
    out += '<path class="me" d="M' + X + ' ' + nodo.y + ' H' + (nodo.x - 2) + '"/><circle class="me" cx="' + X + '" cy="' + nodo.y + '" r="7"/>';
    svg.innerHTML = out;
  }


  /* ---------- Barras del teléfono (de borde a borde) ---------- */
  window.mallasInsets = function (t, b, l, r) {
    var st = H.style;
    st.setProperty('--sat', (t | 0) + 'px'); st.setProperty('--sab', (b | 0) + 'px');
    st.setProperty('--sal', (l | 0) + 'px'); st.setProperty('--sar', (r | 0) + 'px');
  };

  /* ---------- Hojas de la app: una sola forma para avisos, confirmaciones y el actualizador ---------- */
  function esc(t) { return String(t == null ? '' : t).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  var hojaCierre = null;
  function hoja(html, alCerrar) {
    var h = $('app-hoja');
    if (!h) {
      h = document.createElement('div'); h.id = 'app-hoja'; h.setAttribute('role', 'dialog'); h.setAttribute('aria-modal', 'true');
      h.addEventListener('click', function (e) { if (e.target === h) cerrarHoja(true); });
      document.body.appendChild(h);
    }
    // Si había otra hoja abierta, se cierra como si la hubieras descartado (su aviso queda respondido).
    var prev = hojaCierre; hojaCierre = null; if (prev && h.classList.contains('on')) prev(true);
    hojaCierre = alCerrar || null;
    h.removeAttribute('data-kind');
    h.innerHTML = '<div class="s"><div class="grab"></div>' + html + '</div>';
    h.classList.add('on');
    return h;
  }
  function cerrarHoja(porFuera) {
    var h = $('app-hoja'); if (!h || !h.classList.contains('on')) return false;
    h.classList.remove('on');
    var f = hojaCierre; hojaCierre = null; if (f) f(porFuera);
    return true;
  }

  // alert de la página como hoja de la app (no bloquea). confirm y prompt los muestra el teléfono con el mismo estilo.
  window.mallasAviso = function (msg) {
    var h = hoja('<h3>Mallas</h3><p class="msg">' + esc(msg).replace(/\n/g, '<br>') + '</p><div class="acts"><button type="button" class="b pri">Entendido</button></div>');
    h.querySelector('.b').onclick = function () { cerrarHoja(false); };
  };
  if (A) window.alert = function (m) { window.mallasAviso(m == null ? '' : String(m)); };

  // Actualizador
  var descargaVista = false;
  var ICON_UPD = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 4v11M7 10l5 5 5-5M5 20h14"/></svg>';
  window.mallasUpdate = function (u) {
    u = u || {};
    var cab = function (t, sub) { return '<div class="upd-ic">' + ICON_UPD + '</div><h3>' + t + '</h3>' + (sub ? '<p class="msg">' + sub + '</p>' : ''); };
    var setRow = function (txt) { var r = document.querySelector('#app-set [data-a="upd"] .v'); if (r) r.textContent = txt; };
    var marcarUpd = function () { var h = $('app-hoja'); if (h) h.setAttribute('data-kind', 'upd'); };
    switch (u.state) {
      case 'buscando': setRow('Buscando…'); break;
      case 'al-dia': setRow(''); mallasToast('Ya tienes la última versión (' + esc(u.current) + ')'); break;
      case 'error': setRow(''); mallasToast('No pude buscar actualizaciones. ' + (u.msg || '')); break;
      case 'disponible':
        setRow('Nueva');
        var h = hoja(cab('Mallas ' + esc(u.name) + ' está lista', 'Tienes la ' + esc(u.current) + '. Tu avance se queda en el teléfono.') +
          (u.notes ? '<div class="notes">' + esc(u.notes) + '</div>' : '') +
          '<div class="meta">' + (u.mb ? (Math.round(u.mb * 10) / 10).toString().replace('.', ',') + ' MB · ' : '') + 'desde GitHub</div>' +
          '<div class="acts"><button type="button" class="b sec" data-u="no">Ahora no</button><button type="button" class="b pri" data-u="si">Descargar</button></div>');
        marcarUpd();
        h.querySelector('[data-u="no"]').onclick = function () { cerrarHoja(false); };
        h.querySelector('[data-u="si"]').onclick = function () { if (A) A.downloadUpdate(); };
        break;
      case 'descargando':
        var pct = u.pct >= 0 ? u.pct : null, bar = $('app-upd-bar');
        // Si cerraste la hoja de descarga, el avance sigue solo en Ajustes, sin volver a abrirla.
        if (!bar && descargaVista) { setRow(pct == null ? 'Descargando' : pct + ' %'); break; }
        descargaVista = true;
        if (!bar) {
          hoja(cab('Descargando' + (u.name ? ' Mallas ' + esc(u.name) : '') + '…', 'Puedes seguir usando la app. Al terminar te pide instalarla.') +
            '<div class="prog"><i id="app-upd-bar"></i></div><div class="meta" id="app-upd-pct"></div>' +
            '<div class="acts"><button type="button" class="b sec" data-u="ok">Seguir usando</button></div>');
          marcarUpd();
          $('app-hoja').querySelector('[data-u="ok"]').onclick = function () { cerrarHoja(false); };
          bar = $('app-upd-bar');
        }
        bar.style.width = (pct == null ? 30 : pct) + '%'; bar.classList.toggle('ind', pct == null);
        var t = $('app-upd-pct'); if (t) t.textContent = pct == null ? 'Descargando…' : pct + ' %';
        setRow(pct == null ? 'Descargando' : pct + ' %');
        break;
      case 'permiso':
        descargaVista = false;
        hoja(cab('Falta un permiso', 'Android pide que permitas instalar apps desde Mallas. Actívalo y vuelve: la instalación sigue sola.') +
          '<div class="acts"><button type="button" class="b pri" data-u="ok">Entendido</button></div>');
        marcarUpd(); $('app-hoja').querySelector('[data-u="ok"]').onclick = function () { cerrarHoja(false); };
        break;
      case 'instalando': descargaVista = false; setRow(''); if ($('app-hoja') && $('app-hoja').getAttribute('data-kind') === 'upd') cerrarHoja(false); mallasToast('Abriendo el instalador…'); break;
      case 'fallo':
        descargaVista = false; setRow('');
        hoja(cab('La descarga falló', 'Revisa tu conexión e inténtalo otra vez.') +
          '<div class="acts"><button type="button" class="b sec" data-u="no">Cerrar</button><button type="button" class="b pri" data-u="si">Reintentar</button></div>');
        marcarUpd();
        $('app-hoja').querySelector('[data-u="no"]').onclick = function () { cerrarHoja(false); };
        $('app-hoja').querySelector('[data-u="si"]').onclick = function () { cerrarHoja(false); if (A) A.checkUpdate(); };
        break;
    }
  };

  /* ---------- Atrás del sistema ---------- */
  var CIERRES = { 'status-modal': 'closeStatusModal', 'cupos-modal': 'closeCuposModal', 'resenas-modal': 'closeResenas',
    'libre-pick-modal': 'libPickCerrar', 'prog-modal': 'closeProgramas', 'nv-modal': 'closeNovedades', 'fb-modal': 'closeFeedback',
    'coffee-modal': 'closeCoffeeModal', 'fx-modal': 'fxClose' };
  window.mallasKeyboard = function (abierto) { H.classList.toggle('kb', !!abierto); };
  window.mallasBack = function () {
    if (cerrarHoja(true)) return true;
    var s = $('app-set'); if (s && s.classList.contains('on')) { cerrarAjustes(); return true; }
    if ($('materia-menu') && window.closeMateriaMenu) { closeMateriaMenu(); return true; }
    var cmd = $('fx-cmd'); if (cmd && cmd.classList.contains('on')) { cmd.classList.remove('on'); return true; }
    var abiertos = document.querySelectorAll('.modal-overlay.active');
    if (abiertos.length) {
      var m = abiertos[abiertos.length - 1], fn = CIERRES[m.id];
      if (fn && typeof window[fn] === 'function') window[fn](); else m.classList.remove('active');
      return true;
    }
    var sheet = document.querySelector('#ld-sheet.open');
    if (sheet) { sheet.classList.remove('open'); return true; }
    if (H.classList.contains('landing')) {
      if (H.classList.contains('ld-desde-app') && window.closeLanding) { closeLanding(); return true; }
      return false;
    }
    var act = document.querySelector('.tab-btn.active');
    if (act && act.id !== 'tab-malla' && window.switchTab) { switchTab('malla'); return true; }
    return false;
  };

  // Al bajar, el título grande se encoge (como en iOS).
  var scT = false;
  addEventListener('scroll', function () {
    if (scT) return; scT = true;
    requestAnimationFrame(function () { scT = false; var y = scrollY;
      if (y > 40) H.classList.add('scrolled'); else if (y < 8) H.classList.remove('scrolled'); });
  }, { passive: true });

  function medirCabecera() {
    var h = document.querySelector('header'); if (!h) return;
    var poner = function () { H.style.setProperty('--hdr-h', h.offsetHeight + 'px'); };
    poner(); if (window.ResizeObserver) new ResizeObserver(poner).observe(h);
  }
  // Con las líneas apagadas, sus animaciones (que siguen corriendo aunque no se vean) se pausan.
  function pausarLineas() {
    var g = $('grid'); if (!g) return;
    var off = g.classList.contains('links-off');
    g.querySelectorAll('svg').forEach(function (v) { try { if (off) v.pauseAnimations(); else v.unpauseAnimations(); } catch (e) {} });
  }
  function envolverLineas() {
    ['drawLinks', 'applyLinksToggle'].forEach(function (n) {
      var f = window[n]; if (typeof f !== 'function') return;
      window[n] = function () { var r = f.apply(this, arguments); pausarLineas(); return r; };
    });
    pausarLineas();
  }
  function iniciar() { armarPestanas(); armarAjustes(); arrastreAjustes(); vigilarVentanas(); envolverLineas(); pintarFecha(); vigilarPersonalizar(); medirCabecera(); }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar); else iniciar();
})();
