-- A presidência das ligas passou a ter todas as permissões (Cargo.presidenciaDe)
-- e a ser um cargo protegido, que os alunos não editam.
-- Ligas aprovadas antes disso receberam só GERENCIAR_MEMBROS, GERENCIAR_CARGOS e CRIAR_EVENTO;
-- esta migração completa as permissões que faltam nesses cargos.

INSERT INTO cargo_permissoes (cargo_id, permissao)
SELECT c.id, p.permissao
FROM cargos c
CROSS JOIN (VALUES
    ('CRIAR_EVENTO'),
    ('EDITAR_EVENTO'),
    ('VER_INSCRITOS'),
    ('REGISTRAR_PRESENCA'),
    ('EMITIR_CERTIFICADO'),
    ('PUBLICAR'),
    ('GERENCIAR_MEMBROS'),
    ('GERENCIAR_CARGOS')
) AS p (permissao)
WHERE LOWER(TRIM(c.nome)) = 'presidente'
  AND NOT EXISTS (
      SELECT 1
      FROM cargo_permissoes cp
      WHERE cp.cargo_id = c.id
        AND cp.permissao = p.permissao
  );
