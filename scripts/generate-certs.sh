#!/usr/bin/env bash
# =============================================================================
# Laboratório mTLS — Geração de certificados
# =============================================================================
# Cria:
#   1. CA (Certificate Authority) local — "assinadora" dos certificados
#   2. Certificado do merchant-api  (Sistema A) — chave privada + pública
#   3. Certificado do payment-gateway (Sistema B) — chave privada + pública
#   4. Certificado do lab-client — para testar via curl no localhost
#
# Ideia-chave do mTLS:
#   - Cada sistema GUARDA sua chave privada (nunca compartilha)
#   - Cada sistema COMPARTILHA sua chave pública (certificado .crt)
#   - O truststore de A contém a pública de B (e vice-versa)
# =============================================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
CERTS_DIR="${ROOT_DIR}/certs"
PASSWORD="changeit"
DAYS=3650
VALIDITY_DAYS="${DAYS}"

rm -rf "${CERTS_DIR}"
mkdir -p \
  "${CERTS_DIR}/ca" \
  "${CERTS_DIR}/merchant-api" \
  "${CERTS_DIR}/payment-gateway" \
  "${CERTS_DIR}/lab-client"

echo "==> [1/5] Gerando CA (Certificate Authority) local..."
openssl genrsa -out "${CERTS_DIR}/ca/ca.key" 4096
openssl req -x509 -new -nodes \
  -key "${CERTS_DIR}/ca/ca.key" \
  -sha256 \
  -days "${VALIDITY_DAYS}" \
  -out "${CERTS_DIR}/ca/ca.crt" \
  -subj "/C=BR/ST=SP/L=SaoPaulo/O=LabMTLS/OU=CA/CN=Lab-MTLS-Root-CA"

# ---------------------------------------------------------------------------
# Função auxiliar: gera chave + CSR + certificado assinado pela CA + PKCS12
# ---------------------------------------------------------------------------
generate_service_cert() {
  local NAME="$1"
  local CN="$2"
  local SAN="$3"   # Subject Alternative Names (DNS/IP)
  local DIR="${CERTS_DIR}/${NAME}"

  echo "==> Gerando certificado para ${NAME} (CN=${CN})..."

  openssl genrsa -out "${DIR}/${NAME}.key" 2048

  # Extensões: autenticação de servidor E de cliente (necessário para mTLS)
  cat > "${DIR}/${NAME}.ext" <<EOF
authorityKeyIdentifier=keyid,issuer
basicConstraints=CA:FALSE
keyUsage = digitalSignature, keyEncipherment
extendedKeyUsage = serverAuth, clientAuth
subjectAltName = ${SAN}
EOF

  openssl req -new \
    -key "${DIR}/${NAME}.key" \
    -out "${DIR}/${NAME}.csr" \
    -subj "/C=BR/ST=SP/L=SaoPaulo/O=LabMTLS/OU=${NAME}/CN=${CN}"

  openssl x509 -req \
    -in "${DIR}/${NAME}.csr" \
    -CA "${CERTS_DIR}/ca/ca.crt" \
    -CAkey "${CERTS_DIR}/ca/ca.key" \
    -CAcreateserial \
    -out "${DIR}/${NAME}.crt" \
    -days "${VALIDITY_DAYS}" \
    -sha256 \
    -extfile "${DIR}/${NAME}.ext"

  # Cópia explícita da "chave pública" (certificado) — o que o outro sistema confia
  cp "${DIR}/${NAME}.crt" "${DIR}/${NAME}-public.crt"

  # Keystore PKCS12: chave privada + certificado do próprio serviço
  openssl pkcs12 -export \
    -inkey "${DIR}/${NAME}.key" \
    -in "${DIR}/${NAME}.crt" \
    -certfile "${CERTS_DIR}/ca/ca.crt" \
    -out "${DIR}/keystore.p12" \
    -name "${NAME}" \
    -password "pass:${PASSWORD}"

  # Limpa CSR e arquivo de extensão (não são necessários em runtime)
  rm -f "${DIR}/${NAME}.csr" "${DIR}/${NAME}.ext"
}

echo "==> [2/5] Certificado do merchant-api (Sistema A)..."
# SANs: hostname Docker + localhost para testes locais
generate_service_cert \
  "merchant-api" \
  "merchant-api" \
  "DNS:merchant-api,DNS:localhost,IP:127.0.0.1"

echo "==> [3/5] Certificado do payment-gateway (Sistema B)..."
generate_service_cert \
  "payment-gateway" \
  "payment-gateway" \
  "DNS:payment-gateway,DNS:localhost,IP:127.0.0.1"

echo "==> [4/5] Certificado do lab-client (para curl)..."
generate_service_cert \
  "lab-client" \
  "lab-client" \
  "DNS:lab-client,DNS:localhost,IP:127.0.0.1"

# Também exporta PEM separados (facilita curl --cert / --key)
cp "${CERTS_DIR}/lab-client/lab-client.crt" "${CERTS_DIR}/lab-client/client.crt"
cp "${CERTS_DIR}/lab-client/lab-client.key" "${CERTS_DIR}/lab-client/client.key"

echo "==> [5/5] Montando truststores (cada um confia na pública do outro)..."

# --- merchant-api confia em: payment-gateway + lab-client + CA ---
keytool -importcert -noprompt \
  -alias payment-gateway \
  -file "${CERTS_DIR}/payment-gateway/payment-gateway-public.crt" \
  -keystore "${CERTS_DIR}/merchant-api/truststore.p12" \
  -storetype PKCS12 \
  -storepass "${PASSWORD}"

keytool -importcert -noprompt \
  -alias lab-client \
  -file "${CERTS_DIR}/lab-client/lab-client-public.crt" \
  -keystore "${CERTS_DIR}/merchant-api/truststore.p12" \
  -storetype PKCS12 \
  -storepass "${PASSWORD}"

keytool -importcert -noprompt \
  -alias lab-ca \
  -file "${CERTS_DIR}/ca/ca.crt" \
  -keystore "${CERTS_DIR}/merchant-api/truststore.p12" \
  -storetype PKCS12 \
  -storepass "${PASSWORD}"

# --- payment-gateway confia em: merchant-api + lab-client + CA ---
keytool -importcert -noprompt \
  -alias merchant-api \
  -file "${CERTS_DIR}/merchant-api/merchant-api-public.crt" \
  -keystore "${CERTS_DIR}/payment-gateway/truststore.p12" \
  -storetype PKCS12 \
  -storepass "${PASSWORD}"

keytool -importcert -noprompt \
  -alias lab-client \
  -file "${CERTS_DIR}/lab-client/lab-client-public.crt" \
  -keystore "${CERTS_DIR}/payment-gateway/truststore.p12" \
  -storetype PKCS12 \
  -storepass "${PASSWORD}"

keytool -importcert -noprompt \
  -alias lab-ca \
  -file "${CERTS_DIR}/ca/ca.crt" \
  -keystore "${CERTS_DIR}/payment-gateway/truststore.p12" \
  -storetype PKCS12 \
  -storepass "${PASSWORD}"

# Copia truststore também para o lab-client (caso queira usar Java client depois)
keytool -importcert -noprompt \
  -alias lab-ca \
  -file "${CERTS_DIR}/ca/ca.crt" \
  -keystore "${CERTS_DIR}/lab-client/truststore.p12" \
  -storetype PKCS12 \
  -storepass "${PASSWORD}"

# Permissões legíveis para testes locais (lab only — não use em produção)
chmod -R a+rX "${CERTS_DIR}"

echo ""
echo "============================================================================="
echo " Certificados gerados com sucesso em: ${CERTS_DIR}"
echo " Senha dos keystores/truststores: ${PASSWORD}"
echo ""
echo " Estrutura:"
echo "   certs/ca/                         → CA raiz do laboratório"
echo "   certs/merchant-api/               → keystore + truststore do Sistema A"
echo "   certs/payment-gateway/            → keystore + truststore do Sistema B"
echo "   certs/lab-client/                 → certificado para testes com curl"
echo ""
echo " mTLS em resumo:"
echo "   - merchant-api/keystore.p12       → identidade do A (privada + pública)"
echo "   - merchant-api/truststore.p12     → confia na pública do B (+ client + CA)"
echo "   - payment-gateway/keystore.p12    → identidade do B (privada + pública)"
echo "   - payment-gateway/truststore.p12  → confia na pública do A (+ client + CA)"
echo "============================================================================="
