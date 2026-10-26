#!/usr/bin/env bash
# =============================================================================
#  Our Sour · script de humo del backend (checklist "backend listo", punto A)
#  Recorre el sistema por el gateway (8080) con curl. Requiere los 4 servicios
#  arriba (docker compose up --build) y el seed recien cargado.
#
#  Uso:   ./scripts/smoke-test.sh
#         GATEWAY=http://otra-maquina:8080 ./scripts/smoke-test.sh
#         CATALOGO_APAGADO=1 ./scripts/smoke-test.sh   # ademas detiene catalog para probar el 503
# =============================================================================
set -u

GATEWAY="${GATEWAY:-http://localhost:8080}"
CATALOG_DIRECTO="${CATALOG_DIRECTO:-http://localhost:8082}"
API="$GATEWAY/api/v1"
OK=0
FALLAS=0

verde() { printf '\033[32m%s\033[0m\n' "$1"; }
rojo()  { printf '\033[31m%s\033[0m\n' "$1"; }

# esperar <descripcion> <status esperado> <status obtenido> [cuerpo]
esperar() {
  if [ "$2" = "$3" ]; then
    verde "  OK   $1 ($3)"; OK=$((OK + 1))
  else
    rojo  "  FALLA $1: esperaba $2, llego $3"; [ -n "${4:-}" ] && echo "        $4"
    FALLAS=$((FALLAS + 1))
  fi
}

# llamar <metodo> <url> [token] [json]  ->  deja STATUS y CUERPO
llamar() {
  local args=(-s -o /tmp/oursour-smoke.json -w '%{http_code}' -X "$1" "$2")
  [ -n "${3:-}" ] && args+=(-H "Authorization: Bearer $3")
  [ -n "${4:-}" ] && args+=(-H 'Content-Type: application/json' -d "$4")
  STATUS=$(curl "${args[@]}")
  CUERPO=$(cat /tmp/oursour-smoke.json 2>/dev/null)
}

campo() { # primera aparicion de un campo string o numerico del JSON
  echo "$CUERPO" | grep -o "\"$1\":\"\{0,1\}[^\",}]*" | head -1 | sed "s/^\"$1\":\"\{0,1\}//"
}

echo "== Autenticacion"
llamar POST "$API/auth/login" "" '{"email":"valentina@demo.cl","password":"Demo123!"}'
esperar "login de usuario devuelve token" 200 "$STATUS" "$CUERPO"
TOKEN=$(campo token)
llamar POST "$API/auth/login" "" '{"email":"admin@oursour.cl","password":"Admin123!"}'
esperar "login de admin" 200 "$STATUS" "$CUERPO"
ADMIN=$(campo token)
llamar POST "$API/auth/login" "" '{"email":"valentina@demo.cl","password":"incorrecta"}'
esperar "login con clave incorrecta" 401 "$STATUS"

echo "== Gateway"
llamar GET "$API/ingredientes"
esperar "ruta protegida sin token" 401 "$STATUS"
echo "$CUERPO" | grep -q '"codigo":"NO_AUTENTICADO"' && verde "  OK   el 401 trae ApiError" || { rojo "  FALLA el 401 no trae ApiError"; FALLAS=$((FALLAS + 1)); }
llamar GET "$API/internal/productos?ids=1" "$TOKEN"
esperar "endpoint interno por el 8080 (con token)" 404 "$STATUS"
llamar GET "$API/internal/productos?ids=1"
esperar "endpoint interno por el 8080 (sin token)" 404 "$STATUS"
llamar GET "$API/no-existe" "$TOKEN"
esperar "ruta inexistente en el gateway" 404 "$STATUS"
echo "$CUERPO" | grep -q '"codigo":"NO_ENCONTRADO"' && verde "  OK   el 404 del gateway trae ApiError" || { rojo "  FALLA el 404 del gateway no trae ApiError"; FALLAS=$((FALLAS + 1)); }

echo "== Catalogo"
llamar GET "$API/ingredientes" "$TOKEN"
esperar "listar ingredientes" 200 "$STATUS"
llamar GET "$API/productos?size=5" "$TOKEN"
esperar "listar productos" 200 "$STATUS"
llamar GET "$API/recetas/1" "$TOKEN"
esperar "detalle de receta" 200 "$STATUS"
llamar POST "$API/recetas/match" "$TOKEN" '{"ingredienteIds":[14,30,25,27,29],"incluirCasiPreparables":true}'
esperar "match con despensa de mojito" 200 "$STATUS"
echo "$CUERPO" | grep -q '"titulo":"Mojito sin Alcohol"' && echo "$CUERPO" | grep -q '"titulo":"Mojito Tradicional"' \
  && verde "  OK   Mojito sin Alcohol preparable y Mojito Tradicional casi preparable" \
  || { rojo "  FALLA el match no trae los dos mojitos"; FALLAS=$((FALLAS + 1)); }
llamar POST "$API/ingredientes" "$TOKEN" '{"nombre":"Prueba humo","categoria":"OTRO"}'
esperar "usuario no puede crear ingredientes" 403 "$STATUS"
llamar GET "$API/admin/metricas/ingredientes-top" "$ADMIN"
esperar "admin ve metricas de ingredientes" 200 "$STATUS"
llamar GET "$API/admin/metricas/recetas-top" "$ADMIN"
esperar "admin ve metricas de recetas" 200 "$STATUS"

echo "== Servicio directo (no confia en el gateway)"
llamar GET "$CATALOG_DIRECTO/api/v1/ingredientes"
esperar "catalog en el 8082 sin token" 401 "$STATUS"

echo "== Carrito y pedido (Feign order -> catalog)"
llamar GET "$API/carrito" "$TOKEN"
esperar "obtener carrito" 200 "$STATUS"
llamar POST "$API/carrito/items" "$TOKEN" '{"productoId":1,"cantidad":2}'
esperar "agregar producto al carrito (token propagado por Feign)" 200 "$STATUS" "$CUERPO"
llamar POST "$API/carrito/items" "$TOKEN" '{"productoId":12,"cantidad":1}'
esperar "producto sin stock" 409 "$STATUS"
llamar POST "$API/carrito/confirmar" "$TOKEN"
esperar "confirmar carrito" 200 "$STATUS" "$CUERPO"
echo "$CUERPO" | grep -q '"estado":"SOLICITADO"' && verde "  OK   el pedido quedo SOLICITADO" || { rojo "  FALLA el pedido no quedo SOLICITADO"; FALLAS=$((FALLAS + 1)); }
PEDIDO=$(campo id)
llamar GET "$API/pedidos" "$TOKEN"
esperar "historial de pedidos" 200 "$STATUS"
llamar POST "$API/pedidos/$PEDIDO/cancelar" "$TOKEN"
esperar "cancelar pedido SOLICITADO" 200 "$STATUS"

if [ "${CATALOGO_APAGADO:-0}" = "1" ]; then
  echo "== Catalogo apagado"
  docker stop oursour-catalog >/dev/null
  llamar POST "$API/carrito/items" "$TOKEN" '{"productoId":1,"cantidad":1}'
  esperar "agregar con catalog apagado" 503 "$STATUS" "$CUERPO"
  echo "$CUERPO" | grep -q 'CATALOGO_NO_DISPONIBLE' && verde "  OK   codigo CATALOGO_NO_DISPONIBLE" || { rojo "  FALLA codigo distinto de CATALOGO_NO_DISPONIBLE"; FALLAS=$((FALLAS + 1)); }
  llamar GET "$API/ingredientes" "$TOKEN"
  esperar "pedir ingredientes con catalog apagado" 503 "$STATUS" "$CUERPO"
  echo "$CUERPO" | grep -q 'SERVICIO_NO_DISPONIBLE' && verde "  OK   codigo SERVICIO_NO_DISPONIBLE" || { rojo "  FALLA codigo distinto de SERVICIO_NO_DISPONIBLE"; FALLAS=$((FALLAS + 1)); }
  docker start oursour-catalog >/dev/null
fi

echo
echo "Resultado: $OK ok, $FALLAS fallas"
[ "$FALLAS" -eq 0 ]
