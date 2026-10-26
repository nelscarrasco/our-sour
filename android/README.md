# Our Sour — app Android

App en Kotlin + Jetpack Compose (Material 3) con arquitectura MVVM. Se conecta al backend de
microservicios por el **api-gateway** (puerto 8080) y guarda en el teléfono, con **Room**, la sesión, el
catálogo de ingredientes y la despensa del usuario.

## Arquitectura

```mermaid
flowchart TB
    view["view<br/>pantallas @Composable"] --> viewmodel["viewmodel<br/>estado y validaciones"]
    viewmodel --> repository["repository<br/>decide de dónde vienen los datos"]
    repository --> dao["dao<br/>@Insert, @Delete, @Query"]
    repository --> network["network<br/>Retrofit: ApiService"]
    dao --> database[("database<br/>AppDatabase (Room)")]
    database --- model["model<br/>data class y @Entity"]
    network --> gateway["api-gateway :8080"]
```

| Paquete | Qué contiene |
| --- | --- |
| `model` | `data class` del dominio. `Ingrediente`, `Despensa` y `Sesion` son `@Entity` de Room |
| `dao` | `SesionDao`, `IngredienteDao`, `DespensaDao` con `@Insert`, `@Delete` y `@Query` (funciones `suspend`) |
| `database` | `AppDatabase`: la base Room, una sola instancia para toda la app |
| `network` | `ApiService` (endpoints del gateway) y `RetrofitClient` (`BASE_URL` y mensajes de error) |
| `repository` | Llama al DAO y a la API. Ej: `IngredienteRepository` trae los ingredientes del backend y los guarda en Room; sin internet usa los guardados |
| `viewmodel` | Un `AndroidViewModel` por pantalla. Estado en `mutableStateOf`, validaciones y llamadas en `viewModelScope.launch` |
| `view` | Una `Screen.kt` por pantalla, más `Componentes.kt` con piezas compartidas |
| `navigation` | `Routes` (las rutas) y `AppNavigation` (el `NavHost`) |
| `ui.theme` | Colores de Our Sour |

## Pantallas

| Pantalla | Qué hace | Casos de uso |
| --- | --- | --- |
| `LoginScreen` | Inicia sesión. Si ya había sesión guardada en Room, entra directo | CU-02 |
| `RegistroScreen` | Crea la cuenta (mismas validaciones que el backend) | CU-01 |
| `DespensaScreen` | Busca y filtra ingredientes por categoría y los marca como "los tengo". Funciona sin internet | CU-04 |
| `ResultadosScreen` | Recetas preparables y casi preparables (hasta 3 ingredientes faltantes) con cuatro estados: cargando, error, vacío y con resultados. Si la despensa no alcanza para ninguna receta, sugiere las más fáciles para empezar | CU-06, CU-18 |
| `RecetaDetalleScreen` | Ingredientes marcados ✓/✗ según la despensa, preparación y botón para agregar al carro el producto que cubre un faltante | CU-07, CU-08 |
| `CarritoScreen` | Sumar, restar, quitar y confirmar. La confirmación se muestra como un estado de la pantalla | — |
| `PedidosScreen` | Historial y cancelación de pedidos en estado Solicitado | — |
| `AdminScreen` | Pestañas Pedidos (cambiar estado), Catálogo (crear y dar de baja ingredientes y productos) y Métricas | CU-14, CU-16, CU-17 |

El login lleva al administrador a `AdminScreen` y al consumidor a `DespensaScreen`.

## Cómo correrla

1. Levantar el backend (desde `backend/`): `docker compose up --build` (con `MYSQL_HOST_PORT=3307` si ya hay
   un MySQL local en el 3306).
2. Revisar `IP_SERVIDOR` en `network/RetrofitClient.kt`: es la IP del PC en la red wifi (en Windows,
   `ipconfig` → adaptador Wi-Fi → Dirección IPv4). El teléfono tiene que estar en **la misma red wifi** que
   el PC. Si cambias de red, actualiza esa IP también en `res/xml/network_security_config.xml` (el backend
   de la demo usa http, y Android solo permite http hacia las direcciones listadas ahí).
   - En el emulador funciona la misma IP, o `10.0.2.2` (el localhost del PC visto desde el emulador).
3. Abrir la carpeta `android/` en Android Studio y ejecutar (Run ▶) en el teléfono o en el emulador.

Usuarios de prueba:

| Correo | Contraseña | Rol |
| --- | --- | --- |
| `valentina@demo.cl` | `Demo123!` | Consumidor |
| `admin@oursour.cl` | `Admin123!` | Administrador |

### APK

```bash
./gradlew assembleRelease
```

Queda en `app/build/outputs/apk/release/app-release.apk`, firmado con la clave de debug para poder instalarlo
directo en la demo.

## Versiones

Las mismas del curso: Kotlin 2.2.10, AGP 8.13, Compose BOM 2024.10.01, Navigation 2.9.5, Lifecycle 2.8.7 y
Room 2.6.1 con KSP. Se agrega Retrofit 2.11 con Gson para hablar con el backend.

`gradle.properties` tiene `ksp.useKSP2=false`: Room 2.6.1 falla con KSP2 en las funciones `suspend` del DAO.
