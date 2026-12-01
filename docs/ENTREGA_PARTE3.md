# Entrega final (Parte 3) — checklist, publicação e roteiro do screencast

## Rubrica → evidência

| Item | Onde está a evidência |
| --- | --- |
| **A. Contextos e camadas (0,7)** | `src/main/java/br/com/rotavital/<contexto>/{apresentacao,negocio/aplicacao,negocio/dominio,dados}`; [pacotes.txt](arquitetura/pacotes.txt); `ArquiteturaEmCamadasTest` (8 regras: 3 camadas por contexto, domínio sem Spring/JDBC, sem acesso a repositório ou tabela de outro contexto, só interface pública ou evento). Persistência: uma tabela por contexto no PostgreSQL. |
| **B. Modelo de domínio (0,7)** | Agregados `Alocacao`, `Requisicao`, `PosicaoEstoque`, `PlanoTransferencia`; VOs `Quantidade`, `Distancia`, `Pontuacao`, `Saldo`, `JanelaColeta`, `RequisicaoId`, `TamanhoDaBase`…; [refatoracao-parte3.md](arquitetura/refatoracao-parte3.md). |
| **C. BDD e TDD na esteira (0,8)** | `src/test/resources/features/*.feature` (8 cenários, `ExecutarAceiteTest`); testes unitários sem Spring/banco; [tdd-parte3-red.log](evidencias/tdd-parte3-red.log) → [tdd-parte3-green.log](evidencias/tdd-parte3-green.log); `ci.yml` roda tudo + JaCoCo a cada push e só então imagem/deploy. |
| **D. Deploy atualizado (0,4)** | Job **Teste de fumaça** (`scripts/smoke-test.sh`): espera `/api/versao` devolver o SHA do push e executa requisição → alocação → confirmação → requisição ATENDIDA em produção. |
| **E. README e apresentação (0,4)** | README, seções **Arquitetura** e **Uso de IA**; screencast abaixo. |
| Opcional: evento | `AlocacaoConfirmada` etc. → `PublicadorDeEventosSpring` → `OuvinteDeEventosDeAlocacao` (`@EventListener`). [ADR 0003](arquitetura/adr/0003-eventos-de-dominio.md). |
| Opcional: SDD | [specs/](../specs/README.md) (opção 3, Markdown manual). |

## Como publicar (deixa o ciclo vermelho → verde visível no histórico)

Pré-requisito: git instalado e acesso de escrita ao repositório do grupo.

```powershell
git clone https://github.com/joaosanli/rota-vital-threads.git
cd rota-vital-threads
git switch -c parte3-ddd
```

Copiar por cima o conteúdo desta pasta (sem `target/`) e apagar no clone as pastas antigas
`src/main/java/br/com/rotavital/{cruzamento,dominio,servico,web}` e
`src/test/java/br/com/rotavital/{cruzamento,servico,web}`, que viraram o contexto `simulacao`.

1. **Spec primeiro (SDD):**
   `git add specs; git commit -m "docs(sdd): especificacoes da Parte 3"`
2. **Vermelho:** em `alocacao/negocio/dominio/Oferta.java`, troque temporariamente o retorno de `podeAtender` por
   `return pedido.quantidade().cabeEm(quantidade);` e faça
   `git add -A; git commit -m "test(alocacao): solicitante nao pode ser fornecedor (vermelho)"; git push -u origin parte3-ddd`.
   A esteira fica vermelha e **Imagem/Deploy não rodam** (print da run para o screencast).
3. **Verde:** volte o retorno para `return pedido.quantidade().cabeEm(quantidade) && !pedido.feitoPor(hospitalId);`,
   `git commit -am "feat(alocacao): exclui o hospital solicitante do ranking (verde)"; git push`.
4. Abrir o PR `parte3-ddd → main`, esperar Testes + Imagem verdes, outro integrante revisa e faz o merge.
5. Na `main`: Testes → Imagem → Solicitar deploy → **Teste de fumaça** (verde = versão nova no ar).
   Se a URL mudar, criar a variável `PRODUCTION_URL` no ambiente `production` do GitHub.

## Comandos para a demonstração

```powershell
.\mvnw.cmd test                                   # unitarios + Cucumber + arquitetura
.\mvnw.cmd verify                                 # + relatorio e trava de cobertura (target/site/jacoco/index.html)
.\mvnw.cmd test "-Dtest=ExecutarAceiteTest"       # so os cenarios Gherkin (target/cucumber/cucumber.html)
```

Fluxo ponta a ponta na API publicada (PowerShell):

```powershell
$api = "https://rota-vital-api-udun.onrender.com"
$r = Invoke-RestMethod -Method Post "$api/api/requisicoes" -ContentType "application/json" -Body '{"hospitalSolicitante":"H-09","insumoId":"I-01","quantidade":10,"prioridade":"URGENTE"}'
Invoke-RestMethod -Method Post "$api/api/alocacoes" -ContentType "application/json" -Body (@{requisicaoId=$r.id} | ConvertTo-Json)
Invoke-RestMethod -Method Post "$api/api/alocacoes/$($r.id)/confirmar"
Invoke-RestMethod "$api/api/requisicoes/$($r.id)"      # situacao = ATENDIDA, fornecedor = H-03
```

## Roteiro do screencast (até 10 min)

| Tempo | Quem (sugestão) | O que mostrar |
| --- | --- | --- |
| 0:00–2:00 | Integrante 1 | Árvore de pacotes no IDE: 6 contextos × 3 camadas; abrir `Alocacao` (raiz, invariantes, `retirarEventos`), `Tentativa` com métodos package-private, VOs `Quantidade`/`Pontuacao`; `ArquiteturaEmCamadasTest`. |
| 2:00–4:00 | Integrante 2 | `.\mvnw.cmd verify`: testes unitários, 8 cenários Cucumber (`alocacao.feature`, `requisicao-atendida.feature`), "All coverage checks have been met"; abrir o relatório JaCoCo. Mostrar `tdd-parte3-red.log` → `green.log` ou os dois commits/runs. |
| 4:00–7:00 | Integrante 3 | Fluxo ponta a ponta na URL pública (comandos acima): requisição REGISTRADA → alocação RESERVA_PENDENTE (requisição EM_ALOCACAO pelo evento) → confirmar → CONFIRMADA por H-03 → requisição ATENDIDA. Explicar `OuvinteDeEventosDeAlocacao`. |
| 7:00–10:00 | Integrante 4 | Actions: run vermelha (deploy bloqueado) e run verde na `main` com Testes → Imagem → Deploy → Teste de fumaça; `GET /api/versao` com o SHA; uma spec em `specs/` e como virou `.feature` e testes. |
