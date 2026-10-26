# Our Sour — app Android

App en Kotlin + Jetpack Compose (Material 3) con arquitectura MVVM. **En esta etapa no se conecta al backend**
(lo pide la pauta de la Prueba 2): trabaja con datos de prueba locales y guarda en el teléfono, con **Room**,
la sesión, el catálogo de ingredientes y la despensa del usuario.

La versión que sí se conecta al backend con Retrofit está guardada en la rama `unidad3/android-retrofit`,
para la Unidad 3.

## Arquitectura

```mermaid
flowchart TB
    view["view<br/>pantallas @Composable"] --> viewmodel["viewmodel<br/>estado y validaciones"]
    viewmodel --> repository["repository<br/>decide de dónde vienen los datos"]
    repository --> dao["dao<br/>@Insert, @Delete, @Query"]
    repository --> datos["datos<br/>DatosLocales: datos de prueba en memoria"]
    dao --> database[("database<br/>AppDatabase (Room)")]
    database --- model["model<br/>data class y @Entity"]
```

| Paquete | Qué contiene |
| --- | --- |
| `model` | `data class` del dominio. `Ingrediente`, `Despensa` y `Sesion` son `@Entity` de Room |
| `dao` | `SesionDao`, `IngredienteDao`, `DespensaDao` con `@Insert`, `@Delete` y `@Query` (funciones `suspend`) |
| `database` | `AppDatabase`: la base Room, una sola instancia para toda la app |
| `datos` | `ApiService` (las operaciones de datos), `DatosLocales` (las implementa en memoria con las reglas del negocio), `Semilla` (usuarios, ingredientes, productos y recetas de prueba) y `ClienteDatos` (punto de acceso y mensajes de error) |
| `repository` | Llama al DAO y a `ApiService`. Ej: `IngredienteRepository` trae los ingredientes y los guarda en Room |
| `viewmodel` | Un `AndroidViewModel` por pantalla. Estado en `mutableStateOf`, validaciones y llamadas en `viewModelScope.launch` |
| `view` | Una `Screen.kt` por pantalla, más `Componentes.kt` con piezas compartidas |
| `navigation` | `Routes` (las rutas) y `AppNavigation` (el `NavHost`) |
| `ui.theme` | Colores de Our Sour |

### Qué guarda Room y qué vive en memoria

| Dato | Dónde | Sobrevive al cerrar la app |
| --- | --- | --- |
| Sesión (usuario logueado) | Room, tabla `sesion` | Sí |
| Despensa del usuario | Room, tabla `despensa` | Sí |
| Catálogo de ingredientes | Room, tabla `ingrediente` (caché) | Sí |
| Recetas, productos, carrito, pedidos, usuarios registrados | `DatosLocales`, en memoria | No: vuelven a los datos de prueba |

## Pantallas

| Pantalla | Qué hace | Casos de uso |
| --- | --- | --- |
| `LoginScreen` | Inicia sesión. Si ya había sesión guardada en Room, entra directo | CU-02 |
| `RegistroScreen` | Crea la cuenta | CU-01 |
| `DespensaScreen` | Busca y filtra ingredientes por categoría y los marca como "los tengo" (se guardan en Room) | CU-04 |
| `ResultadosScreen` | Recetas preparables, "Te falta poco" (hasta 2 faltantes) y "Otras recetas con tus ingredientes", con cuatro estados: cargando, error, vacío y con resultados | CU-06, CU-18 |
| `RecetaDetalleScreen` | Ingredientes marcados ✓/✗ según la despensa, preparación y botón para agregar al carro el producto que cubre un faltante | CU-07, CU-08 |
| `CarritoScreen` | Sumar, restar, quitar y confirmar. La confirmación se muestra como un estado de la pantalla | — |
| `PedidosScreen` | Historial y cancelación de pedidos en estado Solicitado | — |
| `EscanerQrScreen` | Lee un código QR con la cámara (ZXing) y muestra su contenido | — |
| `AdminScreen` | Pestañas Pedidos (avanzar, cancelar y volver un paso atrás, con confirmación), Catálogo (crear y dar de baja ingredientes y productos) y Métricas | CU-14, CU-16, CU-17 |

El login lleva al administrador a `AdminScreen` y al consumidor a `DespensaScreen`.

## Cómo correrla

Abrir la carpeta `android/` en Android Studio y ejecutar (Run ▶) en el teléfono o en el emulador. No hace
falta levantar el backend.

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

`DatosLocalesTest` prueba el login, el registro, el match, el carrito y el panel de admin sin emulador.

### APK

```bash
./gradlew assembleRelease
```

Queda en `app/build/outputs/apk/release/app-release.apk`, firmado con la clave de debug para poder instalarlo
directo en la demo.

## Dependencias

Las mismas versiones del curso: Kotlin 2.2.10, AGP 8.13, Compose BOM 2024.10.01 (Material 3 e íconos),
Navigation Compose 2.9.5, Lifecycle 2.8.7 (`viewModel()` en Compose) y Room 2.6.1 con KSP. Además, ZXing
(`zxing-android-embedded` 4.3.0) para leer códigos QR con la cámara.

`gradle.properties` tiene `ksp.useKSP2=false`: Room 2.6.1 falla con KSP2 en las funciones `suspend` del DAO.
