# oursour-common

| | |
| --- | --- |
| Dueño | En pareja |
| Consumidores | `catalog-service`, `order-service` (y el gateway si comparte el validador) |

Contiene **tres cosas y ninguna más**:

1. `ApiError`
2. Las constantes de los nombres de cabecera
3. El validador de JWT (verifica firma y expiración; no emite)

**Nunca** entran entidades JPA, DTO de dominio, repositorios ni servicios. Un módulo común que crece
hacia el dominio reconstruye el monolito con pasos extra. Si no se quiere el módulo, la alternativa
válida es duplicar estas tres piezas en cada servicio.
