// Revisa que todo el JavaScript de la página (scripts en línea y app.js) se pueda leer sin errores de sintaxis.
const fs = require('fs'), { execFileSync } = require('child_process'), os = require('os'), path = require('path');
const dir = path.join(__dirname, '..', 'app/src/main/assets/www');
const h = fs.readFileSync(path.join(dir, 'index.html'), 'utf8');
const re = /<script(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/g; let m, i = 0;
while ((m = re.exec(h))) { const f = path.join(os.tmpdir(), `mallas-s${i++}.js`); fs.writeFileSync(f, m[1]); execFileSync('node', ['--check', f], { stdio: 'inherit' }); }
execFileSync('node', ['--check', path.join(dir, 'app.min.js')], { stdio: 'inherit' });
console.log(`JavaScript bien: ${i} scripts en línea y app.js`);
