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
    var syncBars = function () { try { A.setDark(H.getAttribute('data-theme') !== 'light'); } catch (e) {} };
    new MutationObserver(syncBars).observe(H, { attributes: true, attributeFilter: ['data-theme'] });
    syncBars();
  }

  /* ---------- Aviso corto ---------- */
  var toastT;
  window.mallasToast = function (msg) {
    if (A && typeof A.aviso === 'function' && H.classList.contains('con-nativo')) { try { A.aviso(JSON.stringify({ t: String(msg), s: '' })); return; } catch (e) {} }
    var t = $('app-toast');
    if (!t) { t = document.createElement('div'); t.id = 'app-toast'; t.setAttribute('role', 'status'); document.body.appendChild(t); }
    t.textContent = msg; t.classList.add('on');
    clearTimeout(toastT); toastT = setTimeout(function () { t.classList.remove('on'); }, 2600);
  };

  /* ---------- Pestañas: la barra, la lupa y la mini barra las dibuja la app; aquí solo se marca la activa ---------- */
  var ORDEN = ['malla', 'calc', 'agrupaciones', 'libre', 'horario', 'info'];
  function armarPestanas() {
    var tabs = document.querySelector('header .tabs'); if (!tabs) return;
    tabs.id = 'app-tabs';
    document.body.appendChild(tabs);
    var activa = function () { var a = document.querySelector('.tab-btn.active'); return a ? a.id.replace('tab-', '') : 'malla'; };
    // La pestaña activa queda marcada en <html> (t-malla, t-info…) para mostrar u ocultar cosas por pestaña.
    var marcar = function () { var k = activa(); ORDEN.forEach(function (t) { H.classList.toggle('t-' + t, t === k); }); };
    var sw = window.switchTab;
    if (typeof sw === 'function') window.switchTab = function (t) {
      var r = sw.apply(this, arguments);
      marcar(); actualizarMini(); if (NAT) try { A.tab(t); } catch (e) {}
      return r;
    };
    marcar();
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
  // La mini barra (tu próxima clase) es nativa: basta con mandarle el estado al día.
  function actualizarMini() { if (typeof enviarEstado === 'function') enviarEstado(); }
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
  // Los colores por defecto de la página (tinta, con luz verde o sin ella) no cuentan como cambio: ahí manda el diseño de la app.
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

  /* ---------- Engranaje de la cabecera (se ve en el modo plan): abre los Ajustes de la app ---------- */
  var GEAR = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></svg>';
  function armarAjustes() {
    var header = document.querySelector('header'); if (!header || $('app-gear') || !A || typeof A.ajustes !== 'function') return;
    var g = document.createElement('button');
    g.id = 'app-gear'; g.type = 'button'; g.setAttribute('aria-label', 'Ajustes'); g.innerHTML = GEAR;
    g.onclick = function () { A.ajustes(); };
    var h1 = header.querySelector('h1');
    if (h1) h1.after(g); else header.appendChild(g);
  }

  /* ---------- Ventanas de la página: íconos en vez de emojis, crecen desde donde tocaste y las largas llenan la pantalla ---------- */
  var ultimoToque = null; document.addEventListener('pointerdown', function (e) { ultimoToque = { x: e.clientX, y: e.clientY, t: Date.now() }; }, { capture: true, passive: true });
  var vestida = null, ventanaMO = null;
  var altoLibre = innerHeight, anchoVisto = innerWidth, abiertas = [];   // el alto sin teclado, y las que ya hicieron su entrada
  addEventListener('resize', function () { if (innerWidth !== anchoVisto) { anchoVisto = innerWidth; altoLibre = innerHeight; } });
  function vestirVentana() {
    abiertas = abiertas.filter(function (x) { return x.classList.contains('active') || x.classList.contains('on'); });
    var vs = document.querySelectorAll('.modal-overlay.active, #fx-cmd.on'), v = vs[vs.length - 1]; if (!v || v === vestida) return; vestida = v; var yaEstaba = abiertas.indexOf(v) >= 0; if (!yaEstaba) abiertas.push(v); altoLibre = Math.max(altoLibre, innerHeight); var alto = altoLibre;
    var c = v.querySelector('.modal-content, .fx-cmd-box'), mide = function () { if (c && v.classList.contains('modal-overlay') && !v.classList.contains('hoja')) v.classList.toggle('larga', v.classList.contains('larga') || c.scrollHeight > alto * .68); };
    v.classList.remove('larga'); if (window.mallasIconos) mallasIconos(v); mide();
    if (ventanaMO) ventanaMO.disconnect();
    ventanaMO = new MutationObserver(function (ms) {
      if (!v.classList.contains('active') && !v.classList.contains('on')) { ventanaMO.disconnect(); ventanaMO = null; vestida = null; vestirVentana(); return; }
      ms.forEach(function (m) { m.addedNodes.forEach(function (n) { if (n.isConnected && window.mallasIconos) mallasIconos(n); }); }); mide();
    });
    ventanaMO.observe(v, { childList: true, subtree: true, attributes: true, attributeFilter: ['class'] });
    if (!yaEstaba && c && c.animate && !v.classList.contains('hoja') && !matchMedia('(prefers-reduced-motion: reduce)').matches) {
      var b = c.getBoundingClientRect(), o = ultimoToque && Date.now() - ultimoToque.t < 1200 ? ultimoToque : { x: b.left + b.width / 2, y: b.bottom };
      c.style.transformOrigin = (o.x - b.left) + 'px ' + (o.y - b.top) + 'px';
      c.animate([{ transform: 'scale(.4)', opacity: 0 }, { opacity: 1, offset: .35 }, { transform: 'none', opacity: 1 }], { duration: 420, easing: 'cubic-bezier(.2,1.25,.35,1)' });
    }
  }

  /* ---------- Si hay una ventana abierta, la barra de abajo se esconde (sin selectores pesados) ---------- */
  function vigilarVentanas() {
    var ultimo = null;
    var sync = function () {
      var abierto = !!document.querySelector('.modal-overlay.active, #app-hoja.on, #fx-cmd.on');
      H.classList.toggle('app-modal', abierto); vestirVentana();
      if (NAT && abierto !== ultimo) { ultimo = abierto; try { A.capa(abierto); } catch (e) {} }
    };
    new MutationObserver(function (recs) {
      for (var i = 0; i < recs.length; i++) {
        var t = recs[i].target;
        if (t === vestida && t.classList.contains('modal-overlay') && t.classList.contains('active')) continue;
        if (t.id === 'app-hoja' || t.id === 'fx-cmd' || (t.classList && t.classList.contains('modal-overlay'))) { sync(); return; }
      }
    }).observe(document.body, { subtree: true, attributes: true, attributeFilter: ['class'] });
    new MutationObserver(vestirFoco).observe(document.body, { childList: true });
    sync();
  }

  /* ---------- Materias de la página (modo plan): en el celular, sin efectos de cursor ni menú del sistema ---------- */
  var tactil = false;
  document.addEventListener('pointerdown', function (e) { tactil = e.pointerType !== 'mouse'; }, true);
  // En el celular, el "pasar el cursor" de la página (que oscurece la malla) no se dispara al tocar.
  document.addEventListener('mouseover', function (e) { if (tactil && e.target.closest && e.target.closest('#grid')) e.stopImmediatePropagation(); }, true);
  document.addEventListener('contextmenu', function (e) { if (e.target.closest && e.target.closest('#grid .materia')) e.preventDefault(); }, true);

  function fn(n) { return typeof window[n] === 'function' ? window[n] : null; }
  // La hoja del foco (la crea la página): cuenta lo que necesita y lo que abre, y se puede bajar con el dedo.
  function contarFoco() {
    var f = $('focus-chip'); if (!f) return;
    var q = document.querySelectorAll('#grid .materia.rel-req').length, o = document.querySelectorAll('#grid .materia.rel-open').length;
    var is = f.querySelectorAll('i');
    if (is.length === 2) { is[0].textContent = q ? 'Necesitas ' + q : 'Sin requisitos'; is[1].textContent = o ? 'Abre ' + o : 'No abre otras'; }
  }
  function vestirFoco() {
    var f = $('focus-chip'); H.classList.toggle('app-focus', !!f); pausarLineas();
    if (!f || f.dataset.app) return; f.dataset.app = '1';
    f.setAttribute('role', 'dialog'); f.setAttribute('aria-label', 'Conexiones de la materia');
    contarFoco();
    arrastrable(f, function () { var u = fn('unpinFocus'); if (u) u(); });
  }

  /* ---------- Hojas que siguen el dedo: se bajan con impulso y vuelven con resorte ---------- */
  function arrastrable(panel, cerrar) {
    var d = null;
    panel.addEventListener('pointerdown', function (e) {
      if (e.pointerType === 'mouse' || e.target.closest('input, textarea, select, .prog')) return;
      var sc = e.target.closest('.s, .modal-content');
      d = { y: e.clientY, x: e.clientX, t: Date.now(), dy: 0, on: false, top: sc ? sc.scrollTop : 0, pts: [] };
    });
    panel.addEventListener('pointermove', function (e) {
      if (!d) return;
      var dy = e.clientY - d.y, dx = e.clientX - d.x;
      if (!d.on) {
        if (Math.abs(dx) > 10 && Math.abs(dx) > Math.abs(dy)) { d = null; return; }
        if (Math.abs(dy) < 8) return;
        if (dy < 0 || d.top > 0) { d = null; return; }     // hacia arriba, o con el contenido desplazado: es desplazarse
        d.on = true; panel.style.transition = 'none';
      }
      d.dy = dy > 0 ? dy : dy * 0.18;                      // hacia arriba cuesta (como en iOS)
      d.pts.push([Date.now(), e.clientY]); if (d.pts.length > 5) d.pts.shift();
      panel.style.transform = 'translateY(' + d.dy + 'px)';
    });
    var soltar = function () {
      if (!d) return; var x = d; d = null; if (!x.on) return;
      var v = 0; if (x.pts.length > 1) { var a = x.pts[0], b = x.pts[x.pts.length - 1]; if (Date.now() - b[0] < 80) v = (b[1] - a[1]) / Math.max(1, b[0] - a[0]); }
      if (x.dy > panel.offsetHeight * 0.32 || v > 0.55) {
        panel.style.transition = 'transform .24s cubic-bezier(.23,1,.32,1)'; panel.style.transform = 'translateY(110%)';
        setTimeout(function () { if (panel.isConnected) cerrar(true); panel.style.transition = ''; panel.style.transform = ''; }, 230);
      } else {
        panel.style.transition = 'transform var(--spring-t) var(--spring)'; panel.style.transform = '';
      }
    };
    panel.addEventListener('pointerup', soltar); panel.addEventListener('pointercancel', soltar);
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
    clearTimeout(hojaT); h.classList.remove('cerrando');
    h.innerHTML = '<div class="s"><div class="grab"></div>' + html + '</div>';
    h.classList.add('on');
    var sh = h.querySelector('.s');
    if (sh.scrollHeight <= sh.clientHeight + 2) sh.style.touchAction = 'none';
    arrastrable(sh, function (yaSalio) { cerrarHoja(true, yaSalio); });
    return h;
  }
  var hojaT;
  function cerrarHoja(porFuera, yaSalio) {
    var h = $('app-hoja'); if (!h || !h.classList.contains('on')) return false;
    if (h.classList.contains('cerrando')) return true;
    // Sale hacia abajo; el aviso queda respondido de una vez.
    h.classList.add('cerrando'); clearTimeout(hojaT); hojaT = setTimeout(function () { h.classList.remove('on', 'cerrando'); }, yaSalio ? 160 : 200);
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
    var setRow = function () {};   // el estado («Nueva», «45 %») lo muestra la fila nativa de Ajustes
    var marcarUpd = function () { var h = $('app-hoja'); if (h) h.setAttribute('data-kind', 'upd'); };
    switch (u.state) {
      case 'buscando': setRow('Buscando…'); break;
      case 'al-dia': setRow(''); mallasToast('Ya tienes la última versión (' + esc(u.current) + ')'); break;
      case 'error': setRow(''); mallasToast('No pude buscar actualizaciones. ' + (u.msg || '')); break;
      case 'disponible':
        setRow('Nueva');
        // Búsqueda automática al abrir: solo un aviso corto, sin abrir la hoja encima de lo que estés haciendo
        if (u.quiet) { mallasToast('Mallas ' + esc(u.name) + ' está lista · Ajustes → Buscar actualizaciones'); break; }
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
    if ($('materia-menu') && window.closeMateriaMenu) { closeMateriaMenu(); return true; }
    var cmd = $('fx-cmd'); if (cmd && cmd.classList.contains('on')) { cmd.classList.remove('on'); return true; }
    var abiertos = document.querySelectorAll('.modal-overlay.active');
    if (abiertos.length) {
      var m = abiertos[abiertos.length - 1], fn = CIERRES[m.id];
      if (fn && typeof window[fn] === 'function') window[fn](); else m.classList.remove('active');
      return true;
    }
    if ($('focus-chip') && window.unpinFocus) { unpinFocus(); return true; }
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
    var off = g.classList.contains('links-off') && !g.classList.contains('has-focus');
    g.querySelectorAll('svg').forEach(function (v) { try { if (off) v.pauseAnimations(); else v.unpauseAnimations(); } catch (e) {} });
    contarFoco();
  }
  function envolverLineas() {
    ['drawLinks', 'applyLinksToggle'].forEach(function (n) {
      var f = window[n]; if (typeof f !== 'function') return;
      window[n] = function () { var r = f.apply(this, arguments); pausarLineas(); return r; };
    });
    pausarLineas();
  }

  /* ==========================================================================
     Motor para la app nativa: la página sigue haciendo todos los cálculos (estados, requisitos, avance)
     y la app nativa dibuja la Malla, la barra, Ajustes y las hojas. Las demás pestañas y las ventanas
     de la página se ven encima de la parte nativa mientras se pasan.
     ========================================================================== */
  var NAT = !!(A && typeof A.estado === 'function');
  function texto(el) {
    if (!el) return '';
    // Las cifras animadas (number-flow) se dibujan por dentro y no salen en textContent: se usa el valor guardado.
    if (el.dataset && el.dataset.v != null && el.querySelector('number-flow')) {
      var k = (el.dataset.nf || '').split('\u0000');
      return ((k[0] || '') + el.dataset.v + (k[1] || '').replace(/\{.*$/, '')).replace(/\s+/g, ' ').trim();
    }
    return el.textContent.replace(/\s+/g, ' ').trim();
  }
  // Colores de Personalizar en #rrggbb (la app los entiende así, vengan como vengan)
  var lienzo = null;
  function hexDe(css) {
    if (!css) return '';
    try {
      lienzo = lienzo || document.createElement('canvas').getContext('2d');
      lienzo.fillStyle = '#000'; lienzo.fillStyle = css.trim();
      var v = String(lienzo.fillStyle); return /^#[0-9a-f]{6}$/i.test(v) ? v : '';
    } catch (e) { return ''; }
  }
  // Leer estilos calculados cuesta: solo se recalcula si cambió el color elegido o el modo día/noche
  var temaMemo = null, temaClave = null;
  function temaNativo() {
    var c = H.classList, u = $('fx-user');
    var clave = (H.getAttribute('data-theme') || '') + '|' + c.contains('fx-p') + c.contains('fx-a') + '|' + (u ? u.textContent : '');
    if (temaMemo && clave === temaClave) return temaMemo;
    var cs = getComputedStyle(H);
    var val = function (n) { return cs.getPropertyValue(n).trim(); };
    temaClave = clave;
    temaMemo = {
      ok: c.contains('fx-p') ? hexDe(val('--primary')) : '',
      okOn: c.contains('fx-p') ? hexDe(val('--on-primary')) : '',
      req: c.contains('fx-a') ? hexDe(val('--accent')) : ''
    };
    return temaMemo;
  }
  // Apariencia elegida en la app (viaja con el respaldo): modo noche, día o automático y el color
  function aparNativo() {
    var modo = ''; try { modo = localStorage.getItem('mallas_modo') || ''; } catch (e) {}
    if (modo !== 'noche' && modo !== 'dia' && modo !== 'auto') modo = H.getAttribute('data-theme') === 'light' ? 'dia' : 'noche';
    var color = ''; try { color = typeof window.fxColorActual === 'function' ? fxColorActual() : ''; } catch (e) {}
    return { modo: modo, color: color || 'Luz verde' };
  }
  function ponerTema(t) {
    if (typeof window.applyTheme === 'function') applyTheme(t); else H.setAttribute('data-theme', t);
    try { localStorage.setItem('theme_iq', t); } catch (e) {}
  }
  function proximaInfo() {
    var p = proxima(); if (!p) return null;
    var s = p.s, cuando, cls = '';
    if (p.k === 0 && s.s <= p.m) { cuando = 'Ahora · hasta ' + hhmm(s.e); cls = 'now'; }
    else if (p.k === 0 && s.s - p.m < 60) { cuando = 'En ' + (s.s - p.m) + ' min'; cls = 'soon'; }
    else if (p.k === 0) cuando = 'Hoy';
    else if (p.k === 1) cuando = 'Mañana';
    else if (p.k === 7) cuando = 'Próximo ' + DIAS_L[new Date().getDay()].toLowerCase();
    else cuando = DIAS_L[(new Date().getDay() + p.k) % 7];
    return { hora: hhmm(s.s), cuando: cuando + (s.salon ? ' · ' + s.salon : ''), nombre: p.h.nombre || p.h.codigo || 'Clase', cls: cls };
  }
  // Promedio: lo que la app necesita para dibujar la calculadora (las cuentas son las de la página)
  function calcNativo() {
    try {
      var nivs = (typeof nivelacionMaterias !== 'undefined' && nivelacionMaterias) || [];
      var notas = (typeof nivelacionNotas !== 'undefined' && nivelacionNotas) || {};
      var hay = typeof hasNivelacion !== 'undefined' && !!hasNivelacion;
      var tp = 0, tc = 0, num = function (x) { var n = parseFloat(x); return isNaN(n) ? NaN : Math.min(5, Math.max(0, n)); };
      if (hay) nivs.forEach(function (m) { var n = num(notas[m.id]), c = +m.c; if (!isNaN(n) && c > 0) { tp += n * c; tc += c; } });
      var fijo = {}; data.forEach(function (s) { s.mat.forEach(function (m) { fijo[m.id] = m; }); });
      var sems = semestres.map(function (s) {
        var sp = 0, sc = 0;
        var mats = s.materias.map(function (m) {
          var n = num(m.nota), c = parseFloat(m.creds);
          if (!isNaN(n) && c > 0) { tp += n * c; tc += c; sp += n * c; sc += c; }
          return { mid: String(m.materiaId || ''), nombre: String(m.nombre || ''), nota: m.nota == null ? '' : String(m.nota), creds: m.creds == null ? '' : String(m.creds),
            custom: m.materiaId === 'custom', fijo: !!(m.materiaId && m.materiaId !== 'custom') };
        });
        return { id: s.id, papi: sc > 0 ? (sp / sc).toFixed(2) : '0.00', mats: mats };
      });
      return { papa: tc > 0 ? (tp / tc).toFixed(2) : '0.00', creds: String(tc), nivHay: nivs.length > 0, nivOn: hay,
        niv: nivs.map(function (m) { return { id: m.id, n: m.n, c: String(m.c), nota: notas[m.id] == null ? '' : String(notas[m.id]), ing: m.id.indexOf('niv_ing') === 0 }; }),
        sems: sems, ops: data.map(function (s) { return { sem: String(s.sem), mats: s.mat.map(function (m) { return { id: m.id, n: m.n, c: String(m.c) }; }) }; }) };
    } catch (e) { return null; }
  }
  // Programa: agrupaciones con lo que ya aprobaste (por código del SIA)
  var planoDiv = null;
  var planoMemo = new Map();
  function plano(html) { if (!html) return ''; var mk = String(html); if (planoMemo.has(mk)) return planoMemo.get(mk); if (planoMemo.size > 400) planoMemo.clear(); var r = plano0(mk); planoMemo.set(mk, r); return r; }
  function plano0(html) { planoDiv = planoDiv || document.createElement('div'); planoDiv.innerHTML = String(html).replace(/<br\s*\/?>/gi, '\n').replace(/<\/(p|div|li)>/gi, '\n'); return planoDiv.textContent.replace(/[ \t]+/g, ' ').replace(/ *\n */g, '\n').replace(/\n{3,}/g, '\n\n').trim(); }
  function agrNativo() {
    try {
      var gc = fn('getCombinedState'), ok = {};
      data.forEach(function (s) { s.mat.forEach(function (m) { if (m.siaId && gc && gc(m.id) === 'approved') ok[m.siaId] = 1; }); });
      return agrupacionesInfo.map(function (g) {
        return { t: g.title || '', tipo: g.type || '', texto: g.isText ? plano(g.text) : '', nota: plano(g.nota), req: g.req == null ? '' : String(g.req),
          obl: g.obl == null ? '' : String(g.obl), opt: g.opt == null ? '' : String(g.opt),
          mats: (g.isText ? [] : (g.materias || [])).map(function (m) { return { id: String(m.id), n: m.n, c: m.c == null ? '' : String(m.c), ob: !!m.ob, nosia: !!m.nosia, ok: !!ok[m.id] }; }) };
      });
    } catch (e) { return []; }
  }
  // Horario: planes, materias puestas, lista de materias con sus grupos del SIA y búsqueda
  var horQ = '', horCatT = 0, horCatV = null;
  // El catálogo del buscador cuesta (lee toda la libre guardada): se reutiliza unos segundos
  function horCat() { var t = Date.now(); if (!horCatV || t - horCatT > 4000) { horCatV = horCatalogo(); horCatT = t; } return horCatV; }
  function horNativo() {
    try {
      var nm = function (x) { return typeof horN === 'function' ? horN(x) : String(x || '').toLowerCase(); };
      var res = HOR_PLANES.map(horResumenPlan), usados = res.filter(function (r) { return r.n; });
      var todas = {}; usados.forEach(function (r) { r.cods.forEach(function (c) { todas[c] = 1; }); });
      var enTodos = Object.keys(todas).filter(function (c) { return usados.every(function (r) { return r.cods.has(c); }); });
      var nom = function (c) { for (var i = 0; i < usados.length; i++) { var h = usados[i].l.find(function (x) { return x.codigo === c; }); if (h) return h.nombre; } return c; };
      var mejor = usados.length > 1 ? usados.slice().sort(function (a, b) { return a.cruces - b.cruces || a.llenos - b.llenos || b.cred - a.cred; })[0].p : '';
      var conf = horConflictos();
      var dia = function (d) { var x = HOR_DIAS.find(function (k) { return k[0] === d; }); return x ? x[1] : d; };
      var q = nm(horQ.trim());
      return {
        plan: horPlan, mejor: mejor, estado: texto($('hor-estado')), soloFav: !!horSoloFav, sinCruce: !!horSinCruce, pares: conf.pares,
        planes: res.map(function (r) { return { p: r.p, n: r.n, cred: r.cred, cruces: r.cruces, llenos: r.llenos,
          solo: usados.length > 1 ? Array.from(r.cods).filter(function (c) { return enTodos.indexOf(c) < 0; }).map(nom) : [] }; }),
        items: horario.map(function (h) { return { key: h.key, codigo: h.codigo, nombre: h.nombre, grupo: h.grupo, profes: h.profes ? nomPropio(String(h.profes)) : '',
          cupos: h.cupos == null ? -1 : h.cupos, ausente: !!h.ausente, cred: horCreditos(h), conf: conf.conf.has(h.key),
          slots: (h.slots || []).map(function (x) { return { d: x.d, s: x.s, e: x.e, salon: x.salon || '', t: dia(x.d) + ' ' + horFmt(x.s) + '–' + horFmt(x.e) }; }) }; }),
        lista: horListaTodas().map(function (e) {
          var open = horOpen === e.codigo, gs = horGrupos[e.codigo];
          return { codigo: e.codigo, nombre: e.nombre || e.codigo, open: open, err: horErr[e.codigo] || '', cargando: open && !gs && !horErr[e.codigo],
            enHor: horario.some(function (h) { return h.codigo === e.codigo; }),
            grupos: open && gs ? gs.map(function (g, i) {
              var enHor = horario.some(function (h) { return h.key === g.key; });
              return { i: i, key: g.key, grupo: g.grupo, profes: g.profes ? String(g.profes).split(/\s*,\s*/).map(nomPropio).join(', ') : 'No informado',
                cupos: g.cupos == null ? -1 : g.cupos, sinHorario: !!g.sinHorario, enHor: enHor, fav: horFavs.has(g.key),
                cruces: enHor ? [] : horCruces(g), slots: g.slots.map(function (x) { return dia(x.d) + ' ' + horFmt(x.s) + '–' + horFmt(x.e) + (x.salon ? ' · ' + x.salon : ''); }) };
            }) : [] };
        }),
        busq: q ? horCat().filter(function (c) { return nm(c.id + ' ' + c.nombre).indexOf(q) >= 0; }).slice(0, 25)
          .map(function (c) { return { id: c.id, nombre: c.nombre, libre: c.libre ? 'Libre elección' : '' }; }) : []
      };
    } catch (e) { return null; }
  }
  // Libre elección: catálogo del SIA (la página lo descarga y filtra)
  var libLim = 60;
  function libNativo() {
    try {
      var sel = $('libre-fuente'), qi = $('libre-q'), oc = $('libre-solo-prog');
      return { fuente: sel ? sel.value : '', fuentes: sel ? Array.prototype.map.call(sel.options, function (o) { return { v: o.value, t: o.textContent.trim() }; }) : [],
        q: qi ? qi.value : '', ocultar: !!(oc && oc.checked), estado: texto($('libre-status')), cargando: !libreData && texto($('libre-status')).indexOf('⚠') < 0, total: libreView.length,
        items: libreView.slice(0, libLim).map(function (a, i) { return { i: i, codigo: String(a.codigo), nombre: a.nombre, cred: a.creditos == null ? '' : String(a.creditos), sin: !!a.sinProgramar, cup: a.sinProgramar || typeof libreCupo !== 'function' ? -1 : libreCupo(a.codigo) }; }) };
    } catch (e) { return null; }
  }
  window.libreCuposAviso = function () { if (tabAct === 'libre') enviarEstado(); };
  // Info: la página arma sus tarjetas; la app las lee como bloques y cada toque se le pasa al elemento real
  var infoNid = 0;
  function nid(el) { if (!el.dataset.nid) el.dataset.nid = String(++infoNid); return el.dataset.nid; }
  function colorDe(el) { if (!el) return ''; var st = el.getAttribute('style') || ''; var m = /(?:background|--ec)\s*:\s*([^;]+)/.exec(st); return m ? hexDe(m[1]) : ''; }
  function accion(el) {
    var on = el.getAttribute('aria-selected') === 'true' || el.getAttribute('aria-pressed') === 'true' || /(^|\s)(on|cur|active)(\s|$)/.test(el.className || '');
    var href = el.tagName === 'A' ? (el.getAttribute('href') || '') : '';
    var cp = /infoCopiar\('([^']+)'/.exec(el.getAttribute('onclick') || '');
    var sm = el.querySelector('small'), t = texto(el);
    if (sm) { var c2 = el.cloneNode(true); var s2 = c2.querySelector('small'); if (s2) s2.remove(); t = texto(c2) + ' · ' + texto(sm); }
    return { t: t, id: nid(el), on: on, dis: !!el.disabled, tel: href.indexOf('tel:') === 0, url: /^https?:/.test(href), cp: cp ? cp[1] : '' };
  }
  function bloques(root) {
    var out = [], acts = null;
    var flush = function () { if (acts && acts.length) out.push({ k: 'acts', a: acts }); acts = null; };
    var INTER = 'button,a,input,select,table,li,h3,h4,.gr-meter,[onclick],[role=button]';
    (function walk(el) {
      if (el.nodeType === 3) { var t = el.textContent.replace(/\s+/g, ' ').trim(); if (t) { flush(); out.push({ k: 'p', t: t }); } return; }
      if (el.nodeType !== 1 || el.hidden || el.tagName === 'SCRIPT' || el.tagName === 'STYLE') return;
      var tag = el.tagName, cls = typeof el.className === 'string' ? el.className : '';
      if (tag === 'BUTTON' || tag === 'A') { (acts = acts || []).push(accion(el)); return; }
      if (tag === 'INPUT' || tag === 'TEXTAREA') { flush(); out.push({ k: 'input', id: el.id, ph: el.placeholder || '', v: el.value || '' }); return; }
      if (tag === 'H3') { flush(); out.push({ k: 'h3', t: texto(el) }); return; }
      if (tag === 'DETAILS') {
        flush(); var su = el.querySelector('summary');
        if (su) out.push({ k: 'fila', t: texto(su) + (el.open ? '  ▴' : '  ▾'), id: nid(su), c: '', on: false, past: false, a: [] });
        if (el.open) Array.prototype.forEach.call(el.childNodes, function (n) { if (n !== su) walk(n); });
        return;
      }
      if (tag === 'LI' && el.querySelector('button')) {
        flush(); var bt = el.querySelector('button'), abierto = bt.getAttribute('aria-expanded') === 'true';
        out.push({ k: 'fila', t: texto(bt).replace(/\s*›\s*$/, '') + (abierto ? '  ▴' : '  ▾'), id: nid(bt), c: '', on: abierto, past: false, a: [] });
        if (abierto) { var dd = el.cloneNode(true); var b2 = dd.querySelector('button'); if (b2) b2.remove(); var td = texto(dd); if (td) out.push({ k: 'p', t: td }); }
        return;
      }
      if (/src/.test(cls) && el.querySelector('a')) {
        flush(); out.push({ k: 'src', t: texto(el) });
        acts = Array.prototype.map.call(el.querySelectorAll('a,button'), accion); flush(); return;
      }
      if (tag === 'TABLE') { flush(); out.push({ k: 'tabla', filas: Array.prototype.map.call(el.rows, function (rw) { return { cls: rw.className || '', head: rw.parentNode.tagName === 'THEAD', c: Array.prototype.map.call(rw.cells, texto) }; }) }); return; }
      if (/(^|\s)gr-meter(\s|$)/.test(cls)) { flush(); var sp = el.querySelectorAll('.gr-meter-l span'), bi = el.querySelector('.gr-bar i');
        out.push({ k: 'meter', l: texto(sp[0]), v: texto(sp[1]), pct: parseFloat(bi && bi.style.width) || 0 }); return; }
      var fila = /(^|\s)(ic-row|dt-row|up-item|lnk|stp|com-next|lh-top)(\s|$)/.test(cls);
      var clic = el.hasAttribute('onclick') || el.getAttribute('role') === 'button';
      if (fila || clic) {
        flush();
        var lab = [], a2 = [];
        (function w2(n) { if (n.nodeType === 3) { var t = n.textContent.replace(/\s+/g, ' ').trim(); if (t) lab.push(t); return; } if (n.nodeType !== 1) return;
          if (n.tagName === 'BUTTON' || n.tagName === 'A') { a2.push(accion(n)); return; } Array.prototype.forEach.call(n.childNodes, w2); })(el);
        out.push({ k: 'fila', t: lab.join(' ').replace(/\s*·\s*(·\s*)+/g, ' · ').replace(/^[\s·]+|[\s·]+$/g, ''), id: clic ? nid(el) : '', c: colorDe(el.querySelector('i')) || colorDe(el), on: /(^|\s)(cur|sel)(\s|$)/.test(cls), past: /(^|\s)(past|done)(\s|$)/.test(cls), a: a2 });
        return;
      }
      if (tag === 'LI') { flush(); out.push({ k: 'li', t: texto(el) }); return; }
      var hoja = !el.querySelector(INTER);
      if (hoja && (tag === 'H4' || /(^|\s)(ic-h|ld-sheet-pt|com-sub|cd-date)(\s|$)/.test(cls))) { flush(); out.push({ k: 'h4', t: texto(el) }); return; }
      if (hoja && /src|ic-note|gr-ask|gr-when|gr-detail|gr-state|cd-sub|cd-none|hor-msg/.test(cls)) { flush(); out.push({ k: /src/.test(cls) ? 'src' : (/gr-state/.test(cls) ? 'estado' : 'p'), t: texto(el), ok: /\bok\b/.test(cls) }); return; }
      if (hoja && (tag === 'P' || tag === 'SMALL' || tag === 'SUMMARY')) { var tt = texto(el); if (tt) { flush(); out.push({ k: tag === 'SUMMARY' ? 'h4' : 'p', t: tt }); } return; }
      Array.prototype.forEach.call(el.childNodes, walk);
    })(root);
    flush();
    return out;
  }
  function infoNativo() {
    try {
      var tarjetas = [];
      ['com-card', 'dt-card', 'grado-card'].forEach(function (id) { var el = $(id); if (el && !el.hidden && el.innerHTML.trim()) tarjetas.push({ id: id, b: bloques(el) }); });
      document.querySelectorAll('#info-view .info-grid .info-card').forEach(function (el, i) { tarjetas.push({ id: 'g' + i, emerg: el.classList.contains('emerg'), b: bloques(el) }); });
      // Semestre y cuenta atrás
      var now = new Date(), ini = pDate(SEM.inicio), fin = pDate(SEM.fin), cf = pDate(SEM.cierreFin);
      var sig = function (d) { var x = new Date(d); x.setDate(x.getDate() + 1); return x; };
      var target = 0, lbl = 'Semestre terminado', nota = '¡Disfruta tus vacaciones!';
      if (now < ini) { target = ini.getTime(); lbl = 'Faltan para iniciar clases'; nota = 'Inicio de clases: ' + fmtFecha(ini); }
      else if (now < sig(fin)) { target = sig(fin).getTime(); lbl = 'Para que termine el semestre'; nota = 'Fin de clases: ' + fmtFecha(fin); }
      else if (now < sig(cf)) { target = sig(cf).getTime(); lbl = 'Para el reporte final de notas'; nota = 'Reporte 100% de calificaciones: ' + fmtFecha(cf); }
      var a0 = ini.getTime(), b0 = sig(fin).getTime(), pct = Math.max(0, Math.min(100, (now - a0) / (b0 - a0) * 100));
      var st = semEstado(now);
      var hero = { nombre: SEM.nombre, fase: st.texto, semanas: SEM.semanas, wk: Array.prototype.map.call(document.querySelectorAll('#sem-hero .wk'), function (w) { return w.classList.contains('cur') ? 2 : w.classList.contains('past') ? 1 : 0; }),
        pct: pct, lbl: lbl, nota: nota, target: target };
      // Calendario
      var cc = $('cal-card'), cal = null;
      if (cc && cc.querySelector('.cal-grid')) {
        var g = cc.querySelector('.cal-grid'), celdas = [];
        Array.prototype.forEach.call(g.children, function (d) {
          if (d.classList.contains('cal-dow')) return;
          if (d.classList.contains('cal-wk')) { celdas.push({ wk: texto(d), cur: d.classList.contains('cur') }); return; }
          var dots = Array.prototype.map.call(d.querySelectorAll('.cal-dots i'), colorDe);
          var n = ''; Array.prototype.forEach.call(d.childNodes, function (x) { if (x.nodeType === 3) n += x.textContent; });
          celdas.push({ n: n.trim(), out: d.classList.contains('out'), insem: d.classList.contains('insem'), hoy: d.classList.contains('today'), sel: d.classList.contains('sel'),
            ev: d.classList.contains('ev') ? colorDe(d) : '', dots: dots, id: d.classList.contains('out') ? '' : nid(d) });
        });
        var navs = cc.querySelectorAll('.cal-nav');
        cal = { titulo: texto(cc.querySelector('h3')).replace(/^\S+\s/, ''), mes: texto(cc.querySelector('.cal-mes')),
          prev: navs[0] ? { id: nid(navs[0]), dis: navs[0].disabled } : null, next: navs[1] ? { id: nid(navs[1]), dis: navs[1].disabled } : null,
          hoy: cc.querySelector('.cal-hoy') ? nid(cc.querySelector('.cal-hoy')) : '', com: cc.querySelector('.cal-com') ? accion(cc.querySelector('.cal-com')) : null,
          celdas: celdas, ley: Array.prototype.map.call(cc.querySelectorAll('.cal-leg .lg'), function (x) { return { t: texto(x), c: colorDe(x.querySelector('i')) }; }),
          det: cc.querySelector('.cal-detail') ? { fecha: texto(cc.querySelector('.cd-date')), sub: texto(cc.querySelector('.cd-sub')),
            evs: Array.prototype.map.call(cc.querySelectorAll('.cal-detail .ev-chip'), function (x) { return { t: texto(x), c: colorDe(x) }; }), nada: texto(cc.querySelector('.cal-detail .cd-none')) } : null,
          proxNada: (function () { var n = cc.querySelector('.cal-layout > div:last-child > .cd-none'); return n ? texto(n) : ''; })(),
          prox: Array.prototype.map.call(cc.querySelectorAll('.up-item'), function (x) { return { id: nid(x), t: texto(x.querySelector('b')), f: texto(x.querySelector('small')), rel: texto(x.querySelector('span')), c: colorDe(x.querySelector('i')) }; }) };
      }
      return { hero: hero, cal: cal, tarjetas: tarjetas };
    } catch (e) { return null; }
  }
  var calcYa = false, agrYa = false, tabAct = 'malla';
  function estadoNativo() {
    tabAct = (document.querySelector('.tab-btn.active') || { id: 'tab-malla' }).id.replace('tab-', '');
    var g = $('grid'); if (!g) return null;
    var gm = fn('getMatInfo'), lr = fn('linkReqs'), cn = fn('getCalcNota');
    var sems = [];
    g.querySelectorAll('.semestre-col').forEach(function (col) {
      var head = col.querySelector('.sem-header'), cr = head && head.querySelector('.sem-cr');
      var items = [];
      Array.prototype.forEach.call(col.children, function (el) {
        if (el.classList.contains('cat-tag')) { items.push({ t: 'cat', n: texto(el) }); return; }
        if (!el.classList.contains('materia') || !el.dataset.id) return;
        var id = el.dataset.id, m = (gm && gm(id)) || {};
        var st = el.classList.contains('approved') ? 'ok' : el.classList.contains('status-failed') ? 'failed' :
          el.classList.contains('status-ready') ? 'ready' : el.classList.contains('status-locked-partial') ? 'partial' : 'locked';
        var rq = [], firm = [];
        try { rq = lr ? lr(m, true) : []; firm = lr ? lr(m) : []; } catch (e) {}
        var nm = el.querySelector('.m-name'), lib = el.querySelector('.m-libre');
        items.push({ t: 'm', id: id, n: nm ? texto(nm).replace(/[✅❌]/g, '').trim() : (m.n || id), c: m.c || 0, k: el.dataset.k || m.cat || '',
          st: st, lib: lib ? texto(lib).replace(/^📌\s*/, '') : '', rq: rq, rv: rq.filter(function (x) { return firm.indexOf(x) < 0; }),
          calc: !!(cn && cn(id) !== -1) });
      });
      sems.push({ s: String(col.dataset.sem), t: head ? texto(head.childNodes[0]) : '', cr: texto(cr), items: items });
    });
    var kpis = [];
    document.querySelectorAll('#kpi-row .kpi').forEach(function (k) { kpis.push({ l: texto(k.querySelector('span')), v: texto(k.querySelector('b')), s: texto(k.querySelector('small')) }); });
    var acc = [];
    ['plan-reset', 'plan-toggle', 'links-toggle'].forEach(function (id) { var b = $(id); if (b && !b.hidden) acc.push({ id: id, t: texto(b), on: b.getAttribute('aria-pressed') === 'true' }); });
    var rs = document.querySelector('#malla-view .mt-actions .btn-reset:not([id])'); if (rs) acc.push({ id: 'reset', t: texto(rs), on: false });
    var dt = [];
    document.querySelectorAll('#dt-switch button').forEach(function (b, i) { dt.push({ i: i, t: texto(b), on: b.classList.contains('on') || b.getAttribute('aria-selected') === 'true' }); });
    var bar = $('p-bar'), pct = bar ? parseFloat(bar.style.width) || 0 : 0;
    return {
      sems: sems, kpis: kpis, total: texto($('total-c')), perc: texto($('perc-c')), pct: pct, acc: acc, dt: dt,
      prog: texto($('prog-nombre')), hint: texto(document.querySelector('#malla-view .hint')),
      plan: !!(window.MallaPlan && MallaPlan.on), links: !g.classList.contains('links-off'),
      landing: H.classList.contains('landing'), tab: (document.querySelector('.tab-btn.active') || { id: 'tab-malla' }).id.replace('tab-', ''),
      prox: proximaInfo(), dark: H.getAttribute('data-theme') !== 'light', tema: temaNativo(), apar: aparNativo(), calc: (tabAct === 'calc' || !calcYa) ? (calcYa = true, calcNativo()) : null, agr: (tabAct === 'agrupaciones' || !agrYa) ? (agrYa = true, agrNativo()) : null, info: ($('info-view') && $('info-view').classList.contains('active')) ? infoNativo() : null, lib: ($('libre-view') && $('libre-view').classList.contains('active')) ? libNativo() : null, hor: H.classList.contains('t-horario') || ($('horario-view') && $('horario-view').classList.contains('active')) ? horNativo() : null, version: A ? String(A.version()) : '',
      primera: primeraNativo(), carreras: primeraNativo() ? carrerasNativo() : null, presion: lsLeer('mallas_presion')
    };
  }
  // ---- Bienvenida nativa: la portada de la primera vez la dibuja la app («¿Qué estudias?») ----
  function lsLeer(k) { try { return localStorage.getItem(k) || ''; } catch (e) { return ''; } }
  function primeraNativo() { return !!(window.PROG && PROG.primera && H.classList.contains('landing') && !H.classList.contains('ld-desde-app')); }
  var ORDEN_N = ['quimica', 'sistemas', 'industrial', 'civil', 'mecanica', 'mecatronica', 'electrica', 'electronica', 'agricola'];
  function carrerasNativo() {
    var P = window.PROG; if (!P) return null;
    var L = P.lista || {}, out = [];
    ORDEN_N.forEach(function (k) {
      var sem = null, badge = 'Beta';
      try {
        if (k === 'quimica') { if (typeof dataIQ === 'undefined') return; sem = dataIQ; badge = 'Completa'; }
        else { if (!L[k]) return; sem = L[k].semestres; badge = L[k].fuente ? 'Prerrequisitos ✓' : 'Beta'; }
        var cr = sem.map(function (s) { return s.mat.reduce(function (a, m) { return a + (+m.c || 0); }, 0); });
        var av = P.avance ? P.avance(k) : { pct: 0 };
        out.push({ k: k, n: P.nombreDe(k), c: P.corto(k), cr: k === 'quimica' ? 180 : (L[k].creditos || cr.reduce(function (a, b) { return a + b; }, 0)),
          m: sem.reduce(function (a, s) { return a + s.mat.length; }, 0), s: cr, p: av.pct || 0, b: badge });
      } catch (e) {}
    });
    return out;
  }
  var envT = 0;
  function enviarEstado() {
    if (!NAT) return;
    clearTimeout(envT);
    envT = setTimeout(function () { try { var e = estadoNativo(); if (e) A.estado(JSON.stringify(e)); } catch (x) {} }, 16);
  }
  window.mallasNativo = {
    // La app nativa muestra la Malla: la página queda transparente y solo deja ver sus ventanas.
    modo: function (on) { H.classList.toggle('nativo', !!on); if (!on && typeof window.drawLinks === 'function') requestAnimationFrame(function () { window.drawLinks(); }); enviarEstado(); },
    estado: enviarEstado,
    ir: function (t) {
      if (window.switchTab) switchTab(t); scrollTo(0, 0); enviarEstado();
    },
    calc: {
      addSem: function () { addSemestre(); enviarEstado(); },
      delSem: function (id) { deleteSemestre(id); enviarEstado(); },
      addMat: function (id) { addMateria(id); enviarEstado(); },
      delMat: function (id, i) { deleteMateria(id, i); enviarEstado(); },
      setMat: function (id, i, mid) {
        var s = semestres.find(function (x) { return x.id === id; }); if (!s || !s.materias[i]) return;
        var m = s.materias[i], ref = null;
        data.forEach(function (sm) { sm.mat.forEach(function (x) { if (x.id === mid) ref = x; }); });
        m.materiaId = mid;
        if (mid !== 'custom' && ref) { m.nombre = ref.n; m.creds = parseFloat(ref.c); } else { m.nombre = ''; m.creds = ''; }
        saveAndRenderCalc(); enviarEstado();
      },
      upd: function (id, i, f, v) { updateMateria(id, i, f, v); enviarEstado(); },
      niv: function (on) { toggleNivelacion({ checked: !!on }); enviarEstado(); },
      nivNota: function (id, v) { updateNivNota(id, v); enviarEstado(); }
    },
    info: {
      tocar: function (id) { var el = document.querySelector('[data-nid="' + String(id).replace(/[^0-9]/g, '') + '"]'); if (el && !el.disabled) el.click(); enviarEstado(); },
      valor: function (id, v) { var el = $(id); if (el) { el.value = v; el.dispatchEvent(new Event('input', { bubbles: true })); } }
    },
    lib: {
      fuente: function (v) { var sel = $('libre-fuente'); if (sel) { sel.value = v; libLim = 60; libreLoad(); } enviarEstado(); },
      q: function (t) { var qi = $('libre-q'); if (qi) { qi.value = t; libLim = 60; libreRender(true); } enviarEstado(); },
      ocultar: function (on) { var oc = $('libre-solo-prog'); if (oc) { oc.checked = !!on; libLim = 60; libreRender(true); } enviarEstado(); },
      mas: function () { libLim = Math.min(180, libLim + 60); enviarEstado(); },
      actualizar: function () { libreLoad(true); enviarEstado(); },
      // Las materias que la lista nativa tiene a la vista: de esas se piden los cupos, de a una
      visibles: function (cs) { if (typeof libreCuposVer === 'function') libreCuposVer(cs || []); },
      abrir: function (i, codigo) {
        var a = libreView[i];
        // Si la lista cambió entre el toque y este llamado, se busca por código
        if (codigo && (!a || a.codigo !== codigo)) a = libreView.find(function (x) { return x.codigo === codigo; });
        if (!a) return;
        libreRegistrarVista({ codigo: a.codigo, nombre: a.nombre, creditos: a.creditos, libre: libreFuente() });
        openCuposModal(a.codigo, { libre: libreFuente(), nombre: a.nombre });
      }
    },
    hor: {
      q: function (t) { horQ = String(t || ''); enviarEstado(); },
      plan: function (p) { horCambiarPlan(p); enviarEstado(); },
      agregar: function (code) {
        var c = horCat().find(function (x) { return x.id === code; });
        horListaAdd({ codigo: code, libre: c ? c.libre : '', nombre: c ? c.nombre : code }); horQ = ''; horToggle(code, true); enviarEstado();
      },
      abrir: function (code) { horToggle(code); enviarEstado(); },
      quitarMateria: function (code) { horQuitarMateria(code); enviarEstado(); },
      grupo: function (code, i, key) {
        var gs = horGrupos[code];
        if (key != null && gs) { var j = gs.findIndex(function (g) { return g.key === key; }); if (j < 0) return; i = j; }
        horToggleGrupo(code, i); enviarEstado();
      },
      fav: function (code, key) { horFav(code, key); enviarEstado(); },
      flag: function (f) { horSetFlag(horOpen, f); enviarEstado(); },
      quitar: function (key) { horQuitar(key); enviarEstado(); },
      refrescar: function () { horRefrescar(); enviarEstado(); },
      vaciar: function () { horLimpiar(); enviarEstado(); },
      reintentar: function (code) { horLoad(code, true); enviarEstado(); }
    },
    tocar: function (id) {
      var hc = fn('handleCardClick'), gc = fn('getCombinedState'), cp = fn('checkProgress');
      if (hc) hc(null, id, cp ? cp(id).status : '', gc ? gc(id) : '');
    },
    // Menú de una materia: se arma el mismo de la página y se le pasa a la app; al elegir, se toca el botón real.
    menu: function (id) {
      var om = fn('openMateriaMenu'); if (!om) return;
      om({ stopPropagation: function () {}, preventDefault: function () {}, currentTarget: { getBoundingClientRect: function () { return { right: 0, bottom: 0, top: 0, left: 0 }; } } }, id);
      var m = $('materia-menu'); if (!m) return;
      var out = [], bi = 0;
      Array.prototype.forEach.call(m.children, function (el) {
        if (el.classList.contains('mm-sep')) out.push({ t: 'sep' });
        else if (el.classList.contains('mm-note')) out.push({ t: 'note', l: texto(el) });
        else if (el.classList.contains('mm-item')) out.push({ t: 'item', l: texto(el), i: bi++, on: el.classList.contains('on'), off: el.classList.contains('mm-off') });
      });
      var gm = fn('getMatInfo'), mi = gm ? gm(id) : null;
      A.menu(JSON.stringify({ id: id, n: mi ? mi.n : id, items: out }));
    },
    elegir: function (i) { var m = $('materia-menu'); var its = m ? m.querySelectorAll('.mm-item') : []; if (its[i]) its[i].click(); var c = fn('closeMateriaMenu'); if (c) c(); },
    cerrarMenu: function () { var c = fn('closeMateriaMenu'); if (c) c(); },
    accion: function (id) {
      var b = id === 'reset' ? document.querySelector('#malla-view .mt-actions .btn-reset:not([id])') : $(id);
      if (b) b.click(); enviarEstado();
    },
    dt: function (i) { var b = document.querySelectorAll('#dt-switch button')[i]; if (b) b.click(); },
    buscar: function () {
      // La búsqueda la dibuja la app; la lista y lo que hace cada fila siguen siendo de la página
      if (NAT && A.buscar && window.fxCmdLista && H.classList.contains('nativo')) {
        CMD = window.fxCmdLista(); CMD = ['Materias', 'Pestañas', 'Acciones'].reduce(function (r, g) { return r.concat(CMD.filter(function (x) { return x.g === g; })); }, []);
        A.buscar(JSON.stringify(CMD.map(function (x) { return { g: x.g, t: x.t, s: x.sub || '', k: (x.ic === '✅' ? 'ok ' : '') + (x.k || '').replace(/undefined|null/g, '') }; }))); return;
      }
      var c = H.classList.contains('fxo-cmdk'); if (!c) H.classList.add('fxo-cmdk');
      try { if (window.fxCmd) fxCmd(true); } finally { if (!c) H.classList.remove('fxo-cmdk'); }
    },
    comando: function (i) { var x = CMD[i]; if (!x) return; if (window.gtag) gtag('event', 'fx_comando', { grupo: x.g }); if (/d[ií]a\/noche/.test(x.t)) { mallasNativo.ajuste('tema'); return; } if (/novedades/.test(x.t)) nvManual = true; setTimeout(x.run, 30); },
    // Cambiar de carrera desde la hoja: una, o las dos de la doble titulación (principal y segunda)
    cambiar: function (k, s) {
      var P = window.PROG; if (!P || !k) return;
      if (s && s !== k) { P.setDoble({ p: k, s: s }); if (window.gtag) gtag('event', 'doble_entrar', { principal: k, segunda: s }); } else if (P.doble) P.setDoble(null);
      window.setPrograma(k);
    },
    camino: function (p, s) {
      var P = window.PROG; if (!P || !P.comunes || !A.camino) return;
      var o = { p: p, s: s || '', com: {} }; ORDEN_N.forEach(function (k) { if (k !== p) o.com[k] = P.comunes(p, k).n; });
      if (s && P.dtCamino) { var c = P.dtCamino(p, s); o.n = c.n; o.cr = c.cr; o.ya = c.ya; o.falta = c.falta; o.fuente = c.fuente; o.pasos = c.pasos.map(function (x) { return { t: x.t, s: x.s, d: x.d.replace(/<[^>]+>/g, ''), st: x.st, bar: x.bar == null ? -1 : x.bar }; }); }
      A.camino(JSON.stringify(o));
    },
    // Apariencia nativa: modo (noche, dia, auto; en auto la app dice si el sistema está oscuro) y color
    aparModo: function (m, sistemaOscuro) {
      if (m !== 'noche' && m !== 'dia' && m !== 'auto') return;
      try { localStorage.setItem('mallas_modo', m); } catch (e) {}
      var t = m === 'auto' ? (sistemaOscuro ? 'dark' : 'light') : (m === 'noche' ? 'dark' : 'light');
      if (H.getAttribute('data-theme') !== t) ponerTema(t);
      enviarEstado();
    },
    // Bienvenida nativa: una carrera, o la doble titulación (principal y segunda)
    carrera: function (k, s) {
      var P = window.PROG; if (!P || !k) return;
      var marca = function () { try { sessionStorage.setItem('mallas_bienvenida', '1'); } catch (e) {} };
      if (s && s !== k) { P.setDoble({ p: k, s: s }); marca(); window.setPrograma(k); return; }
      if (P.doble) P.setDoble(null);
      if (k === P.id) {
        try { localStorage.setItem('mallas_programa', k); } catch (e) {}
        P.primera = false; H.classList.remove('landing', 'ld-desde-app');
        if (window.moveTabInk) moveTabInk();
        enviarEstado(); return;
      }
      marca(); window.setPrograma(k);
    },
    // Preferencias de la app que viajan con el respaldo (claves mallas_*)
    pref: function (k, v) { if (!/^mallas_[a-z_]+$/.test(String(k))) return; try { if (v) localStorage.setItem(k, String(v)); else localStorage.removeItem(k); } catch (e) {} },
    aparColor: function (n) { if (typeof window.fxColor === 'function') fxColor(String(n || '')); enviarEstado(); },
    ajuste: function (a) {
      // Alternar día/noche desde la búsqueda: queda elegido a mano (deja el modo automático)
      if (a === 'tema') { window.mallasNativo.aparModo(H.getAttribute('data-theme') === 'light' ? 'noche' : 'dia'); return; }
      if (a === 'novedades') nvManual = true;
      if (a === 'respaldo') { if (window.switchTab) switchTab('info'); setTimeout(function () { var r = document.querySelector('.respaldo'); if (r) r.scrollIntoView({ block: 'center' }); }, 160); return; }
      var f = { carrera: 'openProgramas', novedades: 'openNovedades', comentarios: 'openFeedback', cafe: 'openCoffeeModal' }[a];
      if (f && typeof window[f] === 'function') window[f]();
    }
  };
  // Recién elegida la carrera en la bienvenida (la página se recargó): sigue siendo la primera vez (sin Novedades encima del recorrido)
  var trasBienvenida = false; try { trasBienvenida = !!sessionStorage.getItem('mallas_bienvenida'); sessionStorage.removeItem('mallas_bienvenida'); } catch (e) {}
  var CMD = [];
  var nvManual = false, primeraVez = H.classList.contains('landing') || trasBienvenida;
  if (NAT) {
    H.classList.add('con-nativo');
    // Novedades: en la primera vez no se muestran (todo es nuevo); si no, esperan a que termine la entrada de la app
    var nvN = window.openNovedades;
    if (typeof nvN === 'function') window.openNovedades = function () {
      var manual = nvManual || !!(window.event && /click|pointer|touch|key/.test(window.event.type)); nvManual = false;
      if (!manual && primeraVez) { try { var nvv = ((texto($('nv-chip')) || '').match(/v\s*([\d.]+)/) || [])[1]; if (nvv) localStorage.setItem('malla_iq_novedades_visto', nvv); } catch (e) {} var ch = $('nv-chip'); if (ch) ch.classList.remove('nuevo'); return; }
      if (!manual && performance.now() < 1800) { var self = this, args = arguments; setTimeout(function () { nvN.apply(self, args); }, 1800 - performance.now()); return; }
      return nvN.apply(this, arguments);
    };
    // Cambiar de carrera (desde el nombre, Ajustes, Info o la búsqueda): la hoja de la app en vez de la portada de la página
    var olN = window.openLanding;
    if (typeof olN === 'function' && A.carreras) window.openLanding = function (desdeApp) {
      var l = desdeApp && !primeraNativo() ? carrerasNativo() : null; if (!l || !l.length) return olN.apply(this, arguments);
      var P = window.PROG, D = P.doble; if (window.gtag) gtag('event', 'abrir_portada');
      A.carreras(JSON.stringify({ id: P.id, dp: D ? D.p : '', ds: D ? D.s : '', l: l }));
    };
    // «Modalidades de grado»: en la app se va a Info nativa y se lleva la vista a esa tarjeta
    var grN = window.openGrado;
    if (typeof grN === 'function') window.openGrado = function () {
      var c = fn('closeMateriaMenu'); if (c) c();
      window.mallasNativo.ir('info');
      if (A.ancla) setTimeout(function () { A.ancla('grado-card'); }, 60);
    };
    // Con la Malla nativa encima, las líneas y la entrada animada de la página no se ven: no se dibujan
    ['drawLinks', 'mallaEnter'].forEach(function (n) {
      var f = window[n]; if (typeof f === 'function') window[n] = function () { if (H.classList.contains('nativo')) return; return f.apply(this, arguments); };
    });
    // Cada vez que la página vuelve a pintar la malla (aprobar, cambiar de carrera, plan, notas), la app se pone al día.
    ['renderHorario', 'horRenderOpciones', 'horRenderGrupos'].forEach(function (n) {
      var f = window[n]; if (typeof f === 'function') window[n] = function () { var r = f.apply(this, arguments); enviarEstado(); return r; };
    });
    ['cal-card', 'com-card', 'dt-card', 'grado-card', 'info-links', 'ln-msg', 'sem-hero'].forEach(function (id) { var el = $(id); if (el) new MutationObserver(function () { enviarEstado(); }).observe(el, { childList: true }); });
    // Solo cambios de contenido (no cada segundo del reloj de carga)
    ['libre-status', 'libre-body'].forEach(function (id) { var el = $(id); if (el) new MutationObserver(function () { enviarEstado(); }).observe(el, { childList: true }); });
    var hEst = $('hor-estado');
    if (hEst) new MutationObserver(function () { enviarEstado(); }).observe(hEst, { childList: true });
    var rmN = window.renderMalla;
    if (typeof rmN === 'function') window.renderMalla = function () { var r = rmN.apply(this, arguments); enviarEstado(); return r; };
    var landingN = null, fxN = '';
    new MutationObserver(function (recs) {
      var l = H.classList.contains('landing');
      var fx = ['fx-p', 'fx-a', 'fx-r', 'fx-s'].filter(function (k) { return H.classList.contains(k); }).join();
      if (recs.some(function (r) { return r.attributeName !== 'class'; }) || l !== landingN || fx !== fxN) { landingN = l; fxN = fx; enviarEstado(); }
    }).observe(H, { attributes: true, attributeFilter: ['data-theme', 'class'] });
    // Personalizar: cada cambio de color, radio o letra llega también a la Malla nativa.
    var fxu = $('fx-user');
    if (fxu) new MutationObserver(function () { enviarEstado(); }).observe(fxu, { childList: true, characterData: true, subtree: true });
    // Las cifras animadas guardan su valor ya escrito para que la app lo pueda leer.
    var nfN = window.nfSet;
    if (typeof nfN === 'function') window.nfSet = function (id, v, pre, suf, fmt) {
      var el = document.getElementById(id);
      if (el) { try { el.dataset.v = fmt ? new Intl.NumberFormat('es-CO', fmt).format(v) : String(v); } catch (e) { el.dataset.v = String(v); } }
      // Con la Malla nativa encima nadie ve la animación: texto plano (al volver a la página se rearma solo)
      if (el && H.classList.contains('nativo')) { el.textContent = (pre || '') + el.dataset.v + (suf || ''); el.dataset.nf = ''; return true; }
      return nfN.apply(this, arguments);
    };
    // Buscar una materia en la paleta: en la Malla nativa la enfoca la app.
    var goN = window.fxGoMateria;
    if (typeof goN === 'function') window.fxGoMateria = function (m) { if (H.classList.contains('nativo') && m && m.id != null) { A.foco(String(m.id)); return; } return goN.apply(this, arguments); };
    // «Ver requisitos» del menú: lo muestra la app nativa con su malla oscurecida.
    var pfN = window.pinFocus;
    if (typeof pfN === 'function') window.pinFocus = function (id) { if (H.classList.contains('nativo')) { A.foco(String(id)); return; } return pfN.apply(this, arguments); };
    // Avisos de la página que la app debe mostrar (por ejemplo «Aún no es el momento» al tocar una bloqueada).
    new MutationObserver(function (recs) {
      recs.forEach(function (r) { r.addedNodes.forEach(function (n) {
        if (n.id === 'no-toast' && H.classList.contains('nativo')) {
          var extra = Array.prototype.map.call(n.querySelectorAll('.cross-item'), function (x) { return texto(x); }).join(' · ');
          A.aviso(JSON.stringify({ t: texto(n.querySelector('.no-title')), s: texto(n.querySelector('.no-sub')) + (extra ? ' ' + extra : '') }));
        }
      }); });
    }).observe(document.body, { childList: true });
  }

  function iniciar() {
    armarPestanas(); armarAjustes(); vigilarVentanas(); envolverLineas(); pintarFecha(); vigilarPersonalizar(); medirCabecera();
    // Un repintado al empezar para que las cifras animadas ya traigan su valor escrito (y la app lo reciba).
    if (NAT) { try { if (typeof window.renderMalla === 'function' && $('grid')) window.renderMalla(); else enviarEstado(); } catch (e) { enviarEstado(); } }
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar); else iniciar();
})();
