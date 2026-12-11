// Servidor falso para probar los workflows sin tocar el Firebase ni el Moodle de verdad.
// Imita la API REST de Firestore, la comprobación de tokens de Firebase y un calendario de Moodle.
//   node automation/tools/fake-services.js   (puerto 9999)
// Luego arranca n8n con FIRESTORE_URL=http://localhost:9999/fs e IDENTITY_URL=http://localhost:9999/id

const http = require('node:http');

const PROJECT = process.env.FIREBASE_PROJECT_ID || 'foco-test';
const ROOT = `projects/${PROJECT}/databases/(default)/documents`;
const now = Date.now();
const h = 3_600_000;
const stamp = (ms) => new Date(ms).toISOString().replace(/[-:]/g, '').replace(/\.\d+/, '');

const docs = new Map(); // ruta -> fields
const str = (v) => ({ stringValue: v });
const int = (v) => ({ integerValue: String(v) });

docs.set(`${ROOT}/users/u1`, {
  email: str('alumno@example.com'),
  campusUrl: str('http://localhost:9999/moodle/calendar/export_execute.php?userid=1&authtoken=abc'),
  dailySummary: { booleanValue: true },
});
docs.set(`${ROOT}/users/u1/tasks/t-hoy`, {
  id: str('t-hoy'), userId: str('u1'), title: str('Repasar para el examen'), dueDate: int(now + 2 * h),
  priority: str('HIGH'), status: str('PENDING'), deleted: { booleanValue: false }, createdAt: int(now), updatedAt: int(now),
});
docs.set(`${ROOT}/users/u2`, { email: str('otro@example.com') }); // sin Campus ni resumen

const ics = () => [
  'BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//Moodle Pty Ltd//NONSGML Moodle Version 2024100700//EN',
  'BEGIN:VEVENT', 'UID:501@campus.test', 'SUMMARY:Práctica final vence', `DTSTART:${stamp(now + 72 * h)}`, 'CATEGORIES:PAMN', 'END:VEVENT',
  'BEGIN:VEVENT', 'UID:502@campus.test', 'SUMMARY:Examen parcial ASR', `DTSTART:${stamp(now + 200 * h)}`, 'CATEGORIES:ASR', 'END:VEVENT',
  'BEGIN:VEVENT', 'UID:503@campus.test', 'SUMMARY:Práctica final se abre', `DTSTART:${stamp(now - 24 * h)}`, 'CATEGORIES:PAMN', 'END:VEVENT',
  'END:VCALENDAR',
].join('\r\n');

const send = (res, code, body, type = 'application/json') => {
  res.writeHead(code, { 'Content-Type': type });
  res.end(typeof body === 'string' ? body : JSON.stringify(body));
};

const list = (prefix) => [...docs.entries()]
  .filter(([name]) => name.startsWith(prefix + '/') && !name.slice(prefix.length + 1).includes('/'))
  .map(([name, fields]) => ({ name, fields }));

http.createServer((req, res) => {
  let body = '';
  req.on('data', (c) => { body += c; });
  req.on('end', () => {
    const url = new URL(req.url, 'http://localhost');
    console.log(req.method, url.pathname + url.search);

    if (url.pathname === '/moodle/calendar/export_execute.php') return send(res, 200, ics(), 'text/calendar');

    if (url.pathname === '/id/accounts:lookup') {
      const { idToken } = JSON.parse(body || '{}');
      return idToken === 'token-u1' ? send(res, 200, { users: [{ localId: 'u1' }] }) : send(res, 400, { error: { message: 'INVALID_ID_TOKEN' } });
    }

    if (url.pathname === `/fs/${ROOT}:commit` && req.method === 'POST') {
      const { writes } = JSON.parse(body);
      for (const w of writes) {
        const exists = docs.has(w.update.name);
        if (w.currentDocument?.exists === false && exists) return send(res, 409, { error: 'ALREADY_EXISTS' });
        if (w.currentDocument?.exists === true && !exists) return send(res, 404, { error: 'NOT_FOUND' });
      }
      for (const w of writes) {
        const current = docs.get(w.update.name) ?? {};
        if (w.updateMask) {
          const next = { ...current };
          for (const f of w.updateMask.fieldPaths) {
            if (f in w.update.fields) next[f] = w.update.fields[f]; else delete next[f];
          }
          docs.set(w.update.name, next);
        } else {
          docs.set(w.update.name, w.update.fields);
        }
      }
      return send(res, 200, { writeResults: writes.map(() => ({})) });
    }

    if (url.pathname === '/dump') return send(res, 200, Object.fromEntries(docs));

    if (url.pathname.startsWith(`/fs/${ROOT}/`) && req.method === 'GET') {
      const name = url.pathname.slice(4);
      if (docs.has(name)) return send(res, 200, { name, fields: docs.get(name) });
      const documents = list(name);
      return documents.length || name.endsWith('/tasks') || name.endsWith('/users') ? send(res, 200, documents.length ? { documents } : {}) : send(res, 404, { error: { code: 404 } });
    }
    send(res, 404, { error: 'no existe' });
  });
}).listen(9999, () => console.log('Servicios falsos en http://localhost:9999'));
