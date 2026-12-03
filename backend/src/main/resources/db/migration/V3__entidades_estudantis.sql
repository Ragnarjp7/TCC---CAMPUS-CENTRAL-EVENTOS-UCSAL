-- "Liga" passa a ser "entidade estudantil": ligas acadêmicas, atléticas, empresas júnior, centros acadêmicos...
-- Renomeia tabelas, colunas e constraints, cria o tipo da entidade e atualiza os valores gravados.

-- ---------- entidades_estudantis (antiga ligas) ----------
ALTER TABLE ligas RENAME TO entidades_estudantis;
ALTER INDEX IF EXISTS ligas_pkey RENAME TO entidades_estudantis_pkey;
ALTER TABLE entidades_estudantis RENAME CONSTRAINT uk_ligas_nome TO uk_entidades_nome;
ALTER TABLE entidades_estudantis RENAME CONSTRAINT fk_ligas_curso TO fk_entidades_curso;
ALTER TABLE entidades_estudantis RENAME CONSTRAINT fk_ligas_orientador TO fk_entidades_orientador;
ALTER TABLE entidades_estudantis RENAME CONSTRAINT fk_ligas_aluno_responsavel TO fk_entidades_aluno_responsavel;

-- As ligas existentes continuam sendo ligas acadêmicas
ALTER TABLE entidades_estudantis ADD COLUMN tipo VARCHAR(30) NOT NULL DEFAULT 'LIGA_ACADEMICA';

-- ---------- membros_entidade (antiga membros_liga) ----------
ALTER TABLE membros_liga RENAME TO membros_entidade;
ALTER INDEX IF EXISTS membros_liga_pkey RENAME TO membros_entidade_pkey;
ALTER TABLE membros_entidade RENAME COLUMN liga_id TO entidade_id;
ALTER TABLE membros_entidade RENAME CONSTRAINT uk_membros_liga_aluno_liga TO uk_membros_entidade_aluno_entidade;
ALTER TABLE membros_entidade RENAME CONSTRAINT fk_membros_liga_aluno TO fk_membros_entidade_aluno;
ALTER TABLE membros_entidade RENAME CONSTRAINT fk_membros_liga_liga TO fk_membros_entidade_entidade;
ALTER TABLE membros_entidade RENAME CONSTRAINT fk_membros_liga_cargo TO fk_membros_entidade_cargo;

UPDATE membros_entidade SET tipo_membro = 'MEMBRO_PADRAO' WHERE tipo_membro = 'LIGANTE_PADRAO';

-- ---------- cargos ----------
ALTER TABLE cargos RENAME COLUMN liga_id TO entidade_id;
ALTER TABLE cargos RENAME CONSTRAINT uk_cargos_liga_nome TO uk_cargos_entidade_nome;
ALTER TABLE cargos RENAME CONSTRAINT fk_cargos_liga TO fk_cargos_entidade;

-- ---------- eventos ----------
ALTER TABLE eventos RENAME COLUMN liga_id TO entidade_id;
ALTER TABLE eventos RENAME CONSTRAINT fk_eventos_liga TO fk_eventos_entidade;

-- ---------- publicacoes ----------
ALTER TABLE publicacoes RENAME COLUMN liga_autora_id TO entidade_autora_id;
ALTER TABLE publicacoes RENAME CONSTRAINT fk_publicacoes_liga TO fk_publicacoes_entidade;

UPDATE publicacoes SET tipo_autor = 'ENTIDADE' WHERE tipo_autor = 'LIGA';

-- ---------- solicitacoes_ajuste_entidade (antiga solicitacoes_ajuste_liga) ----------
ALTER TABLE solicitacoes_ajuste_liga RENAME TO solicitacoes_ajuste_entidade;
ALTER INDEX IF EXISTS solicitacoes_ajuste_liga_pkey RENAME TO solicitacoes_ajuste_entidade_pkey;
ALTER TABLE solicitacoes_ajuste_entidade RENAME COLUMN liga_id TO entidade_id;
ALTER TABLE solicitacoes_ajuste_entidade RENAME CONSTRAINT fk_ajuste_liga TO fk_ajuste_entidade;

-- ---------- auditoria: nomes de entidade gravados nos registros antigos ----------
UPDATE auditorias SET entidade = 'ENTIDADE' WHERE entidade = 'LIGA';
UPDATE auditorias SET entidade = 'MEMBRO_ENTIDADE' WHERE entidade = 'MEMBRO_LIGA';
UPDATE auditorias SET entidade = 'SOLICITACAO_AJUSTE_ENTIDADE' WHERE entidade = 'SOLICITACAO_AJUSTE_LIGA';
