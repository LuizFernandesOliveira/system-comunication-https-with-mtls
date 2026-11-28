#!/usr/bin/env bash
# Gera os certificados do lab usando uma imagem JDK (útil quando não há keytool no host).
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"

docker run --rm \
  -v "${ROOT_DIR}:/work" \
  -w /work \
  eclipse-temurin:21-jdk \
  bash -c 'apt-get update -qq && apt-get install -y -qq openssl >/dev/null && ./scripts/generate-certs.sh'
