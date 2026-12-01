# Rota Vital — monólito modular com DDD, BDD, TDD e deploy automatizado

**Curso:** Análise e Desenvolvimento de Sistemas — CESAR School  
**Disciplina:** Infraestrutura de Software — Unidade 2 / 2026.2  
**Professor:** Raoni Monteiro de Oliveira  
**Integrantes:** João Lucas Santos Lira, Mariana Ferreira, Thaissa Fernandes e Priscila Maciel de Lima.

> **Status da entrega:** Unidade II, Parte 3 (entrega final, 01/12): o Rota Vital foi refatorado com DDD em código — seis contextos delimitados, três camadas em cada um, agregados ricos, objetos de valor, evento de domínio entre contextos, cenários Gherkin executando com Cucumber, testes unitários do domínio com trava de cobertura e teste de fumaça após o deploy. A esteira GitHub Actions testa, constrói a imagem, dispara o deploy no Render a cada push na `main` e confirma a versão nova no ar: https://rota-vital-api-jwop.onrender.com (plano gratuito: a primeira requisição pode demorar ~1 min por *cold start*). Checklist da rubrica e roteiro do screencast: [docs/ENTREGA_PARTE3.md](docs/ENTREGA_PARTE3.md).

## Arquitetura

Monólito modular organizado por **contexto delimitado** e, dentro de cada um, em **três camadas** (Clean Architecture: as dependências apontam para o domínio). Detalhes, diagramas e ADRs em [docs/arquitetura/](docs/arquitetura/README.md); o que mudou em relação à Parte 2 em [refatoracao-parte3.md](docs/arquitetura/refatoracao-parte3.md).

| Contexto | Tipo | Agregado (raiz) e objetos de valor | Pacote |
| --- | --- | --- | --- |
| Alocação | core | **`Alocacao`** (+ entidade `Tentativa`); VOs `Quantidade`, `Distancia`, `Pontuacao`, `Oferta`, `PedidoParaAlocar`, `SolicitacaoReserva`; serviço `PoliticaDeRanking`; eventos `AlocacaoIniciada/Confirmada/SemCandidato` | `alocacao.negocio.dominio` |
| Requisições | suporte | **`Requisicao`** (ciclo de vida); VOs `RequisicaoId`, `Quantidade`; `Prioridade` com prazo | `requisicoes.negocio.dominio` |
| Estoque | suporte | **`PosicaoEstoque`**; VO `Saldo` | `estoque.negocio.dominio` |
| Expedição | suporte | **`PlanoTransferencia`**; VO `JanelaColeta` | `expedicao.negocio.dominio` |
| Identidade e Acesso | genérico | `Papel`, `Permissao` | `identidade.negocio.dominio` |
| Simulação | Parte 1 | `MotorCruzamento`; VOs `TamanhoDaBase`, `NumeroDeThreads`, `ModoProcessamento` | `simulacao.negocio.dominio` |

**Camadas de cada contexto** (`br.com.rotavital.<contexto>`):

- `apresentacao` — controllers REST e ouvintes de eventos (adaptadores de entrada);
- `negocio.aplicacao` — casos de uso e portas (interfaces), **sem Spring**;
- `negocio.dominio` — agregados, entidades, objetos de valor, serviços e eventos de domínio, **sem Spring, sem JDBC, sem setters**;
- `dados` — repositórios e camadas anticorrupção (adaptadores de saída).

`configuracao.ContextosConfig` é a composição (único ponto que enxerga todos os contextos); `compartilhado` contém só o contrato de eventos.

**Comunicação entre contextos:** nenhum contexto acessa repositório ou tabela de outro. A Alocação lê a requisição por `RequisicoesAcl → ConsultarRequisicao` e reserva/prepara por `EstoqueAcl` e `ExpedicaoAcl`; o resultado volta às Requisições por **evento de domínio** (`ApplicationEventPublisher` → `@EventListener` em `OuvinteDeEventosDeAlocacao`). Cada contexto grava **só as próprias tabelas** no PostgreSQL (prefixo = contexto: `requisicoes_requisicao`, `alocacao_alocacao`, `estoque_posicao`, `expedicao_plano`; Simulação usa `historico_geracoes`). Cada agregado é gravado inteiro (memento em JSON, sem setters) com **controle otimista por versão**: duas gravações concorrentes da mesma posição de estoque geram `ConflitoDeConcorrencia`, e a reserva é repetida sobre o saldo atualizado — a reserva continua atômica mesmo com várias instâncias. Para rodar sem banco: `rotavital.persistencia=memoria`. Essas regras são testadas por `ArquiteturaEmCamadasTest` a cada push.

**Diferenças em relação à árvore da Parte 2:** os pacotes soltos da Parte 1 (`cruzamento`, `dominio`, `servico`, `web`) viraram o contexto `simulacao` com as três camadas; surgiu o núcleo `compartilhado` (eventos); `POST /api/alocacoes` passou a receber só o `requisicaoId` (os dados vêm do contexto Requisições).

### Como rodar os testes

Com JDK 21 (o Maven Wrapper baixa o resto):

```bash
./mvnw test            # unitários do domínio (TDD) + Cucumber (BDD) + teste de arquitetura — sem banco
./mvnw verify          # o mesmo + relatório e trava de cobertura JaCoCo (target/site/jacoco/index.html)
./mvnw -Pintegration verify   # + testes HTTP/PostgreSQL (precisa de DB_HOST, DB_NAME, DB_USER, DB_PASSWORD)
# Windows: .\mvnw.cmd test
```

| Tipo | Onde | Quantidade |
| --- | --- | --- |
| Unitários do domínio e casos de uso (sem Spring/banco) | `src/test/java/**/negocio/**` | 90+ |
| BDD (Cucumber, `# language: pt`) | `src/test/resources/features/` + `ExecutarAceiteTest` | 2 features, 8 cenários |
| Arquitetura | `ArquiteturaEmCamadasTest` | 8 regras |
| Integração HTTP + PostgreSQL | `AlocacaoApiIT`, `PersistenciaPostgresIT`, `SimulacaoApiIT` | 9 |

**Cobertura atual** (JaCoCo, só unitários): domínio dos contextos DDD **99% das linhas / 84% dos desvios**; projeto 77% (os repositórios JDBC e controllers são cobertos pelos 9 testes de integração com PostgreSQL). **Meta travada na esteira:** ≥ 90% de linhas e ≥ 80% de desvios no domínio de cada contexto; abaixo disso o build falha e não há deploy. Ciclo TDD vermelho → verde: [tdd-parte3-red.log](docs/evidencias/tdd-parte3-red.log) → [tdd-parte3-green.log](docs/evidencias/tdd-parte3-green.log). Especificações (SDD, opção 3): [specs/](specs/README.md).

## Contexto do projeto

O Rota Vital simula requisições de insumos hospitalares e procura fornecedores adequados
considerando estoque e distância. Compara o processamento sequencial com threads de
plataforma e virtuais em Java 21. Na E1, a API existente passou a ser executada com
PostgreSQL via Docker Compose, sem modificar as regras de cruzamento.

## Integrantes

| Integrante | Papel nesta entrega |
| --- | --- |
| João Lucas Santos Lira | Integrante do grupo — definir contribuição na apresentação |
| Mariana Ferreira | Integrante do grupo — definir contribuição na apresentação |
| Thaissa Fernandes | Integrante do grupo — definir contribuição na apresentação |
| Priscila Maciel de Lima | Integrante do grupo — definir contribuição na apresentação |

## Como rodar (E1)

**Pré-requisitos:** Docker Desktop em execução (com Compose V2) ou Docker Engine + Compose plugin.
Não é necessário instalar Java, Maven ou PostgreSQL na máquina.

1. Na primeira utilização, preparar as variáveis de ambiente:

   ```bash
   cp .env.example .env
   ```

   Edite `.env` e substitua `ALTERE_ESTA_SENHA_LOCAL` por uma senha **local**.
   No PowerShell, utilize `Copy-Item .env.example .env`. O arquivo `.env` está no
   `.gitignore` e nunca deve ser enviado ao repositório.

2. Para **subir a aplicação e o banco com um único comando**:

   ```bash
   docker compose up -d --build
   ```

   O build é multi-stage: o Maven executa `clean verify` (incluindo os testes)
   **antes** de criar a imagem final. Se algum teste falhar, o build é interrompido.

3. Conferir os serviços:

   ```bash
   docker compose ps
   curl http://localhost:8080/actuator/health
   curl http://localhost:8080/api/info
   curl -X POST 'http://localhost:8080/api/dados/gerar?requisicoes=1000'
   curl http://localhost:8080/api/historico/geracoes
   ```

   A porta padrão é 8080. Se alterar `APP_PORT` em `.env`, ajuste a porta nas URLs.
   Aguarde os dois contêineres ficarem `healthy`. O endpoint de saúde retorna
   `{"status":"UP"}` quando a API e a conexão com o banco estão saudáveis.
   No Windows PowerShell, `curl` pode ser um alias; use `curl.exe` ou `Invoke-RestMethod`.

4. Parar ou remover a aplicação:

   ```bash
   docker compose down           # para serviços; preserva volume e banco
   docker compose up -d          # reabre mantendo historico de geracoes
   # CUIDADO: docker compose down -v apaga os dados gravados
   ```

Para validar e coletar saídas de terminal em Linux/macOS/WSL: `bash scripts/validar_e1.sh`.
Os prints reais já obtidos estão em `docs/evidencias/` (ver seção **Evidências da E1**).

### Persistência implementada e verificada localmente

O Rota Vital usa **duas camadas de dados com finalidades distintas**:

- **Snapshots em memória:** os arrays gerados pela semente fixa continuam em memória,
  evitando que acesso a disco distorça os benchmarks de concorrência do PI.
- **PostgreSQL:** o `POST /api/dados/gerar` grava metadados (quantidade de requisições,
  hospitais, insumos, semente e uso de cache) na tabela `historico_geracoes`.
  Consulte `GET /api/historico/geracoes` para ver os 20 registros mais recentes.
  Esses metadados sobrevivem ao reinício por causa do volume `postgres_data`.

O esquema é criado automaticamente por `src/main/resources/schema.sql`, de forma
idempotente. O banco não é publicado em uma porta da máquina; somente a API é acessível.

## Endpoints do Rota Vital

| Método | Rota | Finalidade |
| --- | --- | --- |
| GET | `/actuator/health` | Healthcheck da API e do banco |
| GET | `/api/info` | Informações da JVM e das bases em cache |
| POST | `/api/dados/gerar?requisicoes=1000` | Gerar snapshot e registrar metadados no PostgreSQL |
| GET | `/api/historico/geracoes` | Consultar últimos 20 registros persistidos |
| GET | `/api/cruzamento?modo=sequencial&requisicoes=1000` | Cruzamento sequencial |
| GET | `/api/cruzamento?modo=plataforma&threads=4&requisicoes=1000` | Cruzamento com threads de plataforma |
| GET | `/api/cruzamento?modo=virtual&threads=4&requisicoes=1000` | Cruzamento com threads virtuais |
| POST | `/api/requisicoes` `{"hospitalSolicitante":"H-09","insumoId":"I-01","quantidade":10,"prioridade":"URGENTE"}` | Registrar requisição (REGISTRADA) |
| GET | `/api/requisicoes/{id}` | Situação da requisição e fornecedor |
| POST | `/api/requisicoes/{id}/cancelar` | Cancelar (só REGISTRADA; senão 409) |
| POST | `/api/alocacoes` `{"requisicaoId":"REQ-1"}` | Ranquear ofertas e abrir tentativa (agregado Alocação) |
| POST | `/api/alocacoes/{requisicaoId}/confirmar` | Saga reserva → preparo, com compensação |
| GET | `/api/alocacoes/{requisicaoId}` | Consultar alocação e tentativas |
| GET | `/api/estoque/{insumoId}` | Saldos por hospital |
| POST | `/api/estoque/{insumoId}/{hospitalId}/entradas` `{"quantidade":5}` | Reposição de estoque (usada pelo teste de fumaça para devolver a unidade consumida) |
| GET | `/api/expedicao/planos/{tentativaId}` · POST `.../coleta` | Plano de transferência e registro de coleta |
| GET | `/api/versao` | Commit no ar (usado pelo teste de fumaça) |

> O modo `inseguro` existente é apenas didático (race condition). Não é usado no fluxo de produção.

## Testes

O projeto já possuía `MotorCruzamentoTest`, com testes de equivalência de resultados
entre processamento sequencial, plataforma e virtual, e verificação de particionamento.
A E1 **reutiliza esses testes**, executados durante `mvn clean verify` no primeiro
estágio do Dockerfile. Para rodar apenas os testes, com JDK 21 disponível:

```bash
./mvnw test
# Windows: .\mvnw.cmd test
```

**E2:** testes HTTP/PostgreSQL (`ApiIT`) e um ciclo red → green real (`docs/evidencias/tdd-red.log` → `testes-green.log`); story map e alcance do TDD em `docs/ENTREGAS_E2_E3.md`. O projeto original não é declarado como TDD retroativo.

## Pipeline e deploy

> **01/12/2026:** o serviço Render original pertencia à conta de uma integrante que saiu do grupo e parou de responder. Recriamos API + PostgreSQL pelo Blueprint `render.yaml` em outra conta; o secret `RENDER_DEPLOY_HOOK_URL` e a variável `PRODUCTION_URL` do ambiente `production` apontam para o serviço novo. Os dados de alocação/requisições/estoque agora ficam no PostgreSQL desse serviço.

| Entrega | Situação | Escopo |
| --- | --- | --- |
| E1 | Concluída | Build multi-stage, Compose, PostgreSQL, healthcheck, configuração e evidências |
| E2 | Concluída | Story map, testes unitários + HTTP/PostgreSQL, ciclo TDD red → green; ver [docs/ENTREGAS_E2_E3.md](docs/ENTREGAS_E2_E3.md) |
| E3 | Concluída | Workflow `ci.yml` (Testes → Imagem → Deploy) + Render via Deploy Hook |

**Fluxo:** push/PR → job *Testes* (unitários + Cucumber + arquitetura + HTTP/PostgreSQL + trava JaCoCo) → job *Imagem* (`docker build`) → job *Solicitar deploy* (somente `push` na `main`, ambiente `production`, secret `RENDER_DEPLOY_HOOK_URL`) → job *Teste de fumaça* ([scripts/smoke-test.sh](scripts/smoke-test.sh): espera `/api/versao` devolver o SHA do push e executa requisição → alocação → confirmação → requisição ATENDIDA na URL pública). Com qualquer teste vermelho ou cobertura abaixo da meta, imagem e deploy nem iniciam. O Auto Deploy do Render fica desligado; só a esteira libera o deploy.

**Repositório do grupo:** https://github.com/joaosanli/rota-vital-threads  
**URL pública:** https://rota-vital-api-jwop.onrender.com — health: https://rota-vital-api-jwop.onrender.com/actuator/health

### Evidências da esteira

| Evidência | Link |
| --- | --- |
| Execução **vermelha** (expectativa de teste invertida; imagem e deploy não rodam) | [run 39520721359](https://github.com/joaosanli/rota-vital-threads/actions/runs/39520721359) |
| Execução **verde** após corrigir o teste (PR) | [run 39520836800](https://github.com/joaosanli/rota-vital-threads/actions/runs/39520836800) |
| Merge na `main` verde, com deploy solicitado | [run 39521021341](https://github.com/joaosanli/rota-vital-threads/actions/runs/39521021341) · [PR #1](https://github.com/joaosanli/rota-vital-threads/pull/1) |
| Aplicação pública saudável (`{"status":"UP"}`) | [`docs/evidencias/04-render-health.png`](docs/evidencias/04-render-health.png) |

O `mvn verify` dentro do Dockerfile não substitui a esteira: ele só garante que a imagem não é construída com testes unitários quebrados.

## Decisões técnicas e justificativas

| Decisão | Escolha | Alternativas consideradas | Justificativa |
| --- | --- | --- | --- |
| Linguagem | Java 21 + Spring Boot 3.5 | Python / Node.js | Preserva a tecnologia e os algoritmos existentes do PI. |
| Base do build | `maven:3.9-eclipse-temurin-21` | JDK isolado + Maven Wrapper | Maven já pronto para compilar e executar testes, sem instalação local. |
| Base da execução | `eclipse-temurin:21-jre-noble` | Imagem com JDK completo / Alpine | JRE sem compilador reduz componentes de runtime; Debian/Ubuntu favorece compatibilidade com Java e `curl`. |
| Multi-stage | Build Maven separado do JRE | Dockerfile de estágio único | Leva à imagem final somente o JAR e dependências de runtime, sem Maven e testes. |
| Banco | PostgreSQL 16 Alpine | MySQL / H2 / MongoDB | Banco relacional com driver JDBC nativo; volume persistente e imagem compacta. |
| Dados | Volume nomeado `postgres_data` | Bind mount / banco efêmero | Preserva o histórico após `docker compose down` e independe do diretório do host. |
| Rede | Rede `interna` do Compose, hostname `db` | `localhost` / IP fixo | DNS do Compose resolve `db`; só a API publica a porta, isolando o PostgreSQL. |
| Ordem/saúde | `depends_on: service_healthy` + pg_isready + Actuator | `depends_on` simples / sleep fixo | A API só inicia após banco pronto, e os healthchecks detectam falhas reais. |
| Configuração | `.env` local + `.env.example` rastreado | Senha no Java/Compose | Centraliza variáveis sem publicar credenciais; a senha é obrigatória no Compose. |
| Persistência de metadados | Spring JDBC + `schema.sql` | JPA / Flyway | Implementação pequena para E1, sem introduzir ORM; evoluir migrations na próxima etapa. |
| Testes | `mvn clean verify` no build + testes de integração na esteira | Build sem testes | Interrompe o build se os testes falharem; testes com PostgreSQL rodam no CI. |
| CI/CD | GitHub Actions + Render (Deploy Hook) | Jenkins / deploy manual | Repositório já está no GitHub; Render executa o Dockerfile e oferece PostgreSQL gerenciado sem administrar VM. |

## Evidências da E1

As capturas abaixo foram fornecidas pelo grupo após a execução local no Windows/PowerShell (20/10/2026), e não são imagens simuladas:

| Evidência | Arquivo | O que demonstra |
| --- | --- | --- |
| Docker Compose | [`docs/evidencias/01-compose-ps.png`](docs/evidencias/01-compose-ps.png) | Os serviços `api` e `db` foram criados e iniciados. **A captura foi feita durante a inicialização da API**, portanto não demonstra `api (healthy)`; produzir print complementar com ambos saudáveis. |
| Endpoint de saúde | [`docs/evidencias/02-api-health.png`](docs/evidencias/02-api-health.png) | Resposta `{"status":"UP"}` da API em `localhost:8080`. |
| Recriação e persistência | [`docs/evidencias/03-persistencia.png`](docs/evidencias/03-persistencia.png) | Comandos `docker compose down` e `docker compose up -d`, seguidos da consulta ao histórico; os registros anteriores permanecem disponíveis no PostgreSQL. |

Também foi observada a resposta de `GET /api/historico/geracoes` com dois registros (`id` 1 e 2) relativos a 1.000 requisições, 1.000 hospitais, 30 insumos e `seed=42`. Um registro indicou `jaEstavaEmCache=false` e o outro `true`. Isso comprova a consulta ao histórico persistido; não comprova a durabilidade dos snapshots completos, que continuam em memória por decisão arquitetural.

**Validação complementar:** `docs/evidencias/testes-green.log` registra a execução local dos testes unitários e HTTP com PostgreSQL, e `docs/evidencias/tdd-red.log` registra os novos testes antes da correção. Essas saídas locais não substituem prints da aplicação ou runs do GitHub Actions. A URL pública e as evidências externas continuam pendentes.

## Uso de IA

Declaração conforme a PO-CESAR-021, categoria **Condicionado** (uso permitido com declaração e validação humana).

### Parte 3 (entrega final)

| Ferramenta | Finalidade | Como foi validado |
| --- | --- | --- |
| Claude Code (Anthropic) | Analisar o código da Parte 2 frente ao enunciado e ao comunicado do professor; propor e implementar a refatoração (modelo rico de `Requisicao`, `PlanoTransferencia`, VOs, evento entre contextos, migração da Parte 1 para o contexto `simulacao`, persistência por contexto no PostgreSQL com versão otimista); escrever specs, testes unitários, cenários Gherkin, teste de arquitetura, JaCoCo, teste de fumaça e esta documentação. | Build completo local (`mvnw verify`: 121 testes e 8 cenários verdes, trava de cobertura atendida); testes HTTP executados localmente com H2 apenas para checagem (na esteira rodam com PostgreSQL); ciclo vermelho → verde reproduzido removendo a regra e registrado em `docs/evidencias/`. O grupo revisa o PR, executa a esteira e confere a versão no ar antes do merge. |

Limites: os dados são sintéticos (o estoque é semeado com H-01/H-02/H-03 na primeira subida); nenhuma credencial real foi usada.

### Partes anteriores

**Ferramenta:** ChatGPT (OpenAI). **Declaração:** a IA foi utilizada como apoio para
analisar os critérios da E1, rascunhar o Dockerfile multi-stage, o `compose.yaml`,
a integração mínima de metadados com PostgreSQL, o README e a apresentação.

**Validação humana:** o grupo executou o Compose no Windows, consultou a API e registrou evidências de persistência. A revisão dos arquivos e a publicação no GitHub continuam sob responsabilidade dos integrantes; nenhuma execução de CI/CD ou publicação pública foi alegada.

## Continuidade do PI original

O código de cruzamento, os testes de Threads II, o script `scripts/benchmark.py`, os
gráficos e o relatório original foram preservados. Para os benchmarks de grande porte,
verifique os limites de CPU/RAM do Docker Desktop e evite requisições simultâneas grandes.

## Complemento E2/E3

Veja [story map, testes, TDD, esteira, deploy e rollback](docs/ENTREGAS_E2_E3.md).

### Prompts principais desta sessão

- “estude esse projeto e me diga como rodar”
- “roda tudo ai”
- “analise o que foi pedido pelo professor [...] veja se o codigo está cumprindo o necessário”
- “faça todos os ajustes de codigo que estao faltando”
- “a entrega de hoje é tudo que continha no print”

A assistência de IA acrescentou validações, testes, automação e documentação. Testes locais e logs são verificáveis; revisão e apresentação pelos integrantes continuam necessárias. Os testes originais não são atribuídos retroativamente a TDD.

### Esteira publicada

[Execuções do GitHub Actions](https://github.com/joaosanli/rota-vital-threads/actions). A primeira execução na `main` (run 39519030464) falhou por falta do secret do deploy; após configurar o Render, a [run 39519205682](https://github.com/joaosanli/rota-vital-threads/actions/runs/39519205682) ficou verde.


## Planejamento da remodelagem — Unidade II, Parte 2

[Diagramas, planilha, ADRs e cenário de aceite](docs/arquitetura/README.md).

[Planejamento da Parte 2 (PDF)](docs/arquitetura/Rota-Vital-Planejamento-U2.pdf) · [Slides (PowerPoint)](docs/arquitetura/Rota-Vital-Slides-U2.pptx).

## Entrega final — Unidade II, Parte 3

Ver a seção [Arquitetura](#arquitetura) no início deste README, [o que mudou e por quê](docs/arquitetura/refatoracao-parte3.md), [ADR 0003 — eventos](docs/arquitetura/adr/0003-eventos-de-dominio.md), [specs](specs/README.md) e o [checklist + roteiro do screencast](docs/ENTREGA_PARTE3.md).
