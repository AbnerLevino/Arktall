# Arktall RH — Contexto do projeto para assistentes de IA

> Arktall RH é um produto da **Arktall Software**, empresa do próprio fundador. Não tem relação com nenhum
> empregador do fundador nem com outros projetos pessoais dele — não cite esse contexto aqui.
> Este arquivo é o ponto de entrada para qualquer assistente de IA (ou pessoa) trabalhando neste repositório.

## 0. Como começar

0. **Se existir `claudedoc.md` na raiz do repositório, leia-o logo depois deste arquivo.** É a passagem de
   contexto da última sessão de trabalho (análises, respostas do fundador, pendências, plano e ponto exato de
   retomada). Ele diz o que perguntar primeiro e qual passo vem a seguir. Dossiês de etapas adiadas ficam em
   `docs/` (ex.: `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md`).
1. Leia `docs/modelo-de-dados-v2.md` — o modelo de dados original (entidades, decisões `DM-xx`, regras `RI-xx`/
   `RA-xx`, pendências `DA-xx`).
2. Leia `docs/DECISOES-TECNICAS.md` — toda decisão fechada depois do v2. **Em caso de conflito, este arquivo
   vale mais que o v2** — ele existe justamente para corrigir e estender o que o v2 deixou em aberto.
3. Leia este arquivo até o fim antes de tocar em código.
4. Antes de criar uma tabela, regra ou endpoint novo: confira se já existe decisão registrada num dos dois
   documentos acima. Se não existir, **pare e pergunte ao fundador** — não assuma.

## 1. Por que este arquivo existe

A primeira rodada de decisões do projeto foi tomada num chat, numa máquina que o fundador não tem mais acesso —
quase se perdeu. A regra de ouro deste projeto, a partir de 2026-11-19, é: **uma decisão só existe se estiver
escrita**. Nunca em chat sem registro, nunca só na cabeça de quem codou.

- Toda decisão de arquitetura ou regra de negócio nova — mesmo pequena — é registrada em
  `docs/DECISOES-TECNICAS.md` no momento em que é tomada, com o código correspondente (`DM`/`RI`/`RA`/`DA` do
  v2, ou um novo código ali descrito) e o porquê.
- Nenhuma regra marcada "Proposta" no v2 vira "adotada" sem esse registro explícito.
- Ao final de cada etapa (seção 6), as decisões tomadas durante ela entram no doc antes de seguir pra próxima.

## 2. Visão do produto

Arktall RH — plataforma SaaS de RH com a ambição de unificar os sistemas de RH da empresa cliente: núcleo de
identidade e empresa, recrutamento, admissão como ponte (seção 8 do modelo v2), mensageria contextual e, depois,
entitlement por plano de assinatura versionado (`DEC-RH-02`…`DEC-RH-23`, adiado por `DEC-RH-24`).
**Foco atual: MVP usável** (`DEC-RH-25`) — recrutamento + admissão + mensageria simples, em app desktop
(`DEC-RH-26`). Admissão no MVP é para demonstração; dado real só depois de `DA-07`/`DA-08` e orientação jurídica.
Cobrança e gateway de pagamento ficam fora do sistema por decisão de produto; toda operação comercial é manual,
feita por `platform_admin`.

## 3. Stack e convenções

- Java 21, Spring Boot 3.3.4, PostgreSQL 16, Flyway, Spring Security Crypto (BCrypt) para senha, JJWT para
  access token.
- Interface: **Tauri 2 + React + TypeScript** (shadcn/ui + Tailwind) — app desktop para a empresa, web para o
  candidato (e para empresa com PC fraco), mesmas telas, mesma API (`DEC-RH-26`…`28`). Regras para funcionar em
  Fedora e Windows e trocar por Electron sem retrabalho: `docs/MVP-1-DESENHO-TECNICO.md` (seções 2–4).
- Monólito modular (`DM-01`), sem microsserviços.
- Código, nomes de tabela e de coluna em inglês — convenção já em uso em todo o código existente, nunca
  formalizada como decisão separada; se quiser travar isso formalmente, registrar em
  `docs/DECISOES-TECNICAS.md`.
- UUID como chave primária (`DM-08`); `TIMESTAMPTZ` para instantes, `DATE` para datas civis (`DM-09`); enum
  como `VARCHAR` + `CHECK` (`DM-07`).
- FKs compostas `(id, company_id)` entre tabelas de negócio (`DM-05`) — toda tabela nova de negócio carrega
  `company_id` e segue esse padrão.

## 4. Organização dos módulos (pacotes)

```
com.arktall.rh
  identity/      pessoa, sessão/refresh token, autenticação (existe)
  platform/      platform_admin — administração das empresas clientes (Etapa 1)
  company/       company, department, department_manager (Etapa 1)
  membership/    membership, membership_assignment (Etapa 1)
  shared/        exceções, CompanyContext / autorização por recurso

apps/            (MVP-1, ainda não criado)
  ui/            todas as telas (React); nunca importa Tauri — usa a interface Platform
  desktop/       moldura Tauri 2
  web/           mesma ui/ publicada como site
```

Regras: controller sem lógica de negócio nem acesso direto a repository; um módulo não acessa o interior de
outro módulo; sem dependência circular.

## 5. Mecanismos centrais já decididos

- **Sessão sem empresa**: o access token carrega só `personId`. Não existe passo de "selecionar empresa" no
  login. Toda ação que acontece "dentro" de uma empresa leva `companyId` na própria URL do recurso, e é
  autorizada por requisição (`CompanyContext`, ver `docs/DECISOES-TECNICAS.md`) — nunca por um contexto
  guardado em sessão.
- **RLS como defesa em profundidade**: Row Level Security no Postgres isola dado de uma empresa do de outra,
  como camada extra atrás do filtro explícito por `company_id` que o código já faz. RLS nunca decide quem pode
  fazer o quê dentro da mesma empresa — isso é sempre regra de aplicação (`RA-xx`).
- **Três checagens independentes por requisição** (`DEC-RH-09`): (1) empresa existe e `company.status = ACTIVE`;
  (2) vínculo e papel do usuário (`@RequireRole`); (3) direito da empresa à funcionalidade (`@RequireFeature`,
  `FeatureAccessService` — Etapa 2, adiada: no MVP a terceira checagem não existe e toda empresa `ACTIVE` usa tudo). Acesso a uma feature = features de base ∪ plano vigente ∪ concessões válidas.
- **Estado comercial é derivado, nunca guardado na empresa** (`DEC-RH-03`): `company.status` é só operacional
  (`ACTIVE`/`SUSPENDED`/`CLOSED`); "tem assinatura vigente?" se responde pelas vigências de `subscription`.
- **Histórico só de acréscimo**: vigência fecha, nunca é reescrita; composição de plano publicada é imutável
  (`plan_version`); concessões e status guardam autor e motivo.
- **Testes de regra específica do Postgres** (índice parcial, `EXCLUDE USING gist`, índice funcional) precisam
  rodar contra um Postgres real via Testcontainers — H2 não reproduz esse comportamento fielmente.

## 6. Plano de etapas

Reordenado em 2026-11-21 (`DEC-RH-24`/`25`/`26`): foco num MVP usável. As etapas do MVP levam o prefixo `MVP-`;
os números antigos ficam entre parênteses porque decisões já registradas os citam.

| Etapa | Conteúdo | Status |
| --- | --- | --- |
| 0 | Ambiente (Maven/Docker) + correção da RI-05 | RI-05 corrigida; testes rodam local (podman); CI/deploy pendente |
| 1 | `company`, `platform_admin`, `department`, `membership`, `membership_assignment`, `department_manager`, `CompanyContext`, RLS | Concluída (`2191f6c`, `4502fc0`; ajustes do Passo 1 da Etapa 2 em `7afdf1e`) |
| MVP-1 | App desktop (Tauri) + Painel Arktall + ativação por código + convite de equipe + Primeiros passos + telas da base (`DEC-RH-27`…`35`) | **Próxima** — desenho técnico em `docs/MVP-1-DESENHO-TECNICO.md`; falta a rodada da seção 9 de lá |
| MVP-2 | Mensageria simples (antiga Etapa 3) — antes do recrutamento, porque `application` cria conversa contextual na mesma transação | Não iniciada |
| MVP-3 | Recrutamento (`job_opening`, `application`) (antiga Etapa 4) | Não iniciada |
| MVP-4 | Admissão (seção 8 do v2) (antiga Etapa 5) — para demonstração; dado real só depois de `DA-07`/`DA-08` e orientação jurídica | Não iniciada |
| 2 | Planos, assinaturas e controle de acesso por funcionalidade (`DEC-RH-02`…`23`) | **Adiada** (`DEC-RH-24`). Passos 0–1 feitos; dossiê em `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md` |
| Web | Versão web do mesmo app (mesmas telas) | Depois do MVP |

Cada etapa passa por uma rodada curta de decisão **antes** de ser codada (igual foi feito para a Etapa 1),
registrada em `docs/DECISOES-TECNICAS.md` — não se tenta fechar o detalhe de todas as etapas futuras de uma vez
só, por escolha explícita do fundador (2026-11-19).
