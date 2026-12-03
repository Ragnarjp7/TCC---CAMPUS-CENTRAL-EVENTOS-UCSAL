# Campus Central de Eventos UCSAL

Aplicativo mobile e API para divulgação e gestão de eventos acadêmicos e entidades estudantis (ligas, atléticas, empresas júnior...) da UCSAL.

## Visão geral

- `backend/` — API REST em Java 21, Spring Boot e PostgreSQL.
- `frontend/` — aplicativo React Native com Expo e TypeScript.
- `postman/` — coleção e recursos do workspace para testar a API.

O sistema inclui autenticação por perfil, consulta e criação de eventos, inscrições, análise de eventos pelo CAEX, gestão de entidades estudantis e membros, notificações, publicações, confirmação de presença e certificados.

## Pré-requisitos

- Java 21 (JDK).
- PostgreSQL.
- Node.js LTS e npm.
- Expo Go para executar o aplicativo em um dispositivo Android ou iOS.

## Backend

O backend usa PostgreSQL e executa as migrações do schema pelo Flyway ao iniciar. O Hibernate está configurado para não criar nem atualizar tabelas.

### Configuração

Crie o banco:

```sql
CREATE DATABASE campus;
```

Configure as variáveis de ambiente antes de iniciar a API:

| Variável | Uso | Padrão |
| --- | --- | --- |
| `DB_URL` | URL JDBC do PostgreSQL | `jdbc:postgresql://localhost:5432/campus` |
| `DB_USER` | Usuário do PostgreSQL | `postgres` |
| `DB_PASSWORD` | Senha do PostgreSQL | `postgres` |
| `JWT_SECRET` | Chave Base64 para assinar tokens; configure uma chave forte de pelo menos 32 bytes | Obrigatória |
| `CAMPUS_SEED_ENABLED` | Ativa a criação de dados de demonstração | Desativada |
| `CORS_ORIGINS` | Origem permitida para chamadas feitas pelo navegador | `http://localhost:8081` |
| `MAIL_USER` e `MAIL_PASSWORD` | Credenciais SMTP, caso seja usado o envio de e-mails | Vazias |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY` e `CLOUDINARY_API_SECRET` | Conta do Cloudinary para as fotos de perfil; sem elas, só o envio de fotos falha | Vazias |

Em vez de variáveis de ambiente, os valores podem ficar em `backend/application-local.properties` (ignorado pelo Git), por exemplo `app.cloudinary.api-secret=...`.

No PowerShell, a partir da raiz do repositório:

```powershell
cd backend
$env:DB_URL="jdbc:postgresql://localhost:5432/campus"
$env:DB_USER="postgres"
$env:DB_PASSWORD="sua_senha"
$env:JWT_SECRET=[Convert]::ToBase64String([byte[]](1..32 | ForEach-Object { Get-Random -Maximum 256 }))
.\mvnw.cmd spring-boot:run
```

No Linux/macOS, dentro de `backend/`:

```bash
export DB_URL="jdbc:postgresql://localhost:5432/campus"
export DB_USER="postgres"
export DB_PASSWORD="sua_senha"
export JWT_SECRET="$(openssl rand -base64 32)"
./mvnw spring-boot:run
```

Mantenha o mesmo `JWT_SECRET` entre reinicializações para que os tokens emitidos anteriormente continuem válidos. O endpoint de verificação é <http://localhost:8082/api/health> e responde `API funcionando`.

### Dados de demonstração

Os cursos de graduação da Católica (com a duração em semestres) vêm da migração `V4__cursos_catolica.sql`. Para criar o restante dos dados iniciais, inicie o backend com `CAMPUS_SEED_ENABLED=true` num banco sem usuários. A carga cria contas de exemplo, uma entidade estudantil (liga acadêmica de Engenharia de Software) e categorias de eventos. Ela não é executada novamente quando já existem usuários.

Contas criadas:

| E-mail | Perfil |
| --- | --- |
| `admin@ucsal.edu.br` | Administrador |
| `caex@ucsal.edu.br` | CAEX |
| `estagio@ucsal.edu.br` | Núcleo de Estágio (CEPRO) |
| `carlos@ucsal.edu.br` | Professor e coordenador de Engenharia de Software |
| `maria@ucsal.edu.br` | Aluna e presidente da entidade de exemplo |

A senha atualmente definida pela carga inicial no código é `123456`. `SEED_INITIAL_PASSWORD` ainda não está vinculada à configuração da senha.

## Frontend

Na pasta `frontend/`, instale as dependências e inicie o Expo:

```bash
npm install
npx expo start -c
```

Leia o QR code com o Expo Go. O celular e o computador precisam estar na mesma rede. No terminal do Expo, `w` abre a versão web e `a` inicia o emulador Android.

### Modo mock e conexão com a API

O frontend usa o modo mock quando `EXPO_PUBLIC_API_URL` está vazio. Para isso, copie `frontend/.env.example` para `frontend/.env` e deixe a variável vazia. No mock, qualquer senha não vazia funciona; estes nomes selecionam os perfis de demonstração:

| Usuário | Perfil simulado |
| --- | --- |
| `admin` | Administrador |
| `caex` | CAEX |
| `estagio` | Núcleo de Estágio |
| `professor` | Professor |
| `coordenador` | Professor e coordenador |
| `presidente` | Aluno presidente de entidade estudantil |
| `membro` | Aluno membro de entidade estudantil, sem cargo |

Outros nomes entram como aluno sem vínculo com entidades.

Para conectar à API, defina `EXPO_PUBLIC_API_URL` no arquivo `frontend/.env`, por exemplo:

```dotenv
EXPO_PUBLIC_API_URL=http://192.168.0.10:8082
```

Use o IP do computador na rede (consulte `ipconfig` no Windows), não `localhost` quando executar no celular. Se necessário, libere a porta 8082 no firewall. Para acessar pelo navegador, ajuste `CORS_ORIGINS` no backend para a origem do frontend. Reinicie o Expo após alterar o `.env`:

```bash
npx expo start -c
```

## Regras de permissão

O filtro (`SecurityConfig`) barra o grosso: por papel global o que é do perfil (ex.: só aluno se inscreve) e por poder de moderação o que é moderação (`poder.exige(Poder.X)`). As regras que dependem do recurso ficam em `security/AutorizacaoEntidade`, `security/AutorizacaoEvento` e na hierarquia de moderação (`security/moderacao`), usadas pelos serviços.

### Moderação

`Moderacao` é a superclasse dos perfis que moderam a plataforma. Cada filha declara só **quais poderes** tem e **até onde** eles alcançam; a pergunta "pode X sobre Y?" é a mesma para todas:

| Perfil | Poderes | Alcance |
| --- | --- | --- |
| `Admin` e `Caex` (via `ModeracaoInstitucional`) | Todos, inclusive analisar eventos | A instituição inteira: todos os cursos, entidades e publicações gerais |
| `Coordenador` | Gerir alunos, gerir entidades, transferir liderança, moderar publicações | Só os cursos que coordena (um ou vários) |
| `LiderancaEstudantil` | Transferir liderança | Só as entidades que preside |

Para um novo perfil, crie uma filha de `Moderacao` e a sua `FonteModeracao` (um `@Component` que diz quem exerce essa moderação). Para um novo poder, acrescente-o em `Poder` e nas filhas que o têm. Os serviços perguntam pelo poder (`moderacoes.de(usuario).pode(Poder.X, curso)`), nunca pelo papel; `pode(Poder.X)` sem alvo vale só para quem alcança a instituição inteira. As rotas também (`RotaPorPoder`), e o `GET /auth/me` devolve os `poderes` do usuário: o app decide o que mostrar a partir deles, sem repetir as regras. Assim, dar um poder a um perfil é mudar só a filha de `Moderacao`.

Em nome de quem uma publicação sai é decidido por `TipoAutorPublicacao`: a ordem das constantes é a prioridade (CAEX/Admin, coordenação, professor, entidade).

### Quem pode o quê

| Ação | Quem pode |
| --- | --- |
| Cadastrar, consultar e mudar a situação acadêmica de alunos | Admin e CAEX (qualquer curso); coordenador (cursos que coordena) |
| Criar, aprovar e rejeitar entidades estudantis; definir orientador | Admin e CAEX (qualquer curso); coordenador (cursos que coordena) |
| Transferir a liderança de uma entidade | A própria liderança, o coordenador do curso, Admin e CAEX |
| Trocar a própria senha (`PATCH /auth/senha`) | Qualquer usuário logado |
| Criar evento sem entidade | Professor, coordenador, CAEX e ADMIN |
| Criar evento por uma entidade | Presidência da entidade, professor orientador, CAEX e ADMIN |
| Aprovar/pedir ajustes/rejeitar evento | CAEX e ADMIN (eventos criados por eles já nascem aprovados) |
| Pedir ajustes a entidades e concluí-los (RF46); cadastrar categorias | CAEX e ADMIN |
| Editar, excluir e consultar administrativamente publicações de terceiros | Admin e CAEX (todas); coordenador (as específicas dos cursos que coordena; na consulta, também as gerais) |
| Direcionar publicação a um curso específico em nome da coordenação | Só para cursos que o coordenador coordena |
| Ver inscritos, gerar QR Code, emitir certificados | CAEX, ADMIN, quem criou o evento, o orientador ou membro com `VER_INSCRITOS` / `REGISTRAR_PRESENCA` / `EMITIR_CERTIFICADO` |
| Gerenciar membros e cargos da entidade | Membro com `GERENCIAR_MEMBROS` / `GERENCIAR_CARGOS` |

Entidades estudantis (`/entidades`) têm um tipo: `LIGA_ACADEMICA`, `ATLETICA`, `EMPRESA_JUNIOR`, `CENTRO_ACADEMICO` ou `OUTRA`, e sempre pertencem a um curso.

Dentro da entidade não há escalada de privilégio: ninguém concede uma permissão que o próprio cargo não tem, altera o próprio cargo, mexe em quem tem mais permissões que ele ou toca na presidência. A presidência é criada na aprovação da entidade com todas as permissões, é a única com `CRIAR_EVENTO` e não pode ser editada, excluída, duplicada nem atribuída pelos alunos; ela só muda de mãos pela transferência de liderança.

Respostas de erro: 400 dado inválido, 401 sem login, 403 sem permissão, 404 inexistente, 409 regra de negócio.

## Verificações

Para executar os testes do backend, use `.\mvnw.cmd test` dentro de `backend/` (o `contextLoads` precisa do PostgreSQL rodando). No frontend, dentro de `frontend/`: `npm run typecheck` verifica os tipos e `npm test` roda os testes das regras (`*.test.ts`, com o `node --test`, sem dependências extras).
