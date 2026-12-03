-- Cursos de graduação da Católica (UCSal) e duração em semestres.
-- Para incluir ou corrigir um curso, crie uma nova migração com o mesmo INSERT ... ON CONFLICT.

ALTER TABLE cursos ADD COLUMN semestres INTEGER;

INSERT INTO cursos (nome, semestres) VALUES
    ('Administração', 8),
    ('Análise e Desenvolvimento de Sistemas', 5),
    ('Arquitetura e Urbanismo', 10),
    ('Biomedicina', 8),
    ('Ciências Biológicas', 8),
    ('Ciências Contábeis', 8),
    ('Direito', 10),
    ('Educação Física', 8),
    ('Enfermagem', 10),
    ('Engenharia Civil', 10),
    ('Engenharia de Software', 8),
    ('Engenharia Mecânica', 10),
    ('Engenharia Química', 10),
    ('Filosofia', 6),
    ('Fisioterapia', 9),
    ('Gastronomia', 4),
    ('Geografia', 8),
    ('História', 8),
    ('Jornalismo', 7),
    ('Letras – Inglês', 8),
    ('Letras – Português', 8),
    ('Matemática', 8),
    ('Música – Piano', 8),
    ('Música – Violão', 8),
    ('Nutrição', 8),
    ('Pedagogia', 8),
    ('Psicologia', 10),
    ('Publicidade e Propaganda', 7),
    ('Relações Públicas', 8),
    ('Serviço Social', 8),
    ('Teologia', NULL) -- duração não informada na lista de origem
ON CONFLICT (nome) DO UPDATE SET semestres = EXCLUDED.semestres;
