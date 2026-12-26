/* Todas las pantallas y estados de la 0.1.125, sacados de su código (Nativo, Pantallas, Horario, Info, Bienvenida, Recompensa, Paneles, Signo, web/app.js y la página).
   Cada una: clave, nombre y cómo llegar. A = la app, J = la página-motor, T = ir a una pestaña, E = esperar. */
'use strict';
const A = (c, x = '') => vivo.app.appHacer(c, String(x)), J = c => vivo.correr(c, () => J(c)), E = ms => new Promise(r => setTimeout(r, ms));
const T = async (t, y = 0) => { A('tab', t); await E(420); A('bajar', y); await E(120); };
const lineas = v => J(`(function(){var b=document.getElementById('links-toggle');if((b.getAttribute('aria-pressed')==='true')!==${v})b.click();window.mallasNativo.estado()})()`);
const guardaH = 'horario=horLeer();horOpen=null;horSoloFav=false;delete horErr["2015714"];delete horGrupos["2015714"];mallasNativo.estado()';
const grupos = (nombre, c) => ['hor' + nombre[0], nombre[1], async () => { await T('horario', 640); J('delete horErr["2015714"];delete horGrupos["2015714"];horOpen="2015714";' + c + 'mallasNativo.estado()'); vivo.deshacer = () => J(guardaH); }];
const TERMO = '{key:"z",codigo:"2015741",nombre:"Termodinámica",grupo:"2",slots:[{d:"MAR",s:480,e:600,salon:"406-202"}]}', notas = c => J('window.__s=semestres;' + c + 'saveAndRenderCalc();mallasNativo.estado()'), notasV = () => J('semestres=window.__s;saveAndRenderCalc();mallasNativo.estado()');
const G = [
 ['Al abrir', [
  ['portada', 'Portada', async () => { await T('malla'); A('portada'); }],
  ['bienvenida', 'Bienvenida: ¿Qué estudias?', () => vivo.abrir('nueva')],
  ['bienvenida2', 'Bienvenida, doble titulación', async () => { await vivo.abrir('nueva'); await E(700); A('bdoble'); }],
  ['bienvenida4', 'Bienvenida, entrar con las dos', async () => { await vivo.abrir('nueva'); await E(700); A('bdoble', 'si'); }],
  ['bienvenida3', 'Bienvenida, sin resultados', async () => { await vivo.abrir('nueva'); await E(700); A('bbusca', 'medicina'); }],
  ['cambiando', 'Cambiando de malla', async () => { await T('malla'); A('cambiando'); }],
  ...['Toca una materia', 'Mantén presionado', 'Todo se pone al día', 'Cada pestaña, lo suyo', 'Busca lo que sea', 'Hazla tuya'].map((t, i) => ['recorrido' + (i + 1), `Recorrido ${i + 1}: ${t}`, async () => { await T('malla'); A('recorrido', i); }])]],
 ['Malla', [
  ['malla', 'Malla', () => T('malla')],
  ['estados', 'Los cinco estados de una materia', async () => { await T('malla', 520); }],
  ['aprobada', 'El signo avisa «Aprobada»', async () => { await T('malla'); A('dice', 'Cálculo Integral'); }],
  ['lineas', 'Líneas entre materias', async () => { await T('malla', 300); lineas(true); vivo.deshacer = () => lineas(false); }],
  ['bloqueada', 'Tocar una materia bloqueada', async () => { await T('malla', 300); J('mallasNativo.tocar("TQ")'); }],
  ['connota', 'Tocar una materia con nota', async () => { await T('malla', 300); J('mallasNativo.tocar("CD")'); }],
  ['menu', 'Menú de una materia', async () => { await T('malla', 300); J('mallasNativo.menu("CVV")'); }, 'CVV'],
  ['conexiones', 'Conexiones, tarjeta flotante', async () => { await T('malla', 300); A('foco', 'CVV'); }],
  ['conexionesA', 'Conexiones, en la malla', async () => { await T('malla', 300); A('focoA', 'CVV'); }],
  ['plan', 'Planificar', async () => { await T('malla'); J('window.ttHide&&ttHide();MallaPlan.toggle()'); vivo.deshacer = () => J('MallaPlan.on&&MallaPlan.toggle()'); }],
  ['planmenu', 'Planificar, menú de una materia', async () => { await T('malla'); J('window.ttHide&&ttHide();MallaPlan.toggle()'); vivo.deshacer = () => J('closeMateriaMenu();MallaPlan.on&&MallaPlan.toggle()'); await E(700); J('(function(){var b=document.querySelector(\'.materia[data-id="CVV"] .dots-btn\');b.scrollIntoView({block:"center",inline:"center"});setTimeout(function(){b.click()},120)})()'); }],
  ['planmueve', 'Planificar, mover y deshacer', async () => { await T('malla'); J('window.ttHide&&ttHide();MallaPlan.toggle()'); vivo.deshacer = () => J('MallaPlan.step("CVV",-1);MallaPlan.on&&MallaPlan.toggle()'); await E(700); J('MallaPlan.step("CVV",1)'); }],
  ['doble', 'Malla de doble titulación', async () => { vivo.doble = true; J('mallasNativo.carrera("quimica","industrial")'); await E(2600); }],
  ['reiniciar', 'Reiniciar, con confirmación', async () => { await T('malla'); J('resetMalla()'); }]]],
 ['Promedio', [
  ['promedio', 'Promedio', () => T('calc')],
  ['promedio2', 'Semestres y notas', () => T('calc', 380)],
  ['nivelacion', 'Nivelación abierta', async () => { await T('calc', 120); J('mallasNativo.calc.niv(true)'); vivo.deshacer = () => J('mallasNativo.calc.niv(false)'); }],
  ['promvacio', 'Promedio, sin semestres', async () => { await T('calc'); notas('semestres=[];'); vivo.deshacer = notasV; }],
  ['electiva', 'Otra materia o electiva', async () => { await T('calc', 520); notas('semestres=JSON.parse(JSON.stringify(semestres));semestres[1].materias.push({materiaId:"custom",nombre:"",nota:"",creds:""});'); vivo.deshacer = notasV; }],
  ['elegir', 'Elegir materia', async () => { await T('calc', 380); A('picker'); }],
  ['eliminar', 'Eliminar semestre, con confirmación', async () => { await T('calc', 380); J('mallasNativo.calc.delSem(2)'); }]]],
 ['Programa', [
  ['programa', 'Programa', () => T('agrupaciones')],
  ['programa2', 'Agrupaciones, más abajo', () => T('agrupaciones', 900)],
  ['cupos', 'Cupos y grupos del SIA', async () => { await T('agrupaciones'); J('openCuposModal("1000005")'); }],
  ['cuposcarga', 'Cupos, mientras consulta', async () => { await T('agrupaciones'); vivo.lento = true; J('for(const k in siaCache)delete siaCache[k];openCuposModal("1000005")'); vivo.deshacer = () => { vivo.lento = false; }; }],
  ['cuposfallo', 'Cupos, sin conexión', async () => { await T('agrupaciones'); vivo.sinRed = true; J('for(const k in siaCache)delete siaCache[k];openCuposModal("1000005")'); vivo.deshacer = () => { vivo.sinRed = false; }; }],
  ['resenas', 'Reseñas de un profesor', async () => { await T('agrupaciones'); J('openResenas("Profesor de ejemplo","Cálculo Integral")'); }],
  ['reportar', 'Reportar una reseña, con confirmación', async () => { await T('agrupaciones'); J('openResenas("Profesor de ejemplo","Cálculo Integral")'); await E(900); J('rvReportar("ejemplo")'); }]]],
 ['Libre elección', [
  ['libre', 'Libre', () => T('libre')],
  ['librefiltros', 'Libre, dónde buscar', async () => { await T('libre'); A('fuentes'); }],
  ['librevacio', 'Libre, sin resultados', async () => { await T('libre'); J('mallasNativo.lib.q("zzz")'); vivo.deshacer = () => J('mallasNativo.lib.q("")'); }],
  ['librecarga', 'Libre, mientras consulta', async () => { await T('libre'); vivo.lento = true; J('mallasNativo.lib.actualizar()'); vivo.deshacer = () => { vivo.lento = false; J('mallasNativo.lib.actualizar()'); }; }],
  ['librefallo', 'Libre, sin conexión', async () => { await T('libre'); vivo.sinRed = true; J('mallasNativo.lib.actualizar()'); vivo.deshacer = () => { vivo.sinRed = false; J('mallasNativo.lib.actualizar()'); }; }],
  ['librepick', 'Elegir tu libre elección', async () => { await T('malla', 1500); J('libPickAbrir(data.flatMap(s=>s.mat).find(m=>/libre/i.test(m.n)).id)'); }],
  ['grado', 'Prácticas y modalidades de grado', async () => { await T('libre'); await E(700); J('openGrado()'); }]]],
 ['Horario', [
  ['horario', 'Horario', () => T('horario')],
  ['clase', 'Una clase', async () => { await T('horario'); A('clase'); }],
  ['horcruce', 'Horario con un cruce', async () => { await T('horario'); J('horario=horario.concat([' + TERMO + ']);mallasNativo.estado()'); vivo.deshacer = () => J(guardaH); }],
  ['horausente', 'Una materia que ya no está en el SIA', async () => { await T('horario'); J('horario[0].ausente=true;mallasNativo.estado()'); vivo.deshacer = () => J(guardaH); }],
  ['horchoca', 'Agregar una que se cruza', async () => { await T('horario'); J('horPoner(' + TERMO + ')'); }],
  ['horario2', 'Tus materias', () => T('horario', 640)],
  ['horbusca', 'Agregar una materia', async () => { await T('horario', 520); A('busca', 'calculo'); }],
  ['horcomparar', 'Comparar planes', async () => { await T('horario', 480); A('comparar'); }],
  ['horcomparar2', 'Comparar dos planes', async () => { await T('horario', 480); const B = v => J('horCambiarPlan("B");horario=[' + v + '];horSave();horCambiarPlan("A");mallasNativo.estado()'); B(TERMO); A('comparar'); vivo.deshacer = () => B(''); }],
  ['horgrupos', 'Grupos de una materia', async () => { await T('horario', 640); J('mallasNativo.hor.abrir("2015714")'); vivo.deshacer = () => J('mallasNativo.hor.abrir("2015714")'); }],
  grupos(['carga', 'Grupos, mientras consulta'], ''),
  grupos(['fallo', 'Grupos, sin conexión'], 'horErr["2015714"]="No se pudo conectar con el servidor.";'),
  grupos(['sinoferta', 'Grupos, sin oferta'], 'horGrupos["2015714"]=[];'),
  ['horsinfav', 'Grupos, el filtro no encuentra', async () => { await T('horario', 640); J('mallasNativo.hor.abrir("2015714")'); await E(900); J('horSoloFav=true;mallasNativo.estado()'); vivo.deshacer = () => J(guardaH); }],
  ['horquitar', 'Quitar una materia, con confirmación', async () => { await T('horario', 640); J('mallasNativo.hor.quitarMateria("2015714")'); }],
  ['horvaciar', 'Vaciar el plan, con confirmación', async () => { await T('horario', 480); J('mallasNativo.hor.vaciar()'); }],
  ['horvacio', 'Plan vacío', async () => { await T('horario'); J('mallasNativo.hor.plan("B")'); vivo.deshacer = () => J('mallasNativo.hor.plan("A")'); }],
  ['horsin', 'Sin materias', async () => { await T('horario', 640); J('window.__l=horListaSel;horListaSel=[];mallasNativo.hor.plan("B")'); vivo.deshacer = () => J('horListaSel=window.__l;mallasNativo.hor.plan("A")'); }]]],
 ['Info', [
  ['info', 'Info, el semestre', () => T('info')],
  ['info2', 'Calendario académico', () => T('info', 520)],
  ['info3', 'Próximos eventos', () => T('info', 1050)],
  ['info4', 'Contactos y trámites', () => T('info', 2100)]]],
 ['Buscar', [
  ['buscar', 'Buscar', async () => { await T('malla'); J('mallasNativo.buscar()'); }],
  ['buscar2', 'Buscar, con resultados', async () => { await T('malla'); J('mallasNativo.buscar()'); await E(400); J('(function(){var i=document.querySelector("#fx-cmd input");i.value="calculo";i.dispatchEvent(new Event("input",{bubbles:true}))})()'); }],
  ['buscar3', 'Buscar, sin resultados', async () => { await T('malla'); J('mallasNativo.buscar()'); await E(400); J('(function(){var i=document.querySelector("#fx-cmd input");i.value="zzzz";i.dispatchEvent(new Event("input",{bubbles:true}))})()'); }]]],
 ['Ajustes y ventanas', [
  ['ajustes', 'Ajustes', async () => { await T('malla'); A('ajustes'); }],
  ['ajustes2', 'Ajustes, más abajo', async () => { await T('malla'); A('ajustes'); await E(500); A('bajar', 900); }],
  ['carrera', 'Cambiar de carrera', async () => { await T('malla'); J('openProgramas()'); }],
  ['respaldo', 'Respaldo de tu avance', async () => { await T('malla'); A('respaldo'); }],
  ['respaldosi', 'Importar un respaldo, con confirmación', async () => { await T('malla'); A('respaldo'); await E(500); vivo.importaTexto(JSON.stringify({ formato: 'mallas-respaldo/1', app: 'mallas', fecha: Date.now(), datos: { ...vivo.disco } })); }],
  ['respaldono', 'Importar un archivo que no es', async () => { await T('malla'); A('respaldo'); await E(500); vivo.importaTexto('{"otra":"cosa"}'); }],
  ['novedades', 'Novedades', async () => { await T('malla'); J('openNovedades()'); }],
  ['comentarios', 'Comentarios', async () => { await T('malla'); J('openFeedback()'); }],
  ['comentariosi', 'Comentario enviado', async () => { await T('malla'); J('openFeedback()'); await E(500); J('localStorage.removeItem("malla_iq_fb_last");document.getElementById("fb-text").value="Un comentario de ejemplo";sendFeedback()'); }],
  ['comentariono', 'Comentario, sin conexión', async () => { await T('malla'); J('openFeedback()'); vivo.sinRed = true; vivo.deshacer = () => { vivo.sinRed = false; }; await E(500); J('localStorage.removeItem("malla_iq_fb_last");document.getElementById("fb-text").value="Un comentario de ejemplo";sendFeedback()'); }],
  ['cafe', 'Invítame un café', async () => { await T('malla'); J('openCoffeeModal()'); }],
  ['nord', 'Tema Nord con video', async () => { await T('malla'); A('anuncio', ''); }],
  ['nordcarga', 'Tema Nord, buscando el video', async () => { await T('malla'); A('anuncio', 'cargando'); }],
  ['nordfallo', 'Tema Nord, no hay video', async () => { await T('malla'); A('anuncio', 'error'); }]]],
 ['Actualizar la app', [
  ['aldia', 'Ya tienes la última versión', async () => { await T('malla'); A('ajustes'); await E(500); vivo.actualizar(0); }],
  ['updfallo', 'No se pudo buscar', async () => { await T('malla'); A('ajustes'); await E(500); vivo.upd('error', { msg: 'Revisa tu conexión.' }); }],
  ['updauto', 'Aviso solo de versión nueva', async () => { await T('malla'); vivo.upd('disponible', { name: '0.1.126', quiet: true }); }],
  ['nueva', 'Hay una versión nueva', async () => { await T('malla'); vivo.actualizar(1); }],
  ['descarga', 'Descargando', async () => { await T('malla'); vivo.upd('descargando', { name: '0.1.126', pct: 45 }); }],
  ['permiso', 'Falta un permiso', async () => { await T('malla'); vivo.upd('permiso'); }],
  ['descargafallo', 'La descarga falló', async () => { await T('malla'); vivo.upd('fallo'); }],
  ['instala', 'Abriendo el instalador', async () => { await T('malla'); vivo.upd('instalando'); }]]]
];
const COLORES = ['Luz verde', 'Blanco y negro', 'Azul', 'Esmeralda', 'Coral', 'Ámbar', 'Cian', 'Grafito', 'Nord'];
const VENTANAS = { 'cupos-modal': 'Cupos', 'resenas-modal': 'Reseñas', 'libre-pick-modal': 'Elegir tu libre elección', 'prog-modal': 'Cambiar de carrera', 'nv-modal': 'Novedades', 'fb-modal': 'Comentarios', 'coffee-modal': 'Invítame un café', 'status-modal': 'Estado de una materia', 'fx-modal': 'Estilo' };
