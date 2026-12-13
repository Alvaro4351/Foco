// Ejecutar con: node --test automation/lib/*.test.js
const test = require('node:test');
const assert = require('node:assert/strict');
const { readPendingTasks, buildSummary } = require('./daily-summary');

const TZ = 'Atlantic/Canary';
const NOW = Date.UTC(2026, 11, 11, 8, 0); // viernes 11 dic 2026, 8:00 en Canarias
const h = 3_600_000;

const task = (title, dueDate, extra = {}) => ({ title, dueDate, priority: 'MEDIUM', category: null, ...extra });

test('separa lo de hoy, lo atrasado y lo de mañana', () => {
  const summary = buildSummary({
    tasks: [
      task('Entregar práctica', NOW + 10 * h, { priority: 'HIGH', category: 'PAMN' }),
      task('Llamar al dentista', NOW - 30 * h),
      task('Estudiar ASR', NOW + 24 * h),
      task('Sin fecha', null),
      task('La semana que viene', NOW + 7 * 24 * h),
    ],
    now: NOW,
    timeZone: TZ,
  });

  assert.deepEqual(summary.counts, { today: 1, overdue: 1, tomorrow: 1 });
  assert.equal(summary.subject, 'Foco · 1 para hoy y 1 atrasada');
  assert.match(summary.html, /Entregar práctica/);
  assert.match(summary.html, /a las 18:00/);
  assert.match(summary.html, /alta/);
  assert.doesNotMatch(summary.html, /La semana que viene/);
});

test('si no hay nada para hoy ni atrasado no se manda correo', () => {
  assert.equal(buildSummary({ tasks: [task('Mañana', NOW + 24 * h)], now: NOW, timeZone: TZ }), null);
  assert.equal(buildSummary({ tasks: [], now: NOW, timeZone: TZ }), null);
});

test('el texto de las tareas se escapa para que no rompa el HTML', () => {
  const summary = buildSummary({ tasks: [task('<script>x</script>', NOW + h)], now: NOW, timeZone: TZ });
  assert.doesNotMatch(summary.html, /<script>/);
});

test('lee solo las pendientes de la respuesta de Firestore', () => {
  const tasks = readPendingTasks({
    documents: [
      { fields: { title: { stringValue: 'A' }, dueDate: { integerValue: '5' }, status: { stringValue: 'PENDING' }, deleted: { booleanValue: false } } },
      { fields: { title: { stringValue: 'B' }, status: { stringValue: 'DONE' } } },
      { fields: { title: { stringValue: 'C' }, deleted: { booleanValue: true } } },
    ],
  });
  assert.deepEqual(tasks.map((t) => t.title), ['A']);
  assert.equal(tasks[0].dueDate, 5);
});
