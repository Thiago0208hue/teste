# Nivora 2.0 — Play Framework 1.5.3 + Java 8

Backend migrado do Spring Boot para Play 1.5.3 + Java 8 + MySQL 8.0. O frontend (HTML, CSS, JS) é o mesmo do projeto original.

## Estado das etapas
| Etapa | O que é | Situação |
|---|---|---|
| 1 | Base: configuração, rotas, frontend, páginas por controller, CSP | feita; 6 testes passando |
| 2 | Banco: migrações SQL (7 scripts) e entidades | feita; testada em H2; MySQL 8 não testado aqui |
| 3 | Cálculos puros em Java 8 + testes | feita; 43 testes passando (JUnit 4, dentro do Play 1.5.3) |
| 4 | Autenticação, CSRF, erros em JSON, papel ADMIN | feita; 30 testes passando (senhas com PBKDF2) |
| 5 | Perfil, cursos, instituições, personalização, plano | feita; 27 testes passando |
| 6 | Questões, simulados, admin | feita; 28 testes novos passando |
| 7 | Desempenho, redação, métricas | feita; 21 testes novos passando |
| 8 | Integração final, testes, documentação | feita; 3 testes de integração; 173 testes no total |

## Como rodar (na pasta do projeto)
    play run          # sobe em http://localhost:9000
    play test         # abre /@tests no navegador (JUnit 4 + FunctionalTest)
    play auto-test    # roda os testes sem navegador

## Estrutura
- `app/controllers/Paginas.java`: entrega as páginas HTML de `html/` com os cabeçalhos de segurança.
- `app/seguranca/CabecalhosDeSeguranca.java`: CSP e demais cabeçalhos (iguais ao SecurityConfig do Spring).
- `html/`: páginas HTML (fora de `public/` de propósito, para só saírem pelo controller).
- `public/js`, `public/css`, `public/assets`, `public/data`: estáticos, nos mesmos caminhos de antes.
- `conf/routes`: todas as rotas. A rota "catch all" do projeto inicial foi removida (publicaria qualquer método de controller).

## Configuração e segredos
Nada de senha no código. Valores locais vão em `conf/application.local.conf` (no `.gitignore`); em produção, variáveis de ambiente (`APP_SECRET` etc.).


## Banco de dados (etapa 2)
- MySQL 8.0 com o driver oficial 8.0.33 (o 5.1.46 que vem no Play não autentica com `caching_sha2_password`).
- Credenciais só por variáveis de ambiente: `DB_URL`, `DB_USER`, `DB_PASSWORD` (padrão: `root`, senha vazia, banco `nivora`).
- As migrations `db/migration/V1..V7` rodam pelo `MigracoesPlugin` na subida (JDBC puro, sem Flyway); o Hibernate só valida (`jpa.ddl=validate`), nunca altera o banco.
  O plugin guarda o que já aplicou na tabela `nivora_migracoes` (versão, nome e checksum), aplica só o que falta, nunca apaga nada e
  PARA com erro se um script já aplicado for editado (crie uma nova versão em vez de editar). No MySQL o DDL não tem rollback:
  se um script falhar no meio, corrija o banco à mão antes de subir de novo.
- **Biblioteca externa (só 1 jar, na pasta `lib/`, não pelo `play deps`):** `mysql-connector-j-8.0.33.jar`
  (https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar).
  As senhas usam PBKDF2 do próprio Java 8, sem jar extra.
  O `conf/dependencies.yml` só lista o próprio `play`, para o projeto não depender do Maven Central na subida.
- Primeira vez: coloque o jar em `lib/`, crie o banco vazio `nivora`, defina `DB_USER` e `DB_PASSWORD` e rode `play run nivora-play`.
- Testes (`play auto-test`): H2 em memória, sem tocar no MySQL.
- **Sem MySQL (demonstração):** `play run nivora-play --%demo` usa o H2 em memória, aplica as mesmas 7 migrações e já traz as questões de exemplo. Não precisa de `DB_USER`, `DB_PASSWORD` nem do jar do MySQL. Os dados somem ao parar o servidor.

## Cálculos puros (etapa 3)
Pacote `app/calculos`, sem banco, sem web e sem relógio embutido: `CalculadoraPrioridades`, `GeradorPlanoSemanal`,
`CalculadoraProgresso`, `SeletorDeQuestoes`, `AnaliseEstrutural` e `LimitadorDeTentativas`.
Os `record` do Spring viraram classes finais (mesmos nomes de acessores, com `equals`/`hashCode`).
Os 43 testes do projeto Spring foram portados para JUnit 4 (`test/*Test.java`); `test/Util.java` substitui
`List.of`/`Map.of`/`Set.of` (Java 9+) e compara `double` com tolerância.

## Segurança e API (etapa 4)
- **Sessão:** o Play guarda a sessão num cookie assinado (só o e-mail), HttpOnly, 2 h, `Secure` em produção.
  O usuário e o papel (ESTUDANTE/ADMIN) são lidos do banco a cada requisição.
  Limitação do Play 1.5.3: a sessão é do lado do navegador, então "sair" apaga o cookie, mas não invalida uma cópia
  roubada dele antes de vencer (2 h). Não há opção SameSite para esse cookie; a defesa contra CSRF é o token abaixo.
- **CSRF:** `GET /api/auth/csrf` grava o cookie `XSRF-TOKEN`; o `api.js` devolve o valor em `X-XSRF-TOKEN`. O token também fica
  na sessão assinada e é trocado no login. POST/PUT/DELETE sem token válido recebem 403.
- **Ordem dos filtros** (`ApiBase`, `ApiAutenticado`, `ApiAdmin`): cabeçalhos (1), CSRF (2), login → 401 (3), ADMIN → 403 (4).
- **Erros em JSON** `{"erro": "...", "campos": {...}}`: validação 400, regra de negócio, 401, 403, 404, 405, 415, 429, 409 (banco) e 500 genérico.
- **Senha:** PBKDF2WithHmacSHA256 do Java 8 (65536 iterações, sal de 16 bytes por senha), formato `pbkdf2$iterações$salt$hash`. Máximo de 72 bytes. Hashes BCrypt do projeto Spring não são aceitos: contas antigas precisam ser recriadas.
- Os testes funcionais usam `test/ClienteApi.java`, que guarda cookies por "navegador" (o `FunctionalTest` do Play mistura os cookies de todos).

## Perfil, catálogo, personalização e plano (etapa 5)
- `GET/PUT /api/perfil`, `GET /api/cursos`, `GET /api/instituicoes`, `POST /api/personalizacao/prioridades`, `POST /api/plano/semanal`.
- O perfil é sempre o de quem está logado (o e-mail vem da sessão). O PUT substitui todos os campos; campo ausente vira nulo, exceto
  `onboardingConcluido`, que mantém o valor anterior. Curso ou instituição inexistente: 404 e nada é gravado (a transação é desfeita).
- O desempenho usado na personalização e no plano vem das respostas gravadas no banco (`DesempenhoService.porArea`); qualquer
  desempenho enviado pelo navegador é ignorado. Hoje não há respostas gravadas (as questões vêm na etapa 6), então ele é vazio.
- `nivel` é validado como texto (valor desconhecido dá 400 com o campo `nivel`); no Spring dava "corpo inválido".
- Os testes criam o próprio curso, instituição e usuário (`test/Dados.java`), então não dependem dos dados de exemplo das migrations.

## Questões, simulados e admin (etapa 6)

Rotas (todas exigem login; as de `/api/admin` exigem ADMIN; POST/PUT/DELETE exigem o token CSRF):

| Método e rota | O que faz |
|---|---|
| `GET /api/questoes/catalogo` | combinações área/disciplina/assunto/ano com a quantidade |
| `POST /api/questoes/praticar` | sorteia questões (sem gabarito), evitando repetição |
| `POST /api/questoes/{id}/responder` | corrige e grava a resposta |
| `GET /api/questoes/revisao` | questões cuja última resposta foi errada |
| `POST /api/simulados`, `GET /api/simulados`, `GET /api/simulados/{id}` | cria, lista (20 últimos) e busca |
| `POST /api/simulados/{id}/questoes/{qid}/responder` | grava a resposta sem revelar o gabarito (204) |
| `POST /api/simulados/{id}/finalizar` | revela o gabarito e o resultado |
| `POST /api/admin/questoes`, `DELETE /api/admin/questoes/{id}` | cadastra / desativa (não apaga) |

Diferenças em relação ao Spring (deliberadas):
- Responder pela **prática** uma questão que está num simulado ainda aberto do mesmo estudante agora dá 409; no Spring isso devolvia o gabarito de uma prova em andamento.
- Id não numérico na URL dá 400.
- Datas saem em ISO-8601 (adaptador do Gson).
- Páginas HTML passam a enviar `Content-Type: text/html; charset=utf-8` (o `ApplicationTest` do projeto inicial falhava por isso).

Testes: `QuestoesApiTest` (10), `SimuladosApiTest` (11), `QuestaoAdminApiTest` (7).

## Desempenho, redação e métricas (etapa 7)

| Método e rota | O que faz |
|---|---|
| `GET /api/desempenho` | resumo: por área, por assunto, últimos 14 dias, sequência, XP, nível, conquistas, assunto mais fraco |
| `GET /api/redacao/temas` | temas de treino ativos (os de exemplo vêm marcados como "não oficial") |
| `POST /api/redacao` | salva (conta palavras e parágrafos; autoavaliação opcional com 5 notas de 0 a 200 em passos de 40) |
| `GET /api/redacao`, `GET /api/redacao/{id}` | histórico (20 últimos) e uma redação (só do dono) |
| `GET /api/admin/metricas` | só ADMIN; apenas totais, sem dados de pessoas |

O Nivora não corrige redação: só conta e dá orientações de estrutura. O XP conta questões diferentes acertadas.
Datas do desempenho usam o relógio e o fuso do servidor.

Testes: `DesempenhoApiTest` (9), `RedacaoApiTest` (9), `MetricasApiTest` (3). O `AutenticacaoTest` passou a usar uma rota admin inexistente para testar o 404, já que `/api/admin/metricas` agora existe.

## Integração final (etapa 8)
`test/IntegracaoTest.java`:
- todo `src`/`href` local das 14 páginas HTML é servido (200);
- toda chamada `/api/...` encontrada em `public/js` tem rota (se uma rota sumir, o teste aponta qual);
- jornada completa: cadastro, login, perfil, prioridades, plano, prática, revisão, simulado, redação, desempenho e logout.

Rotas da API (28, incluindo as de admin), todas em `conf/routes`. Qualquer outro `/api/...` responde 404 em JSON (405 se a rota existe para outro método).

## O que foi e o que NÃO foi verificado
Verificado (173 testes, JUnit 4 dentro do Play 1.5.3, em dois modos: config entregue com H2 + Hibernate `create-drop`, e as migrations V1–V7 rodando em H2 com `jpa.ddl=validate`):
cálculos, autenticação, CSRF, erros em JSON, perfil, personalização, plano, questões, simulados, redação, desempenho, métricas, páginas e jornada completa.
Também foram feitas checagens por mutação (quebrar uma regra de propósito e ver o teste falhar) em CSRF, login, perfil, simulado, desempenho, redação e métricas.

**Não verificado** (não deu para baixar/usar no ambiente onde foi desenvolvido; é aqui que um erro novo tem mais chance de aparecer):
1. **O jar em `lib/`** (mysql-connector-j 8.0.33) carregando no Play 1.5.3 em Java 8.
2. **As 7 migrations no MySQL 8.0** pelo `MigracoesPlugin` (nos testes rodaram no H2 em modo MySQL; a divisão de comandos e o histórico estão testados, mas a sintaxe dos scripts no MySQL real não).
3. **Hibernate `validate` contra o schema MySQL** (tipos de coluna como DECIMAL, DATETIME(6), BIT/TINYINT).
4. **PBKDF2 no Java 8 do laboratório** (testado em JDK 21; o algoritmo faz parte do Java 8, mas não foi rodado nele).
5. A conexão com o MySQL (usuário, senha e banco `nivora` existente) e `play.netty.maxContentLength`.
6. Comportamento das páginas de erro do Play em Java 8 (aqui rodou em JDK 21).

### Roteiro para verificar do seu lado (nesta ordem)
1. Copie o jar do MySQL para `lib/` (não use `play deps`).
2. Defina `DB_USER` e `DB_PASSWORD` (e `DB_URL` se não for `jdbc:mysql://localhost:3306/nivora`) e crie o banco vazio `nivora`.
3. `play run nivora-play` → o log mostra "Migração aplicada: V1..V7". Erro de migração = item 2; erro "Schema-validation" do Hibernate = item 3; erro de conexão = item 5.
4. `play auto-test nivora-play` → os testes usam H2; falha de senha aqui = item 4.
5. Abra http://localhost:9000, cadastre-se, entre, faça o onboarding, responda uma questão e abra o desempenho.
Se algo falhar, mande o trecho do log (`logs/` ou o terminal) que eu localizo a causa.
