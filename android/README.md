# Our Sour — app Android

App en Kotlin + Jetpack Compose (Material 3) con arquitectura MVVM. Se conecta al backend de microservicios
por el `api-gateway` (puerto 8080) con **Retrofit** y guarda en el teléfono, con **Room**, la sesión, el catálogo
de ingredientes, la despensa y los ingredientes frecuentes (así la despensa sigue funcionando sin conexión).

## Arquitectura

```mermaid
flowchart TB
    view["view<br/>pantallas @Composable"] --> viewmodel["viewmodel<br/>estado y validaciones"]
    viewmodel --> repository["repository<br/>decide de dónde vienen los datos"]
    repository --> dao["dao<br/>@Insert, @Delete, @Query"]
    repository --> network["network<br/>Retrofit hacia el api-gateway"]
    dao --> database[("database<br/>AppDatabase (Room)")]
    database --- model["model<br/>data class y @Entity"]
```

| Paquete | Qué contiene |
| --- | --- |
| `model` | `data class` del dominio. `Ingrediente`, `Despensa`, `Frecuente` y `Sesion` son `@Entity` de Room |
| `dao` | `SesionDao`, `IngredienteDao`, `DespensaDao`, `FrecuenteDao` con `@Insert`, `@Delete` y `@Query` (funciones `suspend`) |
| `database` | `AppDatabase`: la base Room, una sola instancia para toda la app |
| `network` | `ApiService` (los endpoints con `@GET`, `@POST`, ...) y `RetrofitClient` (la `BASE_URL`, la conversión con Gson y los mensajes de error) |
| `repository` | Llama al DAO y a `ApiService` (arma el `Bearer` con el token de la sesión). Ej: `IngredienteRepository` trae los ingredientes y los guarda en Room |
| `viewmodel` | Un `AndroidViewModel` por pantalla. Estado en `mutableStateOf`, validaciones y llamadas en `viewModelScope.launch` |
| `view` | Una `Screen.kt` por pantalla, más `Componentes.kt` con piezas compartidas |
| `navigation` | `Routes` (las rutas) y `AppNavigation` (el `NavHost`) |
| `ui.theme` | Colores de Our Sour |

### Qué guarda Room y qué viene del backend

| Dato | Dónde | Sin conexión |
| --- | --- | --- |
| Sesión (usuario logueado) | Room, tabla `sesion` | Se mantiene |
| Despensa del usuario | Room, tabla `despensa` | Se mantiene |
| Ingredientes frecuentes (estrella) | Room, tabla `frecuente` | Se mantienen |
| Catálogo de ingredientes | Room, tabla `ingrediente` (caché) | Se ve el último guardado |
| Recetas, productos, carrito, pedidos, métricas | Backend (MySQL) | No disponible: la app avisa y deshabilita la búsqueda de recetas |

## Pantallas

| Pantalla | Qué hace | Casos de uso |
| --- | --- | --- |
| `LoginScreen` | Inicia sesión. Si ya había sesión guardada en Room, entra directo | CU-02 |
| `RegistroScreen` | Crea la cuenta | CU-01 |
| `DespensaScreen` | Busca y filtra ingredientes por categoría, los marca como "los tengo" y con una estrella como frecuentes (Room). Sin conexión avisa y deshabilita "¿Qué puedo preparar?" | CU-04, CU-05 |
| `ResultadosScreen` | Recetas preparables, "Te falta poco" (hasta 2 faltantes) y "Otras recetas con tus ingredientes", con cuatro estados: cargando, error, vacío y con resultados | CU-06, CU-18 |
| `RecetaDetalleScreen` | Ingredientes marcados ✓/✗ según la despensa, preparación y botón para agregar al carro el producto que cubre un faltante | CU-07, CU-08 |
| `CarritoScreen` | Sumar, restar, quitar y confirmar. La confirmación se muestra como un estado de la pantalla | — |
| `PedidosScreen` | Historial y cancelación de pedidos en estado Solicitado | — |
| `EscanerQrScreen` | Lee un código QR con la cámara (ZXing) y muestra su contenido | — |
| `AdminScreen` | Pestañas Pedidos (avanzar, cancelar y volver un paso atrás, con confirmación), Catálogo (crear, editar y dar de baja ingredientes y productos), Recetas (crear, editar y dar de baja, con producto destacado y los ingredientes con cantidad, unidad y opcional) y Métricas | CU-14, CU-15, CU-16, CU-17 |

El login lleva al administrador a `AdminScreen` y al consumidor a `DespensaScreen`.

## Cómo correrla

1. **Levantar el backend** (necesita Docker). Desde la carpeta `backend/`:

   ```bash
   docker compose up --build
   ```

   Si el puerto 3306 ya está ocupado por otro MySQL: `MYSQL_HOST_PORT=3307 docker compose up --build`.
   Espera un minuto a que arranquen los cuatro servicios (el gateway queda en el puerto 8080).

2. **Abrir la carpeta `android/`** en Android Studio y ejecutar (Run ▶) en el emulador.
   El emulador llama al backend del PC con `10.0.2.2` (está en `RetrofitClient.BASE_URL`).

   En un teléfono físico por cable: `adb reverse tcp:8080 tcp:8080` y cambiar `BASE_URL` a `http://localhost:8080/`.
   Por WiFi: poner la IP del PC en `BASE_URL` y en `res/xml/network_security_config.xml`.

Usuarios de prueba:

| Correo | Contraseña | Rol |
| --- | --- | --- |
| `valentina@demo.cl` | `Demo123!` | Consumidor |
| `matias@demo.cl` | `Demo123!` | Consumidor |
| `admin@oursour.cl` | `Admin123!` | Administrador |

### Pruebas

```bash
./gradlew testDebugUnitTest
```

`RetrofitClientTest` prueba cómo se convierte cada error de la red en el mensaje que ve el usuario.
Las pruebas del backend se corren con `mvn test` dentro de cada servicio, y `backend/scripts/smoke-test.sh`
recorre el sistema completo por el gateway (con el backend arriba).

### APK

```bash
./gradlew assembleRelease
```

Queda en `app/build/outputs/apk/release/app-release.apk`. Se firma con la clave que indica `keystore.properties`
(ese archivo y el `.jks` no se suben al repositorio). Si el archivo no existe, se firma con la clave de debug.

## Dependencias

Las mismas versiones del curso: Kotlin 2.2.10, AGP 8.13, Compose BOM 2024.10.01 (Material 3 e íconos),
Navigation Compose 2.9.5, Lifecycle 2.8.7 (`viewModel()` en Compose) y Room 2.6.1 con KSP. Además, ZXing
(`zxing-android-embedded` 4.3.0) para leer códigos QR con la cámara.

`gradle.properties` tiene `ksp.useKSP2=false`: Room 2.6.1 falla con KSP2 en las funciones `suspend` del DAO.
