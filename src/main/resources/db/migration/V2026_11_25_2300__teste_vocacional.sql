-- Teste vocacional (TR-364 a TR-367): perguntas ficam em
-- src/main/resources/vocacional/perguntas.json; o banco guarda só as respostas e o resultado.

CREATE TABLE resposta_teste_vocacional (
    usuario_id     UUID        NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    pergunta_id    VARCHAR(20) NOT NULL,
    alternativa_id VARCHAR(30) NOT NULL,
    -- cache da área da alternativa escolhida para não precisar reler o JSON ao agregar
    area           VARCHAR(20) NOT NULL,
    atualizada_em  TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (usuario_id, pergunta_id)
);

CREATE TABLE resultado_teste_vocacional (
    usuario_id           UUID        PRIMARY KEY REFERENCES usuario (id) ON DELETE CASCADE,
    area_principal       VARCHAR(20) NOT NULL,
    total_respostas      INTEGER     NOT NULL,
    afinidade_tecnologia INTEGER     NOT NULL,
    afinidade_saude      INTEGER     NOT NULL,
    afinidade_educacao   INTEGER     NOT NULL,
    concluido_em         TIMESTAMP WITH TIME ZONE NOT NULL
);
