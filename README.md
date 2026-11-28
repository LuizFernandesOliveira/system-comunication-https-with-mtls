# Laboratório: Comunicação HTTPS com mTLS entre Sistemas

Laboratório hands-on para entender **HTTPS** e **mTLS (Mutual TLS)** na prática, com dois microsserviços Java/Spring Boot simulando uma **loja (merchant)** e um **gateway de pagamento**, rodando 100% via Docker no localhost.

---

## O que este lab demonstra

```
┌─────────────┐   HTTPS+mTLS    ┌──────────────────┐   HTTPS+mTLS    ┌──────────────────┐
│  lab-client │ ──────────────► │  merchant-api    │ ──────────────► │ payment-gateway  │
│  (curl)     │   cadastrar     │  (Sistema A)     │  register +     │  (Sistema B)     │
│             │   pagamento     │  :8443           │  webhook URL    │  :8444           │
└─────────────┘                 └─────────▲────────┘                 └────────┬─────────┘
                                          │                                   │
                                          │         confirma pagamento        │
                                          └───────────────────────────────────┘
                                               HTTPS+mTLS (webhook)
```

1. Você chama o **merchant-api** pedindo para cadastrar um pagamento.
2. O merchant chama o **payment-gateway** via **mTLS** (`POST /api/payments/register`) e registra um webhook.
3. O gateway “processa” o pagamento (delay simulado) e chama o webhook do merchant via **mTLS**.
4. O merchant atualiza o status para `CONFIRMED`.

Nas duas direções (A→B e B→A) **ambos os lados apresentam certificado**: isso é mTLS.

---

## HTTPS vs mTLS (visão rápida)

| | HTTPS “normal” | mTLS |
|---|---|---|
| Quem prova identidade? | Só o **servidor** | **Servidor e cliente** |
| O que o cliente verifica? | Certificado do servidor (CA pública ou interna) | Idem |
| O que o servidor verifica? | Nada (ou só login/token depois) | Certificado do cliente no handshake TLS |
| Uso típico | Browser → site | Sistema ↔ sistema, APIs B2B, bancos, gateways |

No TLS “comum”, o servidor mostra o certificado e o cliente confia (via CA).  
No **mTLS**, o servidor também exige: *“mostre o seu certificado; eu só falo com quem eu confio”*.

---

## Certificados neste laboratório

### Como gerar

Requisitos: `openssl` e `keytool` (JDK).

Se você já tem JDK local:

```bash
./scripts/generate-certs.sh
```

Se não tiver JDK no host (comum em WSL mínimo), gere via Docker:

```bash
docker run --rm -v "$PWD:/work" -w /work eclipse-temurin:21-jdk \
  bash -c 'apt-get update -qq && apt-get install -y -qq openssl >/dev/null && ./scripts/generate-certs.sh'
```

### Estrutura gerada

```
certs/
├── ca/
│   ├── ca.crt                  # CA raiz do laboratório (pública)
│   └── ca.key                  # Chave privada da CA (NUNCA compartilhar em produção)
├── merchant-api/               # Sistema A
│   ├── merchant-api.key        # Chave PRIVADA do A
│   ├── merchant-api.crt        # Certificado (chave PÚBLICA + identidade)
│   ├── merchant-api-public.crt # Cópia explícita da pública (para “cadastrar no B”)
│   ├── keystore.p12            # O que o Spring usa como identidade do A
│   └── truststore.p12          # Em quem o A confia (pública do B + lab-client + CA)
├── payment-gateway/            # Sistema B
│   ├── payment-gateway.key
│   ├── payment-gateway.crt
│   ├── payment-gateway-public.crt
│   ├── keystore.p12
│   └── truststore.p12          # Em quem o B confia (pública do A + lab-client + CA)
└── lab-client/                 # Cliente de teste (curl)
    ├── client.crt / client.key
    └── keystore.p12 / truststore.p12
```

Senha dos stores do lab: `changeit` (apenas didático).

### O que é cada peça

- **CA (Certificate Authority)**  
  Entidade que “assina” os certificados. Aqui é uma CA local criada por nós. Em produção seria uma PKI interna ou uma autoridade reconhecida.

- **Chave privada (`.key` / dentro do `keystore.p12`)**  
  Segredo do sistema. Serve para provar a identidade durante o handshake. **Nunca sai do serviço.**

- **Certificado / chave pública (`.crt` / `*-public.crt`)**  
  Documento que diz “eu sou X” e contém a chave pública. É isso que o **outro sistema cadastra no truststore**.

- **Keystore**  
  “Quem eu sou” → privada + certificado próprio.

- **Truststore**  
  “Em quem eu confio” → certificados públicos dos peers (e/ou da CA).

No script deste lab, o truststore do A importa explicitamente a **pública do B**, e o do B importa a **pública do A** — exatamente o “cadastro cruzado” de chaves públicas.

### Subject Alternative Names (SAN)

Os certificados incluem `DNS:merchant-api`, `DNS:payment-gateway`, `DNS:localhost` e `IP:127.0.0.1`.  
Isso permite validar o hostname tanto **dentro do Docker** (`https://payment-gateway:8444`) quanto **no localhost** (`https://localhost:8443`).

---

## Como o mTLS acontece no handshake (passo a passo)

1. Cliente abre conexão TLS com o servidor.
2. Servidor apresenta o próprio certificado (do keystore).
3. Cliente valida esse certificado contra o truststore (CA / pública do servidor).
4. **Com `client-auth: need`**, o servidor pede o certificado do cliente.
5. Cliente apresenta o certificado do seu keystore.
6. Servidor valida esse certificado no truststore.
7. Só então o canal criptografado é estabelecido e o HTTP (JSON) flui por cima.

Se qualquer lado não confiar no certificado do outro → a conexão **cai no TLS**, antes mesmo de chegar no controller Spring.

---

## Como está configurado no Spring Boot 4

Usamos **SSL Bundles** (forma moderna no Boot 4) + **RestClient** (RestTemplate foi depreciado no 4.2):

```yaml
spring:
  ssl:
    bundle:
      jks:
        server:
          keystore:
            location: file:/certs/<servico>/keystore.p12   # identidade
          truststore:
            location: file:/certs/<servico>/truststore.p12 # confiança

server:
  ssl:
    bundle: server
    client-auth: need   # mTLS obrigatório na porta HTTPS
```

O `RestClient` de saída aplica o mesmo bundle (`ssl.fromBundle("server")`):

- Quando o merchant chama o gateway, ele **se identifica** como merchant.
- Quando o gateway chama o webhook, ele **se identifica** como gateway.

---

## Subindo o laboratório

```bash
# 1) Certificados
./scripts/generate-certs.sh

# 2) Build + run
docker compose up --build
```

Portas no host:

| Serviço | HTTP lab (Swagger) | HTTPS mTLS |
|---|---|---|
| merchant-api | `http://localhost:8080` | `https://localhost:8443` |
| payment-gateway | `http://localhost:8081` | `https://localhost:8444` |

A porta HTTP existe **só para o laboratório**: o browser abre o Swagger e executa requests sem precisar de certificado cliente.  
A comunicação **entre** merchant e gateway continua 100% em **HTTPS + mTLS** nas portas 8443/8444.

---

## Testando o fluxo (Swagger / OpenAPI)

Cada sistema sobe sua própria instância de **Swagger UI** (OpenAPI 3 via springdoc):

| Sistema | Swagger UI | OpenAPI JSON |
|---|---|---|
| merchant-api (A) | http://localhost:8080/swagger-ui.html | http://localhost:8080/v3/api-docs |
| payment-gateway (B) | http://localhost:8081/swagger-ui.html | http://localhost:8081/v3/api-docs |

### Fluxo E2E pelo browser

1. Abra http://localhost:8080/swagger-ui.html
2. Em **Pagamentos** → `POST /api/payments` → **Try it out**
3. Envie um body, por exemplo:

```json
{
  "orderId": "order-1001",
  "amount": 149.90,
  "currency": "BRL",
  "customerEmail": "aluno@lab-mtls.local"
}
```

4. Aguarde ~3 segundos
5. Chame `GET /api/payments` (ou `GET /api/payments/{paymentId}`) — status deve ser `CONFIRMED`
6. Opcional: abra http://localhost:8081/swagger-ui.html e liste os pagamentos no gateway

Enquanto isso, nos logs do Docker você vê as chamadas mTLS A→B e B→A.

### Postman

Importe os arquivos da pasta `postman/`:

- `Lab-mTLS.postman_collection.json`
- `Lab-mTLS.postman_environment.json`

Instruções de certificado (mTLS) em `postman/README.md`.

### Script / curl (mTLS puro, opcional)

```bash
./scripts/test-flow.sh
```

Sem certificado na porta HTTPS, a conexão falha (`certificate required`) — isso é o mTLS recusando quem não se identifica.

---

## Experimentos sugeridos (aprendizado)

1. **Remover a pública do B do truststore do A** e reiniciar → a chamada A→B deve falhar.
2. **Trocar `client-auth: need` por `none`** → volta a ser HTTPS “só servidor”.
3. **Usar certificado errado no curl** (ex.: tentar com a key do gateway no merchant) → observar rejeição.
4. Ler os logs Docker: ambos os serviços imprimem o `subject` do certificado do cliente a cada chamada.

```bash
docker compose logs -f merchant-api payment-gateway
```

---

## Stack

- Java 21 + Spring Boot 4.2
- RestClient + SSL Bundles (mTLS)
- OpenAPI 3 + Swagger UI (springdoc 3.2)
- OpenSSL + keytool para PKI local
- Docker Compose
- Cenário de domínio: loja ↔ gateway de pagamento

---

## Aviso

Certificados, senhas (`changeit`) e CA local são **apenas para laboratório**. Em produção: rotação de chaves, senhas seguras, HSM/secret manager, certificados de curta duração e CA corporativa/gerenciada.
