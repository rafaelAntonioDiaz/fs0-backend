#!/usr/bin/env bash
set -e

BACKEND_DIR=~/Escritorio/IdeaProjects/fs0-backend
PORT_A=9080
PORT_B=9081
TENANT="00000000-0000-0000-0000-000000000001"

cd "$BACKEND_DIR"

echo "== 1. Build jar =="
./gradlew bootJar -x test -q

JAR=$(ls build/libs/fs0-backend-*.jar | head -1)
echo "Jar: $JAR"

echo "== 2. Liberar puertos $PORT_A y $PORT_B si están ocupados =="
fuser -k $PORT_A/tcp 2>/dev/null || true
fuser -k $PORT_B/tcp 2>/dev/null || true
sleep 1

echo "== 3. Arrancar 2 réplicas =="
COMMON_FLAGS=(
  --add-opens=java.base/java.nio=org.apache.arrow.memory.core,ALL-UNNAMED
  --enable-native-access=io.netty.common
  --sun-misc-unsafe-memory-access=allow
)

java "${COMMON_FLAGS[@]}" -jar "$JAR" --server.port=$PORT_A > /tmp/fs0-replica-a.log 2>&1 &
PID_A=$!

java "${COMMON_FLAGS[@]}" -jar "$JAR" --server.port=$PORT_B > /tmp/fs0-replica-b.log 2>&1 &
PID_B=$!

trap "kill $PID_A $PID_B 2>/dev/null || true; echo; echo '== Replicas detenidas =='" EXIT

echo "== 4. Esperar a que ambas estén healthy =="
for PORT in $PORT_A $PORT_B; do
  echo "  esperando puerto $PORT..."
  for i in $(seq 1 60); do
    if curl -sf "http://localhost:$PORT/actuator/health" > /dev/null; then
      echo "  ✓ puerto $PORT listo"
      break
    fi
    if [ $i -eq 60 ]; then
      echo "  ✗ FATAL: puerto $PORT no listo tras 60 s"
      tail -50 /tmp/fs0-replica-a.log /tmp/fs0-replica-b.log
      exit 1
    fi
    sleep 1
  done
done

echo ""
echo "== 5. Login en réplica A (puerto $PORT_A) =="
TOKEN=$(curl -s -X POST "http://localhost:$PORT_A/api/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"email\":\"admin@fs0.local\",\"password\":\"admin123\",\"tenantId\":\"$TENANT\"}" \
  | jq -r .accessToken)
if [ -z "$TOKEN" ] || [ "$TOKEN" = "null" ]; then
  echo "FATAL: login falló"
  exit 1
fi
echo "  Token: ${TOKEN:0:20}..."

echo ""
echo "== 6. Test 1: ticket emitido en A, consumido en B =="
T1=$(curl -s -X POST "http://localhost:$PORT_A/api/visualization/stream-ticket" \
  -H "Authorization: Bearer $TOKEN" | jq -r .ticket)
echo "  Ticket T1: $T1"

RESP=$(timeout 8 curl -sN "http://localhost:$PORT_B/api/visualization/stream?ticket=$T1" 2>/dev/null | head -5 || true)
if echo "$RESP" | grep -q "event:connected"; then
  echo "  ✓ stream abrió en B"
else
  echo "  ✗ stream no abrió en B"
  echo "  Respuesta: $RESP"
  exit 1
fi

echo ""
echo "== 7. Test 2: re-consumir T1 en A → debe ser 401 =="
STATUS=$(curl -s -o /dev/null -w "%{http_code}" \
  "http://localhost:$PORT_A/api/visualization/stream?ticket=$T1")
if [ "$STATUS" = "401" ]; then
  echo "  ✓ 401 como se esperaba"
else
  echo "  ✗ esperado 401, obtenido $STATUS"
  exit 1
fi

echo ""
echo "== 8. Test 3: ticket emitido en A, consumido en A =="
T2=$(curl -s -X POST "http://localhost:$PORT_A/api/visualization/stream-ticket" \
  -H "Authorization: Bearer $TOKEN" | jq -r .ticket)
RESP=$(timeout 8 curl -sN "http://localhost:$PORT_A/api/visualization/stream?ticket=$T2" 2>/dev/null | head -5 || true)
if echo "$RESP" | grep -q "event:connected"; then
  echo "  ✓ stream abrió en A"
else
  echo "  ✗ stream no abrió en A"
  exit 1
fi

echo ""
echo "== 9. Test 4: ticket emitido en B, consumido en A (dirección inversa) =="
T3=$(curl -s -X POST "http://localhost:$PORT_B/api/visualization/stream-ticket" \
  -H "Authorization: Bearer $TOKEN" | jq -r .ticket)
RESP=$(timeout 8 curl -sN "http://localhost:$PORT_A/api/visualization/stream?ticket=$T3" 2>/dev/null | head -5 || true)
if echo "$RESP" | grep -q "event:connected"; then
  echo "  ✓ stream abrió en A con ticket emitido en B"
else
  echo "  ✗ stream no abrió"
  exit 1
fi

echo ""
echo "✅ CA-FS-G14 PASSED: 2 réplicas + Redis cross-validation OK"