# Foco

**Foco** es un gestor de tareas para Android pensado para estudiantes: apuntas lo que tienes que hacer, la app te avisa antes de que venza, trae solas las entregas del Campus Virtual y, cuando toca ponerse, te deja trabajar en una sola tarea con el modo foco.

Proyecto final de **Programación de Aplicaciones Móviles Nativas (PAMN)**, ULPGC, curso 2026-27.

## Objetivos

- Tener en un solo sitio las tareas y entregas, también **sin conexión**.
- Que nada se pase de fecha: recordatorios configurables y resumen diario por correo.
- Ahorrar trabajo manual importando las entregas de Moodle.
- Ayudar a concentrarse en una tarea con bloques de tiempo y descansos.
- Una interfaz clara, accesible y con modo claro y oscuro.

## Autores

| Nombre | GitHub |
|---|---|
| Álvaro Rodríguez | [@Alvaro4351](https://github.com/Alvaro4351) |
| Guille | [@GuilleeSS](https://github.com/GuilleeSS) |

## Funcionalidades

- **Cuenta de usuario**: registro, inicio de sesión y recuperación de contraseña (Firebase Authentication).
- **Tareas**: crear, editar, borrar y marcar como hechas. Cada tarea tiene título, notas, fecha y hora límite, prioridad y categoría.
- **Lista "Hoy" y "Todas"**, con filtros por estado y prioridad, orden por fecha, prioridad o más recientes, y *Deshacer* al borrar.
- **Funciona sin conexión**: los datos se guardan en el móvil (Room) y se sincronizan con Firestore cuando vuelve la red.
- **Recordatorios**: notificación antes del vencimiento (15 min, 1 h o 1 día, se elige en Ajustes) con acciones *Hecha* y *Posponer*.
- **Campus Virtual**: pegando la URL del calendario de Moodle, las entregas y exámenes aparecen como tareas (automatización con n8n).
- **Resumen diario por correo** con lo que vence hoy y lo atrasado (opcional, n8n).
- **Modo foco**: pantalla completa para una tarea, con bloques de duración configurable (15/25/50 min o personalizado), descansos, aviso si la tarea vence antes de acabar, "pausar y seguir luego" con nota y recordatorio, y recuperación de la sesión si se cierra la app.
- **Modo claro y oscuro** (sigue el ajuste del sistema y se puede seleccionar manualmente) y textos y controles preparados para TalkBack.

## Capturas

| Inicio de sesión | Lista de tareas | Detalle |
|---|---|---|
| ![Login](docs/capturas/login.png) | ![Lista](docs/capturas/lista.png) | ![Detalle](docs/capturas/detalle.png) |

| Nueva tarea | Modo foco | Modo oscuro |
|---|---|---|
| ![Editar](docs/capturas/editar.png) | ![Foco](docs/capturas/foco.png) | ![Oscuro](docs/capturas/oscuro.png) |

## Tecnologías

| Área | Tecnología |
|---|---|
| Lenguaje | Kotlin 2.4.21 |
| Interfaz | Jetpack Compose (BoM 2026.02.01), Material 3, Navigation Compose 2.9.7 |
| Arquitectura | MVVM + Repository, ViewModel y StateFlow (Lifecycle 2.9.4) |
| Asincronía | Corrutinas y Flow (kotlinx-coroutines 1.10.2) |
| Datos locales | Room 2.8.5 (con KSP) y SharedPreferences |
| Nube | Firebase BoM 35.2.0: Authentication y Cloud Firestore |
| Tareas en segundo plano | WorkManager 2.10.0 |
| Automatizaciones | n8n 2.50.9 en Docker |
| Logs | Timber 5.0.1 |
| Tests | JUnit 4.13.2 |

## Arquitectura

```
ui (Compose)          Pantallas sin lógica: pintan un UiState y avisan de las acciones del usuario
   │  StateFlow ▲
   ▼
ViewModels            Estado de cada pantalla, validación y casos de uso
   │
   ▼
domain                Modelos (Task, Priority…) e interfaces de repositorio
   ▲
   │ implementa
data                  TaskRepositoryImpl → Room (fuente de verdad) + Firestore (sincronización)
                      AuthRepositoryImpl → Firebase Auth · AutomationRepository → n8n
```

- **Offline-first**: la interfaz siempre lee de Room. Los cambios se guardan primero en local y luego se suben a Firestore. Al sincronizar, `SyncResolver` resuelve los conflictos quedándose con el cambio más reciente (`updatedAt`).
- **Inyección de dependencias manual** con `AppContainer` (una instancia por aplicación).
- **Patrones**: Repository, Observer (Flow y StateFlow), Command (deshacer en la lista), Strategy (orden de la lista) y Factory (ViewModels).
- `notifications/` planifica los recordatorios con WorkManager y `focus/` contiene la lógica del modo foco, separada de la interfaz para poder probarla.

```
app/src/main/java/com/pamn/foco/
├── data/          local (Room), remote (Firestore), repository, sync, session, settings, automation
├── di/            AppContainer
├── domain/        model y repository (interfaces)
├── focus/         lógica y estado del modo foco
├── notifications/ recordatorios (WorkManager)
├── ui/            components, navigation, screens, theme
└── util/          fechas
```

## Requisitos

- **Android Studio** reciente, compatible con AGP 9.5.3 (incluye el JDK necesario, 17 o superior).
- **Gradle** 9.6.0 (lo descarga el wrapper).
- **Android SDK**: compileSdk y targetSdk 37, **minSdk 26** (Android 8.0 o superior).
- Un emulador o un móvil con **Google Play Services** (para Firebase).
- Para las automatizaciones (opcional): **Docker Desktop**.

## Configuración

Los archivos con claves **no están en el repositorio**. Van en el **kit privado** de la entrega del Aula Virtual (`Foco-kit-privado.zip`), que ya los trae colocados en sus carpetas:

```
app/google-services.json                           ← conexión de la app con Firebase
automation/.env                                    ← configuración de n8n
automation/secrets/firebase-service-account.json   ← clave para que n8n escriba en Firestore
```

**Lo único que hay que hacer es descomprimir el kit en la raíz del repositorio.** No hace falta crear nada en Firebase: la app usa nuestro proyecto, ya configurado.

- Para usar la app basta con `google-services.json`.
- Para el Campus Virtual y el resumen diario, después de descomprimir el kit, sigue [`automation/README.md`](automation/README.md) (Docker y un script, unos 10 minutos).

<details>
<summary>Sin el kit: montar un proyecto de Firebase propio</summary>

1. Crea un proyecto en la [consola de Firebase](https://console.firebase.google.com) y añade una app Android con el paquete `com.pamn.foco`.
2. Activa **Authentication → Correo/contraseña** y **Cloud Firestore**.
3. Publica las reglas de [`firestore.rules`](firestore.rules).
4. Descarga `google-services.json` a `app/`. El formato está en [`app/google-services.json.example`](app/google-services.json.example).
5. Para n8n, copia [`automation/.env.example`](automation/.env.example) a `automation/.env`, rellénalo y genera una clave de cuenta de servicio en *Configuración del proyecto → Cuentas de servicio*.

</details>

## Compilar y ejecutar

1. Clona el repositorio y ábrelo en Android Studio.
2. Descomprime el kit privado en la raíz (ver arriba) y espera a que termine el *Gradle Sync*.
3. Elige un emulador o móvil y pulsa **Run ▶** (configuración `app`, variante `debug`).

Desde la terminal:

```bash
./gradlew assembleDebug        # genera app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug         # lo instala en el emulador o móvil conectado
```

En Windows se usa `.\gradlew` en lugar de `./gradlew`.

En `debug`, la app busca n8n en `http://localhost:5678`. Al compilar, Gradle ejecuta `adb reverse tcp:5678 tcp:5678` para que el emulador llegue al n8n del ordenador. Si no hay emulador conectado, solo muestra un aviso.

### APK de demostración

En la [release v1.0.0](../../releases) hay un APK listo para instalar (arrástralo al emulador o ábrelo en el móvil). Lleva incluida la configuración de Firebase, así que no hace falta compilar.

## Pruebas

```bash
./gradlew test
```

Hay 57 tests unitarios de la lógica sin interfaz:

| Clase probada | Qué comprueba |
|---|---|
| `AuthValidator`, `TaskFormValidator` | Validación de login y del formulario de tareas |
| `TaskFilters`, `TaskSortStrategy`, `TaskCommand` | Filtros, orden y deshacer en la lista |
| `TaskMappers`, `SyncResolver` | Conversión entre capas y resolución de conflictos al sincronizar |
| `DueDateMath`, `DueDateFormatter` | Cálculo y formato de fechas límite |
| `ReminderPlanner` | Cuándo salta cada recordatorio |
| `CampusUrl` | Validación de la URL del calendario de Moodle |
| `FocusLogic` | Bloques, descansos, pausas y ajuste al vencimiento del modo foco |

Las automatizaciones tienen además sus propios tests en Node (`automation/lib`, `node --test`). Las pruebas manuales están documentadas en la memoria.

## Servicios utilizados

| Servicio | Para qué | Configuración |
|---|---|---|
| Firebase Authentication | Cuentas de usuario | `google-services.json` |
| Cloud Firestore | Copia en la nube y sincronización entre dispositivos | `google-services.json` y `firestore.rules` |
| n8n (Docker) | Importar el Campus Virtual y enviar el resumen diario | `automation/.env` y cuenta de servicio de Firebase |
| Moodle (calendario iCal) | Fuente de las entregas | URL personal que pega cada usuario en la app |
| Servidor SMTP | Envío del resumen diario | `automation/.env` |

El repositorio no contiene contraseñas ni claves privadas: `google-services.json`, `automation/.env` y `automation/secrets/*.json` están en `.gitignore`, y solo se incluyen ejemplos sin credenciales reales.

## Librerías y recursos de terceros

| Recurso | Licencia |
|---|---|
| AndroidX (Compose, Material 3, Navigation, Lifecycle, Room, WorkManager) | Apache 2.0 |
| Material Icons | Apache 2.0 |
| Firebase Android SDK | Apache 2.0 |
| Kotlin y kotlinx.coroutines | Apache 2.0 |
| Timber | Apache 2.0 |
| JUnit 4 | EPL 1.0 |
| n8n | Sustainable Use License |
| Fuente [Space Grotesk](https://fonts.google.com/specimen/Space+Grotesk) | SIL OFL 1.1 ([texto](docs/licencias/SpaceGrotesk-OFL.txt)) |
| Fuente [Inter](https://fonts.google.com/specimen/Inter) | SIL OFL 1.1 ([texto](docs/licencias/Inter-OFL.txt)) |

El logo, los colores y el resto del diseño visual son propios. Parte del código y de la documentación se hizo con ayuda de IA generativa (Claude), revisada y probada por el equipo. El detalle está en la memoria.
