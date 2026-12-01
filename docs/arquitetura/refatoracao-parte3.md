# Refatoração da Parte 3 — o que mudou e por quê

Resposta aos cinco pontos do comunicado do professor.

## 1. DDD levado a sério: modelo rico, sem entidades anêmicas

| Antes (Parte 2) | Depois (Parte 3) |
| --- | --- |
| `Requisicao` era um `record` com getters e validação mínima; sem ciclo de vida. | `Requisicao` é raiz de agregado com situação (`REGISTRADA → EM_ALOCACAO → ATENDIDA / SEM_FORNECEDOR`, ou `CANCELADA`), comandos `encaminharParaAlocacao`, `registrarAtendimento`, `registrarFaltaDeFornecedor`, `cancelar`, prazo por `Prioridade` e regra "o solicitante não é o próprio fornecedor". |
| `PlanoTransferencia` só tinha `cancelar()` e getters. | Fábrica `preparar`, `registrarColeta` (só dentro da janela), cancelado não é coletado, coletado não é cancelado. A regra da janela (1 h de antecedência, 2 h de duração, máx. 12 h) saiu do caso de uso e foi para `JanelaColeta`. |
| `Alocacao` recebia `String`/`int` soltos; `Oferta` com `int distanciaKm`. | Objetos de valor `Quantidade`, `Distancia`, `Pontuacao`, `PedidoParaAlocar`, `SolicitacaoReserva` validados no construtor; `Oferta.podeAtender(pedido)`; nova invariante do solicitante; eventos de domínio registrados pela raiz. |
| `PosicaoEstoque` com `int saldo`. | `Saldo` (VO, nunca negativo, `menos`/`mais`/`cobre`), `registrarEntrada`, `reservado()`. |
| Código da Parte 1 com validação no controller (`validarTamanho`, `THREADS_PERMITIDAS`). | `TamanhoDaBase`, `NumeroDeThreads`, `ModoProcessamento` (VOs/enum do domínio). |

Garantia automática: `ArquiteturaEmCamadasTest.dominioNaoTemSettersPublicos` reprova setter público em qualquer classe de domínio.

## 2. Estrutura em camadas e Clean Architecture

- Seis contextos (`alocacao`, `requisicoes`, `estoque`, `expedicao`, `identidade`, `simulacao`), cada um com `apresentacao`, `negocio/aplicacao`, `negocio/dominio`, `dados`.
- Os pacotes soltos da Parte 1 (`cruzamento`, `dominio`, `servico`, `web`) foram absorvidos pelo contexto `simulacao`; o `CruzamentoService` com `@Service` virou o caso de uso `ExecutarCruzamento`, sem Spring.
- Regra de dependência: domínio ← aplicação ← (apresentação, dados); a composição fica em `configuracao.ContextosConfig`. Portas (interfaces) na aplicação/domínio; adaptadores na camada de dados.
- Comunicação entre contextos só por interface pública (`ConsultarRequisicao`, `ReservarInsumo`…) via camadas anticorrupção, ou por evento (`EventoDeAlocacao`). Cada contexto grava só as próprias tabelas no PostgreSQL (prefixo = nome do contexto; teste `jdbcSoNaCamadaDeDadosECadaContextoSoTocaAsPropriasTabelas`).
- Tudo isso é verificado por `ArquiteturaEmCamadasTest` (8 regras) a cada push.

## 3. Planejamento da refatoração (o que mudou efetivamente)

| # | Mudança | Entregue em 01/12 |
| --- | --- | --- |
| 1 | Objetos de valor e invariante do solicitante na Alocação (TDD) | sim |
| 2 | Requisição rica + eventos `AlocacaoIniciada/Confirmada/SemCandidato` + ouvinte | sim |
| 3 | Expedição: coleta dentro da janela; Estoque: `Saldo` | sim |
| 4 | Parte 1 movida para o contexto `simulacao` em camadas | sim |
| 5 | JaCoCo com limite mínimo; Cucumber com 2 features / 8 cenários | sim |
| 6 | Teste de fumaça pós-deploy validando o commit no ar e o fluxo ponta a ponta | sim |
| 7 | Persistir Alocação, Requisição, Estoque e Expedição no PostgreSQL (memento JSON por agregado + versão otimista; reserva atômica entre instâncias) | sim |
| — | Outbox + fila (RabbitMQ) no lugar do `ApplicationEventPublisher` | próximo passo (ADR 0002/0003) |
| — | Autenticação OIDC real no contexto Identidade | próximo passo |

## 4. TDD: cobertura atual e planejada

Medida pelo JaCoCo em `./mvnw verify` (somente testes unitários + Cucumber, sem banco):

| Contexto | Domínio (linhas / desvios) | Aplicação (linhas) |
| --- | --- | --- |
| alocacao | 99% / 83% | 98% |
| requisicoes | 99% / 84% | 100% |
| estoque | 100% / 88% | 100% |
| expedicao | 94% / 86% | 100% |
| identidade | 100% / — | 100% |
| simulacao | 96% / 96% | 100% |
| **Domínio DDD (5 contextos)** | **99% / 84%** | |
| Projeto inteiro (unitários; os repositórios JDBC são cobertos pelos ITs) | 77% / 84% | |

Os controllers e o JDBC são exercitados pelos testes de integração (`AlocacaoApiIT`, `PersistenciaPostgresIT`, `SimulacaoApiIT`) com PostgreSQL na esteira.

**Meta e trava:** o `jacoco:check` reprova o build se o domínio de qualquer contexto DDD cair abaixo de **90% de linhas** ou **80% de desvios** — teste vermelho ou cobertura baixa impedem imagem e deploy. Planejado: incluir os ITs na medição (`prepare-agent-integration`) e subir a meta de desvios para 85%.

Ciclo vermelho → verde → refatoração documentado: `docs/evidencias/tdd-parte3-red.log` (regra do solicitante ausente: 2 testes unitários e o cenário Gherkin falham) → `docs/evidencias/tdd-parte3-green.log` (121 testes verdes). Refatoração: a condição foi extraída para `Oferta.podeAtender` e `PedidoParaAlocar.feitoPor`, usados pela `PoliticaDeRanking`.

## 5. SDD

Opção 3 (Markdown manual): `specs/<contexto>/<funcionalidade>/spec.md` com Objetivo, Linguagem, Regras, Critérios, Eventos, Fora do escopo e Tarefas. Os critérios viraram os cenários de `alocacao.feature` e `requisicao-atendida.feature`; as regras viraram os testes unitários. Cada tarefa da spec corresponde a um commit (ver `docs/ENTREGA_PARTE3.md`).
