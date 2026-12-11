// Ejecutar con: node --test automation/lib/*.test.js
const test = require('node:test');
const assert = require('node:assert/strict');
const { parseIcs, parseIcsDate, cleanTitle, taskIdFor, readExistingTasks, planImport, buildCommit } = require('./campus-import');

// Formato que genera Moodle al exportar el calendario
const ICS = [
  'BEGIN:VCALENDAR',
  'METHOD:PUBLISH',
  'PRODID:-//Moodle Pty Ltd//NONSGML Moodle Version 2024100700//EN',
  'VERSION:2.0',
  'BEGIN:VEVENT',
  'UID:1001@aep27.ulpgc.es',
  'SUMMARY:Práctica 3: Room y Firestore vence',
  'DESCRIPTION:Subir el proyecto comprimido\\, con la memoria en PDF.',
  'CLASS:PUBLIC',
  'LAST-MODIFIED:20261201T100000Z',
  'DTSTAMP:20261211T120000Z',
  'DTSTART:20261218T225900Z',
  'DTEND:20261218T225900Z',
  'CATEGORIES:PAMN',
  'END:VEVENT',
  'BEGIN:VEVENT',
  'UID:1002@aep27.ulpgc.es',
  'SUMMARY:Práctica 4 se abre',
  'DTSTART:20261212T080000Z',
  'CATEGORIES:PAMN',
  'END:VEVENT',
  'BEGIN:VEVENT',
  'UID:1003@aep27.ulpgc.es',
  'SUMMARY:Examen parcial de ASR con un título muy largo que no cabe en los ochenta caracteres d',
  ' e Foco',
  'DTSTART:20270115T090000Z',
  'CATEGORIES:ASR',
  'END:VEVENT',
  'BEGIN:VEVENT',
  'UID:1004@aep27.ulpgc.es',
  'SUMMARY:Entrega que ya pasó',
  'DTSTART:20261201T225900Z',
  'END:VEVENT',
  'END:VCALENDAR',
].join('\r\n');

const NOW = Date.UTC(2026, 11, 11, 14, 0); // 11 dic 2026 14:00 UTC

test('lee los eventos del calendario de Moodle', () => {
  const events = parseIcs(ICS);
  assert.equal(events.length, 4);
  assert.equal(events[0].summary, 'Práctica 3: Room y Firestore vence');
  assert.equal(events[0].description, 'Subir el proyecto comprimido, con la memoria en PDF.');
  assert.equal(events[0].course, 'PAMN');
  assert.equal(events[0].start, Date.UTC(2026, 11, 18, 22, 59));
  // la línea partida en dos se junta
  assert.ok(events[2].summary.endsWith('de Foco'));
});

test('entiende fechas en UTC, con zona horaria y de todo el día', () => {
  assert.equal(parseIcsDate('20261218T225900Z', {}), Date.UTC(2026, 11, 18, 22, 59));
  // Canarias en invierno = UTC
  assert.equal(parseIcsDate('20261218T235900', { TZID: 'Atlantic/Canary' }), Date.UTC(2026, 11, 18, 23, 59));
  // Madrid en invierno = UTC+1
  assert.equal(parseIcsDate('20261218T235900', { TZID: 'Europe/Madrid' }), Date.UTC(2026, 11, 18, 22, 59));
  // todo el día -> 23:59 de ese día
  assert.equal(parseIcsDate('20261218', {}, 'UTC'), Date.UTC(2026, 11, 18, 23, 59));
});

test('el id de la tarea es estable y sin caracteres raros', () => {
  assert.equal(taskIdFor('1001@aep27.ulpgc.es'), 'moodle-1001-aep27-ulpgc-es');
});

test('crea solo las entregas futuras y no las aperturas', () => {
  const plan = planImport({ events: parseIcs(ICS), existing: {}, uid: 'u1', now: NOW });

  assert.deepEqual(plan.toCreate.map((t) => t.id), ['moodle-1001-aep27-ulpgc-es', 'moodle-1003-aep27-ulpgc-es']);
  assert.equal(plan.total, 3); // la apertura no cuenta
  const exam = plan.toCreate[1];
  assert.equal(exam.priority, 'HIGH');
  assert.equal(exam.title.length, 80);
  assert.equal(exam.category, 'Clase');
  assert.equal(exam.userId, 'u1');
});

test('si el profesor cambia la fecha se actualiza, pero se respeta lo que hizo el usuario', () => {
  const moved = parseIcs(ICS).map((e) => (e.uid === '1001@aep27.ulpgc.es' ? { ...e, start: e.start + 86_400_000 } : e));
  const existing = {
    'moodle-1001-aep27-ulpgc-es': { deleted: false, status: 'PENDING', moodleDue: Date.UTC(2026, 11, 18, 22, 59) },
    // completada en la app: no se toca
    'moodle-1003-aep27-ulpgc-es': { deleted: false, status: 'DONE', moodleDue: null },
  };

  const plan = planImport({ events: moved, existing, uid: 'u1', now: NOW });

  assert.equal(plan.toCreate.length, 0);
  assert.deepEqual(plan.toUpdate, [{ id: 'moodle-1001-aep27-ulpgc-es', dueDate: Date.UTC(2026, 11, 19, 22, 59) }]);
});

test('las tareas borradas o editadas en la app no vuelven', () => {
  const existing = {
    'moodle-1001-aep27-ulpgc-es': { deleted: true, status: 'PENDING', moodleDue: 1 },
    'moodle-1003-aep27-ulpgc-es': { deleted: false, status: 'PENDING', moodleDue: null }, // editada en la app
  };
  const plan = planImport({ events: parseIcs(ICS), existing, uid: 'u1', now: NOW });
  assert.equal(plan.toCreate.length, 0);
  assert.equal(plan.toUpdate.length, 0);
});

test('lee las tareas que devuelve la API de Firestore', () => {
  const map = readExistingTasks({
    documents: [{
      name: 'projects/p/databases/(default)/documents/users/u1/tasks/moodle-1',
      fields: { deleted: { booleanValue: false }, status: { stringValue: 'PENDING' }, moodleDue: { integerValue: '5' } },
    }],
  });
  assert.deepEqual(map['moodle-1'], { deleted: false, status: 'PENDING', moodleDue: 5 });
  assert.deepEqual(readExistingTasks({}), {});
});

test('el commit lleva las tareas nuevas y el estado de la importación', () => {
  const plan = planImport({ events: parseIcs(ICS), existing: {}, uid: 'u1', now: NOW });
  const { writes } = buildCommit({ projectId: 'foco', uid: 'u1', plan, now: NOW });

  assert.equal(writes.length, 3);
  assert.deepEqual(writes[0].currentDocument, { exists: false });
  assert.equal(writes[0].update.fields.dueDate.integerValue, String(Date.UTC(2026, 11, 18, 22, 59)));
  const status = writes[2];
  assert.equal(status.update.name, 'projects/foco/databases/(default)/documents/users/u1');
  assert.ok(status.updateMask.fieldPaths.includes('campusError')); // sin error -> se borra el anterior
});

test('si el calendario falla solo se guarda el error', () => {
  const { writes } = buildCommit({ projectId: 'foco', uid: 'u1', plan: null, now: NOW, error: 'No se pudo leer' });
  assert.equal(writes.length, 1);
  assert.equal(writes[0].update.fields.campusError.stringValue, 'No se pudo leer');
});

test('quita el "Vencimiento de" de Moodle y deja el nombre de la entrega', () => {
  assert.equal(cleanTitle('Vencimiento de Codelabs'), 'Codelabs');
  assert.equal(cleanTitle('Vencimiento de TRABAJO FINAL: Entrega de la Aplicación Móvil'), 'TRABAJO FINAL: Entrega de la Aplicación Móvil');
  assert.equal(cleanTitle('Práctica 3 vence'), 'Práctica 3');
  assert.equal(cleanTitle('Assignment 2 is due'), 'Assignment 2');
  assert.equal(cleanTitle('Se cierra Cuestionario Patrones de Diseño'), 'Cuestionario Patrones de Diseño');
  assert.equal(cleanTitle('Quiz 1 closes'), 'Quiz 1');
  assert.equal(cleanTitle('Reunión con el profesor'), 'Reunión con el profesor');
});

// Formato real del Campus Virtual de la ULPGC (Moodle 2026): líneas partidas con tabulador,
// códigos numéricos de asignatura y una cita del planificador
test('calendario real del Campus Virtual', () => {
  const ics = [
    'BEGIN:VCALENDAR', 'METHOD:PUBLISH', 'PRODID:-//Moodle Pty Ltd//NONSGML Moodle Version 2026042005.02//EN', 'VERSION:2.0',
    'BEGIN:VEVENT', 'UID:83618@aep27.ulpgc.es',
    'SUMMARY:Vencimiento de Nueva propuesta (TFT01) y tribunal (TFT02) [Diciembr', '\te 2026]', '\t',
    'DESCRIPTION:', 'DTSTART:20261209T235500Z', 'CATEGORIES:DTFT', 'END:VEVENT',
    'BEGIN:VEVENT', 'UID:46254@aep27.ulpgc.es', 'SUMMARY:Vencimiento de Codelabs', 'DESCRIPTION:',
    'DTSTART:20261213T235900Z', 'CATEGORIES:40983', 'END:VEVENT',
    'BEGIN:VEVENT', 'UID:90049@aep27.ulpgc.es', 'SUMMARY:Reunión con el profesor',
    'DESCRIPTION:Presentación de la aplicación móvil [1]\\n\\nLinks:\\n------\\n[1] ',
    '\thttps://aep27.ulpgc.es/mod/scheduler/view.php?id=1\\n', '\t',
    'DTSTART:20261215T084800Z', 'CATEGORIES:40983', 'END:VEVENT',
    'END:VCALENDAR',
  ].join('\r\n');

  const events = parseIcs(ics, 'Atlantic/Canary');
  assert.equal(events[0].summary, 'Vencimiento de Nueva propuesta (TFT01) y tribunal (TFT02) [Diciembre 2026]');

  const plan = planImport({ events, existing: {}, uid: 'u1', now: NOW });
  assert.deepEqual(plan.toCreate.map((t) => t.title), ['Codelabs', 'Reunión con el profesor']); // la de TFT ya pasó
  assert.equal(plan.toCreate[0].category, 'Clase');
  assert.equal(plan.toCreate[0].description, 'Importada del Campus Virtual (asignatura 40983).');
  assert.match(plan.toCreate[1].description, /scheduler\/view\.php/);
});
