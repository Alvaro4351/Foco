// Resumen diario: con las tareas de un usuario monta el correo de la mañana.
//
// Este mismo código va dentro del nodo "Preparar correo" del workflow
// "Resumen diario" (lo copia tools/build-workflows.js).

const DAY_MS = 86_400_000;

// Fecha (año-mes-día) de un instante en la zona horaria del usuario
function dayKey(ms, timeZone) {
  return new Intl.DateTimeFormat('en-CA', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit' })
    .format(new Date(ms));
}

function formatTime(ms, timeZone) {
  return new Intl.DateTimeFormat('es-ES', { timeZone, hour: '2-digit', minute: '2-digit' }).format(new Date(ms));
}

function formatDate(ms, timeZone) {
  return new Intl.DateTimeFormat('es-ES', { timeZone, weekday: 'long', day: 'numeric', month: 'long' })
    .format(new Date(ms));
}

function escapeHtml(text) {
  return String(text).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

// Respuesta de la API REST de Firestore -> tareas pendientes con fecha
function readPendingTasks(firestoreList) {
  return (firestoreList?.documents ?? [])
    .map((doc) => doc.fields ?? {})
    .filter((f) => f.deleted?.booleanValue !== true && f.status?.stringValue !== 'DONE')
    .map((f) => ({
      title: f.title?.stringValue ?? 'Sin título',
      dueDate: f.dueDate?.integerValue != null ? Number(f.dueDate.integerValue) : null,
      priority: f.priority?.stringValue ?? 'MEDIUM',
      category: f.category?.stringValue ?? null,
    }));
}

/** Devuelve null si no hay nada que contar: no mandamos correos vacíos. */
function buildSummary({ tasks, now, timeZone }) {
  const today = dayKey(now, timeZone);
  const byDate = (a, b) => a.dueDate - b.dueDate;

  const overdue = tasks.filter((t) => t.dueDate != null && t.dueDate < now).sort(byDate);
  const dueToday = tasks
    .filter((t) => t.dueDate != null && t.dueDate >= now && dayKey(t.dueDate, timeZone) === today)
    .sort(byDate);
  const tomorrow = dayKey(now + DAY_MS, timeZone);
  const dueTomorrow = tasks.filter((t) => t.dueDate != null && dayKey(t.dueDate, timeZone) === tomorrow).sort(byDate);

  if (overdue.length === 0 && dueToday.length === 0) return null;

  const parts = [];
  if (dueToday.length) parts.push(`${dueToday.length} para hoy`);
  if (overdue.length) parts.push(`${overdue.length} ${overdue.length === 1 ? 'atrasada' : 'atrasadas'}`);
  const subject = `Foco · ${parts.join(' y ')}`;

  const row = (t, when) => {
    const flag = t.priority === 'HIGH' ? ' <b style="color:#B81C31">· alta</b>' : '';
    const cat = t.category ? ` <span style="color:#4A463F">(${escapeHtml(t.category)})</span>` : '';
    return `<li style="margin:6px 0"><b>${escapeHtml(t.title)}</b>${cat} — ${when}${flag}</li>`;
  };
  const section = (title, color, items, when) => items.length === 0 ? '' : `
    <h2 style="font-family:Arial,sans-serif;font-size:16px;margin:20px 0 6px;padding:4px 8px;display:inline-block;
               background:${color};border:2px solid #111;border-radius:8px">${title}</h2>
    <ul style="padding-left:20px;margin:0">${items.map((t) => row(t, when(t))).join('')}</ul>`;

  const html = `
  <div style="font-family:Arial,sans-serif;background:#F6F1E7;padding:24px;color:#111">
    <div style="max-width:520px;margin:auto;background:#fff;border:3px solid #111;border-radius:14px;
                box-shadow:5px 5px 0 #111;padding:20px">
      <p style="margin:0;font-weight:bold;font-size:22px">HOY TOCA.</p>
      <p style="margin:4px 0 0;color:#4A463F">${escapeHtml(formatDate(now, timeZone))}</p>
      ${section('Para hoy', '#FFD23F', dueToday, (t) => `a las ${formatTime(t.dueDate, timeZone)}`)}
      ${section('Atrasadas', '#FF7AB6', overdue, (t) => `vencía el ${formatDate(t.dueDate, timeZone)}`)}
      ${section('Mañana', '#8BE9C1', dueTomorrow, (t) => `a las ${formatTime(t.dueDate, timeZone)}`)}
      <p style="margin:22px 0 0;font-size:12px;color:#4A463F">
        Te llega porque activaste el resumen diario en Foco (Ajustes → Notificaciones).
      </p>
    </div>
  </div>`;

  return { subject, html, counts: { today: dueToday.length, overdue: overdue.length, tomorrow: dueTomorrow.length } };
}

module.exports = { readPendingTasks, buildSummary, dayKey };
