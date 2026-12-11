// Importación del Campus Virtual: lee el calendario iCal de Moodle y decide
// qué tareas hay que crear o actualizar en Firestore.
//
// Este mismo código va dentro del nodo "Preparar cambios" del workflow
// "Campus · importar un usuario" (lo copia tools/build-workflows.js),
// y aquí se puede probar con `node --test`.

const OPENING_EVENT = /\b(se abre|abre|abierto|opens|apertura)\b/i;
const EXAM = /\b(examen|exam|parcial|prueba final)\b/i;
const TITLE_MAX = 80;
// Moodle pone delante o detrás del nombre de la entrega cosas como "Vencimiento de",
// "Se cierra" (cuestionarios) o "is due"
const DUE_PREFIX = /^(vencimiento de|fecha l[ií]mite de|fecha de entrega de|entrega de|se cierra|cierre de)\s+/i;
const DUE_SUFFIX = /\s+(vence|se cierra|cierra|is due|due|closes)$/i;
// Las tareas del Campus van a "Clase", una de las categorías que sugiere el formulario
const CATEGORY = 'Clase';

// ---------- Lectura del .ics ----------

function unfold(text) {
  // En iCal una línea larga sigue en la siguiente si esta empieza por espacio
  return text.replace(/\r\n/g, '\n').replace(/\n[ \t]/g, '');
}

function unescapeText(value) {
  return value
    .replace(/\\n/gi, '\n')
    .replace(/\\([,;\\])/g, '$1')
    .trim();
}

// Diferencia en ms entre la hora de una zona y UTC en un momento dado
function tzOffset(utcMs, timeZone) {
  const parts = new Intl.DateTimeFormat('en-US', {
    timeZone,
    hourCycle: 'h23',
    year: 'numeric', month: '2-digit', day: '2-digit',
    hour: '2-digit', minute: '2-digit', second: '2-digit',
  }).formatToParts(new Date(utcMs));
  const get = (type) => Number(parts.find((p) => p.type === type).value);
  const asUtc = Date.UTC(get('year'), get('month') - 1, get('day'), get('hour'), get('minute'), get('second'));
  return asUtc - utcMs;
}

// 20261215T225900Z (UTC), 20261215T235900 (hora local de TZID) o 20261215 (todo el día -> 23:59)
function parseIcsDate(value, params, defaultTimeZone) {
  const m = /^(\d{4})(\d{2})(\d{2})(?:T(\d{2})(\d{2})(\d{2})(Z)?)?$/.exec(value.trim());
  if (!m) return null;
  const [, y, mo, d, h = '23', mi = '59', s = '00', z] = m;
  const naive = Date.UTC(+y, +mo - 1, +d, +h, +mi, +s);
  if (z) return naive;
  const zone = params.TZID || defaultTimeZone;
  try {
    // Dos pasadas para acertar también en los cambios de hora
    let guess = naive - tzOffset(naive, zone);
    guess = naive - tzOffset(guess, zone);
    return guess;
  } catch {
    return naive;
  }
}

function parseIcs(text, defaultTimeZone = 'UTC') {
  const events = [];
  let current = null;

  for (const line of unfold(text).split('\n')) {
    if (line === 'BEGIN:VEVENT') { current = {}; continue; }
    if (line === 'END:VEVENT') { if (current) events.push(current); current = null; continue; }
    if (!current) continue;

    const colon = line.indexOf(':');
    if (colon < 0) continue;
    const [name, ...rawParams] = line.slice(0, colon).split(';');
    const value = line.slice(colon + 1);
    const params = Object.fromEntries(rawParams.map((p) => {
      const [k, v = ''] = p.split('=');
      return [k.toUpperCase(), v.replace(/^"|"$/g, '')];
    }));

    switch (name.toUpperCase()) {
      case 'UID': current.uid = value.trim(); break;
      case 'SUMMARY': current.summary = unescapeText(value); break;
      case 'DESCRIPTION': current.description = unescapeText(value); break;
      case 'CATEGORIES': current.course = unescapeText(value.split(',')[0]); break;
      case 'DTSTART': current.start = parseIcsDate(value, params, defaultTimeZone); break;
      default: break;
    }
  }
  return events.filter((e) => e.uid && e.summary && e.start);
}

// ---------- Decidir qué cambiar ----------

// El id de la tarea sale del UID del evento: así no se duplica aunque se importe muchas veces
function taskIdFor(eventUid) {
  return 'moodle-' + eventUid.replace(/[^A-Za-z0-9_-]/g, '-').slice(0, 100);
}

// Tareas que ya hay en Firestore (respuesta de la API REST) -> mapa por id
function readExistingTasks(firestoreList) {
  const map = {};
  for (const doc of firestoreList?.documents ?? []) {
    const id = doc.name.split('/').pop();
    const f = doc.fields ?? {};
    map[id] = {
      deleted: f.deleted?.booleanValue === true,
      status: f.status?.stringValue,
      moodleDue: f.moodleDue?.integerValue != null ? Number(f.moodleDue.integerValue) : null,
    };
  }
  return map;
}

function cleanTitle(summary) {
  const title = summary.replace(DUE_PREFIX, '').replace(DUE_SUFFIX, '').trim() || summary;
  return title.charAt(0).toUpperCase() + title.slice(1);
}

function describe(event) {
  const course = event.course ? ` (asignatura ${event.course})` : '';
  const extra = event.description ? `\n\n${event.description.slice(0, 300)}` : '';
  return `Importada del Campus Virtual${course}.${extra}`;
}

/**
 * Reglas:
 *  - Evento nuevo con fecha futura -> se crea la tarea.
 *  - La tarea ya existe y nadie la ha tocado desde la app (sigue teniendo moodleDue):
 *    si el profesor cambió la fecha, se actualiza.
 *  - Si el usuario la completó, la borró o la editó en la app, se respeta: no se toca.
 *  - Los avisos de "se abre la entrega" no son tareas y se ignoran.
 */
function planImport({ events, existing, uid, now }) {
  const toCreate = [];
  const toUpdate = [];

  for (const event of events) {
    if (OPENING_EVENT.test(event.summary)) continue;
    const id = taskIdFor(event.uid);
    const task = existing[id];

    if (!task) {
      if (event.start <= now) continue; // ya pasó: no tiene sentido crearla
      toCreate.push({
        id,
        userId: uid,
        title: cleanTitle(event.summary).slice(0, TITLE_MAX),
        description: describe(event),
        dueDate: event.start,
        priority: EXAM.test(event.summary) ? 'HIGH' : 'MEDIUM',
        category: CATEGORY,
        status: 'PENDING',
        createdAt: now,
        updatedAt: now,
        deleted: false,
        moodleDue: event.start,
        source: 'moodle',
      });
    } else if (!task.deleted && task.status !== 'DONE' && task.moodleDue != null && task.moodleDue !== event.start) {
      toUpdate.push({ id, dueDate: event.start });
    }
  }

  return { toCreate, toUpdate, total: events.filter((e) => !OPENING_EVENT.test(e.summary)).length };
}

// ---------- Escrituras para la API REST de Firestore ----------

function toFirestoreValue(v) {
  if (v === null || v === undefined) return { nullValue: null };
  if (typeof v === 'boolean') return { booleanValue: v };
  if (typeof v === 'number') return Number.isInteger(v) ? { integerValue: String(v) } : { doubleValue: v };
  return { stringValue: String(v) };
}

function toFields(obj) {
  return Object.fromEntries(Object.entries(obj).map(([k, v]) => [k, toFirestoreValue(v)]));
}

/** Todo en un solo commit: tareas nuevas, fechas cambiadas y el estado de la importación. */
function buildCommit({ projectId, uid, plan, now, error }) {
  const base = `projects/${projectId}/databases/(default)/documents/users/${uid}`;
  const writes = [];

  for (const task of plan?.toCreate ?? []) {
    writes.push({
      update: { name: `${base}/tasks/${task.id}`, fields: toFields(task) },
      currentDocument: { exists: false },
    });
  }
  for (const change of plan?.toUpdate ?? []) {
    writes.push({
      update: {
        name: `${base}/tasks/${change.id}`,
        fields: toFields({ dueDate: change.dueDate, moodleDue: change.dueDate, updatedAt: now }),
      },
      updateMask: { fieldPaths: ['dueDate', 'moodleDue', 'updatedAt'] },
      currentDocument: { exists: true },
    });
  }

  // Estado que la app enseña en la pantalla del Campus. Si no hay error, campusError se borra
  // (está en la máscara pero no en los campos).
  const status = { campusLastImportAt: now };
  if (plan) status.campusLastImportCount = plan.total;
  if (error) status.campusError = error;
  writes.push({
    update: { name: base, fields: toFields(status) },
    updateMask: { fieldPaths: [...Object.keys(status), ...(error ? [] : ['campusError'])] },
  });

  return { writes };
}

module.exports = { parseIcs, parseIcsDate, cleanTitle, taskIdFor, readExistingTasks, planImport, buildCommit };
