-- Índices para as consultas frequentes. O PostgreSQL não indexa chaves estrangeiras sozinho:
-- sem estes índices, cada consulta abaixo percorre a tabela inteira conforme os dados crescem.

-- Moderação: montada a cada requisição que verifica permissão
CREATE INDEX IF NOT EXISTS idx_entidades_aluno_responsavel ON entidades_estudantis (aluno_responsavel_id);
CREATE INDEX IF NOT EXISTS idx_entidades_orientador ON entidades_estudantis (orientador_id);
CREATE INDEX IF NOT EXISTS idx_entidades_status_curso ON entidades_estudantis (status, curso_id);

-- Gestão de alunos por curso
CREATE INDEX IF NOT EXISTS idx_alunos_curso ON alunos (curso_id);

-- Membros e cargos por entidade
CREATE INDEX IF NOT EXISTS idx_membros_entidade_entidade ON membros_entidade (entidade_id, status);

-- Eventos: listagem pública (status + período) e "meus envios"
CREATE INDEX IF NOT EXISTS idx_eventos_status_periodo ON eventos (status, data_inicio, data_fim);
CREATE INDEX IF NOT EXISTS idx_eventos_entidade ON eventos (entidade_id);
CREATE INDEX IF NOT EXISTS idx_eventos_criado_por ON eventos (criado_por_id);

-- Inscrições: contagem por evento e inscrições do aluno
CREATE INDEX IF NOT EXISTS idx_inscricoes_evento ON inscricoes (evento_id);
CREATE INDEX IF NOT EXISTS idx_inscricoes_aluno_evento ON inscricoes (aluno_id, evento_id);

-- Notificações do usuário (aba consultada com frequência)
CREATE INDEX IF NOT EXISTS idx_notificacoes_usuario ON notificacoes (usuario_id, lida, data_criacao DESC);

-- Publicações: feed por curso, minhas publicações e publicações de entidade
CREATE INDEX IF NOT EXISTS idx_publicacoes_feed ON publicacoes (ativa, publico, curso_destino_id, data_criacao DESC);
CREATE INDEX IF NOT EXISTS idx_publicacoes_autor ON publicacoes (autor_id);
CREATE INDEX IF NOT EXISTS idx_publicacoes_entidade_autora ON publicacoes (entidade_autora_id);
