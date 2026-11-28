# Postman — Lab mTLS

## Importar

1. Abra o Postman
2. **Import** → selecione os dois arquivos:
   - `Lab-mTLS.postman_collection.json`
   - `Lab-mTLS.postman_environment.json`
3. No canto superior direito, selecione o environment **Lab mTLS - local**
4. Suba o lab: `docker compose up --build`

## Teste rápido (sem certificado)

Pasta **01 - E2E (HTTP lab)**:

1. Rode **1. Criar pagamento**
2. Espere ~3 segundos
3. Rode **2. Consultar pagamento** → status `CONFIRMED`

O `paymentId` é salvo automaticamente no environment.

## Configurar certificado (pasta 04 — HTTPS mTLS)

O Postman **não importa** o certificado junto com a collection (por segurança). Cadastre uma vez:

1. **Settings** (engrenagem) → **Certificates** → **Client Certificates** → **Add Certificate**
2. Cadastre **duas** entradas (mesmo cert):

| Campo | Valor |
|---|---|
| Host | `localhost` |
| Port | `8443` |
| CRT file | `certs/lab-client/client.crt` (caminho absoluto no seu PC) |
| KEY file | `certs/lab-client/client.key` |

| Campo | Valor |
|---|---|
| Host | `localhost` |
| Port | `8444` |
| CRT file | mesmo `client.crt` |
| KEY file | mesmo `client.key` |

3. Em **Settings → General**, desative **SSL certificate verification**  
   (a CA do lab é local; senão o Postman reclama do certificado do servidor)

4. Rode qualquer request da pasta **04 - HTTPS mTLS**

### Caminhos no Windows (WSL)

Se o Postman roda no Windows e o projeto está no WSL, use o caminho UNC/Windows, por exemplo:

`\\wsl$\Ubuntu\home\lfooficial\projects\system-comunication-https-with-mtls\certs\lab-client\client.crt`

(ajuste o nome da distro WSL se for diferente)

## Swagger (alternativa no browser)

- Merchant: http://localhost:8080/swagger-ui.html
- Gateway: http://localhost:8081/swagger-ui.html
