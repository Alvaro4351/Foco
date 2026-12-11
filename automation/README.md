# Automatizaciones de Foco (n8n)

Foco tiene dos automatizaciones hechas con [n8n](https://n8n.io), que corre en Docker:

| Automatización | Qué hace | Cuándo |
|---|---|---|
| **Campus Virtual** | Lee el calendario de Moodle de cada usuario y crea una tarea por cada entrega o examen, con su fecha límite | Al pulsar *Conectar* o *Importar ahora* en la app, y cada 3 horas |
| **Resumen diario** | Manda un correo con lo que vence hoy y lo atrasado | Cada día a las 8:00 (si el usuario lo activa en Ajustes) |

```
App Foco ──(token de Firebase)──▶ n8n ──▶ Moodle (calendario .ics)
    ▲                              │
    └──── sincronización ◀── Firestore ◀┘          n8n ──▶ correo (SMTP)
```

La app nunca habla con Moodle: guarda la URL del calendario en Firestore (`users/{uid}`) y avisa a n8n.
n8n escribe las tareas en `users/{uid}/tasks` y la sincronización normal de la app las trae a Room.

---

## Guía para probarlo (unos 10 minutos)

### 1. Requisitos
- **Docker Desktop** instalado y abierto.
- **Android Studio** con un emulador.
- Tres archivos privados, que **no están en el repositorio** (en la entrega del Campus Virtual van aparte):
  - `google-services.json`: conecta la app con Firebase. Sin él la app no compila.
  - `firebase-service-account.json`: la clave de la cuenta de servicio, para que n8n escriba en Firestore.
  - `.env`: la configuración de n8n (proyecto de Firebase y correo que envía el resumen).

### 2. Colocar los archivos privados
```
app/google-services.json                              ← conexión de la app con Firebase
automation/.env                                       ← el .env (o copia .env.example y rellénalo)
automation/secrets/firebase-service-account.json      ← la clave de Firebase
```

### 3. Arrancar n8n e instalar los workflows
Con Docker Desktop abierto, desde una terminal en la carpeta `automation`:
```
docker compose up -d
docker compose exec n8n sh /foco/setup/setup.sh
docker compose restart
```
El script crea las dos credenciales (Firebase y correo), importa los 4 workflows y los activa.

Para ver los workflows: abre **http://localhost:5678**. La primera vez pide crear una cuenta de
propietario; es local, solo para este n8n.

### 4. Probar el Campus Virtual
1. Abre el emulador y ejecuta la app con **Run ▶**. No hay que configurar nada más: al compilar,
   Gradle hace solo `adb reverse tcp:5678 tcp:5678`, que conecta el `localhost` del emulador con
   este ordenador. En la pestaña *Build* sale "adb reverse tcp:5678 listo". Regístrate o inicia sesión.
2. En la lista, pulsa el **birrete** (arriba a la derecha). La primera vez sale una explicación de 3 páginas.
3. En tu Campus Virtual: **Calendario → Exportar calendario**, elige *Todos los eventos* y
   *eventos recientes y próximos*, pulsa **Obtener URL del calendario** y cópiala.
4. Pégala en la app y pulsa **Conectar**. En unos segundos aparece
   "Se han añadido N tareas del Campus" y las entregas salen en la lista, con su recordatorio.

En n8n, en *Executions*, se ve cada importación paso a paso.

### 5. Probar el resumen diario
1. En la app: **Ajustes → Notificaciones → Resumen diario por correo**.
2. Para no esperar a las 8:00: en n8n abre **Resumen diario por correo** y pulsa **Execute workflow**.
   Llega un correo si tienes alguna tarea para hoy o atrasada (si no, no se manda nada).

### Problemas frecuentes
| Síntoma | Causa |
|---|---|
| La app dice "No hemos podido conectar con el servidor de automatizaciones" | n8n no está arrancado (`docker compose ps`), o se reinició el emulador sin volver a pulsar Run (el `adb reverse` se pierde): pulsa Run otra vez |
| En *Build* sale "adb reverse no se ha podido hacer" | El emulador estaba cerrado o hay varios dispositivos conectados. Con el emulador abierto: `adb reverse tcp:5678 tcp:5678` (en Windows, `& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:5678 tcp:5678`) |
| "Tu sesión no es válida" | `FIREBASE_WEB_API_KEY` del `.env` no es la del proyecto |
| "No hemos podido leer tu calendario del Campus" | La URL ha caducado (cambia si cambias la contraseña del Campus): desconecta y pega la nueva |
| No llega el correo | Con Gmail hace falta una *contraseña de aplicación*, no la contraseña normal |
| Móvil real en vez de emulador | Conéctalo por USB con la depuración activada y pulsa Run: el `adb reverse` funciona igual. Sin cable, hace falta n8n en un servidor con HTTPS (ver "Llevarlo a producción") |

Parar n8n: `docker compose down` (los datos se conservan en el volumen `n8n_data`).

---

## Cómo está hecho

```
automation/
├── docker-compose.yml   n8n 2.50.9 (versión fijada, la probada)
├── .env.example         variables que hay que rellenar
├── secrets/             clave de Firebase (ignorada por git)
├── setup/               script que instala credenciales y workflows
├── lib/                 la lógica, en JavaScript normal y con tests
├── tools/               generador de los workflows y servicios falsos para probar
└── workflows/           los 4 workflows que se importan en n8n (generados)
```

**Workflows**
- `Campus · importar un usuario`: subworkflow reutilizable. Lee el usuario y su calendario y sus
  tareas, decide qué crear o actualizar y lo guarda en **un solo commit** de Firestore.
- `Campus · importar desde la app`: webhook `POST /webhook/foco-campus-import`. Comprueba el token
  de Firebase que manda la app (así nadie puede importar en nombre de otro) y llama al subworkflow.
- `Campus · revisar cada 3 horas`: recorre los usuarios con Campus conectado.
- `Resumen diario por correo`: a las 8:00, un correo por usuario que lo tenga activado.

**Reglas de la importación** (`lib/campus-import.js`)
- El id de la tarea sale del identificador del evento de Moodle → importar mil veces no duplica.
- Solo se crean entregas futuras; los avisos de "se abre la entrega" se ignoran.
- El título pierde lo que añade Moodle ("Vencimiento de", "Se cierra") y la categoría es "Clase".
- Si el profesor cambia la fecha en Moodle, la tarea se actualiza.
- Si el usuario completa, borra o edita la tarea en la app, se respeta: n8n ya no la toca.
- Los exámenes entran con prioridad alta.

**Tests y generador**
```
node --test automation/lib/*.test.js         # 15 tests de la lógica
node automation/tools/build-workflows.js     # regenera workflows/ a partir de lib/
```
El código de los nodos *Code* de n8n se copia de `lib/` con el generador, así lo que se ejecuta en
n8n es exactamente lo que tiene tests. Si cambias algo en `lib/`, regenera y vuelve a ejecutar `setup.sh`.

**Prueba completa sin Firebase ni Moodle reales**: `node automation/tools/fake-services.js` levanta
una API de Firestore, un login de Firebase y un calendario de Moodle falsos en el puerto 9999;
`build-workflows.js --test` genera una versión de los workflows que apunta a ellos.

**Seguridad**
- La clave de la cuenta de servicio y la contraseña del correo nunca están en el repositorio; en n8n
  quedan cifradas.
- La app solo manda su token de Firebase; n8n lo valida con Firebase antes de hacer nada.
- La URL del calendario lleva un token personal de Moodle: se guarda en el documento del usuario,
  protegido por las reglas de Firestore (solo lo lee su dueño y n8n).

**Conexión de la app con n8n**: la app usa `BuildConfig.N8N_BASE_URL`, que sale de
`n8n.baseUrl` en `local.properties` o, si no está, de `http://localhost:5678`. Con `localhost`, la
tarea de Gradle `adbReverseN8n` (en `app/build.gradle.kts`) se ejecuta antes de cada build debug.
Usamos `adb reverse` y no `10.0.2.2` (la dirección del PC vista desde el emulador) porque con
`10.0.2.2` la app no llegaba a n8n en nuestras pruebas.

**Llevarlo a producción**: el mismo `docker-compose.yml` sirve en un servidor siempre encendido
(por ejemplo, Oracle Cloud Free Tier) con HTTPS delante. En la app solo cambia `n8n.baseUrl`.
