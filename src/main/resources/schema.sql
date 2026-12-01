-- Esquema idempotente. Cada tabela pertence a UM contexto (prefixo = contexto); nenhum
-- contexto le ou grava tabela de outro (verificado por ArquiteturaEmCamadasTest).

-- Contexto Simulacao (Parte 1)
CREATE TABLE IF NOT EXISTS historico_geracoes (
    id BIGSERIAL PRIMARY KEY,
    requisicoes INTEGER NOT NULL CHECK (requisicoes > 0),
    hospitais INTEGER NOT NULL CHECK (hospitais > 0),
    insumos INTEGER NOT NULL CHECK (insumos > 0),
    semente BIGINT NOT NULL,
    ja_estava_em_cache BOOLEAN NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Contexto Requisicoes: agregado Requisicao (memento JSON + versao otimista)
CREATE SEQUENCE IF NOT EXISTS requisicoes_requisicao_seq;
CREATE TABLE IF NOT EXISTS requisicoes_requisicao (
    id VARCHAR(40) PRIMARY KEY,
    documento TEXT NOT NULL,
    versao BIGINT NOT NULL
);

-- Contexto Alocacao: agregado Alocacao (raiz + tentativas)
CREATE TABLE IF NOT EXISTS alocacao_alocacao (
    requisicao_id VARCHAR(40) PRIMARY KEY,
    estado VARCHAR(30) NOT NULL,
    documento TEXT NOT NULL,
    versao BIGINT NOT NULL
);

-- Contexto Estoque: agregado PosicaoEstoque
CREATE TABLE IF NOT EXISTS estoque_posicao (
    hospital_id VARCHAR(40) NOT NULL,
    insumo_id VARCHAR(40) NOT NULL,
    saldo INTEGER NOT NULL CHECK (saldo >= 0),
    documento TEXT NOT NULL,
    versao BIGINT NOT NULL,
    PRIMARY KEY (hospital_id, insumo_id)
);

-- Contexto Expedicao: agregado PlanoTransferencia
CREATE TABLE IF NOT EXISTS expedicao_plano (
    tentativa_id VARCHAR(60) PRIMARY KEY,
    estado VARCHAR(20) NOT NULL,
    documento TEXT NOT NULL,
    versao BIGINT NOT NULL
);
