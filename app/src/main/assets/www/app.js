/* Mallas app · capa de la app encima de la malla interactiva del lab.
   Une la página con el teléfono (puente MallasApp) y arma la navegación de app:
   pestañas abajo en el mismo orden, hoja de Ajustes con el actualizador, y atrás del sistema. */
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
      b.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true">' + ICON[k] + '</svg><span>' + CORTO[k] + '</span><i class="t-dot"></i>';
    });
    document.body.appendChild(tabs);
  }

  /* ---------- Ajustes (con el actualizador) ---------- */
  var GEAR = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/></svg>';
  function fila(ic, texto, accion, valor) {
    return '<button type="button" class="row" data-a="' + accion + '"><span class="ic">' + ic + '</span><span>' + texto + '</span>' + (valor ? '<span class="v">' + valor + '</span>' : '') + '</button>';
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
      var fn = { estilo: 'fxOpen', carrera: 'openProgramas', novedades: 'openNovedades', comentarios: 'openFeedback', cafe: 'openCoffeeModal' }[a];
      if (fn && typeof window[fn] === 'function') setTimeout(function () { window[fn](); }, 60);
    });
  }
  function pintarAjustes() {
    var s = $('app-set'); if (!s) return;
    var v = A ? A.version() : '';
    s.innerHTML = '<div class="s"><div class="grab"></div><h2>Ajustes</h2>' +
      '<div class="lbl">Apariencia</div><div class="grp">' +
        fila('🌗', 'Modo día o noche', 'tema', temaTexto()) +
        fila('🎨', 'Personalizar', 'estilo') + '</div>' +
      '<div class="lbl">Tu carrera</div><div class="grp">' +
        fila('🎓', 'Cambiar de carrera', 'carrera') + '</div>' +
      '<div class="lbl">Mallas</div><div class="grp">' +
        fila('✨', 'Novedades', 'novedades') +
        fila('💬', 'Comentarios', 'comentarios') +
        fila('☕', 'Invítame un café', 'cafe') + '</div>' +
      (A ? '<div class="lbl">App</div><div class="grp">' +
        fila('📱', 'Versión', 'ver', v) +
        fila('⬇️', 'Buscar actualizaciones', 'upd') + '</div>' : '') +
      '<p class="note">Mallas no es oficial: la hacen estudiantes para estudiantes, sin ánimo de lucro. No es un sitio de la Universidad Nacional de Colombia. Tu avance se guarda en este teléfono.</p></div>';
  }
  function abrirAjustes() { pintarAjustes(); $('app-set').classList.add('on'); }
  function cerrarAjustes() { var s = $('app-set'); if (s) s.classList.remove('on'); }

  /* ---------- Atrás del sistema ---------- */
  var CIERRES = { 'status-modal': 'closeStatusModal', 'cupos-modal': 'closeCuposModal', 'resenas-modal': 'closeResenas',
    'libre-pick-modal': 'libPickCerrar', 'prog-modal': 'closeProgramas', 'nv-modal': 'closeNovedades', 'fb-modal': 'closeFeedback',
    'coffee-modal': 'closeCoffeeModal', 'fx-modal': 'fxClose' };
  window.mallasKeyboard = function (abierto) { H.classList.toggle('kb', !!abierto); };
  window.mallasBack = function () {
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

  function iniciar() { armarPestanas(); armarAjustes(); }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar); else iniciar();
})();
