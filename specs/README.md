# Especificações (SDD — opção 3, Markdown manual)

Cada funcionalidade tem um `spec.md` escrito **antes** do código, na linguagem ubíqua da
Parte 2. Os critérios viram cenários Gherkin em `src/test/resources/features/` e as regras
viram testes unitários do domínio. Cada item de "Tarefas" corresponde a um commit.

| Contexto | Spec | Feature / testes |
| --- | --- | --- |
| Alocação | [alocar-oferta-compativel](alocacao/alocar-oferta-compativel/spec.md) | `alocacao.feature`, `AlocacaoTest`, `QuantidadeTest`, `DistanciaTest`, `PontuacaoTest` |
| Requisições | [acompanhar-requisicao](requisicoes/acompanhar-requisicao/spec.md) | `requisicao-atendida.feature`, `RequisicaoTest` |
| Expedição | [preparar-e-coletar-transferencia](expedicao/preparar-e-coletar-transferencia/spec.md) | `PlanoTransferenciaTest`, `JanelaColetaTest` |
| Estoque | [reservar-insumo](estoque/reservar-insumo/spec.md) | `PosicaoEstoqueTest`, `SaldoTest` |

Revisão: cada spec foi lida por um integrante diferente de quem implementou (registrar o
nome no PR correspondente).
