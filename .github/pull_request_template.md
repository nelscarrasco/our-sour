Closes #

## Qué cambia


## Checklist
- [ ] La rama sale de `develop` y está al día con `develop`
- [ ] El título sigue la convención (`tipo(alcance): descripción`) y referencia su Issue
- [ ] Compila y corre sin pasos manuales no documentados
- [ ] Si toca el contrato de API, avisé al otro y actualicé `docs/api-contract.md`
- [ ] Si toca el endpoint interno o `ProductoSnapshot`, actualicé `docs/internal-contract.md`
- [ ] No hay consultas ni entidades que crucen esquemas de otro servicio
- [ ] Si toca las rutas del gateway u `oursour-common`, lleva la etiqueta `contrato-api`
- [ ] No hay credenciales, tokens, claves ni IP escritas en el código
- [ ] No quedaron logs de depuración ni código comentado
- [ ] Las pruebas unitarias de lo que toqué pasan
- [ ] El otro lo revisó y puede explicar qué hace
