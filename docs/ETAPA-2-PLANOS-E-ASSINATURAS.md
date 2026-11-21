# Etapa 2 — Planos, assinaturas e controle de acesso (dossiê completo)

> **Status: ADIADA** por decisão do fundador em 2026-11-21 (`DEC-RH-24`) — o foco passou a ser um MVP usável
> (recrutamento + admissão + mensageria simples, com app desktop). Este arquivo guarda **tudo** o que foi
> analisado, comparado e decidido sobre a Etapa 2, para retomar sem perder nada.
>
> **Como retomar:** leia este arquivo inteiro → `docs/DECISOES-TECNICAS.md` (seções "Revisão de entitlement —
> 2026-11-21" e "Implementação do Passo 1 da Etapa 2") → bloco "Entitlement por plano" da seção 4 de
> `docs/modelo-de-dados-v2.md`. Depois, confira a seção 11 abaixo ("Antes de retomar") e siga o plano da seção 8
> a partir do **Passo 2**.
>
> **O que já existe em código:** Passos 0 (docs) e 1 (V3 `CLOSED` definitivo, V4 uma linha por concessão de
> `platform_admin`, V9 `company_status_change`) — commits `756c79f` e `7afdf1e`. Esses servem ao MVP também.
>
> **Enquanto a Etapa 2 não existir:** toda empresa `ACTIVE` usa tudo (não há checagem de funcionalidade). Isso é
> intencional no MVP. Quando a Etapa 2 entrar com empresas já cadastradas, uma migration de backfill cria as
> assinaturas delas, com autor e motivo explícitos (`DEC-RH-23`).
>
> Este arquivo nasceu como `claudedoc.md` (passagem de contexto da sessão de 21/11) e foi movido para cá quando a
> etapa foi adiada. As seções 1–8 e 10 são o registro original daquela sessão; "Próximo passo" (seção 9) foi
> substituída pela seção 11.

---

## 1. Como a sessão aconteceu

1. O plano original da Etapa 2 (6 tabelas: `feature`, `plan`, `plan_feature`, `subscription`,
   `company_feature_grant`, `plan_change_request`) estava "com decisões fechadas" desde 20/11.
2. Em 21/11 o fundador pediu uma **análise arquitetural crítica, sem implementar nada**, cobrindo versionamento,
   teste gratuito, estados de empresa/assinatura, cancelamento com acesso limitado, concessões, autorização,
   integridade, migração de `company_module`.
3. O assistente inspecionou código, migrations e docs, entregou a análise (resumida nas seções 2–5 abaixo) e uma
   lista de 10 decisões pendentes.
4. O fundador respondeu as 10 (seção 6). Com isso foram consolidadas 22 decisões (D1–D22), registradas em
   `docs/DECISOES-TECNICAS.md` como `DEC-RH-02` a `DEC-RH-23`.
5. Antes de dormir, o fundador pediu este arquivo + atualização de `CLAUDE.md` e dos demais docs (Passo 0 do
   plano). Nenhum código, migration ou teste foi alterado. Commitado depois como `756c79f`.

## 2. Diagnóstico do sistema atual (o que o código tem de verdade)

- **`company_module` nunca existiu em código nem em migration** — só em documentação (decisão de 19/11, superada
  em 20/11). Não há dado a migrar. A Etapa 2 é greenfield.
- Nenhum entitlement existe no código: qualquer funcionário ativo de empresa `ACTIVE` usa tudo.
- `company.status` (V3): `ACTIVE`/`SUSPENDED`/`CANCELED`, nasce `ACTIVE`. `CompanyService.changeStatus` troca sem
  motivo, autor ou histórico (endpoint `PATCH /api/companies/{companyId}/status`, só `platform_admin`).
- `CompanyContextArgumentResolver` (monta o contexto de empresa a cada requisição) faz numa peça só: empresa
  `ACTIVE` + vínculo `EMPLOYEE` aberto + papel do `@RequireRole`. Empresa não-`ACTIVE` não acessa nada, nem
  `GET /api/companies/{id}`.
- `CompanyRlsFilter` (liga o isolamento RLS no banco) só seta `app.current_company_id` em rotas
  `/api/companies/{uuid}/...`. Fora delas, tabelas com RLS aparecem vazias (falha fechado).
- `platform_admin` (V4): `person_id` é `UNIQUE`; reconceder zera `revoked_at` → a segunda concessão apaga o
  histórico da primeira.
- Não existe `audit_log` (só proposto na seção 8 do v2).

**Problemas encontrados no modelo proposto de 20/11:**
P1 `plan_feature` mutável muda retroativamente o que o cliente contratou · P2 `subscription.status` redundante com
`valid_to` · P3 vigência em `DATE` é ambígua para troca no meio do dia/duas trocas no dia/fuso · P4 granularidade
misturada (`DATE` × `TIMESTAMPTZ`) · P5 autores inconsistentes (`platform_admin` × `person`), faltam motivo,
quem encerrou, quem revogou · P6 `plan_change_request` exigia membership (pedido por telefone não cabia) e não
ligava à assinatura resultante · P7 feature só booleana (sem quotas) · P8 feature sem leitura × escrita (impede
"acesso limitado") · P9 preço no `plan` também muda retroativamente.

**Contradições encontradas (todas resolvidas pelas decisões D1–D22):** RA-20 × vontade de manter acesso após
cancelamento; `subscription.status` × vigência por datas; RI-21/RA-14 pensadas em `DATE` × RA-19 por instante;
teste self-service × RA-18/PA-05 (resolvido: teste será criado por vendas); `company_module` tratado como algo a
migrar; `DECISOES-TECNICAS.md` citava "funcionários da Data System" como `platform_admin` — erro, o Arktall RH
não tem relação com o empregador do fundador (corrigido).

## 3. Versionamento — os 4 eixos usam mecanismos diferentes

| Eixo | Mecanismo |
|---|---|
| Software | SemVer + tag git por deploy. Versionar API (`/v1`) só quando houver cliente externo. |
| Banco | Flyway linear; migration imutável a partir do **deploy zero = primeiro dado real de cliente** (D21). Antes disso, editar migration é permitido (precedente RI-05). |
| Comercial | `plan` (família) + `plan_version` imutável após publicada (D4). Cliente só muda de versão por ação explícita (nova assinatura). |
| Regras de negócio / arquitetura | `DECISOES-TECNICAS.md` com códigos; decisão antiga vira `SUPERADA por X`, nunca é apagada. Regras de cálculo (folha/férias, futuro) terão motor de regras com vigência — outro mecanismo. |

Catálogo de `feature` vive em migration (o código referencia as chaves). Chave nunca é reutilizada; feature
descontinuada ganha `deprecated_at`.

## 4. Modelos comparados e por que foram escolhidos

- **Teste gratuito:** comparado (1) assinatura `kind=TRIAL` × (2) concessões temporárias. Recomendado (1):
  exclusividade com o pago garantida pela RI-21, "está em teste?" é uma linha, composição/limites versionados numa
  `plan_version`, conversão visível no histórico, "um teste por empresa" vira índice parcial; concessões viram
  mecanismo de venda e perdem o sentido de exceção. **Mas o teste inteiro ficou para o futuro (D13)** — quando
  entrar, é migration aditiva (coluna `kind` em `subscription`, `valid_to` obrigatório para TRIAL).
- **Snapshot de features por assinatura** (`subscription_feature`) foi avaliado e descartado em favor de
  `plan_version`: duplicaria a composição em cada contrato; negociação individual já é coberta por `GRANT`.
- **Bloqueio × concessão:** conceitos diferentes. Bloqueio total = `company.status = SUSPENDED`. Bloqueio de uma
  feature só, se um dia existir, nasce em tabela separada (`company_feature_restriction`) — nunca um `type=DENY`
  na tabela de concessões (viraria "união menos negações" com precedência).
- **ADDON depois do fim da assinatura:** (a) ligado à assinatura e morre com ela × (b) independente. Escolhido (a)
  (D10).
- **RLS nas consultas entre empresas:** (a) função `SECURITY DEFINER` que só devolve sim/não × (b) tirar RLS das
  tabelas e documentar × (c) papel de banco de leitura pública. Escolhido (a) (D16, confirmado em 21/11).

## 5. Pontos de análise que continuam valendo (para Etapa 4 e além)

- **Expiração acontece pelo relógio, sem transação rodando.** Qualquer "ao expirar, faça X" exige agendador.
  Por isso a regra é preferir estado **derivado no momento da leitura** (ex.: vaga visível só se a empresa tem o
  direito agora) em vez de efeitos colaterais.
- **O candidato não é funcionário da empresa**, mas candidatar-se depende do direito *da empresa*. Por isso o
  `FeatureAccessService` precisa funcionar só com `companyId`, sem vínculo do usuário — justifica a separação das
  três checagens.
- **A listagem de vagas para o candidato cruza empresas e vai bater no RLS** (afeta `job_opening` na Etapa 4,
  independente de entitlement). Precisa de solução decidida no início da Etapa 4.
- **Cache de entitlement:** não usar na Etapa 2. Se um dia usar, o cache guarda o `valid_to` da resposta e é
  invalidado nas operações de admin — cache por TTL simples liberaria acesso depois de cancelado.
- `btree_gist` exige `CREATE EXTENSION`; em Postgres gerenciado pode precisar de privilégio — checar no provedor.
- Padronizar 404 para quem não tem vínculo (hoje `CompanyNotFound` × `NotAuthorized` diferem; risco baixo com UUID).

## 6. Respostas do fundador (21/11) às 10 perguntas

| # | Pergunta | Resposta do fundador |
|---|---|---|
| 1 | Teste self-service ou por vendas? | **Criado por vendas.** RA-18 fica intacta. |
| 2 | Quando o teste entra? | **Futuro pendente**, não é necessário na Etapa 2. |
| 3 | Limites do teste? | **Futuro pendente**, assunto estratégico. |
| 4 | Sem assinatura, o que a empresa pode? | Quer que **consulte vagas e receba candidaturas**; perguntou se isso ajuda (uso no teste com o RH) ou se perderia clientes por ser liberal demais. Ver resposta abaixo. |
| 5 | Empresa `CLOSED` exporta dados? | Dados não são do Arktall, só ficam nos servidores; perguntou se a lei obriga exportar. Ver pesquisa abaixo. Visão "bem lá pra frente". |
| 6 | ADDON morre com a assinatura? | **Sim.** |
| 7 | V3 já rodou em Postgres persistente? | "Provavelmente não"; pediu pesquisa nos commits. Contou o plano de mercado (ver abaixo). |
| 8 | RLS no lado do candidato | "Vamos documentar"; perguntou o benefício. Ver resposta abaixo. |
| 9 | Planos por migration ou tela de admin? | **Ambos no MVP.** |
| 10 | `platform_admin` reconcedido | **Uma linha por concessão** (não perder histórico). |

Sobre as contradições, o fundador disse: a ideia evoluiu; decisões antigas valem só onde não conflitam com o que
foi decidido agora.

### Resposta do assistente à pergunta 4 (recomendação, decisão final fica para a Etapa 4)
Liberar sem limite publicar vaga + receber candidatura depois do cancelamento entrega de graça a parte mais
valiosa (recrutamento) e piora a experiência do candidato, que é usuário global do Arktall. Mas manter algo
funcionando é alavanca de retorno ("você tem 12 candidaturas novas, reative para avaliar"). Meio-termo
recomendado:
- consulta de vagas e candidaturas anteriores ao cancelamento: liberada, sem prazo;
- vagas que já estavam abertas seguem recebendo candidaturas por uma **carência** (ex.: 30 dias), calculada pela
  data de fim da assinatura (sem job: visível se `agora < fim + carência`); depois somem para o candidato;
- criar vaga nova e mover candidato no funil: bloqueado.
Na Etapa 2 isso só exige o conceito de **feature de base** (D8) e features separadas em leitura/escrita (D9).

### Resposta à pergunta 5 (pesquisa LGPD — não é parecer jurídico, confirmar com advogado)
- O Arktall é **operador** dos dados de RH de cada empresa; o cliente é **controlador** (operador trata em nome
  do controlador, segue instruções dele — guia da ANPD).
- A LGPD **não tem artigo que obrigue o operador a devolver os dados** no fim do contrato (diferente do GDPR
  europeu). Art. 16: término do tratamento → eliminação, salvo exceções (ex.: obrigação legal). A ANPD diz que a
  lei não exige contrato controlador–operador, mas recomenda.
- **Na prática a exportação é quase obrigatória:** o cliente-empregador precisa guardar documentos trabalhistas
  por anos; apagar sem permitir exportar o deixa descumprindo isso e pode gerar responsabilidade conjunta.
- Portabilidade (art. 18, V) é direito do titular contra o controlador, ainda não regulamentada pela ANPD.
- **Implicação arquitetural:** como `person` é global, **o Arktall é controlador do perfil global da pessoa**
  (identidade + vitrine da DA-05) e operador dos dados de cada empresa. Encerrar empresa = exportar e depois
  eliminar o que tem o `company_id` dela; a pessoa continua. DM-05 torna isso viável.
- Fontes: ITS Rio "A Portabilidade na LGPD"; ANPD "Guia de Agentes de Tratamento" 2ª versão; Lei 13.709/2018
  (Planalto); Aurum, arts. 17–22 comentados; Jus.com.br, direito à eliminação; parecer AGU 00056/2025 sobre a ANPD.

### Resposta à pergunta 7 (commits e plano de mercado)
- V3–V8 nasceram juntas no commit `2191f6c` (20/11) e nunca foram alteradas; não há configuração de deploy no
  repo; testes usam H2 (Flyway desligado) ou Postgres efêmero do Testcontainers.
- **Ressalva:** há um PostgreSQL de sistema ativo no notebook (porta 5432). Ele **rejeitou** as credenciais
  padrão do app (`arktall`/`arktall`) — sugere que o app nunca rodou nele, mas não prova. Confirmação pendente:
  o fundador roda `! pkexec -u postgres psql -l`; se não houver banco `arktall_rh`, V3 e V4 podem ser editadas.
- Plano de mercado do fundador: MVP funcionando → postar sobre a empresa e vídeos do sistema → medir interesse →
  infraestrutura → prospecção + marketing. **O assistente concordou** (valida interesse antes de pagar infra) e
  sugeriu: (1) definir antes de postar o que conta como interesse (ex.: X pedidos de demonstração em Y semanas);
  (2) "teste criado por vendas" casa com o CTA "peça uma demonstração/teste"; (3) deploy zero = primeiro dado real
  de cliente, não o primeiro servidor — ambiente de vídeo pode ser recriado a partir de semente.

### Resposta à pergunta 8 (benefício de documentar a exceção de RLS)
RLS é proteção invisível. Documentar evita (1) alguém "consertar" depois e a listagem de vagas do candidato
voltar vazia sem erro, e (2) alguém supor que RLS protege uma tabela que não protege e deixar de filtrar por
`company_id`. Recomendação: opção (a) — `subscription`/`company_feature_grant` mantêm RLS como todas as outras, e
a única exceção documentada é a função `company_has_feature(company_id, feature_key, instante)` em
`SECURITY DEFINER`, que só devolve booleano.

## 7. O que ainda está pendente

**Confirmações rápidas:** todas respondidas em 21/11 — `DEC-RH-17` opção (a) aprovada; V3/V4 editáveis
(`psql -l` sem `arktall_rh`); mudança para o mesmo status rejeitada; `CLOSED` definitivo (empresa que volta é
cadastro novo, CNPJ liberado). Ver `docs/DECISOES-TECNICAS.md`.

**Para a Etapa 4 (recrutamento):** carência pós-cancelamento (prazo; conteúdo das candidaturas novas visível ou
só contagem); destino de candidaturas em andamento e conversas contextuais quando a empresa perde o direito;
solução de RLS para a listagem de vagas do candidato; quando a vitrine da DA-05 aparece para outra empresa (já
estava pendente).

**Futuro (estratégico):** teste gratuito (D13), limites/quotas (`plan_version_limit`), janela e formato de
exportação LGPD em empresa `CLOSED` (D20), meta de interesse do marketing, CI/CD e deploy.

## 8. Plano de implementação (aprovado como direção; cada passo = um commit)

| Passo | Conteúdo | Migrations |
|---|---|---|
| 0 | Documentação: registrar D1–D22, marcar superadas, atualizar v2, CLAUDE.md e doc de engenharia | — **(feito, `756c79f`)** |
| 1 | Ajustes da Etapa 1: V3 `CLOSED` no lugar de `CANCELED`; V4 uma linha por concessão + `revoked_by`; tabela `company_status_change`; `changeStatus` exige motivo; ajustar testes | edita V3, V4; cria V9 **(feito em 21/11 — ver seção 10)** |
| 2 | Catálogo: `module`, `feature` (`is_base`, `deprecated_at`) com semente das features de base da Etapa 1; `plan`, `plan_version`, `plan_version_feature` com uma versão inicial provisória semeada; endpoints admin (criar plano, versão rascunho, publicar, aposentar); versão publicada imutável | V10, V11 |
| 3 | `subscription` com `btree_gist` + `EXCLUDE` sobre `tstzrange`; `SubscriptionService` (cria, troca, cancela) com `FOR UPDATE` na empresa e `Clock`; endpoints em `/api/companies/{companyId}/subscriptions` | V12 |
| 4 | `company_feature_grant` com `EXCLUDE` por feature; troca de plano encerra ADDON da assinatura e o admin os carrega explicitamente | V13 |
| 5 | `plan_change_request` (registro pelo admin; efetivação separada, RA-21) | V14 |
| 6 | Função `company_has_feature`; `FeatureAccessService`; anotação `@RequireFeature`; erros tipados (`FEATURE_NOT_ENTITLED`). Nenhum endpoint atual passa a ser barrado (todos são features de base) | V15 |
| 7 | Testes de integração no Postgres real: sobreposição rejeitada; troca concorrente serializada; versão publicada imutável; ADDON encerra com a assinatura; concessão expirada/revogada; `SUSPENDED` bloqueia mesmo com plano; RLS fecha e a função só devolve booleano | — |

Toolchain local (já instalado, sem sudo): JDK 21 em `~/.local/opt/jdk-21.0.13.1+2` (exportar `JAVA_HOME`),
Maven em `~/.local/opt/apache-maven-3.9.9/bin/mvn`, podman rootless como backend do Testcontainers
(`systemctl --user start podman.socket`, `DOCKER_HOST=unix:///run/user/1000/podman/podman.sock`,
`TESTCONTAINERS_RYUK_DISABLED=true`).

## 9. Próximo passo

Substituída pela seção 11 quando a etapa foi adiada.

## 10. O que foi alterado nesta sessão (Passo 0)

- `claudedoc.md` (este arquivo) — novo.
- `CLAUDE.md` — seção 0 aponta para este arquivo; seções 2, 5 e 6 atualizadas.
- `docs/DECISOES-TECNICAS.md` — nova seção "Revisão de entitlement — 2026-11-21" (`DEC-RH-02`…`DEC-RH-23`);
  notas de `SUPERADA` nas decisões antigas; "Data System" removido.
- `docs/modelo-de-dados-v2.md` — bloco de entitlement reescrito; RI-21, RA-04, RA-19, RA-20 (revogada), RA-22
  nova; `company.status` com `CLOSED`.
- `docs/Arktall RH - Docs/02-engenharia-software.md` — status de empresa e tabela de etapas.

### Passo 1 (21/11, mesma sessão do fundador, depois do commit `756c79f`)
- `V3` editada: `CLOSED` no lugar de `CANCELED`. `V4` editada: sem `UNIQUE (person_id)`, índice único parcial
  `ux_platform_admin_active_person`, coluna `revoked_by` + `CHECK`s. `V9` nova: `company_status_change` com RLS.
- `CompanyStatus.CLOSED`; `CompanyStatusChange` + repositório; `CompanyService.create` grava a linha de criação e
  `changeStatus` exige motivo, trava a empresa (`findByIdForUpdate`) e grava o histórico;
  `GET /api/companies/{companyId}/status-history`.
- `CompanyRlsContext` extraído do `CompanyRlsFilter` (aplica `app.current_company_id` na transação).
- `PlatformAdminContext` carrega `platformAdminId`; `PlatformAdminService.grant` sempre cria linha nova,
  `revoke` grava quem revogou; `reactivate` removido.
- Testes: unitários ajustados + 3 novos de integração (uma concessão ativa por pessoa com histórico; `CANCELED`
  rejeitado e `CLOSED` aceito; histórico de criação/mudança com autor e isolado por RLS; CNPJ único só entre não
  encerradas). `CLOSED` definitivo (`CompanyClosedException`). `mvn verify`: 62 testes, todos passando.
- Detalhes registrados em `docs/DECISOES-TECNICAS.md` ("Implementação do Passo 1 da Etapa 2").

## 11. Antes de retomar

1. Reler as pendências da seção 7 — algumas podem ter sido decididas durante o MVP (ex.: RLS da listagem de
   vagas do candidato, carência pós-cancelamento — ambas dependem do recrutamento, que entra no MVP).
2. Conferir se o MVP criou funcionalidades novas: cada uma vira uma `feature` no catálogo (Passo 2), e as que
   devem continuar valendo sem assinatura viram features de base (`DEC-RH-09`).
3. Se já houver empresa com dado real (deploy zero, `DEC-RH-22`), migrations V3–V9 são imutáveis: tudo vira
   migration nova, e entra o backfill de assinaturas (`DEC-RH-23`).
4. Rodada curta de decisão com o fundador (nomes e composição dos planos ainda não são definitivos,
   `DEC-RH-18`), registrar em `docs/DECISOES-TECNICAS.md`, e então Passo 2.
