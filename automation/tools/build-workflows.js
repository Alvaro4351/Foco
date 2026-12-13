// Genera los workflows de n8n (automation/workflows/*.json) a partir de lib/.
//
// Así el código de los nodos "Code" es el mismo que tiene tests, y no hay que
// copiarlo a mano. Uso:  node automation/tools/build-workflows.js
// (con --test sale una versión sin credenciales de Google para probar contra un servidor falso)

const fs = require('node:fs');
const path = require('node:path');
const crypto = require('node:crypto');

const ROOT = path.join(__dirname, '..');
const TEST = process.argv.includes('--test');
const OUT = TEST ? path.join(ROOT, 'build', 'test-workflows') : path.join(ROOT, 'workflows');

const IDS = {
  campusUser: 'FocoCampusUnUsr1',
  campusWebhook: 'FocoCampusWebhk1',
  campusSchedule: 'FocoCampusCada3h',
  summary: 'FocoResumenDiari',
};
const FIREBASE_CRED = { id: 'FocoFirebaseCred', name: 'Foco · Firebase (cuenta de servicio)' };
const SMTP_CRED = { id: 'FocoCorreoSmtp01', name: 'Foco · Correo (SMTP)' };

// Base de la API REST de Firestore del proyecto
const FS = "($env.FIRESTORE_URL || 'https://firestore.googleapis.com/v1') + '/projects/' + $env.FIREBASE_PROJECT_ID + '/databases/(default)/documents'";

// ids estables para que los JSON no cambien en cada generación
const stableId = (seed) => {
  const h = crypto.createHash('sha1').update(seed).digest('hex');
  return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20, 32)}`;
};

// El código de lib/ sin el module.exports, para pegarlo en un nodo Code
const lib = (file) => fs.readFileSync(path.join(ROOT, 'lib', file), 'utf8').replace(/\nmodule\.exports[\s\S]*$/, '\n');

function node(workflow, name, type, typeVersion, position, parameters, extra = {}) {
  return { id: stableId(`${workflow}/${name}`), name, type, typeVersion, position, parameters, ...extra };
}

const fullResponse = { response: { response: { fullResponse: true, neverError: true } } };

function firestoreRequest(workflow, name, position, { method = 'GET', url, body }) {
  const auth = TEST
    ? { authentication: 'none' }
    : { authentication: 'predefinedCredentialType', nodeCredentialType: 'googleApi' };
  const parameters = {
    method,
    url: `={{ ${url} }}`,
    ...auth,
    ...(body ? { sendBody: true, specifyBody: 'json', jsonBody: `={{ JSON.stringify(${body}) }}` } : {}),
    options: fullResponse,
  };
  const credentials = TEST ? {} : { credentials: { googleApi: FIREBASE_CRED } };
  return node(workflow, name, 'n8n-nodes-base.httpRequest', 4.2, position, parameters, credentials);
}

function code(workflow, name, position, jsCode, mode = 'runOnceForAllItems') {
  return node(workflow, name, 'n8n-nodes-base.code', 2, position, { mode, jsCode });
}

function executeSubworkflow(workflow, name, position, mode) {
  return node(workflow, name, 'n8n-nodes-base.executeWorkflow', 1.2, position, {
    source: 'database',
    workflowId: { __rl: true, mode: 'id', value: IDS.campusUser },
    mode,
    options: { waitForSubWorkflow: true },
  });
}

function connect(...names) {
  const connections = {};
  for (let i = 0; i < names.length - 1; i++) {
    connections[names[i]] = { main: [[{ node: names[i + 1], type: 'main', index: 0 }]] };
  }
  return connections;
}

function workflow(id, name, nodes, connections, extra = {}) {
  // En las pruebas los disparadores programados se cambian por uno manual para poder lanzarlos desde la terminal
  if (TEST) {
    for (const n of nodes) {
      if (n.type === 'n8n-nodes-base.scheduleTrigger') Object.assign(n, { type: 'n8n-nodes-base.manualTrigger', typeVersion: 1, parameters: {} });
    }
  }
  return {
    id,
    name,
    active: false,
    nodes,
    connections,
    settings: { executionOrder: 'v1' },
    pinData: {},
    tags: [],
    ...extra,
  };
}

// ---------- Campus · importar un usuario (subworkflow que usan los otros dos) ----------

function campusUser() {
  const w = 'campusUser';
  const trigger = 'Cuando lo llama otro workflow';
  const nodes = [
    node(w, trigger, 'n8n-nodes-base.executeWorkflowTrigger', 1.1, [0, 0], { inputSource: 'passthrough' }),
    firestoreRequest(w, 'Leer usuario', [220, 0], { url: `${FS} + '/users/' + $json.uid` }),
    node(w, 'Descargar calendario', 'n8n-nodes-base.httpRequest', 4.2, [440, 0], {
      url: "={{ $json.body?.fields?.campusUrl?.stringValue || 'http://campus-no-conectado.invalid' }}",
      options: {
        response: { response: { fullResponse: true, neverError: true, responseFormat: 'text' } },
        timeout: 20000,
      },
    }, { onError: 'continueRegularOutput' }),
    firestoreRequest(w, 'Leer tareas', [660, 0], {
      url: `${FS} + '/users/' + $('${trigger}').first().json.uid + '/tasks?pageSize=1000'`,
    }),
    code(w, 'Preparar cambios', [880, 0], `${lib('campus-import.js')}
// ---------- Datos de los nodos anteriores ----------
const uid = $('${trigger}').first().json.uid;
const user = $('Leer usuario').first().json;
const calendar = $('Descargar calendario').first().json;
const tasks = $('Leer tareas').first().json;
const now = Date.now();
const ics = typeof calendar.body === 'string' ? calendar.body : (typeof calendar.data === 'string' ? calendar.data : '');

let plan = null;
let error = null;
if (user.statusCode !== 200 || !user.body?.fields?.campusUrl) {
  error = 'Tu cuenta no tiene el Campus conectado.';
} else if (calendar.error || calendar.statusCode !== 200 || !ics.includes('BEGIN:VCALENDAR')) {
  error = 'No hemos podido leer tu calendario del Campus.';
} else if (tasks.statusCode !== 200) {
  error = 'No hemos podido leer tus tareas.';
} else {
  const events = parseIcs(ics, $env.GENERIC_TIMEZONE || 'UTC');
  plan = planImport({ events, existing: readExistingTasks(tasks.body), uid, now });
}

const commit = buildCommit({ projectId: $env.FIREBASE_PROJECT_ID, uid, plan, now, error });
return [{
  json: {
    commit,
    result: { uid, added: plan ? plan.toCreate.length : 0, updated: plan ? plan.toUpdate.length : 0, error },
  },
}];
`),
    firestoreRequest(w, 'Guardar en Firestore', [1100, 0], { method: 'POST', url: `${FS} + ':commit'`, body: '$json.commit' }),
    code(w, 'Resultado', [1320, 0], `const result = $('Preparar cambios').first().json.result;
const saved = $input.first().json;
if (saved.statusCode !== 200 && !result.error) {
  return [{ json: { ...result, added: 0, updated: 0, error: 'No hemos podido guardar las tareas.' } }];
}
return [{ json: result }];
`),
  ];
  return workflow(IDS.campusUser, 'Campus · importar un usuario', nodes,
    connect(trigger, 'Leer usuario', 'Descargar calendario', 'Leer tareas', 'Preparar cambios', 'Guardar en Firestore', 'Resultado'));
}

// ---------- Campus · importar desde la app (webhook) ----------

function campusWebhook() {
  const w = 'campusWebhook';
  const nodes = [
    node(w, 'La app pide importar', 'n8n-nodes-base.webhook', 2, [0, 0], {
      httpMethod: 'POST',
      path: 'foco-campus-import',
      responseMode: 'responseNode',
      options: {},
    }, { webhookId: stableId('webhook/foco-campus-import') }),
    // Firebase nos dice de quién es el token; así nadie puede pedir importar por otro usuario
    node(w, 'Comprobar usuario', 'n8n-nodes-base.httpRequest', 4.2, [220, 0], {
      method: 'POST',
      url: "={{ ($env.IDENTITY_URL || 'https://identitytoolkit.googleapis.com/v1') + '/accounts:lookup?key=' + $env.FIREBASE_WEB_API_KEY }}",
      sendBody: true,
      specifyBody: 'json',
      jsonBody: "={{ JSON.stringify({ idToken: $json.body?.idToken ?? '' }) }}",
      options: fullResponse,
    }),
    code(w, 'Sacar uid', [440, 0], `const uid = $input.first().json.body?.users?.[0]?.localId;
return [{ json: { uid: uid ?? null } }];
`),
    node(w, '¿Token válido?', 'n8n-nodes-base.if', 2, [660, 0], {
      conditions: {
        options: { caseSensitive: true, leftValue: '', typeValidation: 'loose' },
        conditions: [{
          id: stableId('if/uid'),
          leftValue: '={{ $json.uid }}',
          rightValue: '',
          operator: { type: 'string', operation: 'exists', singleValue: true },
        }],
        combinator: 'and',
      },
      options: {},
    }),
    executeSubworkflow(w, 'Importar calendario', [880, -100], 'once'),
    node(w, 'Responder a la app', 'n8n-nodes-base.respondToWebhook', 1.1, [1100, -100], {
      respondWith: 'json',
      responseBody: '={{ JSON.stringify($json.error ? { error: $json.error } : { added: $json.added, updated: $json.updated }) }}',
      options: { responseCode: '={{ $json.error ? 422 : 200 }}' },
    }),
    node(w, 'Token no válido', 'n8n-nodes-base.respondToWebhook', 1.1, [880, 100], {
      respondWith: 'json',
      responseBody: '{"error":"Tu sesión no es válida. Vuelve a iniciar sesión."}',
      options: { responseCode: 401 },
    }),
  ];
  const connections = connect('La app pide importar', 'Comprobar usuario', 'Sacar uid', '¿Token válido?');
  connections['¿Token válido?'] = {
    main: [
      [{ node: 'Importar calendario', type: 'main', index: 0 }],
      [{ node: 'Token no válido', type: 'main', index: 0 }],
    ],
  };
  connections['Importar calendario'] = { main: [[{ node: 'Responder a la app', type: 'main', index: 0 }]] };
  return workflow(IDS.campusWebhook, 'Campus · importar desde la app', nodes, connections, { active: true });
}

// ---------- Campus · revisar cada 3 horas ----------

function campusSchedule() {
  const w = 'campusSchedule';
  const nodes = [
    node(w, 'Cada 3 horas', 'n8n-nodes-base.scheduleTrigger', 1.2, [0, 0], {
      rule: { interval: [{ field: 'hours', hoursInterval: 3 }] },
    }),
    firestoreRequest(w, 'Usuarios con Campus', [220, 0], { url: `${FS} + '/users?pageSize=300&mask.fieldPaths=campusUrl'` }),
    code(w, 'Uno por usuario', [440, 0], `const docs = $input.first().json.body?.documents ?? [];
return docs
  .filter((doc) => doc.fields?.campusUrl?.stringValue)
  .map((doc) => ({ json: { uid: doc.name.split('/').pop() } }));
`),
    executeSubworkflow(w, 'Importar calendario', [660, 0], 'each'),
  ];
  return workflow(IDS.campusSchedule, 'Campus · revisar cada 3 horas', nodes,
    connect('Cada 3 horas', 'Usuarios con Campus', 'Uno por usuario', 'Importar calendario'), { active: true });
}

// ---------- Resumen diario ----------

function summary() {
  const w = 'summary';
  const nodes = [
    node(w, 'Cada día a las 8:00', 'n8n-nodes-base.scheduleTrigger', 1.2, [0, 0], {
      rule: { interval: [{ field: 'days', triggerAtHour: 8 }] },
    }),
    firestoreRequest(w, 'Usuarios con resumen', [220, 0], {
      url: `${FS} + '/users?pageSize=300&mask.fieldPaths=dailySummary&mask.fieldPaths=email'`,
    }),
    code(w, 'Uno por usuario', [440, 0], `const docs = $input.first().json.body?.documents ?? [];
return docs
  .filter((doc) => doc.fields?.dailySummary?.booleanValue === true && doc.fields?.email?.stringValue)
  .map((doc) => ({ json: { uid: doc.name.split('/').pop(), email: doc.fields.email.stringValue } }));
`),
    firestoreRequest(w, 'Leer tareas', [660, 0], { url: `${FS} + '/users/' + $json.uid + '/tasks?pageSize=1000'` }),
    code(w, 'Preparar correo', [880, 0], `${lib('daily-summary.js')}
// ---------- Un correo por usuario (si tiene algo para hoy o atrasado) ----------
const users = $('Uno por usuario').all();
const timeZone = $env.GENERIC_TIMEZONE || 'UTC';
const now = Date.now();

return $input.all().flatMap((item, i) => {
  if (item.json.statusCode !== 200) return [];
  const summary = buildSummary({ tasks: readPendingTasks(item.json.body), now, timeZone });
  if (!summary) return [];
  return [{ json: { to: users[i].json.email, subject: summary.subject, html: summary.html, counts: summary.counts } }];
});
`),
    node(w, 'Enviar correo', 'n8n-nodes-base.emailSend', 2.1, [1100, 0], {
      fromEmail: "={{ 'Foco <' + $env.SMTP_USER + '>' }}",
      toEmail: '={{ $json.to }}',
      subject: '={{ $json.subject }}',
      emailFormat: 'html',
      html: '={{ $json.html }}',
      options: { appendAttribution: false },
    }, { credentials: { smtp: SMTP_CRED } }),
  ];
  return workflow(IDS.summary, 'Resumen diario por correo', nodes,
    connect('Cada día a las 8:00', 'Usuarios con resumen', 'Uno por usuario', 'Leer tareas', 'Preparar correo', 'Enviar correo'),
    { active: true });
}

fs.mkdirSync(OUT, { recursive: true });
const files = {
  'campus-importar-un-usuario.json': campusUser(),
  'campus-importar-desde-la-app.json': campusWebhook(),
  'campus-revisar-cada-3-horas.json': campusSchedule(),
  'resumen-diario.json': summary(),
};
for (const [file, wf] of Object.entries(files)) {
  fs.writeFileSync(path.join(OUT, file), JSON.stringify(wf, null, 2) + '\n');
}
console.log(`Generados ${Object.keys(files).length} workflows en ${path.relative(process.cwd(), OUT)}`);
