#!/usr/bin/env bash
# =============================================================================
# Testa o fluxo completo do laboratório mTLS via localhost
# =============================================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
CERTS="${ROOT_DIR}/certs"
CLIENT_CERT="${CERTS}/lab-client/client.crt"
CLIENT_KEY="${CERTS}/lab-client/client.key"
CA_CERT="${CERTS}/ca/ca.crt"

MERCHANT="https://localhost:8443"

CURL_MTLS=(curl -sS --fail-with-body
  --cert "${CLIENT_CERT}"
  --key "${CLIENT_KEY}"
  --cacert "${CA_CERT}"
)

echo "==> [1] Info do merchant-api"
"${CURL_MTLS[@]}" "${MERCHANT}/" | python3 -m json.tool

echo ""
echo "==> [2] Cadastrando pagamento (merchant → gateway via mTLS)"
CREATE_RESPONSE=$("${CURL_MTLS[@]}" \
  -X POST "${MERCHANT}/api/payments" \
  -H "Content-Type: application/json" \
  -d '{
    "orderId": "order-1001",
    "amount": 149.90,
    "currency": "BRL",
    "customerEmail": "aluno@lab-mtls.local"
  }')

echo "${CREATE_RESPONSE}" | python3 -m json.tool
PAYMENT_ID=$(echo "${CREATE_RESPONSE}" | python3 -c "import sys,json; print(json.load(sys.stdin)['paymentId'])")

echo ""
echo "==> [3] Aguardando confirmação assíncrona do webhook (≈3s)..."
sleep 3

echo ""
echo "==> [4] Consultando pagamento ${PAYMENT_ID}"
"${CURL_MTLS[@]}" "${MERCHANT}/api/payments/${PAYMENT_ID}" | python3 -m json.tool

echo ""
echo "==> [5] Listando pagamentos no gateway"
"${CURL_MTLS[@]}" "https://localhost:8444/api/payments" | python3 -m json.tool

echo ""
echo "============================================================================="
echo " Fluxo concluído. Se o status do pagamento for CONFIRMED, o mTLS ida e volta"
echo " (A→B cadastrar + B→A webhook) funcionou corretamente."
echo "============================================================================="
