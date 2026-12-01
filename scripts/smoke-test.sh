#!/usr/bin/env bash
# Teste de fumaca pos-deploy (Parte 3).
# Uso: bash scripts/smoke-test.sh <URL_BASE> [SHA_ESPERADO]
#  1. espera a versao nova entrar no ar (/api/versao devolve o commit, via RENDER_GIT_COMMIT);
#  2. confere health, estoque e um fluxo ponta a ponta pelo agregado Alocacao:
#     requisicao -> alocacao -> confirmacao -> evento -> requisicao ATENDIDA.
# Usa apenas dados sinteticos (H-09 pedindo 1 unidade de I-01).
set -euo pipefail

BASE_URL="${1:?informe a URL base, ex.: https://rota-vital-api-jwop.onrender.com}"
ESPERADO="${2:-}"
LIMITE="${SMOKE_TIMEOUT:-900}"
fim=$((SECONDS + LIMITE))

echo "==> Aguardando a versao ${ESPERADO:-qualquer} em $BASE_URL"
while true; do
  commit=$(curl -fsS --max-time 60 "$BASE_URL/api/versao" 2>/dev/null | jq -r '.commit // empty' || true)
  if [ -n "$commit" ]; then
    if [ -z "$ESPERADO" ] || [ "$commit" = "$ESPERADO" ]; then
      echo "    no ar: $commit"; break
    fi
    if [ "$commit" = "desconhecido" ]; then
      echo "    AVISO: o provedor nao informou o commit; seguindo com as verificacoes funcionais"; break
    fi
  fi
  if [ "$SECONDS" -ge "$fim" ]; then
    echo "FALHA: em ${LIMITE}s a versao no ar continuou '${commit:-indisponivel}' (esperado $ESPERADO)"; exit 1
  fi
  echo "    ainda '${commit:-indisponivel}'; nova tentativa em 20s"; sleep 20
done

falhar() { echo "FALHA: $*"; exit 1; }

echo "==> Health"
[ "$(curl -fsS "$BASE_URL/actuator/health" | jq -r .status)" = "UP" ] || falhar "health diferente de UP"

echo "==> Estoque de I-01"
curl -fsS "$BASE_URL/api/estoque/I-01" | jq -e 'map(.hospitalId) | index("H-03") != null' > /dev/null \
  || falhar "estoque sem H-03"

echo "==> Fluxo ponta a ponta"
req=$(curl -fsS -X POST "$BASE_URL/api/requisicoes" -H 'Content-Type: application/json' \
  -d '{"hospitalSolicitante":"H-09","insumoId":"I-01","quantidade":1,"prioridade":"URGENTE"}')
id=$(echo "$req" | jq -r .id)
[ "$(echo "$req" | jq -r .situacao)" = "REGISTRADA" ] || falhar "requisicao nao ficou REGISTRADA: $req"

curl -fsS -X POST "$BASE_URL/api/alocacoes" -H 'Content-Type: application/json' -d "{\"requisicaoId\":\"$id\"}" > /dev/null
aloc=$(curl -fsS -X POST "$BASE_URL/api/alocacoes/$id/confirmar")
[ "$(echo "$aloc" | jq -r .estado)" = "CONFIRMADA" ] || falhar "alocacao nao confirmou: $aloc"

sit=$(curl -fsS "$BASE_URL/api/requisicoes/$id" | jq -r .situacao)
[ "$sit" = "ATENDIDA" ] || falhar "requisicao $id ficou $sit (evento AlocacaoConfirmada nao chegou?)"

fornecedor=$(echo "$aloc" | jq -r .fornecedor)

# Os dados agora ficam no PostgreSQL: devolve a unidade consumida para o teste nao esgotar o estoque.
curl -fsS -X POST "$BASE_URL/api/estoque/I-01/$fornecedor/entradas" -H 'Content-Type: application/json' \
  -d '{"quantidade":1}' > /dev/null || falhar "nao foi possivel repor 1 unidade em $fornecedor"

echo "OK: $id atendida por $fornecedor (unidade reposta); versao ${commit}"
