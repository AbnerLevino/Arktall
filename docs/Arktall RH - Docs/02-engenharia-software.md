# Arktall RH — Engenharia de Software

> **Nota de 2026-11-29 — direção atualizada.** O produto passou a ser o **Arktall** (nome final desde 2026-11-30, `DEC-RH-72`; antes, "Arktall One") (sistema único com módulos; RH é o
> primeiro). A engenharia descrita aqui continua válida e é a base do núcleo da plataforma. As regras técnicas novas (eventos
> de domínio, nunca chamar API externa dentro da transação, tipo de contrato no vínculo, mensageria genérica) e o plano em
> fases estão no `CLAUDE.md`, que prevalece em caso de conflito.

> Documento de leitura humana (desenvolvedores novos no time, o próprio fundador revisitando depois de meses).
> Explica como o sistema é construído e por quê. Não é o contexto operacional para IA — para isso, veja
> `CLAUDE.md` (ponto de entrada, regras obrigatórias) e `docs/DECISOES-TECNICAS.md` (registro de decisão por
> decisão, com os códigos `DM/RI/RA/DA/DEC-RH`). Em qualquer conflito sobre uma decisão já tomada, esses dois
> arquivos têm precedência — este aqui explica e contextualiza, não substitui o registro oficial.
>
> Para a visão de produto e arquitetura macro, veja `01-visao-produto-arquitetura.md`, neste mesmo diretório.

Estado descrito aqui: 20/11/2026, logo após a Etapa 1 (company, platform_admin, department, membership,
membership_assignment, department_manager, CompanyContext, RLS) ser construída, testada e committada.

---

## 1. Visão geral da arquitetura técnica

O Arktall RH é um **monólito modular**, não microsserviços (`DM-01`, confirmado em `DECISOES-TECNICAS.md`). A
razão prática: o time é pequeno (hoje, uma pessoa), o domínio ainda está se definindo módulo a módulo, e
microsserviços trocariam complexidade de deploy e rede por um problema que hoje não existe — múltiplos times
ou múltiplas velocidades de deploy por módulo.

"Modular" aqui não é decorativo: é uma regra de arquitetura em vigor desde o primeiro código.

- Um módulo (`company`, `membership`, `platform`, `identity`...) nunca acessa o **interior** de outro módulo —
  nem sua entidade JPA, nem seu repositório. A comunicação entre módulos acontece pelos tipos e serviços que
  cada módulo expõe deliberadamente (ex.: `MembershipService` é chamado por fora; `Membership`, a entidade JPA,
  não é manipulada diretamente por outro módulo).
- Controller nunca tem lógica de negócio nem acessa repository direto — a cadeia é sempre
  `Controller → Service → Repository`.
- Sem dependência circular entre módulos.

Essas três regras estão escritas em `CLAUDE.md`, seção 4, e são a primeira coisa a checar numa revisão de
código: se um PR quebra uma delas, o problema não é estilo, é arquitetura.

## 2. Stack tecnológica e por quê de cada peça

| Peça | Escolha | Por quê |
| --- | --- | --- |
| Linguagem / runtime | Java 21 (LTS) | LTS recente, `record` e pattern matching já maduros — usados em `CompanyContext`, por exemplo |
| Framework | Spring Boot 3.3.4 | Ecossistema maduro para o que o projeto precisa: Web, Data JPA, Validation |
| Build | Maven | `~/.local/opt/apache-maven-3.9.9` instalado localmente, sem depender de `mvn` do sistema |
| Banco | PostgreSQL 16 | Row Level Security, índice único parcial, `EXCLUDE USING gist`, FK composta — recursos que o produto usa de verdade, não só "um banco relacional qualquer" |
| Migrations | Flyway | Migrations versionadas e lineares; nenhuma ferramenta de ORM gera schema automaticamente em produção (`ddl-auto: validate`, nunca `update`) |
| Senha | Spring Security Crypto (BCrypt) | **Só** o hashing de senha — o projeto **não** usa a filter chain completa do Spring Security (ver seção 5) |
| Token de acesso | JJWT 0.12.6 | Emissão e validação de access token carregando só `personId` (ver seção 5) |
| Teste unitário | H2 + Mockito | Rápido, isolado, bom para lógica pura de serviço |
| Teste de integração | Testcontainers + Postgres real | Obrigatório para qualquer comportamento específico do Postgres — H2 não reproduz RLS, índice parcial nem índice funcional fielmente |

**Por que não a filter chain completa do Spring Security:** o modelo de autorização do Arktall RH é "por
recurso, a cada requisição" (seção 5) — não existe um conceito de "usuário autenticado no contexto de uma
empresa" que uma filter chain tradicional resolveria bem. Resolver isso com um `HandlerMethodArgumentResolver`
próprio manteve o modelo de autorização explícito no assinatura de cada controller, em vez de escondido em
configuração de security.

## 3. Estrutura de diretórios e organização de pacotes

Um pacote por módulo, e dentro de módulos com mais de um assunto, um subpacote por assunto — convenção adotada
durante a Etapa 1, quando `company` e `membership` começaram "todos misturados" no mesmo pacote e isso ficou
difícil de navegar na árvore de arquivos:

```
com.arktall.rh
├── identity/
│   ├── person/            cadastro de pessoa, unicidade de e-mail (case-insensitive)
│   ├── session/            sessão, refresh token, access token
│   └── authentication/     login, verificação de senha
├── platform/               platform_admin — staff da Arktall Software, administra empresas clientes
├── company/
│   ├── company/             a própria empresa cliente, CNPJ, status
│   └── department/          departamento, hierarquia, department_manager
├── membership/
│   ├── membership/          o vínculo pessoa–empresa, papel, tipo (CANDIDATE/EMPLOYEE)
│   └── assignment/          histórico de cargo/departamento (membership_assignment)
└── shared/
    ├── authorization/       CompanyContext, PlatformAdminContext, resolvers, RLS filter
    └── web/                 tratamento de exceção HTTP, configuração MVC
```

Cada subpacote de negócio segue o mesmo padrão interno: entidade JPA, repositório, serviço, controller,
exceções específicas do subpacote (ex.: `DepartmentCycleException`, `TaxIdAlreadyInUseException`) — sem uma
camada de DTO separada ainda, porque o volume de endpoints não justificou isso até aqui.

## 4. Convenções de código

Registradas em `DECISOES-TECNICAS.md` e no modelo de dados v2, mas vale reunir aqui o que todo código novo
precisa seguir:

- **Inglês no código e no banco** — nomes de classe, tabela e coluna sempre em inglês, mesmo que o domínio seja
  brasileiro (RH, CNPJ, etc.). Convenção já em uso desde o primeiro commit, nunca formalizada como decisão
  separada.
- **UUID como chave primária** (`DM-08`) em toda tabela de negócio.
- **`TIMESTAMPTZ` para instantes, `DATE` para datas civis** (`DM-09`) — uma data de nascimento ou de admissão é
  `DATE`; um "criado em" é `TIMESTAMPTZ`.
- **Enum como `VARCHAR` + `CHECK`** (`DM-07`), nunca `enum` nativo do Postgres — troca de valor de enum nunca
  exige `ALTER TYPE`.
- **FK composta `(id, company_id)`** (`DM-05`) entre tabelas de negócio — toda tabela nova que pertence a uma
  empresa carrega `company_id` e usa esse padrão de FK composta, não só uma FK simples para o "pai" lógico. É
  isso que torna impossível, a nível de banco, uma linha de `department` apontar para um `membership` de outra
  empresa.
- **Índice único parcial para "um X aberto por vez"** — o padrão usado tanto em `RI-04` (um vínculo aberto por
  empresa) quanto em `RI-08` (uma candidatura ativa por vaga): em vez de uma coluna de "ativo" checada na
  aplicação, o próprio banco impede duas linhas abertas via `WHERE closed_at IS NULL` (ou equivalente) no
  índice. Elimina uma classe inteira de bug de concorrência que validação em código não pega sozinha.

## 5. Modelo de autorização e segurança

Este é o mecanismo mais importante para qualquer pessoa nova entender antes de tocar em um controller.

**Não existe "selecionar empresa" no login.** O access token (emitido via JJWT) carrega só `personId`. Uma
pessoa pode ter vínculo ativo em várias empresas ao mesmo tempo (ela não "escolhe uma" para a sessão inteira).

**Toda ação dentro de uma empresa carrega `companyId` na própria URL do recurso** — por exemplo,
`/api/companies/{companyId}/departments` — e é autorizada **a cada requisição**, nunca por um contexto
guardado em sessão ou em cache. O mesmo padrão que o GitHub usa para organização: a org não está no token, está
na URL, e a permissão é conferida a cada chamada.

A peça central disso é um `HandlerMethodArgumentResolver` próprio:

```java
public record CompanyContext(UUID personId, UUID companyId, Membership membership) {}
```

Um controller que precisa operar "dentro" de uma empresa simplesmente declara um parâmetro `CompanyContext` —
o `CompanyContextArgumentResolver` resolve automaticamente, a partir do token e do `companyId` da URL, se:

1. existe `membership` ativo daquela pessoa naquela empresa;
2. a empresa está com `company.status = ACTIVE` (`SUSPENDED` e `CLOSED` bloqueiam igualmente — `CANCELED` deixou de
   existir em 2026-11-21, `DEC-RH-02`; cancelar é um fato da assinatura, não da empresa);
3. — opcionalmente — o papel exige um `MembershipRole` específico, via a anotação de parâmetro `@RequireRole`:

```java
@PostMapping("/{companyId}/departments")
void create(CompanyContext context, @RequireRole(MembershipRole.ADMIN) ... ) { ... }
```

Sem `@RequireRole`, qualquer funcionário ativo da empresa passa. Com ela, só os papéis listados. Isso mantém a
regra de autorização **visível na assinatura do método**, em vez de escondida numa tabela de configuração de
security em outro arquivo — uma troca deliberada de "menos mágico" por "mais explícito".

Existe um segundo resolver equivalente, `PlatformAdminContext`, para operações de staff da Arktall Software
(criar empresa cliente, mudar `company.status`) que não dependem de nenhuma empresa específica.

**RLS (Row Level Security) do Postgres é defesa em profundidade, nunca a decisão de "quem pode o quê".** O
`CompanyRlsFilter` abre a transação de qualquer requisição que opera numa empresa e define
`app.current_company_id` para aquela conexão — as políticas de RLS então garantem que, mesmo que uma query
esquecesse o filtro por `company_id` (bug de programador), o Postgres ainda rejeitaria a leitura cruzada entre
empresas. Quem pode fazer o quê **dentro** da mesma empresa é sempre regra de aplicação (`RA-xx`), nunca RLS —
essa separação está registrada em `CLAUDE.md`, seção 5, e é importante não confundir as duas camadas numa
revisão de PR.

## 6. Persistência e migrations

Flyway, migrations lineares (`V1` a `V8` hoje), `ddl-auto: validate` — o schema nunca é gerado automaticamente
por Hibernate em nenhum ambiente; migration é a única fonte de verdade de schema.

| Migration | Conteúdo |
| --- | --- |
| V1 | `person` |
| V2 | `session` |
| V3 | `company` |
| V4 | `platform_admin` |
| V5 | `department` |
| V6 | `membership` |
| V7 | `membership_assignment` |
| V8 | `department_manager` |

**Regra de imutabilidade:** uma migration que já rodou contra um Postgres real (por exemplo, depois do primeiro
deploy em produção) nunca é editada — qualquer correção depois disso é uma migration nova. A exceção registrada
é a correção da `RI-05` (índice único em `lower(email)`): como `V1`/`V2` nunca chegaram a rodar contra nenhum
Postgres persistente (só testes manuais que não existem mais), a correção foi feita editando `V1` diretamente,
sem deixar uma `V3` órfã só para isso. Essa exceção não é um precedente geral — é específica daquele caso, e
está registrada como tal em `DECISOES-TECNICAS.md`.

## 7. Estratégia de testes

Dois níveis, cada um com um papel diferente — misturar os dois é o erro mais fácil de cometer aqui:

**Unitário (H2 + Mockito):** lógica de serviço isolada — `CompanyServiceTest`, `DepartmentServiceTest`,
`MembershipServiceTest`, `RegistrationServiceTest`, `AuthenticationServiceTest`, `SessionServiceTest`,
`PlatformAdminServiceTest`, `CnpjValidatorTest`, mais os testes dos dois `ArgumentResolver`. Rápido, roda sem
Docker, bom para regra de negócio pura (ex.: o algoritmo de dígito verificador de CNPJ, ou a prevenção de ciclo
em departamento).

**Integração (Testcontainers + Postgres real, `PostgresIntegrationTest`):** qualquer comportamento que depende
do Postgres de verdade — índice único parcial, `EXCLUDE USING gist`, índice funcional, e sobretudo as políticas
de RLS. **H2 não reproduz esse comportamento fielmente** (regra explícita em `CLAUDE.md`, seção 5) — um teste
unitário passando contra H2 não é evidência de que uma regra de RI/RLS está correta.

Esse nível de teste já pagou a própria existência: foi rodando a Etapa 1 contra Postgres real via Testcontainers
que se encontrou um bug real — uma conexão pooled cuja transação anterior tinha setado
`app.current_company_id` deixava `''` (string vazia, não `NULL`) para a próxima transação que não resetasse
essa variável, e `''::uuid` lança erro em vez de simplesmente não casar com a política de RLS. A correção
envolveu embrulhar o cast nas 4 políticas de RLS (V5–V8) com `nullif(current_setting(...), '')`. Um teste contra
H2 nunca teria pego isso, porque H2 não tem RLS.

**Ambiente local para rodar integração:** `podman` 5.8.9 rootless como backend de Testcontainers (sem `docker`
de sistema) — `systemctl --user start podman.socket`, `DOCKER_HOST` apontando para
`unix:///run/user/1000/podman/podman.sock`, e `TESTCONTAINERS_RYUK_DISABLED=true` (Ryuk não funciona sob podman
rootless; os containers ainda são limpos pelo shutdown hook da JVM).

## 8. Fluxo de decisão e documentação

A regra de ouro do projeto, em vigor desde 19/11/2026: **uma decisão só existe se estiver escrita.** Nunca em
chat sem registro, nunca só na cabeça de quem codou — essa regra existe porque a primeira rodada de decisões do
projeto foi tomada num chat, numa máquina à qual o fundador não tem mais acesso, e quase se perdeu.

Onde cada coisa vive:

- **`CLAUDE.md`** — ponto de entrada para qualquer IA ou pessoa nova; regras obrigatórias, mapa de módulos,
  mecanismos centrais, plano de etapas.
- **`docs/modelo-de-dados-v2.md`** — o modelo de dados original: entidades, decisões `DM-xx`, regras
  `RI-xx`/`RA-xx`, pendências `DA-xx`.
- **`docs/DECISOES-TECNICAS.md`** — toda decisão fechada a partir de 18/11/2026, com um código (reaproveitando
  `DM/RI/RA/DA` do v2, ou um `DEC-RH-xx` novo quando a decisão não estava prevista no v2). **Em caso de
  conflito com o v2, este documento vence** — ele existe justamente para corrigir e estender o que o v2 deixou
  em aberto.

Antes de criar uma tabela, regra ou endpoint novo: confira se já existe decisão registrada num dos dois
documentos técnicos. Se não existir, a regra é parar e perguntar ao fundador — nunca assumir.

## 9. CI/CD e ambiente de deploy

**Estado real em 20/11/2026: não existe nada disso ainda.** Não há pipeline de CI, não há Dockerfile de
aplicação, não há configuração de deploy no repositório. Esta seção documenta uma lacuna, não uma decisão
tomada — nada aqui deve ser lido como "é assim que vai funcionar", porque isso ainda não foi decidido nem
registrado em `DECISOES-TECNICAS.md`.

O que existe hoje é só o ambiente de desenvolvimento local:

- Maven 3.9.9 em `~/.local/opt/apache-maven-3.9.9` (sem `mvn` de sistema).
- JDK 21 completo (Temurin, com `javac`) em `~/.local/opt/jdk-21.0.13.1+2` — o `java-25-openjdk` do sistema é
  só JRE, sem compilador.
- `podman` rootless como backend de Testcontainers (seção 7).

Quando CI/CD for decidido, essa decisão (ferramenta, gatilho, ambiente de deploy) precisa entrar em
`DECISOES-TECNICAS.md` com um código próprio, e esta seção deve ser atualizada para refletir o que de fato
existe — não antes disso.

## 10. Plano de etapas de construção

Plano técnico (diferente do roadmap de produto do outro documento — ver a nota na seção 8 de
`01-visao-produto-arquitetura.md`):

| Etapa | Conteúdo | Status (21/11/2026) |
| --- | --- | --- |
| 0 | Ambiente (Maven/Docker) + correção da `RI-05` | `RI-05` corrigida no código; ambiente de CI/deploy ainda pendente |
| 1 | `company`, `platform_admin`, `department`, `membership`, `membership_assignment`, `department_manager`, `CompanyContext`, RLS | **Concluída e committada** (3 commits — ver seção 11) |
| MVP-1 | App desktop (Tauri) + Painel Arktall + ativação/convite por código + telas da base | Próxima — desenho em `docs/MVP-1-DESENHO-TECNICO.md` |
| MVP-2 | Mensageria simples (antiga Etapa 3) | Não iniciada |
| MVP-3 | Recrutamento (`job_opening`, `application`) (antiga Etapa 4) | Não iniciada |
| MVP-4 | Admissão como ponte (seção 8 do v2), para demonstração (antiga Etapa 5) | Não iniciada |
| 2 | Planos, assinaturas e controle de acesso (`DEC-RH-02`…`DEC-RH-23`) | **Adiada** (`DEC-RH-24`); Passos 0–1 feitos; dossiê em `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md` |
| Web | Versão web do mesmo app | Depois do MVP |

O plano foi reordenado em 21/11/2026 para priorizar um MVP usável (`DEC-RH-24`/`25`).

Cada etapa passa por uma rodada curta de decisão **antes** de ser codada — não se tenta fechar o detalhe de
todas as etapas futuras de uma vez só, por escolha explícita do fundador (19/11/2026).

**Resumo do que a Etapa 1 entregou de concreto:** migrations V3–V8; entidades e repositórios JPA; `CompanyService`
e `PlatformAdminService` (com validação de dígito verificador de CNPJ); `DepartmentService` (prevenção de
ciclo); `MembershipService` (contratar, promover, transferir, desligar — cada operação fechando e abrindo
vigências em `membership_assignment`/`department_manager` na mesma transação); os dois
`HandlerMethodArgumentResolver` de autorização; o `CompanyRlsFilter`; e os controllers REST correspondentes.
Verificado contra Postgres real via Testcontainers (não H2) — ver seção 7 para o bug real que isso pegou.

## 11. Como contribuir — ordem de leitura e ambiente local

**Ordem de leitura para quem é novo no projeto:**

1. Este documento e `01-visao-produto-arquitetura.md` — o porquê do produto e como o código é organizado.
2. `CLAUDE.md` — regras obrigatórias e o que confirmar antes de codar.
3. `docs/modelo-de-dados-v2.md` — o modelo de dados original.
4. `docs/DECISOES-TECNICAS.md` — toda decisão fechada desde então; vence em caso de conflito com o v2.

**Rodando o projeto localmente:**

```bash
export JAVA_HOME=~/.local/opt/jdk-21.0.13.1+2
~/.local/opt/apache-maven-3.9.9/bin/mvn test            # testes unitários (H2)
systemctl --user start podman.socket                     # backend de Testcontainers
~/.local/opt/apache-maven-3.9.9/bin/mvn verify           # inclui PostgresIntegrationTest
```

Nenhum `docker` de sistema é necessário — o `podman` rootless, configurado como descrito na seção 7, basta para
os testes de integração.
