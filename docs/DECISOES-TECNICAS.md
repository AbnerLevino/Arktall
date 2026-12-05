# Arktall One (antes "Arktall RH") — Decisões técnicas e de negócio (continuação do Modelo de Dados v2)

> Este arquivo existe porque a primeira rodada de decisões do projeto foi tomada num chat que não está mais
> acessível — só sobreviveu no `docs/modelo-de-dados-v2.md` que o fundador conseguiu exportar. Para não repetir
> isso, toda decisão fechada a partir de 2026-11-18 é registrada aqui, com o código correspondente do documento
> original quando se aplica (DM/RI/RA/DA) ou um código novo `DEC-RH-xx` quando é uma decisão nova, ainda não
> prevista no v2.
>
> Status possíveis: `DECIDIDO`, `EM ABERTO` (aguardando resposta do fundador), `BLOQUEADO` (depende de outra
> decisão ainda em aberto), `PROPOSTA` (recomendação do assistente aguardando confirmação do fundador; não vira
> código sem confirmação registrada aqui).

## Fechadas

### RI-08 — Reaplicação a vaga · `DECIDIDO` (2026-11-18)
A unicidade de `application (job_opening_id, membership_id)` deixa de ser total e passa a ser um **índice único
parcial**, no mesmo padrão já usado na RI-04: só considera candidaturas cujo `stage` ainda não é `HIRED` nem
`REJECTED`. Uma pessoa pode se candidatar de novo à mesma vaga depois que a candidatura anterior foi encerrada.

### DA-03 — Row Level Security no Postgres · `DECIDIDO` (2026-11-18)
RLS adotado desde a Etapa 1 (company/membership), como segunda camada de isolamento, além do `company_id` e das
FKs compostas (DM-05). Entra no design das migrations de `company`, `department` e `membership` desde o início —
não fica para depois.

### Ciclo em `department.parent_department_id` · `DECIDIDO` (2026-11-18)
Validação de ciclo fica na aplicação (nova regra `RA-15`): antes de salvar `parent_department_id`, o serviço
percorre a cadeia de pais do departamento alvo e rejeita se o departamento que está sendo definido como pai já
aparecer nela (ou se o próprio departamento aparecer, ou seja, auto-referência direta).

### DEC-RH-01 — Vínculo simultâneo em mais de uma empresa · `DECIDIDO` (2026-11-19)
Descartada a checagem de colisão de horário. Múltiplos vínculos simultâneos (ex.: histórico tipo freelancer, uma
pessoa com vínculo em mais de uma empresa ao mesmo tempo) já são suportados pela RI-04 como está — ela só limita
um vínculo aberto *por empresa*, nunca globalmente. Não entra campo de horário nem validação de carga horária em
`membership` nem em `employment_contract` por causa disso. "Lugares diferentes" (filiais) de uma mesma empresa já
são cobertos por `department` (hierarquia de filiais/departamentos dentro da mesma empresa) — não precisa de
modelagem nova.

### Mecanismo de contexto de empresa na sessão · `DECIDIDO` (2026-11-19)
Não existe passo de "selecionar empresa" no login; o access token continua carregando só `personId`, como já está
hoje no código (`AccessTokenService`). A resolução de "em qual empresa" uma ação ocorre é por recurso, não por
sessão:
- **Lado candidato** (listar vagas abertas, ver as próprias candidaturas) não tem escopo de empresa — é visão da
  pessoa sobre a plataforma inteira, filtrada por `personId`/`membership_id` dela, nunca por um "contexto ativo".
- **Lado funcionário/RH** (cadastrar vaga, ver candidatos de uma vaga, gerir departamento) sempre leva o
  `company_id` no próprio recurso da URL (ex.: `/api/companies/{companyId}/job-openings`), e o backend autoriza
  checando, a cada request, se a pessoa autenticada tem vínculo `EMPLOYEE` ativo (com o papel certo) *naquela*
  empresa — sem nada de contexto ambiente guardado em token ou header. Mesmo padrão que GitHub usa para
  organização: a org não está no token, está na URL, e a permissão é conferida a cada chamada.
- Consequência para a Etapa 1: todo controller de `company`/`membership`/`department` nasce com `companyId` no
  path, e os serviços recebem um `AuthorizationGuard` (ou nome equivalente — nome final a definir no código) cuja
  função é, dado o `personId` do token e o `companyId` do recurso, confirmar que existe `membership` ativo com o
  papel exigido antes de deixar a operação seguir.

### DA-06 — Confirmação das regras "Proposta" da seção 5 · `DECIDIDO` (2026-11-19)
Confirmadas como estão no modelo v2, sem alteração: `RI-01` (parte da data de contratação obrigatória), `RI-03`
(desligamento não anterior à contratação), `RI-04` (um vínculo aberto por empresa), `RI-09`, `RI-10`, `RI-11`,
`RI-12`, `RI-14` (mesma empresa nos dois lados de participante/conversa/mensagem/departamento/gerente/criador de
vaga — todas decorrem de `DM-05`), e `RI-13` na parte "mesma empresa" (a unicidade já era de Contexto).

### RI-15 — Limite de caracteres por mensagem · `DECIDIDO` (2026-11-19)
Confirmado em 10.000 caracteres, como proposto.

### RA-05 — Estágio final do funil é imutável · `DECIDIDO` (2026-11-19)
Confirmado: `HIRED` e `REJECTED` nunca voltam para outro estágio. Um erro de RH não edita o estado antigo — gera
uma ação nova (reabrir a vaga, nova candidatura). Histórico de funil permanece confiável para auditoria sem
precisar de uma tabela de histórico de estágio.

### RA-16 — Autorização para operar vaga e funil (nova, não prevista no v2) · `DECIDIDO` (2026-11-19)
Só `membership` com papel `HR` ou `ADMIN` pode criar `job_opening` ou mover o `stage` de uma `application`.
`MANAGER` e `MEMBER` nunca podem, mesmo sendo do mesmo departamento da vaga. Mesma checagem de autorização por
recurso da seção "Mecanismo de contexto de empresa" acima.

### RA-17 — Autorização para iniciar conversa DIRECT/GROUP (nova, não prevista no v2) · `DECIDIDO` (2026-11-19)
Qualquer `membership` do tipo `EMPLOYEE` pode iniciar conversa `DIRECT` ou `GROUP` com qualquer outro `EMPLOYEE`
da mesma empresa, sem restrição de departamento ou papel. `RA-03` (candidato só participa de conversa contextual
da própria candidatura) continua valendo sem mudança.

### DA-04 — Papel único por vínculo · `DECIDIDO` (2026-11-19)
Confirmado: v1 mantém `membership.role` como uma coluna única (`MEMBER`, `MANAGER`, `HR`, `ADMIN`), sem tabela de
múltiplos papéis. Revisitar só se a necessidade real aparecer.

### DA-05 — Histórico entre empresas · `DECIDIDO` (2026-11-19)
Isolamento total para o que é sensível, mas com uma vitrine de experiência profissional liberada: dado sensível de
RH (`end_reason`, salário, qualquer avaliação futura, documentos) nunca atravessa `company_id` — fica só com a
empresa que gerou o dado. Mas o **histórico profissional básico** da pessoa — em quais empresas trabalhou, qual
cargo, por quanto tempo (`company`, `job_title`, `start_date`/`end_date` de vínculos `EMPLOYEE` já encerrados ou
atuais) — pode ser visto por outras empresas, funcionando como um currículo da própria pessoa. É dado da pessoa,
não dado confidencial da empresa que a contratou.
- Ainda em aberto, mas não bloqueia a Etapa 1: **quando** essa vitrine aparece para a empresa B — só quando a
  pessoa se candidata a uma vaga de B (mais restrito), ou em qualquer busca de perfil (mais aberto, tipo rede
  social de currículos)? Fica para decidir na Etapa 4 (recrutamento), quando o endpoint de visualização de
  candidato for desenhado.

### RI-05 — Estratégia de correção da migration · `DECIDIDO` (2026-11-19)
As migrations `V1`/`V2` nunca rodaram em nenhum Postgres persistente — só em testes manuais que não existem mais.
Por isso a correção da RI-05 (índice único em `lower(email)`) edita `V1__create_person_table.sql` diretamente, sem
criar uma `V3`, e sem deixar histórico de migration órfão. Isso só se aplica a essa correção específica; qualquer
migration futura que já tiver rodado num Postgres real (ex.: depois do primeiro deploy) passa a ser imutável.

### Ator de administração de plataforma (novo, não previsto no v2) · `DECIDIDO` (2026-11-19)
> **Parcialmente superada em 2026-11-21:** `company.status` passa a ser `ACTIVE`/`SUSPENDED`/`CLOSED`
> (`DEC-RH-02`), `company_module` nunca existiu e foi substituído por plano/assinatura, e `platform_admin` passa a
> ter uma linha por concessão (`DEC-RH-19`).

Criada uma tabela nova, `platform_admin`, fora do `membership` — marca quem é staff da plataforma (o fundador e
as pessoas da Arktall Software que ele autorizar — texto corrigido em 2026-11-21; a versão anterior citava por
engano outra empresa), com permissão para criar empresa cliente, mudar `company.status`
(`ACTIVE`/`SUSPENDED`/`CANCELED`) e gerenciar `company_module` (habilitar/desabilitar módulo por cliente — ligado
à DM-11, já que essa é uma decisão comercial de quem vende o produto, não do `ADMIN` do próprio cliente).
Estrutura: `id`, `person_id` (FK para `person`, único — reaproveita a identidade global, não cria login
separado), `granted_by` (FK para `person`, quem concedeu), `granted_at`, `revoked_at` (nulo = ainda ativo; permite
remover acesso de plataforma sem apagar a conta da pessoa). Entra na Etapa 1, junto de `company`, porque sem isso
não existe ninguém autorizado a criar a primeira empresa pela API.

### Validação de CNPJ · `DECIDIDO` (2026-11-19)
`company.tax_id` valida o dígito verificador do CNPJ na criação (algoritmo público conhecido), não só o formato
de 14 dígitos. Rejeita CNPJ inventado na hora do cadastro do cliente.

### Bloqueio por company.status · `DECIDIDO` (2026-11-19)
> **Atualizada em 2026-11-21:** `CANCELED` sai de `company.status` e dá lugar a `CLOSED` (`DEC-RH-02`). Continua
> valendo que qualquer status diferente de `ACTIVE` bloqueia a empresa inteira.

`SUSPENDED` e `CANCELED` bloqueiam igualmente o uso do sistema pelos funcionários daquela empresa. O
`AuthorizationGuard` (ver "Mecanismo de contexto de empresa") passa a checar `company.status = ACTIVE`, além do
vínculo em si, antes de autorizar qualquer operação dentro daquela empresa.

### company_module na criação da empresa · `SUPERADA` (2026-11-19 → superada em 2026-11-20/21)
> `company_module` nunca chegou a existir em código nem em migration. O princípio "nada é concedido
> automaticamente" continua valendo para `subscription` e `company_feature_grant`.

Nenhum módulo é habilitado automaticamente quando `platform_admin` cria uma empresa cliente. Habilitar
`company_module` é sempre uma ação manual do `platform_admin`, porque depende da assinatura que o cliente
comprou (quais módulos, não só recruitment) — não existe módulo "de graça" por padrão. Modelar o plano de
assinatura em si (um conjunto de módulos vendidos junto) fica para depois; por ora `company_module` continua
sendo habilitado módulo por módulo, como já estava em DM-11.

### department_manager — ciclo de vida (resolve a RA-13) · `DECIDIDO` (2026-11-19)
`department_manager` deixa de ser um par de IDs fixo e ganha `assigned_at` (obrigatório) e `unassigned_at`
(opcional; nulo = atribuição ativa agora). Dois gatilhos, ambos no mesmo `MembershipService` e na mesma
transação da mudança que os causa:
- **Rebaixamento** (role sai de `MANAGER`, vínculo continua ativo): fecha (`unassigned_at = now()`) todas as
  linhas daquele `membership_id`. A linha não é apagada — fica como histórico de "foi gerente de X, de
  `assigned_at` a `unassigned_at`", visível só na experiência/perfil da própria pessoa (liga com a vitrine da
  `DA-05`), nunca mais aparece numa consulta de "gerente atual" do lado da empresa.
- **Desligamento** (`end_date` preenchido em `membership`): mesma coisa — fecha `department_manager` (e qualquer
  outra relação ativa equivalente) na mesma transação do desligamento. Documentos e auditoria continuam no banco;
  só o que é "ativo no sistema de RH daquela empresa" deixa de existir. Combina com a leitura do fundador: "não
  faz sentido ele ter relações ou perfil ativo no sistema de RH" depois de desligado.
- Toda consulta de autorização (`RA-01`, "deve ser funcionário com papel MANAGER") passa a filtrar
  `unassigned_at IS NULL`.

### DA-01 — Histórico de lotação trazido para a Etapa 1 · `DECIDIDO` (2026-11-19)
Resolvida antecipadamente (o documento original previa "antes do módulo de folha, no mais tardar"; o fundador
decidiu trazer para a Etapa 1 pelo mesmo princípio do `department_manager` acima). Nova tabela
`membership_assignment`: `id`, `company_id`, `membership_id` (FK composta), `job_title`, `department_id`
(nullable, FK composta para `department`), `assigned_at`, `unassigned_at` (nulo = vigência atual).
- `membership.job_title` e `membership.department_id` continuam existindo como estava no modelo v2 — mas passam
  a ser um **cache da vigência atual**, não a fonte da verdade. Toda promoção, transferência de departamento ou
  mudança de cargo faz, na mesma transação, pelo `MembershipService`: fecha a vigência aberta em
  `membership_assignment` (`unassigned_at = now()`), insere a nova vigência, e atualiza
  `membership.job_title`/`department_id` para refletir o valor novo. Isso evita reescrever toda consulta que já
  lê `membership.job_title`/`department_id` direto, e ainda ganha o histórico completo.
- Mesma regra de visibilidade da `DA-05`: vigências encerradas aparecem na experiência/perfil da própria pessoa,
  nunca como estado ativo do lado da empresa.
- Quando `employment_contract` existir (Etapa 5), a seção 8.1 do modelo v2 já prevê que `job_title` passa a vir
  da vigência do contrato — `membership_assignment` não é substituído por isso, continua sendo o histórico de
  cargo/departamento; `employment_contract` adiciona salário e carga horária por cima, sem duplicar o que já
  está aqui.

### Entitlement: planos e assinatura substituem módulo por cliente (supera DM-11) · `DECIDIDO` (2026-11-20)
> **Parcialmente superada em 2026-11-21** pela seção "Revisão de entitlement — 2026-11-21" abaixo: `plan_feature`
> mutável dá lugar a `plan_version`/`plan_version_feature` (`DEC-RH-05`), `RA-04` passa a incluir features de base
> (`DEC-RH-09`), e as concessões ganham motivo, autor, vigência e vínculo com a assinatura (`DEC-RH-11`). Continuam
> valendo: feature como unidade de controle, `module` só organizacional, as três checagens independentes e o
> princípio de nada automático.

A visão comercial mudou: o Arktall RH não vai vender módulo por módulo — vai vender planos comerciais (ex.:
Basic, Platina, Enterprise; nomes e composição ainda não fechados, não são o ponto decidido aqui) que embrulham
um conjunto de funcionalidades. Isso muda o papel de `module`: deixa de ser a unidade vendida e passa a ser só
agrupamento organizacional do catálogo (menu/UI), sem participar mais da autorização. Seis peças substituem
`company_module`:
- **`feature`** — a unidade de controle de acesso de fato, mais fina que módulo (ex.: `recruitment.job_posting`,
  `payroll.payslip_generation`), agrupada por `module` só para organização.
- **`plan`** — o kit comercial vendido: `key`, `name`, `reference_price` (ver decisão de preço abaixo), `active`.
- **`plan_feature`** — quais features cada plano inclui. Chave composta `(plan_id, feature_id)`.
- **`subscription`** — qual plano cada empresa tem, com vigência no tempo, no mesmo padrão de
  `employment_contract` (`RI-16`/`RA-14`): trocar de plano fecha a vigência atual e abre uma nova, nunca
  sobrepondo (nova regra `RI-21`). Mantém histórico completo de qual plano a empresa teve e quando.
- **`company_feature_grant`** — concessão de uma feature a uma empresa fora do plano. Cobre tanto addon vendido à
  parte quanto cortesia/concessão administrativa num único mecanismo (campo `type`: `ADDON` ou `GRANT`), para não
  duplicar estrutura por uma diferença que é só de intenção.
- **`plan_change_request`** — pedido de upgrade/downgrade feito pela própria empresa cliente (ver decisão de
  registro do pedido, abaixo).

`RA-04` é revisado: o acesso a uma feature passa a ser checado por `(plan_feature do plan da subscription
vigente) ∪ (company_feature_grant ativo e não expirado)`, numa guarda de autorização própria
(`FeatureAccessGuard` ou nome equivalente a definir no código), separada da checagem de empresa ativa
(`AuthorizationGuard`/`company.status`) e da permissão individual do usuário (papel dentro da empresa). As três
continuam sendo checagens independentes, compostas a cada uso — não uma guarda só.

Isso supera a `DM-11` original ("Entitlement por módulo em `company_module`") e a decisão "company_module na
criação da empresa" (2026-11-19) listada acima. O princípio de fundo — nada é concedido automaticamente, toda
concessão é ação manual do `platform_admin` — se mantém; só o objeto muda de `company_module` para
`subscription`/`company_feature_grant`.

### Processo comercial de troca de plano · `DECIDIDO` (2026-11-20)
> **Parcialmente superada em 2026-11-21:** `RA-20` foi **revogada** (`DEC-RH-04`); `RA-19` foi esclarecida e passa a
> valer por instante, não por dia (`DEC-RH-07`); `plan.reference_price` vai para `plan_version` (`DEC-RH-06`);
> `plan_change_request` aceita pedido registrado pelo admin e liga à assinatura resultante (`DEC-RH-20`). Continuam
> valendo: `RA-18`, `RA-21`, sem cobrança nem gateway no sistema, sem CRM embutido.

Decisões sobre como a troca de plano funciona na prática, fechadas junto com a revisão de entitlement acima:
- **Execução (`RA-18`, nova).** Só `platform_admin` cria, troca ou cancela a `subscription` de uma empresa. Não
  existe autoatendimento de execução — a empresa cliente vem pelo site, fala com o time de vendas, e a
  implementação (criação da empresa, primeira assinatura) é sempre manual, do mesmo jeito que já é hoje para
  `company_module`.
- **Pedido do cliente (`plan_change_request`).** A empresa cliente vê, dentro do próprio sistema, as opções de
  plano (upgrade e downgrade) com preço de referência e quais features cada um inclui, e pode registrar
  interesse. Isso fica salvo num nível intermediário de detalhe — quem pediu (`requested_by_membership_id`), pra
  qual plano, quem do time ficou responsável (`assigned_to_platform_admin_id`), uma nota livre (`note`), e o
  resultado final (`outcome`: `CONVERTED`/`DECLINED`/`NO_RESPONSE`). Decisão explícita de **não** construir um
  CRM completo (funil de estágios, histórico de múltiplos contatos) dentro do Arktall RH: se essa necessidade
  crescer, nasce como produto CRM separado, quando o fundador decidir focar nesse mercado — não escondido dentro
  do módulo de entitlement.
- **Preço (`plan.reference_price`).** `plan` ganha um valor de referência, mostrado ao cliente na tela de
  opções junto com as features incluídas. Não cobra nada automaticamente — é só indicativo; o valor real de cada
  contrato é negociado fora do sistema.
- **Cobrança e gateway de pagamento.** Fora do sistema, por completo. Nenhuma integração com meio de pagamento,
  nenhum ciclo de cobrança calculado pelo Arktall RH — contrato, nota fiscal e cobrança continuam tratados fora,
  como já é hoje para o resto do comercial.
- **Vigência da troca (`RA-19`, nova).** Toda troca de plano vale a partir do dia em que o `platform_admin`
  executa a ação — sem agendamento para data futura. Consequência direta de não haver ciclo de cobrança no
  sistema: não existe "fim de ciclo" para o sistema calcular, então a data de efetivação é sempre a data da
  própria ação.
- **Cancelamento (`RA-20`, nova).** Cancelar a assinatura vigente muda `company.status` para `CANCELED` na mesma
  transação, bloqueando a empresa inteira — reaproveita a regra já existente de bloqueio por `company.status`
  (não cria um bloqueio separado só por feature).

## Revisão de entitlement — 2026-11-21

Origem: análise arquitetural crítica pedida pelo fundador em 2026-11-21 (sem implementação), seguida das respostas
dele às 10 perguntas pendentes. A análise completa, as alternativas comparadas e as respostas estão em
`docs/ETAPA-2-PLANOS-E-ASSINATURAS.md` (antes `claudedoc.md`). Princípio declarado pelo fundador: a ideia evoluiu, e decisões anteriores
só valem onde não conflitam com estas. Na passagem de contexto, as decisões abaixo aparecem como `D1`…`D22`
(`DEC-RH-02` = `D1`, e assim por diante).

### DEC-RH-02 — `company.status` só operacional · `DECIDIDO` (2026-11-21)
`company.status` passa a ser `ACTIVE`, `SUSPENDED` (bloqueio administrativo: fraude, abuso, ordem legal,
inadimplência decidida fora do sistema) ou `CLOSED` (empresa encerrada, entra no ciclo de exportação/eliminação de
`DEC-RH-21`). `CANCELED` sai: cancelamento é um fato da assinatura, não da empresa. Toda mudança de status grava
motivo, autor (`platform_admin`) e instante numa tabela de histórico (`company_status_change`). **Por quê:** o status
antigo misturava estado operacional com comercial, e mudava sem rastro. A V3 é editada se nunca tiver rodado num
Postgres persistente (ver `DEC-RH-22`); senão, migration nova.

### DEC-RH-03 — Estado comercial derivado · `DECIDIDO` (2026-11-21)
"A empresa tem assinatura vigente?" nunca é guardado na empresa: é derivado de `subscription` no instante atual.
Termos: **cadastrada** = existe a linha (nunca é apagada); **ativa/suspensa/encerrada** = `company.status`;
**sem assinatura** = nenhuma vigência contém o instante atual; **assinatura vigente** = a vigência contém o
instante atual; **cancelada** = encerrada antes do prazo por ação de alguém; **expirada** = encerrada pelo prazo.
Reativação = nova assinatura (nunca reabrir a antiga); identidade, vínculos e histórico ficam intactos.

### DEC-RH-04 — RA-20 revogada · `DECIDIDO` (2026-11-21)
Cancelar a assinatura só encerra a vigência. `company.status` não muda; a empresa continua `ACTIVE` e, sem
assinatura, fica só com as features de base (`DEC-RH-09`). **Por quê:** cancelar assinatura não deve equivaler a
suspender a empresa; isso impediria o acesso limitado e a reativação simples.

### DEC-RH-05 — Plano versionado · `DECIDIDO` (2026-11-21)
`plan` vira a família comercial (`key` estável, `name`). A composição fica em `plan_version` (`plan_id`, `version`,
`published_at`, `retired_at`) + `plan_version_feature`. Versão publicada é **imutável**; só rascunho
(`published_at` nulo) é editável. `subscription` aponta para `plan_version_id`. Mudar um cliente do Basic v1 para
o v2 = encerrar a assinatura e abrir outra, por ação explícita. **Por quê:** com `plan_feature` mutável, editar um
plano mudaria retroativa e silenciosamente o que todos os clientes contrataram. Alternativa descartada: copiar
features em cada assinatura (`subscription_feature`) — duplica a composição; negociação individual já é `GRANT`.

### DEC-RH-06 — Preço de referência na versão · `DECIDIDO` (2026-11-21)
`reference_price` sai de `plan` e vai para `plan_version`, pelo mesmo motivo de `DEC-RH-05`. Continua só
indicativo; nada é cobrado pelo sistema.

### DEC-RH-07 — Vigências por instante, intervalo semiaberto · `DECIDIDO` (2026-11-21)
`subscription` e `company_feature_grant` usam `valid_from`/`valid_to` em `TIMESTAMPTZ`, com semântica `[início, fim)`
(`valid_to` nulo = sem fim). `RI-21` passa a ser `EXCLUDE USING gist (company_id WITH =, tstzrange(valid_from,
valid_to, '[)') WITH &&)`. `RA-19` é esclarecida: vale do **instante** da operação, e trata do início das vigências
(não proíbe um fim já conhecido). `RA-14` (encerrar "na véspera") continua só para `employment_contract`, que é por
data civil. **Por quê:** `DATE` deixa ambígua a troca no meio do dia, quebra com duas trocas no mesmo dia e depende
de fuso.

### DEC-RH-08 — Sem `subscription.status` · `DECIDIDO` (2026-11-21)
Vigente = instante atual dentro da vigência. Entram `end_reason` (`REPLACED`, `CANCELED`; expiração pelo prazo fica
com `end_reason` nulo e `valid_to` no passado), `ended_at`, `ended_by_platform_admin_id`, `note`. **Por quê:** status
e `valid_to` eram duas fontes de verdade que podiam se contradizer.

### DEC-RH-09 — RA-04 revisada: features de base · `DECIDIDO` (2026-11-21)
Acesso a uma feature = empresa `ACTIVE` **e** (feature de base ∪ `plan_version_feature` da assinatura vigente ∪
`company_feature_grant` válida). Feature de base (`feature.is_base = true`) vale para toda empresa ativa, com ou sem
assinatura — é o que define o "acesso limitado" depois de um cancelamento. As três checagens continuam
independentes: empresa (`CompanyContext`), usuário (`@RequireRole`), funcionalidade (`@RequireFeature` +
`FeatureAccessService`). A checagem de feature funciona só com `companyId`, sem vínculo do usuário, porque o lado
do candidato também depende do direito da empresa. Também é chamada nos serviços para escritas disparadas fora de
um controller. Erros tipados: `COMPANY_NOT_ACTIVE`, `NOT_AUTHORIZED`, `FEATURE_NOT_ENTITLED`. Sem cache na Etapa 2.

### DEC-RH-10 — Features em leitura e escrita; chaves estáveis · `DECIDIDO` (2026-11-21)
Onde importa, a feature é separada em leitura e gestão (ex.: `recruitment.job_opening.read` ×
`recruitment.job_opening.manage`). Chave nunca é reutilizada; feature descontinuada recebe `deprecated_at`, nunca é
apagada. Catálogo de features vive em migration Flyway (o código referencia as chaves).

### DEC-RH-11 — Concessões: ADDON morre com a assinatura · `DECIDIDO` (2026-11-21)
`company_feature_grant` mantém `type` `ADDON`/`GRANT`. `ADDON` tem `subscription_id` obrigatório e termina junto com
a assinatura; numa troca de plano o admin carrega os addons explicitamente para a nova. `GRANT` (cortesia,
liberação administrativa, inclusive temporária) é independente. Toda concessão tem `reason` obrigatório,
`granted_by_platform_admin_id`, vigência (`DEC-RH-07`), `revoked_at`, `revoked_by_platform_admin_id`,
`revoke_reason`. `EXCLUDE` impede duas concessões válidas da mesma feature para a mesma empresa ao mesmo tempo.
Teste gratuito **não** é representado por concessões (ver `DEC-RH-14`).

### DEC-RH-12 — Bloqueio por feature fica fora · `DECIDIDO` (2026-11-21)
Conceder e bloquear são conceitos diferentes. Bloqueio total é `SUSPENDED`. Se um dia for preciso bloquear uma
feature específica, nasce numa tabela separada (`company_feature_restriction`), nunca como `type = DENY` em
`company_feature_grant`. Possibilidade futura, não requisito.

### DEC-RH-13 — Teste criado por vendas · `DECIDIDO` (2026-11-21)
Não há autocadastro de empresa nem teste self-service. Teste, quando existir, é criado por `platform_admin` como
qualquer assinatura — `RA-18` e o princípio de nada automático (PA-05) continuam intactos.

### DEC-RH-14 — Teste gratuito e limites: futuro · `EM ABERTO` (2026-11-21)
Fora da Etapa 2, por decisão do fundador; limites são assunto estratégico. Direção registrada para quando entrar:
teste = assinatura com `kind = TRIAL` apontando para uma versão de um plano de teste, `valid_to` obrigatório, um
teste por empresa (índice parcial); limites em `plan_version_limit`, aplicados com lock na operação que consome o
limite, com erro tipado `LIMIT_REACHED`. Entrar depois é migration aditiva, sem retrabalho.

### DEC-RH-15 — Concorrência e relógio · `DECIDIDO` (2026-11-21)
Toda operação de assinatura e concessão trava a linha da empresa (`SELECT … FOR UPDATE`) antes de ler e gravar —
serializa por empresa e evita erro cru da constraint. O instante das operações vem de um `Clock` injetado na
aplicação. Uma vigência só pode ter o encerramento preenchido uma vez; plano e início não são editados (nova regra
de aplicação `RA-22`).

### DEC-RH-16 — Rotas de admin sob a empresa · `DECIDIDO` (2026-11-21)
Endpoints de assinatura, concessão e pedido de troca ficam em `/api/companies/{companyId}/...` (exigindo
`PlatformAdminContext`), para o `CompanyRlsFilter` aplicar o RLS da única empresa tocada.

### DEC-RH-17 — Exceção de RLS para consulta entre empresas · `DECIDIDO` (2026-11-21)
`subscription` e `company_feature_grant` mantêm RLS como as demais tabelas de negócio. A única exceção é uma
função `company_has_feature(company_id, feature_key, instante)` em `SECURITY DEFINER`, que devolve só um booleano
— para consultas que cruzam empresas (lado do candidato). **Benefício de documentar:** evita que alguém "corrija"
depois e a listagem do candidato volte vazia sem erro, e evita supor que RLS protege algo que não protege.
Confirmado pelo fundador em 2026-11-21 (opção (a)); alternativa descartada: tirar RLS das duas tabelas. A listagem de vagas do
candidato (Etapa 4) tem o mesmo problema com `job_opening` e precisa ser decidida no início da Etapa 4.

### DEC-RH-18 — Planos por migration e por API de admin · `DECIDIDO` (2026-11-21)
No MVP, existem os dois caminhos: semente por migration (catálogo de features e uma versão inicial de plano,
marcada como provisória) e endpoints de admin para criar plano, montar versão rascunho, publicar e aposentar.
Nomes e composições comerciais não são definitivos.

### DEC-RH-19 — `platform_admin`: uma linha por concessão · `DECIDIDO` (2026-11-21)
Sai `UNIQUE (person_id)`; entra índice único parcial em `person_id` onde `revoked_at IS NULL`, e a coluna
`revoked_by` (FK para `person`, mesmo padrão de `granted_by`). Reconceder cria uma linha nova. **Por quê:** reconceder zerava `revoked_at` e apagava o histórico.

### DEC-RH-20 — `plan_change_request` revisado · `DECIDIDO` (2026-11-21)
Campos: `company_id`, `requested_plan_id` (a família, não a versão — a versão é escolhida na efetivação),
`requested_by_membership_id` (opcional), `recorded_by_platform_admin_id` (opcional; um dos dois é obrigatório),
`assigned_to_platform_admin_id`, `note`, `outcome`, `resolved_at`, `resulting_subscription_id`
(obrigatório quando `outcome = CONVERTED`). Na Etapa 2 só existe o registro pelo admin; a tela de planos e o pedido
pelo cliente ficam para depois. `RA-21` continua valendo.

### DEC-RH-21 — LGPD: operador e controlador · `DECIDIDO` como princípio (2026-11-21)
O Arktall RH é **operador** dos dados de RH de cada empresa cliente (controladora) e **controlador** do perfil
global da pessoa (identidade e vitrine da `DA-05`). A LGPD não obriga o operador, por artigo explícito, a devolver
dados no fim do contrato (art. 16 trata de eliminação após o término, com exceções), mas na prática a exportação é
necessária porque o cliente-empregador tem obrigações de guarda trabalhista. Empresa `CLOSED` passa por janela de
exportação e depois eliminação dos dados com o `company_id` dela; a pessoa continua existindo. Prazo, formato e
termos contratuais ficam para o futuro e para orientação jurídica. Pesquisa e fontes em `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md`.

### DEC-RH-22 — Deploy zero e imutabilidade de migrations · `DECIDIDO` (2026-11-21)
> **Confirmado em 2026-11-21:** `psql -l` no PostgreSQL local do notebook não mostrou banco `arktall_rh` — V3 e
> V4 foram editadas no Passo 1 (ver "Implementação do Passo 1" abaixo).

"Deploy zero" é o **primeiro dado real de cliente**, não o primeiro servidor — ambiente de demonstração (vídeos,
marketing) pode ser recriado a partir de semente. Antes do deploy zero, migrations podem ser editadas (precedente
da `RI-05`). Nos commits, V3–V8 nasceram juntas em `2191f6c` e nunca foram alteradas; falta confirmar que o
PostgreSQL local do notebook não tem banco `arktall_rh` antes de editar V3 e V4.

### DEC-RH-23 — Limpeza de resíduos · `DECIDIDO` (2026-11-21)
Corrigida a menção a outra empresa na decisão do `platform_admin`; resíduos de `company_module` marcados como
superados. Não há dado de `company_module` a migrar (a tabela nunca existiu). Regra para o futuro: se houver empresas
no momento do deploy da Etapa 2, uma migration de backfill cria as assinaturas delas, com autor e motivo explícitos.

### Implementação do Passo 1 da Etapa 2 · `DECIDIDO` (2026-11-21)
Detalhes fechados ao codar `DEC-RH-02` e `DEC-RH-19` (V3 e V4 editadas, V9 nova):
- **`company_status_change`** segue o dicionário do v2: a criação da empresa grava a primeira linha
  (`from_status` nulo, `to_status = ACTIVE`, motivo fixo "Empresa cadastrada", autor = admin que cadastrou).
  Como `POST /api/companies` não tem `companyId` na URL, o `CompanyService` aplica o contexto de RLS da empresa
  recém-criada pelo `CompanyRlsContext` (componente que faz o `set_config` de `app.current_company_id`, extraído do
  `CompanyRlsFilter` para ser reutilizável). A tabela tem RLS como as demais.
- **Autor** em `company_status_change` é `platform_admin.id` (a concessão ativa, não a pessoa). Por isso
  `PlatformAdminContext` passou a carregar `platformAdminId` além de `personId`.
- **`granted_by`/`revoked_by` de `platform_admin` continuam apontando para `person`**, não para `platform_admin`:
  a primeira concessão é semeada à mão, sem um `platform_admin` anterior para referenciar. `CHECK` garante que
  `revoked_at` e `revoked_by` são preenchidos juntos.
- **`changeStatus`** exige motivo (não vazio), trava a empresa com `SELECT … FOR UPDATE` antes de ler o status
  atual (`DEC-RH-15`) e grava o histórico na mesma transação. Novo endpoint de leitura:
  `GET /api/companies/{companyId}/status-history` (só `platform_admin`).
- **Mudar para o mesmo status é rejeitado** (409, `CHECK (from_status IS DISTINCT FROM to_status)` no banco) — uma
  linha de histórico "ACTIVE → ACTIVE" não registraria nada. Confirmado pelo fundador.
- **`CLOSED` é definitivo** (confirmado pelo fundador): é o encerramento do cadastro da empresa com o Arktall.
  Nenhuma mudança de status sai de `CLOSED` (409). Se a empresa voltar, é cadastrada de novo como empresa nova —
  por isso o CNPJ passa a ser único só entre empresas não encerradas (`ux_company_tax_id` parcial, `WHERE status
  <> 'CLOSED'`), e o cadastro antigo fica intacto com o mesmo CNPJ. Parada temporária que pode ser retomada com o
  mesmo cadastro usa `SUSPENDED`.

## Mudança de foco para o MVP — 2026-11-21

### DEC-RH-24 — Etapa 2 adiada; foco em MVP usável · `DECIDIDO` (2026-11-21)
Planos, assinaturas e controle de acesso por funcionalidade (Etapa 2) saem da frente. O fundador avaliou que o
projeto vinha fechando regras de negócio cada vez mais finas antes de existir algo para usar; o foco agora é um MVP
em que se possa mexer, amadurecendo as regras conforme o desenvolvimento. Tudo o que foi discutido da Etapa 2 fica
em `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md` (dossiê completo, com plano e pendências) e nas decisões `DEC-RH-02`…`23`
acima, que **continuam valendo** — só a implementação foi adiada. Passos 0 e 1 já feitos ficam. **Consequência:**
no MVP, toda empresa `ACTIVE` usa todas as funcionalidades (comportamento atual do código).

### DEC-RH-25 — Escopo do MVP · `DECIDIDO` (2026-11-21)
O MVP tem as duas faces do produto — a de pessoas e a burocrática: **recrutamento** (vagas, candidatura, funil
do RH), **admissão** (candidato aprovado vira funcionário, com dados e documentos) e **mensageria simples**
(conversa entre RH e candidato). Mais as telas da base já construída na Etapa 1 (empresa, departamentos,
funcionários). Cada parte passa pela rodada curta de decisão antes de ser codada (regra da seção 6 do `CLAUDE.md`).
Admissão no MVP é para **uso de demonstração**: antes de receber dado real de cliente, precisa das validações já
previstas (`DA-07` retenção de documentos, `DA-08` armazenamento dos arquivos, orientação jurídica — seção 8 do v2).

### DEC-RH-26 — Interface: app desktop primeiro, web depois · `DECIDIDO` (2026-11-21; framework fechado em `DEC-RH-27`)
A primeira interface é um **aplicativo desktop** (janela), e depois uma versão web. **Por quê:** o Arktall RH nasce
da ambição de unificar os sistemas da empresa — a empresa usar só ele para os processos de RH — e o fundador quer
essa presença de aplicativo instalado desde o início. Requisitos: framework moderno, interface limpa e bonita, e
migração para a web sem reescrever as telas. O backend não muda: o app é cliente da mesma API REST.
- **Escolhido (`DEC-RH-27`):** Tauri 2 + React + TypeScript. As telas são web (React), o
  Tauri as empacota numa janela nativa usando o navegador embutido do sistema — app leve, e a versão web depois é o
  mesmo código de telas publicado num servidor. Biblioteca de componentes a decidir junto (ex.: shadcn/ui +
  Tailwind).
- Alternativas consideradas: **Electron** (mesma migração para web, mais maduro, mas app bem mais pesado);
  **Flutter** (desktop e web, mas Dart e a versão web não se comporta como site comum); **Avalonia/.NET** (C#, web
  ainda experimental); **JavaFX** (Java, mas não migra para web — descartado pelo requisito).

### DEC-RH-27 — Tauri 2, preparado para Windows e para trocar por Electron · `DECIDIDO` (2026-11-21)
Moldura do app desktop: **Tauri 2**, com telas em React + TypeScript (shadcn/ui + Tailwind). Condição do
fundador: tem que funcionar em **Fedora e Windows**, com testes nos dois, e o terreno pronto para migrar para
**Electron** sem retrabalho. Como (detalhe em `docs/MVP-1-DESENHO-TECNICO.md`, seções 2–4): todas as telas num
pacote `apps/ui` que não sabe onde roda; tudo que é "do computador" passa por uma interface única `Platform`
(com implementação web e Tauri; Electron = uma implementação nova); nenhuma regra de negócio em Rust; só plugins
oficiais; app fala com o backend só por HTTP; build mirando o WebKit; fonte empacotada; Playwright em Chromium e
WebKit; instalador de Windows gerado e testado no GitHub Actions; teste manual em Windows antes de cada entrega.
**Por quê Tauri e não Electron:** app leve (PC fraco é comum em empresa pequena); o risco de diferença entre
motores é tratado pelas medidas acima, e a troca continua barata.

### DEC-RH-28 — Canais e conta global · `DECIDIDO` (2026-11-21)
- **Empresa:** canal principal é o **app desktop** (foco, só o Arktall aberto, notificações e arquivos do
  sistema); a **web** é alternativa para quem tem computador fraco ou não pode instalar.
- **Candidato:** canal principal é a **web** (ninguém instala programa para se candidatar); também pode usar o
  desktop, por gosto.
- **Conta única e global** (`person`, já existente): quem se candidatou um dia usa a mesma conta como
  funcionário, em qualquer empresa e em qualquer canal. O perfil não é exclusivo de nenhum canal.
- As mesmas telas (`apps/ui`) servem os dois canais.

### DEC-RH-29 — Ativação da empresa por código · `DECIDIDO` (2026-11-21)
Sem e-mail. Fechado o contrato, a Arktall faz o **cadastro completo** da empresa no **Painel Arktall** e gera um
**código de ativação** (ex.: `ARK-7K3Q-9XPM-2D4F`), entregue ao cliente como a Arktall quiser. O cliente instala o
app (ou abre a web), entra com a conta dele ou cria uma, digita o código e **vira `ADMIN` da empresa**; depois cai
em **Primeiros passos**, que pode seguir sozinho ou com ajuda. O código **ativa a empresa e o primeiro admin, não
o computador** — em outro computador basta entrar com a conta. Código de uso único, com validade, guardado só como
hash, revogável e regerável no Painel, com registro de quem ativou e quando. Desenho técnico:
`company_activation_code` em `docs/MVP-1-DESENHO-TECNICO.md` (5.1–5.3). Detalhes em aberto na seção 9 de lá.

### DEC-RH-30 — Entrada na equipe por convite com código · `DECIDIDO` (2026-11-21)
Todos têm conta antes de entrar numa empresa, inclusive o primeiro admin. Para entrar na equipe, a pessoa **cria a
conta (ou entra) e aceita o código de convite da empresa**. Fluxo pensado pelo fundador: o `ADMIN` convida o
**RH**, e o RH configura a estrutura da empresa (departamentos, equipe). O convite é **um código por pessoa**, com
o papel (e opcionalmente departamento e cargo) definidos por quem convidou, uso único e validade — não um código
único reaproveitável da empresa, que daria entrada a qualquer um se vazasse. Aceitar cria o vínculo `EMPLOYEE` (ou
converte o vínculo `CANDIDATE` já aberto, pela RI-04). Desenho técnico: `company_invite`.

### DEC-RH-31 — Transparência para o candidato · `DECIDIDO` (2026-11-21; implementa no MVP-3)
O candidato **nunca fica no escuro**: vê a linha do tempo da candidatura (em que fase está), é avisado quando a
fase muda, e o encerramento é sempre comunicado — inclusive a reprovação. Na reprovação, o RH **não é obrigado** a
escrever: escolhe entre uma **mensagem padrão** ou **escrever a própria**. Exige histórico de mudança de fase da
candidatura (a `RA-05` já garante que fase final não volta).

### DEC-RH-32 — Perfil global básico no MVP; candidatos em geral · `DECIDIDO` (2026-11-21)
O perfil global entra no MVP só com o básico: dados pessoais, experiência profissional (a vitrine da `DA-05`) e
links externos (ex.: GitHub, portfólio). Público: **candidatos em geral, para todas as vagas e empresas** (comércio,
indústria, administrativo, tecnologia) — o perfil não é desenhado para um segmento só.

### DEC-RH-33 — Rede profissional: futuro · `REGISTRADO PARA O FUTURO` (2026-11-21)
Visão do fundador para o perfil global, **fora do MVP**: virar uma rede profissional própria (sem copiar o
LinkedIn) — posts que engajem, mostrar projetos de forma prática (estrutura de pastas e código dentro do Arktall,
com link para o GitHub se o recrutador quiser), e o processo seletivo transparente como diferencial (o candidato
sabe se passou de fase, se está perto da entrevista). Ponto de atenção registrado: rede social exige moderação,
combate a spam, armazenamento e massa de usuários; e a vitrine de código atende vagas de tecnologia, enquanto o
público é geral (`DEC-RH-32`). Decidir escopo e público quando entrar.

### DEC-RH-34 — Definição de pronto do MVP · `DECIDIDO` (2026-11-21)
O MVP está pronto quando **a história do vídeo funciona de ponta a ponta**: a Arktall cria a empresa e o código →
o admin ativa e segue os Primeiros passos → convida o RH → o RH abre uma vaga e compartilha o link → o candidato se
cadastra pela web e se candidata → o RH move o candidato no funil e conversa com ele → reprova (com aviso) ou
contrata → o contratado preenche a ficha e envia documentos → o RH valida → a pessoa vira funcionária. O que não
aparece nessa história vai para a lista de futuro.

### DEC-RH-35 — Painel Arktall e princípios de tela · `DECIDIDO` (2026-11-21)
- **Painel Arktall** no mesmo app, visível só para `platform_admin`: empresas (lista, status), cadastro completo,
  códigos de ativação.
- **Princípios de tela:** (1) a tela fala de tarefas, não de tabelas — nunca "vínculo"/"membership"; (2) a tela
  inicial mostra o que precisa da atenção da pessoa; (3) tela vazia ensina; (4) cada pessoa vê só o que pode fazer;
  (5) processo longo vira passo a passo; (6) troca de empresa só aparece para quem tem mais de uma. Objetivo: a
  pessoa seguir sozinha, rápido, sem precisar aprender o sistema.

### Rodada do MVP-1 — 2026-11-22

### DEC-RH-36 — MVP com escopo enxuto, mas completo e caprichado · `DECIDIDO` (2026-11-22)
Escopo pequeno **não** quer dizer entregar algo simples. O que entra no MVP entra completo, sem atalho
(cadastro que funciona de verdade, regras e validações inteiras) e com um visual bem-feito. Motivo do fundador:
metade do sistema já está pensada e documentada, então o MVP não precisa ser um rascunho. Na prática, as
perguntas da rodada se respondem pelo que o sistema precisa para funcionar, e não pelo mínimo possível.

### DEC-RH-37 — Códigos curtos amarrados a mais um dado · `DECIDIDO` (2026-11-22)
- Código de ativação e de convite: **5 caracteres** sorteados (alfabeto sem confundíveis, seção 5.2 do desenho
  técnico), uso único, **validade de 7 dias**.
- Como 5 caracteres dão só ~33 milhões de combinações (~25 bits), o código **nunca vale sozinho**:
  - **ativação = raiz do CNPJ (os 8 primeiros caracteres, "metade" do CNPJ) + código**;
  - **convite = código + e-mail da conta igual ao e-mail que o RH digitou ao convidar** (nenhum e-mail é enviado;
    só se compara).
- Limite de tentativas erradas por conta (5 a cada 15 min) e um limite geral do endpoint.

### DEC-RH-38 — Quem convida para a equipe · `DECIDIDO` (2026-11-22)
`ADMIN` e `HR` geram convites; **só o `ADMIN` convida outro `ADMIN`**.

### DEC-RH-39 — "Lembrar de mim" já no MVP · `DECIDIDO` (2026-11-22)
Entra no MVP, nos dois canais (desktop construído primeiro). Marcado = refresh token guardado (desktop: cofre do
sistema pela porta `Platform`; web: armazenamento persistente), validade de 30 dias (`refresh-token-ttl-days`).
Desmarcado = token só na memória (fechar o app/navegador encerra) e validade curta (12 h). A sessão guarda se foi
"lembrar de mim" para o backend aplicar a validade certa.

### DEC-RH-40 — O que a Arktall faz no sistema do cliente · `DECIDIDO` (2026-11-22)
- **Cadastro da empresa:** só a Arktall (`platform_admin`, pelo Painel) cria, edita e mantém. O cliente só vê.
- **Equipe do cliente:** quem monta é o cliente (`ADMIN`/`HR`, `DEC-RH-38`). A Arktall **também** pode agir sobre a
  equipe (convidar, trocar papel, desligar, revogar convite) **somente enquanto o cliente permitir**: o `ADMIN`
  concede um **acesso de suporte** com prazo, pode revogar a qualquer momento, e toda ação da Arktall durante o
  acesso fica registrada com autor (`platform_admin`) e motivo. Sem acesso concedido, o Painel mostra a equipe só
  em contagem (quantas pessoas, se tem `ADMIN`), não age. Desenho: `support_access_grant` no desenho técnico.

### DEC-RH-41 — Campos do cadastro da empresa · `DECIDIDO` (2026-11-22)
Lista por grupos (detalhe em `docs/MVP-1-DESENHO-TECNICO.md` 5.1): identificação, fiscal/trabalhista (o que o
eSocial exige na admissão), endereço, contatos, responsável legal, escritório contábil, visual (logotipo e cor).
- **Filiais fora do MVP:** no MVP, uma empresa = um CNPJ. Mas o CNPJ é guardado **sem máscara, 14 caracteres**, com
  a **raiz** (8 primeiros) separável, para filiais entrarem depois sem migração de dado.
- O CNPJ aceita **letras** nas 12 primeiras posições (CNPJ alfanumérico da Receita, emitido a partir de julho de
  2026); dígitos verificadores continuam numéricos.

### DEC-RH-42 — Contabilidade como evolução; Portal do contador depois do MVP · `REGISTRADO PARA O FUTURO` (2026-11-22)
Ideia do fundador: depois do RH, o Arktall entrar no campo contábil, porque o contador é um dos principais
usuários. Pesquisa e recomendação em `docs/PESQUISA-FUTURO-CONTABIL.md`: não construir um sistema contábil/fiscal
completo, e sim crescer pela **ponte entre empresa e escritório contábil** e usar o contador como canal de venda.
**Decidido pelo fundador:** o **Portal do contador** vira uma etapa própria **logo depois do MVP pronto e
funcionando** (extensão do MVP), **antes da Etapa 2** (`DEC-RH-44`). No
MVP, o único efeito é o cadastro da empresa já ter o grupo "escritório contábil".

### DEC-RH-43 — Painel Arktall: busca, não lista · `DECIDIDO` (2026-11-22)
Ideia do fundador: o Painel **não mostra uma lista com todas as empresas** (bagunçada e feia quando crescer). A
Arktall **busca pelo CNPJ ou pelo nome** e vê só as correspondentes. Regras:
- Busca por razão social ou nome fantasia (qualquer parte, sem diferenciar maiúsculas) **ou** pelo começo do CNPJ,
  com ou sem pontuação. Mínimo de 3 caracteres; no máximo 20 resultados, em ordem alfabética. CNPJ completo leva
  direto à empresa.
- Implementado em `GET /api/companies?q=` (MVP-1 passo 1).
- **Proposta do assistente, a confirmar na tela (passo 6):** abaixo da busca, um bloco curto "precisa de atenção"
  (`DEC-RH-35`, princípio 2): empresas cadastradas e ainda não ativadas, e acessos de suporte em andamento — nunca
  a lista geral. Usa `company.activated_at` (`DEC-RH-45`).

### DEC-RH-44 — Portal do contador antes da Etapa 2 · `DECIDIDO` (2026-11-22)
A ordem fica **MVP-1…4 → Portal do contador → Etapa 2 (planos e assinaturas) → Web**. Motivo do fundador: planos
e assinaturas pedem o sistema quase completo, em fase de deploy e investimento; o Portal do contador é uma
aquisição de valor para antes disso.

### DEC-RH-45 — Achados do passo 1 validados · `DECIDIDO` (2026-11-22; implementa no passo 2)
- **CNPJ normalizado:** hoje `tax_id` é comparado como texto cru, e `11.222.333/0001-81` × `11222333000181` passam
  como CNPJs diferentes (a regra de CNPJ único falha). No passo 2 o CNPJ é normalizado na entrada e guardado sem
  máscara (14 caracteres, `DEC-RH-41`), com `CHECK` no banco.
- **`company.activated_at`:** a data em que o código de ativação foi resgatado fica na própria `company` (tabela sem
  RLS), para o Painel saber "ativada ou não" sem ler tabelas com RLS de todas as empresas.

### Pendências registradas para o recrutamento (antiga Etapa 4, agora MVP-3) · `EM ABERTO`
- Acesso depois do cancelamento: o fundador quer que a empresa consulte vagas e receba candidaturas. Recomendação
  registrada: consulta do que existia antes do cancelamento liberada sem prazo; vagas já abertas recebem
  candidaturas por uma carência (ex.: 30 dias, calculada pela data de fim, sem job) e depois somem para o
  candidato; criar vaga e mover funil bloqueados. A decidir: prazo da carência e se o conteúdo das candidaturas
  novas fica visível ou só a contagem.
- Destino de candidaturas em andamento e conversas contextuais quando a empresa perde o direito.
- Listagem de vagas do candidato × RLS (ver `DEC-RH-17`).

## Nova direção Arktall One — 2026-11-29

> Rodada de decisão da Fase 0 (`CLAUDE.md`, "Plano de Execução em Fases"). A visão completa e o plano estão no
> `CLAUDE.md`; aqui fica o registro individual de cada decisão. As decisões `DEC-RH-01`…`45` continuam valendo, salvo
> onde uma decisão abaixo diz explicitamente que revisa ou substitui uma delas.

### DEC-RH-46 — Arktall One: sistema único com núcleo e módulos · `DECIDIDO` (2026-11-29)
O produto deixa de ser "Arktall RH" e passa a ser o **Arktall One**: um sistema único para a empresa inteira, com um
**núcleo** comum (organização, pessoas, identidade, permissões, eventos, conversas) e **módulos** por cima (RH, Acessos,
TI, Chamados internos, Desk e, no futuro, Projetos, Lousa, área de trabalho completa e BI). A empresa passa a se chamar
**Arktall** (sem "Software"). Público inicial: **software houses e empresas que desenvolvem software** (referência: 15 a
100 pessoas), atendendo **todos os setores** delas, não só o desenvolvimento. Outros segmentos depois, por pacotes de
configuração, nunca por código específico de segmento. **Diferencial:** a pessoa é o gatilho — admitir, realocar e
desligar dispara o que cada módulo precisa fazer, com histórico e auditoria. **O RH usa a pessoa; não é dono dela.**
Nome final do produto ("Arktall One" ou só "Arktall") continua em aberto (P-3); até lá, "Arktall One".

### DEC-RH-47 — Ordem dos módulos; recrutamento depois; nova história da demo · `DECIDIDO` (2026-11-29)
Ordem macro: **RH (ciclo de vida do colaborador + DP gradual) → Acessos + TI + Chamados internos → Desk → demais**.
**Resolve a P-2:** o Acessos v1 vem logo depois da base (Fase 1), antes de mensageria, recrutamento e admissão
completa. **Recrutamento (vagas, candidatura, funil, entrevista) entra depois**, quando já houver telas, um fluxo
completo e tempo para desenvolvê-lo bem. Motivo do fundador: o que vende para software house é **admissão + Acessos +
TI**; o recrutamento chega de forma natural, no tempo certo. **A modelagem do candidato fica** (`CANDIDATE` no vínculo e
conversão por `hireCandidate`): já existe, é testada e sustenta o "candidato vira funcionário no mesmo registro".
**Substitui a história do `DEC-RH-34`:** o MVP pronto passa a ser **admissão → acessos no primeiro dia → realocação →
desligamento seguro com comprovante**, de ponta a ponta. A admissão direta, sem vaga, já existe (`hireEmployee`).

### DEC-RH-48 — RH com dois lados: estratégico e DP · `DECIDIDO` (2026-11-18, registrado em 2026-11-29)
O módulo de RH tem os dois lados decididos pelo fundador em 2026-11-18: **recrutamento e RH estratégico** e **DP
burocrático**. Visão de longo prazo mantida: documentos gerados a partir dos dados (admissão, rescisão com cálculo,
férias, ponto, atestados validados digitalmente), desligamento completo com assinatura digital, ponto pelo celular com
biometria, promoção com confirmação humana. O contador é ator do sistema, mas **o Arktall não vira sistema de
contabilidade** (`DEC-RH-42`, `DEC-RH-44`).

### DEC-RH-49 — Acessos: o Arktall é a fonte da verdade · `DECIDIDO` (2026-11-29)
O Arktall One guarda quem tem acesso a quê, desde quando, por quê e quem aprovou — cobrindo **os sistemas da empresa**,
não só o próprio Arktall. **Camada 1:** permissões dentro do Arktall (hoje `MembershipRole` + `@RequireRole`).
**Camada 2:** acessos aos sistemas externos, com catálogo, pacotes, concessões e histórico no Arktall e três modos de
execução: **(a) manual guiado** (tarefa com responsável, prazo e evidência; vale para qualquer sistema), **(b) automático
via API** usando a conta que o cliente já paga, **(c) futuro: login pelo Arktall** (SSO/SCIM). **Primeiro conector: GitHub**
(GitHub App, gratuito), porque o público inicial são os devs das software houses; os demais sistemas entram depois.
Acessos é o diferencial do RH para software houses, não o produto inteiro; a jornada é do colaborador (todo cargo).

### DEC-RH-50 — Custo zero com terceiros; sem e-mail próprio · `DECIDIDO` (2026-11-29)
Nenhum serviço pago de terceiros sem aprovação explícita do fundador; o Arktall precisa se manter por ele mesmo. O
Arktall **não hospeda e-mail**: orquestra o e-mail do cliente (criar, agrupar, suspender, transferir) e usa provedor
transacional só para notificações próprias, quando houver orçamento aprovado. Verificado em 2026-11-29: GitHub App,
Google Admin SDK (domain-wide delegation) e Microsoft Graph (APIs padrão de usuários) não geram custo para a Arktall
nesta escala — **confirmar escopos e verificação do app Google na implementação**.

### DEC-RH-51 — Módulo, feature e núcleo · `DECIDIDO` (2026-11-29)
**Módulo = um sistema** dentro do Arktall One (RH, Acessos, TI, Desk…): é o agrupamento do que o sistema oferece e
aparece como app na área de trabalho. **Feature = uma funcionalidade dentro de um módulo**; cada feature pertence a
**um** módulo. Encaixa no modelo de planos de 2026-11-20 sem contradizê-lo: o cliente contrata um **plano**, a versão do
plano lista **features**, e um módulo está "contratado" quando a empresa tem ao menos uma feature dele. `@RequireFeature`
continua checando por feature (granularidade certa); na Etapa 2 ele passa a ser também o licenciamento de módulos.
Três regras:
1. **O núcleo não é módulo:** pessoa, empresa, departamento, identidade e permissões estão sempre ligados e nunca são
   vendidos à parte. São as camadas que interligam todo o sistema.
2. **Feature que cruza módulos pertence a quem executa** (ação → reação): "admissão dispara acessos" é do Acessos. Se a
   empresa não tem Acessos, o evento é publicado e ninguém reage.
3. **Módulo não é produto:** sem sub-marcas ("Arktall Pessoas", "Arktall Desk" não existem).

### DEC-RH-52 — "Colaborador" como termo geral · `DECIDIDO` (2026-11-29)
Nas telas, o termo geral para quem trabalha na empresa é **colaborador** (CLT, PJ, estágio, temporário, aprendiz).
"Funcionário" só para quem é empregado de fato (CLT e aprendiz). Motivo: PJ e estagiário não são empregados, e tratá-los
como "funcionário" no sistema é o tipo de evidência que sustenta alegação de vínculo empregatício. No código,
`MembershipType.EMPLOYEE` passa a significar "está dentro da empresa" (oposto de candidato); o tipo real fica em
`employment_type` (`DEC-RH-53`). Valores técnicos com nome de CLT (ex.: `DISMISSAL_WITHOUT_CAUSE`) ganham **rótulo de tela
por tipo de contrato** (para PJ: "Encerramento pela empresa"). Complementa o `DEC-RH-35`.

### DEC-RH-53 — Contratos: tipo, vigência e término amarrados · `DECIDIDO` (direção, 2026-11-29); matriz `PROPOSTA` (provisória)
- **O tipo de contrato fica no contrato, não no vínculo.** `employment_type` (`CLT`, `CLT_FIXED_TERM`/experiência a
  decidir no documento, `APPRENTICE`, `INTERN`, `TEMPORARY`, `CONTRACTOR` para PJ — nomes finais no documento de
  contratos) e a data de fim moram no **`employment_contract`** com vigência, já desenhado no v2 §8 (RI-16, RA-14).
  Mudança de contrato (experiência → indeterminado, estágio → CLT, PJ → CLT) fecha a vigência anterior e abre outra no
  **mesmo vínculo** — histórico só de acréscimo, RI-04 intacta, e a mudança vira evento que os módulos podem consumir.
  **Substitui o passo 0.7 original** (colunas `employment_type`/`contract_end_date` em `membership`).
- **O contrato termina com o seu motivo**, e um `CHECK` dentro do `employment_contract` amarra quais motivos valem para
  cada tipo (escolha (b) do fundador: amarrar e combinar, sem tabelas de motivos). Motivo de ficar no contrato: um
  `CHECK` só enxerga a própria linha, então tipo e motivo precisam estar na mesma tabela.
- **Lei fixa × política configurável:** o que a lei fixa (estágio até 2 anos na mesma empresa, experiência até 90 dias com
  uma prorrogação, temporário 180 + 90 dias, aprendiz até 2 anos) o sistema impõe e a empresa **não** configura — como
  dado por tipo de contrato (regra como dado), nunca `if` espalhado. A política da empresa ela configura (padrão de
  experiência 45 + 45 ou 90, se PJ exige data de fim, antecedência dos avisos). Ideia do fundador: a empresa decide;
  ajuste: dentro dos limites da lei.
- **Matriz provisória:** os motivos permitidos por tipo estão em `docs/CONTRATOS-E-PROCESSOS-DP.md` e ficam `PROPOSTA`
  até a validação com contadores (`docs/PESQUISA-FUTURO-CONTABIL.md` §5). Por quê: é conteúdo jurídico-trabalhista; uma
  regra errada num `CHECK` bloqueia um término legítimo ou permite um ilegal, e corrigir antes do deploy zero é barato.
- Planejamento completo (tipos, base legal, processos por tipo, o que o Arktall faz e o que fica com o contador):
  `docs/CONTRATOS-E-PROCESSOS-DP.md`.

### DEC-RH-54 — P-1: vínculos da própria pessoa por função do banco · `DECIDIDO` (2026-11-29)
Problema: o `GET /api/me` precisa listar as empresas da pessoa, mas o RLS de `membership` só mostra uma empresa por vez.
**Achado:** uma função `SECURITY DEFINER` simples **não funciona** neste projeto — o app conecta como `arktall_app`, dono
das tabelas, sem superusuário e sem `BYPASSRLS`, e todas as tabelas têm `FORCE ROW LEVEL SECURITY`, que aplica o RLS
também ao dono. A função criada pelas migrations continuaria filtrada e voltaria vazia, sem erro. Banco novo não muda
isso (é o desenho, não o banco).
**Decisão:** uma policy nova em `membership` libera linhas onde `person_id = app.current_person_id`, e **só uma função do
banco** (ex.: `my_memberships(person_id)`) liga essa configuração, lê, desliga e devolve o resultado. Nenhum filtro Java
mexe nela. Não engana o `FORCE`: é o RLS funcionando como foi feito, com a condição ligada num único ponto pequeno e
testável. **Salvaguarda:** um teste falha se qualquer código Java mencionar `app.current_person_id`. Descartados:
papel com `BYPASSRLS` (ignora todo o RLS, exige superusuário fora das migrations) e tirar o `FORCE`.
O `person_id` continua vindo do token de acesso, como o `companyId` hoje: a confiança no app é a mesma nas duas opções.
**Revisa o `DEC-RH-17`:** a `company_has_feature` planejada como `SECURITY DEFINER` tem o mesmo problema e deve seguir
o mesmo padrão quando a Etapa 2 for retomada.

### DEC-RH-55 — Rename para `com.arktall` · `DECIDIDO` (2026-11-29)
Pacote `com.arktall.rh` → `com.arktall`, classe principal `ArktallRhApplication` → `ArktallApplication`, artefato Maven
`arktall-rh` → `arktall`, banco `arktall_rh` → `arktall`. Feito agora, antes do deploy zero, enquanto é barato. Os nomes
escolhidos servem tanto para "Arktall One" quanto para só "Arktall", então **não dependem da P-3**. Renomear o repositório
no GitHub e a pasta local fica para depois da P-3. Os códigos `DEC-RH-xx` mantêm o prefixo para não quebrar referências.

### DEC-RH-56 — Eventos de domínio pela tabela de outbox desde o início · `DECIDIDO` (proposta de 2026-11-29, confirmada no `DEC-RH-68`)
As operações de `MembershipService` (`hireEmployee`, `hireCandidate`, `transfer`, `changeRole`, `terminate`) publicam
eventos de domínio. **Achado:** o plano original começava com `@TransactionalEventListener(AFTER_COMMIT)`, mas o
`CompanyRlsFilter` abre uma transação para a requisição inteira e aplica `app.current_company_id` com escopo local.
O listener `AFTER_COMMIT` roda depois desse commit, sem o contexto da empresa: gravar uma tarefa numa tabela com RLS
falharia fechado, e o listener ainda roda na thread da requisição. **Recomendação:** gravar o evento numa **tabela de
outbox** na mesma transação da operação (contexto da empresa ativo, evento nunca se perde) e processá-lo por um worker
separado. Aguarda confirmação do fundador; revisa a decisão 26 do `CLAUDE.md`.

### DEC-RH-57 — Nunca chamar API externa dentro de transação do banco · `PROPOSTA` (2026-11-29)
Provisionamento é tarefa assíncrona, idempotente, com retry e máquina de estados (pendente → executando →
concluída/falhou); a reconciliação compara o estado esperado com o real. Conectores atrás de uma interface comum
(`provisionar`, `revogar`, `listarEstadoReal`), tokens criptografados, permissão mínima por conector, auditoria de tudo.
O Arktall guarda tokens com poder de administrador: segurança é existencial.

### DEC-RH-58 — Papéis, pacotes e administrador do módulo · `PROPOSTA` (2026-11-29; rodada da Fase 2)
Duas perguntas separadas: **(1) o que a pessoa pode fazer dentro do Arktall** (camada 1) e **(2) o que a pessoa recebe
ao entrar** (camada 2: times do GitHub, equipamentos, pedidos).
- **Pacote = função + acréscimo opcional por nível + acréscimo por projeto.** Ideia do fundador: devs backend recebem em
  geral os mesmos ativos e acessos, mudando o nível. Ajuste: o nível às vezes muda o acesso (sênior com produção ou
  admin de repositório). No GitHub, cada pacote vira um conjunto de **times da organização** (função "Backend" → time
  `backend`; projeto "Cliente X" → time `cliente-x`).
- **Lacuna:** o cargo hoje é `job_title` (texto livre); não dá para pendurar pacote em texto livre. Precisa de um
  **catálogo de funções** com nível. Decidir na rodada da Fase 2.
- **Prova sobre papéis (feita em 2026-11-29):** das ações do Acessos v1, todas estão cobertas pelos papéis atuais
  (`HR`/`ADMIN` disparam; `MANAGER` aprova e revisa; o "responsável do sistema" do catálogo executa; `MEMBER` vê os
  próprios acessos) **menos uma**: cadastrar sistemas, montar pacotes e conectar o GitHub App, que numa software house é
  do CTO, tech lead ou DevOps. Dar `ADMIN` a essa pessoa é poder demais (convida admins, mexe na empresa, vê dados de RH).
  E `MembershipRole` tem **um valor por vínculo**: o tech lead é `MANAGER` **e** cuida dos acessos, então um papel `IT`
  no enum não resolve. O fundador estava certo em desconfiar de "nenhum papel novo".
- **Recomendação:** `MembershipRole` continua sendo o papel na hierarquia e no RH; entra uma concessão separada,
  **administrador do módulo** (vínculo, módulo, quem concedeu, quando, revogação; histórico só de acréscimo). Serve
  depois para TI. Atendente do Desk (papel operacional de muita gente) fica para a rodada do Desk.

### Pendências registradas na rodada de 2026-11-29 · `EM ABERTO`
- **P-3** — Nome final do produto: "Arktall One" ou só "Arktall". Depois dela: renomear repositório e pasta local.
- **P-5** — Conversar com 3–4 software houses sobre entrada e saída de pessoas e o que mais dói.
- **Matriz de contratos** (`DEC-RH-53`) — validar com contadores; nomes finais de `employment_type`.
- **`DEC-RH-56`/`57`/`58`** — aguardam confirmação do fundador (58 na rodada da Fase 2, com o catálogo de funções).

### Rodada do front — 2026-11-30

### DEC-RH-59 — Front antes do backend, com dados simulados · `DECIDIDO` (2026-11-30)
O fundador decidiu começar as telas agora, antes de terminar a Fase 0 e os passos 1b–3b do backend: "não adianta
construir só lógica e back; é assim que o Arktall vai nascer". O passo 4 da Fase 1 (monorepo de telas) e parte do passo 6
(casca e Início) vêm antes. **Como:** `apps/ui` com Vite + React 19 + TypeScript, Tailwind 4, Radix, React Router 7,
TanStack Query 5 e **MSW 2** (intercepta as requisições no navegador e responde com dados simulados). A stack do
`DEC-RH-27` fica igual; só a moldura Tauri (passo 5) espera, porque a casca não usa nada do computador e este Windows não
tem Rust. Node fixado em 22 (`.nvmrc`, `engines >=22`) para as duas máquinas não divergirem.
**Regras dos dados simulados:** os tipos (`apps/ui/src/api/types.ts`) espelham os records Java; o que não existe no
backend é marcado `PROPOSTA`; cada handler imita a regra de acesso do controller real; quando o endpoint real existir, o
mock dele sai. Para apontar para o backend real: `VITE_USE_MOCKS=false` e `VITE_API_URL`.
**Lacunas da API encontradas pela casca** (viram tarefa do backend): `GET /api/me` (passo 1b, depende do 0.5); leitura
dos gestores de departamento (hoje só atribuir/remover); o nome da pessoa na lista de membros (hoje só o e-mail).
**Riscos aceitos:** mocks virarem um backend paralelo (mitigado pelas regras acima; gerar tipos por OpenAPI quando o
backend existir); telas do núcleo podem mudar com a P-9 (manter Pessoas e Departamentos simples até lá).

### DEC-RH-60 — Barra única de apps e casca da área de trabalho · `DECIDIDO` (2026-11-30)
Um **manifesto de apps** (`apps/ui/src/shell/apps.ts`) é a única lista do que aparece no produto; a casca é montada a
partir dele (semente do "manifesto de apps" da decisão 25 do `CLAUDE.md`). O fundador rejeitou "Início e RH" soltos e
pediu **um seletor único que agrupe todos os apps**, respeitando o `DEC-RH-51`:
- **Barra de apps** flutuante à esquerda: núcleo no topo (Início, Organização: pessoas, departamentos, empresa — não é
  módulo), módulos agrupados em "Apps" (RH; Acessos "em breve"), Painel Arktall no rodapé só para `platform_admin` (roda
  fora de qualquer empresa) e a conta. Em repouso só ícones; com o mouse ou o foco do teclado ela cresce por cima da tela,
  mostra os nomes e desfoca o fundo, com a mesma animação ao abrir e fechar.
- **Navegação lateral** do app aberto, também flutuante, com o **seletor de empresa** no topo, que só vira menu para quem
  tem mais de uma (`DEC-RH-35`, princípio 6).
- **Início** com cards de atenção calculados no front por uma função pura (`features/home/attention.ts`, com testes):
  departamento sem gestor, pessoa sem departamento, empresa sem RH (só para o `ADMIN`). Só `HR`/`ADMIN` recebem cards;
  quem não tem o que resolver vê "Tudo em dia". Embrião do "Hoje".
- Rotas: empresa em `/c/:companyId/<app>`, Painel em `/painel`, área pessoal (sem empresa) em `/pessoal`. App ou página
  que o papel não vê redireciona, em vez de mostrar tela quebrada.

### DEC-RH-61 — Identidade visual: tema escuro, paleta, Instrument Sans e raios · `DECIDIDO` (2026-11-30)
- **Tema só escuro** por enquanto, com a paleta do fundador: fundo `#0D1020`, surface `#151A2D`, elevated `#1B2239`,
  primary `#657BFF`, primary soft `#91A4FF` (texto e ícone de destaque), borda ativa `#33436C`, texto `#F1F3FA`,
  secundário `#9AA6C2`. Derivadas: borda de repouso `#242C45`, fundo suave do primary a 14%, hover de seleção
  `#0E1442` (azul-marinho bem escuro), item ativo `#1E2A78` com contorno no primary. Tema claro, se vier, é paleta própria.
- **Fonte: Instrument Sans** (OFL-1.1, empacotada) no lugar da **Inter** — **revisa o `docs/MVP-1-DESENHO-TECNICO.md`
  §2**. Pesos de 400 a 700: a família **não tem thin**; o "leve" é feito com a cor secundária.
- **Raios por elemento** como tokens (`rounded-card` 12, `rounded-button` 8, `rounded-field` 8, `rounded-menu` 8,
  `rounded-item` 6, `rounded-badge` 6, `rounded-icon` 8, avatar 50%). Telas usam o nome do elemento, nunca um número.
- Tudo em `apps/ui/src/index.css`; nenhuma tela usa cor em hexadecimal.
- **Em aberto:** texto branco sobre o primary nos botões tem contraste 3,6:1 (abaixo de 4,5:1, WCAG AA). Opções: texto
  escuro no botão ou fundo do botão mais escuro (`#5068F0`).

### DEC-RH-62 — Pasta local renomeada para `Arktall` antes da P-3 · `DECIDIDO` (2026-11-30)
A pedido do fundador, a pasta local no Windows passou de `arktall-rh` para `Arktall`. Serve tanto para "Arktall One"
quanto para só "Arktall". Revisa em parte o `DEC-RH-55`: o **repositório no GitHub** (`Arktall-RH`) e a pasta no
Fedora (`~/Arktall-RH`) continuam com o nome antigo até o fundador renomear.

### DEC-RH-63 — Pílula da casca e botão Exportar (v1: Excel) · `DECIDIDO` (2026-11-30), com um ponto `PROPOSTA`
A casca ganhou uma **pílula** no canto superior direito de toda tela logada (`apps/ui/src/shell/QuickActions.tsx`), na
linha do título da tela: hora e data, **Exportar**, **Configurações** e **perfil** (avatar). Cada botão abre um modal; o de
exportar é menor (`size="sm"`), porque é só uma ação. Exportar só aparece dentro de uma empresa.
- **v1:** exporta Pessoas e Departamentos da empresa atual em **Excel** (`.xlsx`, biblioteca `write-excel-file`, MIT,
  carregada só ao exportar). Uma aba por conjunto, cabeçalho congelado, datas como data de verdade (dd/mm/aaaa).
- **Arquitetura preparada para outros formatos:** os dados viram tabelas neutras (`features/export/table.ts`) e cada formato
  é um item do registro `features/export/formats.ts` com uma função `build`. CSV e PDF já aparecem como "em breve". O
  arquivo é salvo pela porta `Platform` (`saveFile`), então no Tauri vira o "salvar como" do sistema sem mudar as telas.
- **`PROPOSTA` (LGPD):** a exportação só entrega o que o papel já pode ver na tela (colaborador comum exporta só
  Departamentos, sem gestores nem contagem). Falta decidir se exportar dado pessoal exige papel específico e se fica
  registrado em auditoria (quem exportou o quê, quando).

### DEC-RH-64 — Evolução planejada do Exportar · `PLANEJADO` (2026-11-30; implementar depois)
Pedido do fundador: guardar como evolução do botão Exportar, sem implementar agora. Cada item entra quando o módulo que
gera aqueles dados existir; todos reaproveitam o registro de formatos do `DEC-RH-63`.
1. **Pacotes para o contador** (admissão, desligamento, eventos do DP) em planilha e, mais tarde, no formato que os
   sistemas contábeis importam. *Vantagem:* é o que faz o contador querer o Arktall, e ele pode virar canal de venda.
   Liga com `DEC-RH-42`/`DEC-RH-44` e o Portal do contador (Fase 7).
2. **Dados para análise** (colaboradores, equipe por departamento, rotatividade, histórico de movimentações) em CSV ou
   Excel, ou conectando direto no Power BI. *Vantagem:* a empresa analisa do jeito dela. Respeita a regra de que BI nunca
   lê o banco transacional (P-9).
3. **Relatórios de auditoria** (quem tem acesso a quê, comprovantes de desligamento, histórico de concessões).
   *Vantagem:* a software house apresenta isso aos próprios clientes e em certificações de segurança; vende sozinho.
   Depende da Fase 2 (Acessos v1, passo 2.5).
4. **Os dados de uma pessoa, a pedido dela** (direito do titular na LGPD, inclusive portabilidade). *Vantagem:* é
   obrigação legal, e tê-la pronta transmite confiança.
5. **Agenda em calendário (`.ics`):** férias, eventos e datas da empresa no Google Agenda ou no Outlook de cada pessoa.
   *Vantagem:* "integrar nas bordas"; o Arktall aparece no dia a dia mesmo fora dele.
6. **Exportação completa ao sair.** *Vantagem:* "os seus dados são seus, e você leva tudo quando quiser" diminui o medo de
   adotar um sistema novo de uma empresa pequena.
7. **Mais tarde: API e webhooks**, com os mesmos eventos da outbox (`DEC-RH-56`) saindo para outros sistemas.

### Pendências registradas em 2026-11-30 · `EM ABERTO`
- **P-9** (prioridade média) — Rodada do modelo de dados de plataforma: núcleo completo, peças compartilhadas, mapa por
  módulo e regras de integração (FK só para o núcleo, módulos falam por evento, toda tabela com um módulo dono, BI fora do
  banco transacional). Detalhe no `CLAUDE.md`, seção 7. **Adiada pelo `DEC-RH-65`** (depois da Admissão).
- **Spring Boot 3.3.4** — a linha 3.3 saiu do suporte gratuito; atualizar para a versão suportada antes do deploy zero
  (mexe no `pom.xml`, pedir ok do fundador).
- **Contraste dos botões** (`DEC-RH-61`).

### Rodada da Admissão — 2026-11-30

Base: `docs/ADMISSAO-TECNICO.md` (especificação trazida pelo fundador). Os números do documento (`DEC-RH-59+`) já
estavam em uso; as decisões da rodada são `DEC-RH-65` a `DEC-RH-71`.

### DEC-RH-65 — Fase Admissão agora, antes do Acessos v1; P-9 adiada · `DECIDIDO` (2026-11-30)
- A admissão vira **fase própria** no plano (`CLAUDE.md`), executada agora, antes do Acessos v1 (Fase 2). Motivo do
  fundador: a admissão já cria o primeiro dado real do sistema (o colaborador), mesmo sem Acessos. O consumidor do
  `PersonHired` (tarefas de acesso) nasce no Acessos; o evento já sai com `accessDueDate` = início − 1 dia.
- **Pré-requisitos feitos dentro da fase:** 0.6, 0.5 (P-1 + `GET /api/me`, que adianta o passo 1b), 0.8 (contrato),
  convite por link (`DEC-RH-67`) e a outbox do passo 2.1 (`DEC-RH-68`).
- **P-9 adiada:** a admissão já desenha as peças compartilhadas da camada 2 (arquivo, documento, modelo, auditoria,
  outbox). A P-9 passa a **registrar o que existe** e desenhar o resto em volta; migrations seguem editáveis até o deploy
  zero (`DEC-RH-22`). **As regras de integração da P-9 já valem:** módulo referencia só o núcleo por FK, fala com outro
  módulo por evento, toda tabela tem módulo dono, toda tabela de negócio com `company_id`, FK composta e RLS.
- **Mural (pedido do fundador):** fica para depois; os eventos gravados na outbox já são a base dele.

### DEC-RH-66 — Rodada do passo 0.8 (contrato) · `DECIDIDO` (2026-11-30)
- Nomes de `employment_type`: `CLT`, `CLT_TRIAL`, `CLT_FIXED_TERM`, `APPRENTICE`, `INTERN`, `TEMPORARY`, `CONTRACTOR`
  (validar com contadores na P-6).
- **`membership.end_reason` sai**; o motivo mora no contrato que se fecha. Novo motivo `CONTRACT_CHANGE` fecha a vigência
  sem desligar (troca de contrato, RA-14: a anterior fecha na véspera da nova).
- **Duas datas:** `planned_end_date` (prazo combinado, obrigatório por `CHECK` nos tipos com prazo legal — experiência,
  prazo determinado, aprendiz, estágio, temporário) e `valid_to` (quando a vigência fechou de fato). PJ: prazo opcional
  (política da empresa, depois).
- PJ tem `contract_value`, nunca salário; os outros tipos nunca têm `contract_value` (`CHECK`), contra a pejotização.
- `membership.job_title` continua como **espelho** do cargo do contrato em vigor (fonte da verdade: contrato, DA-01);
  `transfer` com cargo novo abre nova vigência. O espelho sai na P-9.
- **Limites da lei** (estágio 2 anos, experiência 90 dias…) e configuração da empresa (lei × política) ficam para o
  passo 2.6 / telas, como dado. Matriz motivo × tipo em `CHECK`, provisória.

### DEC-RH-67 — O admitido entra por link de convite · `DECIDIDO` (2026-11-30; provisório na forma)
- O RH inicia a admissão e recebe um **link** (`/convite/<token>`) para mandar por onde quiser. Quem abre vê a tela de
  boas-vindas com a empresa, cria a conta (ou entra) e cai na própria admissão. Sem código para digitar.
- Token = empresa (16 bytes) + 32 bytes aleatórios em base64url; o banco guarda só o sha256. A empresa embutida permite
  aplicar o RLS dela antes de procurar o convite — nenhuma porta lateral. Token só no corpo de `POST` (nunca na URL da
  API, para não ir a log). Aceite só pela conta com o e-mail convidado; validade 14 dias; reemitir revoga o anterior.
- Tabela `company_invite` com finalidade (`ADMISSION` agora; `TEAM` = Fase 1 passo 3, depois). O módulo reage ao aceite
  por um ponto de encaixe (`InviteAcceptedHandler`), sem o núcleo conhecer o módulo.
- **O fundador quer uma entrada melhor que essa no futuro** (envio por e-mail entra quando a admissão estiver pronta, e a
  forma de entrada pode ser revista); o link é o mesmo que o e-mail vai mandar.

### DEC-RH-68 — Outbox confirmada e rotinas empresa por empresa · `DECIDIDO` (2026-11-30)
- **Confirma o `DEC-RH-56`** (era `PROPOSTA`): eventos na tabela `domain_event_outbox`, na transação da operação; payload
  só com ids, datas e códigos; worker com nova tentativa em espera crescente. Evento sem handler é marcado como
  processado e fica como histórico. `DEC-RH-57` continua `PROPOSTA` (entra com o Acessos).
- **Rotinas fora de requisição** (worker, retenção) rodam **empresa por empresa** pelo `CompanyScopedRunner`: transação
  nova por empresa com o RLS dela. A tabela `company` não tem RLS, então listar empresas não abre porta lateral.
  Descartados: papel com `BYPASSRLS` (já recusado no `DEC-RH-54`) e chave liga/desliga por tabela (porta lateral por
  tabela).

### DEC-RH-69 — Decisões da §12 do documento de Admissão · `DECIDIDO` (2026-11-30)
1. Admitido entra como `CANDIDATE` ao aceitar o convite; `hireCandidate` na conclusão. `CANDIDATE` não tem papel: o
   admitido é autorizado pela **posse da admissão** (`admission.membership_id`), por um contexto próprio de "vínculo
   aberto", nunca por exceção no `@RequireRole`. A admissão guarda o **papel** que a pessoa recebe ao concluir
   (padrão `MEMBER`).
2. Termos propostos ficam na admissão; o `employment_contract` nasce na conclusão (revisa RA-06 do v2). Cancelar
   encerra o vínculo `CANDIDATE` (data de fim; motivo na admissão), sem apagar.
3. Ficha em tabelas separadas (`employee_record`, `employee_sensitive_data`, `employee_bank_account`,
   `employee_dependent`); `JSONB` só para campos personalizados. Perfil global da pessoa: depois.
4. Checklist como dado (`admission_requirement` + ligação por tipo de contrato), padrão da plataforma. O modelo aceita
   itens da empresa, mas **sem endpoint nem tela para criá-los na v1**.
5. `DA-08`: `FileStorage` com disco local na v1 (pasta configurável, fora do git), chave opaca por empresa, download só
   por endpoint autorizado e auditado. PDF, JPEG e PNG até 10 MB, tipo conferido pelos bytes; **HEIC recusado** com
   mensagem clara (conversão depois).
6. `DA-07`: retenção como dado (`retention_policy`, tabela da §8 como `PROPOSTA`); o sistema calcula e sinaliza, sem
   descarte automático; `legal_hold` só pelo `ADMIN`, com motivo auditado.
7. Aceite eletrônico simples para termos internos (data, IP, navegador, documento); contrato assinado fora e enviado
   como `UPLOADED`, ligado ao gerado. Validar com jurídico.
8. **Dados sensíveis (raça/cor, deficiência) coletados na v1** — o S-2200 do eSocial exige —, na tabela isolada, acesso
   só `ADMIN`/`HR`, leitura auditada. Padrão do sistema para dado sensível: tabela isolada.
9. Criptografia depois, com o portão "nenhum dado real antes" (`[E]`).
10. Modelos em HTML com **Thymeleaf** (Apache 2.0, motor isolado, sem as views do Spring MVC) → PDF com
    **openhtmltopdf** (LGPL 2.1, usa PDFBox 3; LGPL sem obrigação em SaaS, a biblioteca roda no servidor).
11. Exame admissional: só envio do documento e da data na v1.
12. Auditoria e imutabilidade de documento por **gatilho** (`BEFORE UPDATE OR DELETE`), revisando RI-19/RI-20 do v2.
- Fora: springdoc-openapi (adiado); E2E com o backend real (o A13 roda sobre os mocks MSW com estado, até o login existir).

### DEC-RH-70 — Exceções de domínio com status e mensagem (`ApiException`) · `DECIDIDO` (2026-11-30)
Exceções novas estendem `shared/web/ApiException` (status HTTP + mensagem em português, sem dado pessoal) e são
tratadas por um único handler, em vez de um método por exceção no `ApiExceptionHandler`. As antigas continuam como estão.

### DEC-RH-71 — Ajustes de rota em relação à §10 do documento · `DECIDIDO` (2026-11-30)
- Exportar ao contador é `POST /admissions/{id}/export` (muda o estado para `WITH_ACCOUNTANT`; `GET` não deve mudar
  estado). Novo `POST /admissions/{id}/reopen` (contador apontou problema → `IN_REVIEW`) e
  `POST /admissions/{id}/invite` (gera um link novo).
- Formulários do admitido por item: `PUT /my-admission/items/{itemId}/form` (cada item de formulário sabe qual ficha
  edita), no lugar de `PUT /my-admission/sections/{section}`.
- O admitido descobre a própria admissão por `GET /api/me` (vínculo `CANDIDATE`) e usa as rotas sob
  `/api/companies/{companyId}/my-admission`.

### DEC-RH-72 — Nome do produto: Arktall (P-3) · `DECIDIDO` (2026-11-30)
O produto se chama **Arktall**, o mesmo nome da empresa. "Arktall One" foi o nome de trabalho desde o `DEC-RH-46`
(2026-11-29) e sai das telas e dos documentos de status; as decisões antigas que citam "Arktall One" ficam como
histórico. "One" fica livre (a alternativa registrada era usá-lo como nome de plano; não decidido).
Consequências: repositório renomeado no GitHub para `AbnerLevino/Arktall` (remote local atualizado); a pasta local do
Windows já é `Arktall` (`DEC-RH-62`); a pasta do Fedora foi renomeada para `~/Arktall` no mesmo dia. Pacote, artefato e
banco já eram `arktall` (`DEC-RH-55`). Antes de divulgar continua valendo a recomendação de garantir domínios, perfis e
registro no INPI (decisão 3 do `CLAUDE.md`).

### DEC-RH-73 — Pacotes por assunto com web/, web/dto/ e exception/, travados por ArchUnit · `DECIDIDO` (2026-11-30)
Pergunta do fundador: separar controller, DTO, entidade etc. em subpastas dentro de cada assunto, para ter coerência.
- **Escolhido (a), o meio-termo:** cada assunto continua um pacote (organização por assunto, `DM-01`), com a borda HTTP
  em `web/` (controllers e montadores de resposta), os DTOs em `web/dto/` (um `record` por arquivo — antes eram 46
  records aninhados nos controllers) e as exceções em `exception/`. Entidades, serviços, repositórios e máquina de
  estados ficam juntos na raiz do assunto. Nomes repetidos saíram: `admission/admission`, `membership/membership` e
  `company/company` viraram a raiz do assunto.
- **Descartado (b), subpastas completas por camada** (`entity/`, `service/`, `repository/`): obrigaria a tornar públicos
  87 métodos hoje visíveis só no pacote (ex.: `Admission.apply`, que só a máquina de estados deve chamar;
  `StoredFile.getStorageKey`), trocando uma trava do compilador por disciplina. Não muda o que o sistema faz; enfraquece
  a proteção contra erros futuros.
- **ArchUnit** (`com.tngtech.archunit:archunit-junit5` 1.5.1, Apache 2.0, só em teste) verifica no build: controller só em
  `web/`; `web/dto/` só com records; `web/` nunca usa repository; o domínio nunca depende de `web/`; exceções em
  `exception/`; o núcleo nunca depende de `admission/`. Já pegou uma violação real na mudança: `AdmissionViews` lia o
  `StoredFileRepository` direto (passou a usar `FileService.findAll`). A `RetentionException` aninhada no serviço foi para
  `core/document/exception/`.
- Mudança só de lugar: nenhum comportamento mudou (123 testes de antes verdes, mais 8 regras de arquitetura).

### DEC-RH-74 — Telas da admissão agrupadas por assunto, não por seção do catálogo · `DECIDIDO` (2026-12-01)
Pedido do fundador depois de usar as telas: o detalhe do RH era uma coluna só de cards, um por seção do catálogo, sem
sequência de trabalho; num CLT, 5 das 8 seções têm um item só (Saúde, Benefícios, Dependentes, Dados bancários,
Primeiro dia), e os documentos ficavam espalhados em três cards.
- **A seção continua como está no banco e no catálogo** (`admission_requirement.section`, ADMISSAO-TECNICO §4): ela é
  dado e ordena os itens. Muda só a apresentação: cada seção pertence a um **grupo de tela**
  (`sectionGroup` em `apps/ui/src/features/admission/logic.ts`):
  `PERSONAL`, `BENEFITS`, `DEPENDENTS`, `BANK` → **ficha**; `DOCUMENTS`, `HEALTH` → **documentos enviados**;
  `CONTRACT` → **documentos gerados**; `FIRST_DAY` → **vaga**. Seção nova no catálogo precisa entrar nesse mapa
  (o TypeScript obriga, por ser `Record<RequirementSection, …>`).
- **RH (substitui a tela "por seções" do §5.1):** dois tipos de card. **Informação** é compacto e da altura do
  conteúdo: *Vaga* (cargo, salário e onde em destaque; datas, papel, e-mail e primeiro dia numa faixa curta) — o
  cabeçalho não repete o que está nele. **Trabalho** é espaçoso: *Ficha do candidato* (resumo da ficha numa linha e os
  itens de formulário e ciência) e *Documentos* (**um card só**, blocos "Enviados pelo admitido" e "Gerados pelo RH").
  Cada card ocupa a linha inteira; **Documentos é independente e sempre na linha inteira**, porque a visualização dos
  arquivos vai dividir o próprio card (lista à esquerda, prévia à direita). O *Histórico* vira rodapé de uma linha (último
  evento) que abre a lista completa — é auditoria, consulta rara. Nas linhas de item só **Aprovar** fica à vista;
  Devolver, Dispensar, Gerar de novo e Anexar assinado ficam no menu "⋯". O conteúdo reage à largura do próprio card
  (container queries); página centralizada com largura máxima de 80rem. Caminho descartado no mesmo dia: cards em pares
  crescendo até completar a linha — com a mesma altura por linha, card curto ao lado de card longo (linha do tempo ×
  ficha) ficava com 70% vazio, e cards de informação com espaçamento de card de trabalho ficavam desproporcionais.
- **"O que vai fazer" e "Benefícios"** não aparecem: a admissão só guarda o cargo em texto livre. Os campos entram numa
  rodada própria (mexe em migration e backend).
- **Admitido (§5.2):** o card *Vaga* no topo e três grupos — *Seus dados*, *Documentos para enviar* (todos os arquivos, incluindo o ASO, numa
  lista só) e *Para ler e confirmar* (documentos gerados e ciências). O item **fecha sozinho** depois de salvar, enviar
  ou dar ciência com sucesso; com erro continua aberto.
- **Conferência de documentos no RH (feita no mesmo dia, só front):** no card Documentos o RH **seleciona** o documento
  na lista (à esquerda) e ele abre na **visualização** (à direita): PDF no visualizador do navegador, imagem com zoom,
  versões anteriores, e o quadro **"Confira com a ficha"** com o dado que aquele documento comprova (RG → nome, CPF,
  nascimento; comprovante → endereço e CEP; certidão → nome e nascimento; ASO → nome e cargo; gerados → nome, CPF, cargo,
  início). Aprovar e o "⋯" ficam no painel; depois de aprovar, segue sozinho para o próximo esperando revisão; setas do
  teclado navegam. Abrir o arquivo usa o download autorizado de antes (no backend, cada abertura vai para a auditoria).
  Os dados simulados passaram a gerar PDFs válidos (`samplePdf`), para a visualização abrir algo de verdade.
- **Ficha com os dados de cada item (mesmo dia, só front; escolha do fundador: opção "mascarado + mostrar completo"):**
  a Ficha usa a mesma revisão em duas colunas dos Documentos. Selecionar um formulário mostra os dados preenchidos
  (dados pessoais com verificações automáticas — CPF válido, idade, CEP —, dependentes, banco pelo nome, vale-transporte;
  ciências com data e texto confirmado). A ficha vem **mascarada**; "Mostrar completo" faz a leitura auditada
  (`…/record/sensitive`) e vale para a tela até sair dela. Raça/cor e deficiência só aparecem nessa leitura. O resumo
  solto da ficha saiu. Os dois quadros de revisão têm **altura fixa** em tela larga (pedido do fundador: não crescer nem
  encolher ao trocar de item); o conteúdo rola por dentro e as ações ficam no rodapé do painel.
- **Fica para depois (o fundador vai pesquisar antes):** o checklist de conferência por tipo de documento ("legível",
  "no nome dele", "até 90 dias" — vira dado no catálogo) e o RH agindo em nome do admitido (anexar, corrigir a ficha,
  admissão presencial) — tudo o que o contador faria, menos o que é só dele (eSocial, folha, fiscal). Também: o admitido
  vê "Departamento a definir" porque o candidato não lê a lista de departamentos (a visão do admitido precisaria trazer o
  nome do departamento e do gestor).

### DEC-RH-75 — Plano do RH/DP e fronteira com o contador · `PROPOSTA` (2026-12-03)
- **[F] Pedido do fundador:** o RH do Arktall faz tudo o que um RH/DP faz; o contador, como ator do sistema, faz só o que
  é dele. O RH não deve ser simples, e sim funcional.
- **Achado da pesquisa:** a lei não reserva rotina de DP ao contador (a obrigação é do empregador); a fronteira é escolha
  de produto, coerente com o `DEC-RH-42` (sem folha oficial nem transmissão ao governo pelo Arktall).
- **Proposta:** o RH decide, registra, documenta, acompanha e cobra prazos; o contador calcula, transmite e emite guias,
  e **devolve os comprovantes** ao Arktall, que confere a devolução contra o que mandou. Peças novas do núcleo: **prazo
  legal** como dado versionado e **tarefa com responsável, prazo e devolução** (a mesma do Acessos e dos Chamados,
  desenhada uma vez na rodada do Acessos v1). Ponto oficial (REP-P, Portaria 671) por último ou por integração.
- Catálogo de funcionalidades, prazos legais (a validar na P-6) e ordem em ondas: `docs/PLANO-RH-DP.md`. Rodada de
  confirmação: P-10 do `CLAUDE.md`. Absorve o assunto que o `DEC-RH-74` deixou "para depois" (checklist de conferência
  por tipo de documento, RH agindo em nome do admitido, admissão presencial).

### DEC-RH-76 — Temas de aparência: escuro + três claros para comparar · `DECIDIDO` (2026-12-01; tema padrão `EM ABERTO`)
Pedido do fundador depois de olhar o detalhe da admissão: o azul atual não convence, e um bege bem claro pode ser melhor.
(O número 75 fica reservado para a rodada do RH agindo em nome do admitido, já citada no `claudedoc.md`.)
- **Revisa o `DEC-RH-61`** ("tema só escuro"): passam a existir **quatro temas** em Configurações → **Aparência**,
  aplicados na hora e guardados por computador (`localStorage`, chave `arktall.theme`; preferência sem segredo, por isso
  fora do `secureStore` da `Platform`). O tema é o atributo `data-theme` do `<html>`; as cores continuam só em
  `apps/ui/src/index.css` (a amostra da Aparência é a única exceção: cores fixas no `lib/theme.ts`, por ser miniatura).
  - **Escuro** — a paleta do `DEC-RH-61`, sem mudança.
  - **Base clara comum** — fundo areia `#F6F3ED`, cards `#FFFFFF`, elevated `#F1ECE3`, borda `#E4DDD1`, texto
    `#1E1B17`, secundário `#6B6359`; aviso `#9A5B00`, ok `#2A7048` (escurecidos para ler sobre o claro).
  - **Petróleo** — marca `#1F5F55` (botão 7,4:1). **Terracota** — marca `#A84A28` (5,7:1), texto de destaque `#9A4426`.
    **Grafite** — botões `#1F1D1A`, destaque em bronze `#7A4F22`. Todos passam no AA (4,5:1).
- Tokens novos para nada ficar preso ao escuro: `select-fg` (texto do item ativo), `rail-strong` (texto forte na barra de
  apps), `shade` (sombra e véu dos modais; com alfa no claro) e `--logo-filter` (as imagens brancas do nome da marca
  ficam escuras no claro, classe `logo-adapt`). Nenhuma tela usa mais `text-white`/`black` (exceto o fundo branco do PDF).
- Junto: a data da pílula mostrava "Ter., 1 De Dez." (`capitalize` do CSS em todas as palavras); agora só a primeira letra.
- **Configurações com menu de seções (mesmo dia, pedido do fundador):** o modal de Configurações (tamanho novo `lg`)
  tem o menu **Pessoal** à esquerda (Aparência, Idioma, Notificações "em breve", desabilitada) e o conteúdo à direita;
  no celular o menu vira abas. Itens do menu com **hover em pílula** (`rounded-full`), tudo compacto (itens de 32 px).
  Cada tema aparece num cartão com a **miniatura da tela** (barra de apps, menu lateral com item ativo, card e botão na
  cor da marca). As configurações da empresa continuam em Organização → Empresa.
- **Dropdowns num padrão só (mesmo dia, pedido do fundador):** menus de ação, seletor de empresa, conta e **campos de
  seleção** seguem `components/ui/menu.ts`: caixa arredondada (14 px) com 6 px de respiro por dentro, item arredondado
  em 8 px sem encostar na borda, hover `menu-hover` (mais claro que o fundo no escuro; areia suave no claro) e o item
  escolhido com o mesmo formato. O `<select>` nativo saiu (a lista dele é do sistema operacional e não aceita estilo):
  o `Select` de `field.tsx` passou a usar o **Radix Select** (`@radix-ui/react-select`, MIT, sem custo), com a mesma API
  (`value`, `onChange`, `<option>` como filhos), então as telas não mudaram. Nos E2E, o helper `pick` escolhe a opção.
- **Configurações:** a seção **Geral** vem primeiro (abre nela) e traz o **Idioma** como seletor estreito em pílula;
  Aparência em segundo; Notificações "em breve". O menu lateral dos apps (RH, Organização, Painel) passou a ter hover e
  item ativo em pílula, como o menu das Configurações.
- **Em aberto:** qual tema é o padrão (hoje: escuro) e se os outros ficam como opção ou saem depois da comparação. O
  contraste do botão no escuro (3,6:1, `DEC-RH-61`) continua pendente.

### DEC-RH-77 — Padrão global de seleção (itens que se escolhem) · `DECIDIDO` (2026-12-01)
Pedido do fundador: as seleções arredondadas como o dropdown, letra menor e **um padrão global para o sistema a partir
de agora**.
- **Onde vale:** todo item que a pessoa escolhe numa lista — itens de dropdown (menus de ação, seletor de empresa,
  conta, campos de seleção), barra de apps (Início, Organização, RH…), menu lateral dos apps e menu das Configurações.
  Fora dele: botões, linhas de tabela/lista dentro de cards e campos de formulário (continuam com `rounded-field`).
- **Regra:** item em **pílula** (`rounded-select`), letra de **13 px** (`text-item`, 18 px de entrelinha), hover
  `menu-hover` (mais claro que o fundo no escuro; areia suave no claro), ativo `select-active` com contorno na marca e
  ícone em `brand-light`. Caixa de dropdown `rounded-dropdown` (18 px) com 6 px de respiro por dentro. Com a barra de
  apps fechada, a pílula vira círculo.
- **Onde mora:** tokens em `apps/ui/src/index.css`; classes em `apps/ui/src/components/ui/selection.ts`
  (`selectionItem`, `selectionHover`, `selectionActive`, `navItem`, `menuContent`, `menuItem`). **Nenhuma tela escreve
  raio, hover ou tamanho de letra de item solto.** O `lib/cn.ts` ensina os tokens próprios ao tailwind-merge (sem isso,
  `text-item` era tomado por cor e descartado).
- Substitui, para itens selecionáveis, o `rounded-item`/`rounded-menu` do `DEC-RH-61` e o hover azul-marinho
  (`select-hover`) da barra e do menu lateral.

## Rodada de fundação de engenharia — 2026-12-03

Análise da estrutura contra o padrão de mercado, pedida pelo fundador. Resultado: a base técnica (monólito modular, RLS,
outbox, Testcontainers, ArchUnit, registro de decisões) fica como está; o que faltava era o entorno — segurança negando
por padrão, CI, contrato entre telas e backend, operação básica. Decisões abaixo, todas confirmadas pelo fundador.

### DEC-RH-78 — Backend em `apps/api` · `DECIDIDO` (2026-12-03)
- O backend Java (`pom.xml`, `src/`) sai da raiz e vai para **`apps/api/`**, ao lado de `apps/ui/` (e, depois,
  `apps/desktop/`). A raiz fica só com orquestração: `package.json` dos workspaces, README, CI, docs.
- **Por quê:** coerência com o plano de apps (`DEC-RH-59`) e momento mais barato — antes do CI, do README e do Docker
  citarem caminhos. Separação de responsabilidades já existia (dois builds que só conversam por HTTP); a mudança é de
  organização, não de arquitetura. O pacote Java (`com.arktall`) não muda.
- Documentos antigos citam `src/main/...`: valem como `apps/api/src/main/...`; só os documentos ativos são corrigidos.

### DEC-RH-79 — CI no GitHub Actions, com envio sem CI quando o fundador quiser · `DECIDIDO` (2026-12-03)
- Workflow em `.github/workflows/ci.yml`: **backend** (`mvn verify` com JDK 21; Testcontainers usa o Docker da máquina
  do GitHub) e **telas** (`npm ci`, lint, testes, build), em paralelo. Roda em **push na `main`**, em pull request e à mão
  (botão *Run workflow*, `workflow_dispatch`).
- **Custo:** cota gratuita de minutos do GitHub para repositório privado. Nenhum plano pago; se a cota apertar, volta
  para o fundador antes de qualquer gasto (regra 11).
- **Salvar progresso sem CI (pedido do fundador):** `git push work` envia o commit atual para o ramo **`wip`** do
  GitHub, que o workflow ignora. Implementado como um remoto local `work` (mesma URL do `origin`) com
  `push = HEAD:refs/heads/wip`; configurado por `scripts/setup-git.sh`, porque configuração de remoto não vai no
  repositório. `git push` (para a `main`) continua rodando o CI. Alternativa nativa do GitHub, também válida:
  `[skip ci]` na mensagem do commit.
- Hoje o CI é **alarme** (avisa depois que entrou na `main`). Vira **portão** (bloqueia o merge) quando houver pull
  request e proteção da `main` — quando entrar outra pessoa.
- **Testcontainers 1.21.4 (2026-12-05, aprovado pelo fundador):** o Docker 29 das máquinas do GitHub Actions recusa o
  cliente do Testcontainers 1.19.8 que vem com o Boot 3.3.4 ("client version 1.32 is too old"), e o CI do backend
  quebrava. A propriedade `testcontainers.version` no `apps/api/pom.xml` sobe só essa dependência de teste; a 1.21.4
  negocia a versão da API do Docker. Sai quando o Spring Boot for atualizado (pendência registrada no `claudedoc.md`).

### DEC-RH-80 — Spring Security negando por padrão · `DECIDIDO` (2026-12-03)
- **Antes:** a autenticação era opcional por rota — protegida quando o controller declarava um contexto
  (`AuthenticatedPerson`, `CompanyContext`, `MemberContext`, `PlatformAdminContext`). Funcionava (50 rotas protegidas, 5
  públicas de propósito), mas uma rota nova sem contexto nascia pública sem aviso. E o `CompanyRlsFilter` aplica o
  `company_id` **da URL** antes de saber quem chama: numa rota esquecida, o RLS liberaria os dados daquela empresa.
- **Agora:** `spring-boot-starter-security` com uma `SecurityFilterChain` *stateless* (sem sessão HTTP, sem CSRF —
  token no cabeçalho, não em cookie). **Toda rota exige token válido**, exceto a lista pública explícita: abrir, renovar
  e encerrar sessão, cadastro de pessoa, prévia do convite, `GET /actuator/health` e o login social (`DEC-RH-81`).
  O token continua o mesmo (JWT próprio, `AccessTokenService`); um filtro valida e põe a pessoa no `SecurityContext`.
- **Divisão de trabalho:** o Spring Security responde "quem é você?" (autenticação), uma vez, para tudo. Os resolvers de
  contexto continuam respondendo "você pode isto, nesta empresa?" (empresa `ACTIVE`, vínculo, `@RequireRole`) — o
  desenho de três checagens do `DEC-RH-09` não muda.
- O filtro do Spring Security roda **antes** do `CompanyRlsFilter`: requisição sem token é recusada antes de abrir
  transação com o `company_id` da URL. A resposta 401 mantém o formato de erro do `ApiExceptionHandler`.
- Salvaguarda no build: teste de arquitetura que reprova rota de controller sem contexto de autenticação **e** fora da
  lista pública — as duas listas não podem divergir.

### DEC-RH-81 — Login com Google e Microsoft, ligado por e-mail verificado · `DECIDIDO` (2026-12-03)
- Escolha do fundador: a conta externa se liga à pessoa pelo **e-mail verificado**. Se existir pessoa com esse e-mail,
  entra nela; se não existir, **cria a pessoa** (conta global, `DEC-RH-28`). A senha continua valendo.
- **Ligação durável pelo identificador do provedor, não pelo e-mail:** tabela nova `person_external_identity`
  (`provider`, `subject` = o `sub` do provedor, `person_id`, `created_at`), única por `(provider, subject)`. O e-mail só
  é usado no **primeiro** login, para achar ou criar a pessoa; depois vale o `sub`, que não muda (e-mail muda).
- **Regra de verificação por provedor (segurança):**
  - **Google:** só aceita com `email_verified = true`.
  - **Microsoft:** o `email` do Entra ID **não é garantidamente verificado** (é o ataque conhecido como *nOAuth*: um
    administrador de outro tenant põe o e-mail de outra pessoa na conta). Só liga por e-mail quando o provedor afirma a
    verificação (declaração opcional `xms_edov = true`); sem ela, recusa a ligação por e-mail.
- **Pessoa sem senha:** `person.password_hash` passa a aceitar nulo; login por senha numa pessoa sem senha falha como
  senha errada. Feito numa **migration nova** (`V22__create_external_login_tables.sql`, junto das duas tabelas), não
  editando a `V1`: o banco de desenvolvimento já tinha aplicado a `V1` e o Flyway recusaria a mudança de checksum.
- **Depois do login no provedor, a sessão é do Arktall:** o backend abre a sessão própria (`SessionService.open`) e o
  token do Google/Microsoft não circula pelas telas. A entrega para as telas usa um **código de uso único** (válido por
  1 minuto, guardado só como hash) na URL de retorno; as telas trocam o código pela sessão em `POST /api/sessions/handoff`.
  Token nunca vai na URL.
- **Credenciais:** o fundador cria os clientes OAuth no Google Cloud e no Microsoft Entra (gratuito) e passa por
  variável de ambiente (`GOOGLE_CLIENT_ID`/`SECRET`, `MICROSOFT_CLIENT_ID`/`SECRET`). Sem as variáveis, o botão do
  provedor não aparece e o resto funciona.
- **Desktop (Tauri):** fica para o passo 5 — navegador do sistema + retorno por link do app; o backend já fica pronto.
- **Implementado (mesmo dia):** cadeia de segurança própria para `/oauth2/**` e `/login/oauth2/**` (sessão HTTP só
  durante a ida e volta ao provedor, encerrada no retorno); `OAuthClients` monta só os provedores com credencial;
  `GET /api/sessions/providers` diz quais botões mostrar; `/entrar/retorno` nas telas troca o código. O destino
  (`?next=`) atravessa o provedor no `sessionStorage` da aba.
- **Para ligar de verdade (fundador):**
  - Google Cloud Console → APIs e serviços → Credenciais → ID do cliente OAuth (aplicativo da Web). URI de
    redirecionamento: `http://localhost:8080/login/oauth2/code/google`. Tela de consentimento com os escopos
    `openid`, `email`, `profile` (não exigem verificação do app).
  - Microsoft Entra → Registros de aplicativo → novo (contas em qualquer diretório e contas pessoais). URI de
    redirecionamento Web: `http://localhost:8080/login/oauth2/code/microsoft`. Certificados e segredos → novo segredo.
    **Configuração de token → declaração opcional `xms_edov` no ID token** (sem ela, o login Microsoft recusa a
    ligação por e-mail, pela regra acima).
  - Rodar o backend com `GOOGLE_CLIENT_ID`/`GOOGLE_CLIENT_SECRET` e/ou `MICROSOFT_CLIENT_ID`/`MICROSOFT_CLIENT_SECRET`.

### DEC-RH-82 — Telas com dois modos de dados: simulado e backend real · `DECIDIDO` (2026-12-03)
- Pedido do fundador: não perder o modo simulado, para cuidar do design sem subir o backend. Em **Configurações →
  Aparência** há a chave **"Dados: simulados / backend real"**, guardada por computador (`localStorage`,
  `arktall.dataSource`); trocar recarrega a página (o MSW só pode ser ligado ou desligado no carregamento).
- A chave só existe em **build de desenvolvimento**. O build de produção não inclui o MSW nem a opção.
- No modo real: tela de login (senha, e Google/Microsoft quando configurados), token em memória, *refresh token* no
  `secureStore` da `Platform`, renovação automática perto dos 15 minutos. No modo simulado, continua a troca de persona.

### DEC-RH-83 — React Hook Form + Zod adotados aos poucos · `DECIDIDO` (2026-12-03)
- O `CLAUDE.md` (item 34) listava React Hook Form + Zod, mas eles nunca foram instalados e os formulários foram feitos à
  mão. Decisão: **adotar a partir do login**; os formulários existentes migram quando forem mexidos (o do admitido é o
  primeiro candidato). Nenhuma migração em massa.

### DEC-RH-84 — Operação básica agora, Docker depois · `DECIDIDO` (2026-12-03)
- **Agora:** README na raiz (como rodar tudo), **Maven Wrapper** (`mvnw`, versão do Maven fixada no repositório) e
  **Actuator** só com `health` exposto (`/actuator/health`, público, sem detalhes).
- **Docker/compose: adiado para a Fase 7.** No Linux o container é processo nativo (sem máquina virtual), mas não
  deixa o desenvolvimento mais rápido: o Postgres já roda nativo. O ganho do Docker é ambiente reproduzível e deploy,
  que chegam com a produção. O CI já usa containers via Testcontainers.
- **Ajuste no mesmo dia (descoberto ao ligar as telas):** o Postgres do sistema nunca tinha sido configurado (criar
  usuário exige `sudo`). O banco de **desenvolvimento** passa a rodar num container Podman (`scripts/dev-db.sh`, porta
  5433, volume `arktall-db-data`), sem `sudo` e igual aos testes: o app entra com usuário sem superusuário e sem
  `BYPASSRLS`, então o RLS vale como em produção. `scripts/dev-api.sh` sobe o banco e o backend (perfil `demo`). Não é
  compose nem imagem do app: o Docker de deploy continua na Fase 7.

## Rodada da experiência do RH/DP — 2026-12-03 (em andamento)

Aberta depois da análise da admissão pedida pelo fundador: o backend está bem estruturado, mas as telas mostram o estado
sem guiar o caminho (cards empilhados, ações todas juntas, a mesma moldura repetida). Esta rodada decide o fluxo do
RH/DP e só no fim o esqueleto do design. As perguntas abertas vão para o `claudedoc.md` §6 ao fim da sessão.

### DEC-RH-85 — Admissão com duas entradas · `DECIDIDO` (2026-12-03)
- A admissão nasce **do funil de vagas** (portal de vagas, Fase 4) **ou de uma entrada manual** (indicação, PJ que já
  presta serviço, readmissão, empresa que ainda não recruta pelo Arktall). As duas levam ao mesmo caminho.
- **Ordem de construção:** a entrada manual (que já existe) agora; a do funil quando o recrutamento chegar, com a porta
  prevista no desenho.

### DEC-RH-86 — Foco em RH/DP e núcleo antes do Acessos · `DECIDIDO` (2026-12-03)
- Primeiro: RH/DP, departamentos e a "intranet" (núcleo compartilhado por todos os apps). Acessos, TI e o preparo do
  primeiro dia vêm depois. **Revê a ordem do `DEC-RH-47`** (Acessos v1 logo depois da base).
- **Risco registrado:** o Acessos e o desligamento seguro com comprovante eram o diferencial para software houses; o
  RH/DP sozinho é o pedaço mais disputado do mercado. Rever esta ordem depois das conversas da P-5.

### DEC-RH-87 — Modelos de documento da empresa, com a marca dela · `DECIDIDO` no conceito (2026-12-03)
- A Arktall entrega modelos prontos (contrato, termos, ficha); **cada empresa edita os seus**: texto, campos que se
  preenchem sozinhos e logo. O que o admitido e o colaborador veem leva a marca da empresa, não a da Arktall.
- O documento gerado de uma pessoa continua imutável depois de emitido (RI-19); corrigir = gerar nova versão.
- **Implantação feita pela Arktall** para cada cliente novo (empresa configurada e organizada antes do uso): intenção
  comercial do fundador; preço e escopo na Fase 7.
- Em aberto: o editor (como se edita), assinatura, o que sobra da marca Arktall (nenhuma ou discreta).

### DEC-RH-88 — Contador e DP trabalham dentro do Arktall · `DECIDIDO` nível (a); nível (b) `EM ESTUDO` (2026-12-03)
- **(a) Decidido:** o contador (ou quem cuida do DP/eSocial) recebe a tarefa no Arktall, com dados prontos e prazo,
  e devolve o recibo, que o RH confere. O pacote ZIP deixa de ser o caminho principal. Compatível com `DEC-RH-42`/`44`.
- **(b) Em estudo:** o próprio Arktall transmitir ao eSocial. O fundador quer o processo completo; separar
  **(b1) eventos não periódicos** (admissão S-2200, alterações, afastamentos, desligamento S-2299, SST) de **(b2) folha**
  (eventos periódicos, cálculo, guias). (b2) é outro produto e revê o `DEC-RH-42`. Decidir depois da P-6, com a
  pergunta central: como não colidir com o sistema de folha que o contador já usa para o mesmo trabalhador.

### DEC-RH-74 — revisão aberta (2026-12-03)
- Os cards empilhados no detalhe da admissão (Vaga, Ficha, Documentos) foram avaliados pelo fundador como a pior
  decisão da tela: a admissão deve vir **em etapas**, e a mudança de etapa deve ser visível como mudança de lugar. Novo
  desenho na parte de design desta rodada.

### DEC-RH-89 — Convite por e-mail enviado pela conta da empresa · `DECIDIDO` (2026-12-04)
- O RH confirma que a pessoa passou e **o e-mail sai na hora** (sem passo extra). O RH acompanha ao vivo o que a
  pessoa envia (feed de atividade na admissão).
- O e-mail sai da **conta que a empresa conectar**: Google Workspace, Microsoft 365 ou conta pessoal (Gmail,
  Outlook.com). O destinatário pode ter qualquer endereço. Provedor transacional próprio só com clientes e aprovação.
  - Google: API do Gmail com o escopo `gmail.send` (sensível, não restrito: verificação do app pelo Google, sem custo;
    sem verificação o app fica limitado a 100 usuários novos). Nunca SMTP (exige escopo restrito).
  - Microsoft: Graph `POST /me/sendMail` com `Mail.Send` delegado, que vale para contas corporativas e pessoais
    (app multilocatário, endpoint `/common`).
  - Link copiável na tela continua como plano B.
- O e-mail traz uma **prévia da proposta sem dado pessoal** (cargo, empresa, data de início); salário, documentos e o
  que falta só depois do login, no Arktall.
- O admitido aceita ou recusa a proposta no Arktall (sem negociação dentro do sistema).
- **Conta criada pela empresa (2026-12-04):** a admissão cria o acesso do admitido ao ecossistema da empresa (vínculo,
  cargo, departamento, papel); a pessoa só **ativa** no primeiro clique do e-mail, sem cadastro. A empresa nunca define nem conhece a senha: a ativação é pelo link do e-mail (e, se a pessoa quiser, Google/Microsoft).
  Se o RH souber a senha, o aceite e a assinatura da pessoa perdem valor de prova. (Aceito em 2026-12-04.)

### DEC-RH-90 — O caminho da admissão, puxado pela data de início · `DECIDIDO` (2026-12-04)
- Etapas: **Proposta → Coleta (dados, documentos) → Exame admissional → Assinaturas → Registro → Primeiro dia**
  (primeiro dia detalhado depois). Itens andam em paralelo; as etapas são organizadas e fecham em ordem.
- **Exame antes da assinatura do contrato** (aceito em 2026-12-04): a NR-7 (item 7.4.3.1) exige o exame antes de a pessoa
  assumir as atividades; assinar só depois do ASO "apto" evita contrato assinado com alguém inapto. O fundador
  tinha posto as assinaturas junto da coleta.
- **Data de início guia tudo** (contagem regressiva, prazos legais) e o RH pode mudá-la a qualquer momento; mudar
  recalcula os prazos e avisa os envolvidos.
- **Lembretes:** e-mail para a pessoa; aviso no Arktall para quem admitiu e para o gestor. Prazo padrão de mercado
  (48 h a 5 dias), configurável pela empresa; no 2º dia sem resposta, alerta ao RH.
- **Passou do prazo** (aceito em 2026-12-04): nada automático; o RH decide com um clique (em espera de documento,
  prorrogar, cancelar, reabrir a vaga), conversando com a pessoa pela mensageria do Arktall quando ela existir (Fase 3).
- Admissão presencial possível; o normal é celular ou computador, a partir do e-mail.
- Cada envio do admitido fica no servidor assim que acontece (**rascunho no servidor**, por seção, separado do dado
  enviado; nada se perde e não precisa de cadastro provisório, porque a pessoa já está autenticada pelo convite), com data, IP e
  aparelho na auditoria (IP é dado pessoal: entra na retenção).
- Avisos ao admitido por e-mail. WhatsApp fica para depois (API oficial tem custo por conversa).

### DEC-RH-91 — Conferência em etapa própria, configurável, com devolução de uma vez · `DECIDIDO` (2026-12-04)
- A conferência é uma etapa em foco: só os documentos, lado a lado, com tela cheia.
- A lista do que conferir por tipo de documento vem pronta da Arktall e **a empresa configura**.
- **Devolução em lote:** a pessoa recebe **um** e-mail com tudo o que precisa corrigir. O RH confere
  cada documento quando ele chega (não espera todos) e as devoluções se acumulam até ele enviar o lote (aceito em
  2026-12-04).
- Erro de digitação: o RH corrige direto, com antes e depois na auditoria; quem está acima do RH vê quem mudou o quê.

### DEC-RH-92 — Documentos: editor por blocos e duas formas de assinar, custo zero · `DECIDIDO` no rumo (2026-12-04)
- Modelos prontos da Arktall (com a marca "feito com Arktall" discreta) que a empresa edita por **blocos**: texto,
  campos automáticos, imagem/logo, tabela, cabeçalho e rodapé. Editor de documento em fluxo de texto (TipTap/
  ProseMirror, MIT), não tela livre (aceito em 2026-12-04). **Guardado para o futuro:** editor livre estilo Canva para
  peças visuais (boas-vindas, crachá, comunicados).
- Modelos prontos por **pacote de segmento** (regra 32 do CLAUDE.md): software house primeiro (cessão de software,
  NDA, política de TI, teletrabalho); outros segmentos depois.
- Assinatura: **(1) eletrônica simples** (aceite no Arktall, reforçado) e **(2) com certificado** (empresa com e-CNPJ
  A1 assinando no servidor; admitido com a assinatura gov.br, gratuita e avançada pela Lei 14.063/2020, validada pelo
  Arktall). Sem serviço pago.
- **Pesquisa 2026-12-04:** a API de assinatura do gov.br é exclusiva de órgãos públicos; para empresa privada o caminho
  é a pessoa baixar o PDF, assinar no portal gov.br (exige conta prata/ouro) e enviar de volta; o Arktall valida.
  A CLT não exige forma especial para o contrato (art. 443); a eletrônica simples é o que serviços como Clicksign e
  DocuSign fazem. A eletrônica no Arktall é o padrão (sem atrito) e a gov.br é a opção forte (aceito em 2026-12-04).
- Implantação do cliente: assunto para a Fase 7.

### DEC-RH-93 — "Responsável pelo registro" como papel configurável · `DECIDIDO` (2026-12-04)
- Quem registra a admissão e devolve o recibo pode ser o **contador de fora** ou um **analista da própria empresa**;
  a empresa configura. O Portal do contador vira um lado desse papel, não um produto à parte.
- Ele recebe a tarefa com dados prontos e, se quiser, um arquivo para o sistema de folha dele; ele confere o recibo.

### DEC-RH-94 — Visão: RH + eventos do DP + folha no mesmo sistema · `VISÃO` (2026-12-04)
- O fundador quer o processo completo no Arktall: depois do RH, os eventos não periódicos do eSocial (b1) e a folha de
  pagamento (b2). Revê, como visão, o `DEC-RH-42` ("não vira contabilidade"): folha é DP, não contabilidade.
- O fundador decidiu **não** levar a pergunta da b1 aos contadores (P-6). Risco registrado: com a b1 sem a b2, o
  Arktall e o sistema de folha do contador transmitem o mesmo trabalhador; o caminho sem colisão é b1 e b2 chegarem
  juntas ou a b1 valer só para empresas cujo eSocial inteiro é feito no Arktall.

### DEC-RH-95 — Admissão em etapas numeradas e a intranet por setor · `DECIDIDO` no conceito (2026-12-04)
- A página da admissão de uma pessoa vira um **caminho numerado** (1, 2, 3…) com etapas concluídas marcadas, uma etapa
  por vez na tela, em vez de cards empilhados. As **estações de trabalho** (`DEC-RH-90`) são a visão do RH sobre todas
  as admissões; a etapa da pessoa e a estação usam a mesma tela de trabalho.
- Cada papel vê o próprio trabalho no Início. Rumo da **intranet**: cada setor (departamento) com suas pessoas,
  gestores e tarefas, conectado ao resto da empresa — liga com a P-9 (modelo de dados de plataforma).

### DEC-RH-96 — eSocial agora: preparar os dados, não transmitir · `DECIDIDO` (2026-12-04)
- O objetivo é o Arktall ser o único sistema (`DEC-RH-94`). Agora: mapear o leiaute do S-2200 contra a ficha e o
  contrato e completar os campos que faltam (Onda 1), para o dado nascer pronto para o eSocial e para a folha.
  Transmissão e folha depois do RH.
- **Confirmado pelo fundador (2026-12-04): deixar preparado já.** Inclui os dados **da empresa** que os eventos de
  tabela pedem antes de qualquer admissão (empregador S-1000, estabelecimentos S-1005, lotações S-1020): entram no
  cadastro completo da empresa (Fase 1, passo 2). As **rubricas** (S-1010) são da folha e ficam para ela.
  Monta-se o dado; não se gera XML nem se transmite.

### DEC-RH-97 — Um caminho único por pessoa; o painel é a porta · `DECIDIDO` (2026-12-04)
- O RH trabalha **pela pessoa**: abre o candidato e segue o caminho dele **até o fim** (vaga → candidato → documentos →
  exame → assinaturas → registro), cada etapa na sua tela de foco. A **conferência acontece dentro do caminho da
  pessoa**, só com os documentos dela; ao terminar, segue para a etapa seguinte.
- Quando o caminho trava (devolveu documentos, espera o exame, espera o contador), o RH **volta ao painel**. O painel
  de admissões (estações, "precisa de você hoje", lista de pessoas) é a entrada: mostra onde cada pessoa parou e leva
  direto à etapa certa dela. Não é lugar de trabalho por lote.
- Revisa o `DEC-RH-95`: as estações deixam de ser filas de trabalho de várias pessoas e viram a visão geral do painel.
- Protótipo de referência (privado do fundador): https://claude.ai/artifact/Es9RrMmRxccdDEwqNFFUJ9 — a tela 2
  (conferência de várias pessoas) fica como referência visual da tela de foco, filtrada para uma pessoa.

### DEC-RH-98 — Assinatura própria do Arktall para o admitido · `PROPOSTA` (2026-12-04)
- O fundador quer uma assinatura **desenvolvida no Arktall** para o admitido assinar sem sair do sistema.
- "Assinatura digital" no sentido legal brasileiro é a com certificado ICP-Brasil; emitir certificados exigiria o
  Arktall virar Autoridade Certificadora (credenciamento no ITI, auditoria): fora de questão. O que o Arktall constrói
  é a **assinatura eletrônica própria** (MP 2.200-2, art. 10, §2º; o modelo de Clicksign e DocuSign): identidade pela
  conta ativada pela pessoa + código no e-mail, hash SHA-256 do PDF, data e hora, IP e aparelho, página de assinaturas
  com código de verificação e uma página pública para conferir. O PDF final é **selado** pelo Arktall com um
  certificado da própria Arktall (e-CNPJ A1, custo anual: **precisa de aprovação do fundador**); sem ele, o selo usa um
  certificado próprio, que prova integridade mas não é reconhecido por validadores externos.
- A gov.br continua como opção mais forte (`DEC-RH-92`).

## Rodada do plano de implementação do RH — 2026-12-05

Fecha a rodada da experiência do RH/DP (`DEC-RH-85`…`98`) com o **como construir**. Conversa com o fundador em
2026-12-05, depois da análise do protótipo (`DEC-RH-97`). Detalhe da execução no `CLAUDE.md`, fase "Caminho do RH".

### DEC-RH-99 — Caminho da admissão por tipo de contrato · `DECIDIDO` (2026-12-05)
- Cada tipo de contrato tem o seu caminho: quais etapas existem, o que cada uma exige, o que trava a seguinte e quais
  prazos a lei impõe. **Códigos das etapas fixos no código** (`PROPOSAL`, `COLLECTION`, `MEDICAL_EXAM`, `SIGNATURES`,
  `REGISTRATION`, `FIRST_DAY`), porque cada etapa tem comportamento próprio; **o que se aplica a cada tipo, as travas e
  os prazos são dado** (seed da Arktall, versionado como a `retention_policy`; a empresa ajusta só o que é política).
  Sem motor de fluxo genérico.
- Nomes canônicos (substituem os do protótipo): **Proposta → Coleta (com a conferência dentro) → Exame → Assinaturas →
  Registro → Primeiro dia**. Etapa que não se aplica não aparece.
- Tabela inicial (provisória até a P-6):

  | Etapa | CLT (indeterminado, experiência, prazo determinado) | Aprendiz | Estágio | Temporário | PJ |
  |---|---|---|---|---|---|
  | Proposta | sim | + entidade formadora | bolsa, horas, supervisor, escola | não (vira "Cadastro") | escopo, valor, prazo, CNPJ |
  | Coleta | ficha completa | + matrícula | + declaração de matrícula, apólice | mínimo para acesso | dados da PJ |
  | Exame | ASO obrigatório (NR-7) | ASO | **política da empresa, desligado por padrão** | da agência | nunca |
  | Assinaturas | contrato e termos | contrato de aprendizagem | TCE (pessoa, empresa, escola) | termos de TI | prestação, NDA, cessão |
  | Registro | S-2200 até a véspera | S-2200 | S-2300 (prazo a validar) | — | — |
  | Primeiro dia | sim | sim | sim | sim | sim |
- **Exame em paralelo com a coleta** (pode ser agendado logo após o aceite); a trava legal é outra: **ninguém assina
  sem ASO apto** onde o exame se aplica. Ajusta o `DEC-RH-90`, que punha o exame depois da coleta.
- A tela desenha só as etapas que a API devolve; **nenhum `if` de tipo de contrato nas telas**.

### DEC-RH-100 — Combos de contrato e cargo em lista · `DECIDIDO` (2026-12-05, corrigido no mesmo dia)
- **Correção:** a primeira versão desta decisão entendeu "combo" como modelo de admissão por cargo. O fundador
  esclareceu: **combo é o pacote pronto por tipo de contrato**. Para cada tipo (CLT, experiência, prazo determinado,
  aprendiz, estágio, temporário, PJ), a Arktall entrega as etapas, os documentos pedidos, os termos gerados, os prazos
  legais e os marcos. **A empresa liga os combos que usa e ajusta só a política dela** (exame no estágio, padrão de
  experiência); o que a lei fixa não se desliga.
- O que vem da lei mora em `contract_step_rule`, tabela de referência da plataforma versionada por `valid_from` (como a
  `retention_policy`, `DEC-RH-99`); a política da empresa mora numa configuração por empresa e por tipo.
- **Cargo:** catálogo simples da empresa (`job_position`: nome e família opcional, para agrupar na lista), escolhido
  num **dropdown** na admissão, com "novo cargo" ali mesmo; o **nível** (Júnior, Pleno, Sênior, Especialista) é um
  campo separado. O desenho completo família → cargo → nível, com CBO, fica para uma rodada própria.
- Modelo de admissão por cargo (salário, jornada pré-preenchidos) **não entra agora**.

### DEC-RH-101 — Turma: várias admissões contratadas de uma vez · `DECIDIDO` (2026-12-05)
- Cada pessoa tem **a sua admissão e o seu caminho**; uma **turma** (`admission_group`) as amarra (mesmo modelo, mesma
  data de início ajustável por pessoa, mesmo gestor).
- Visão em matriz (pessoas × etapas, com quem está cada célula); ações em grupo com confirmação da lista (convites,
  exames na mesma clínica, contratos, **uma tarefa de registro ao contador com todos**, Primeiro dia compartilhado).
- Conclusão da turma quando todos os registros voltam (um fato e uma comunicação); cada pessoa conclui a sua. Desistência
  sai da turma com motivo, sem travar as outras; atrasado aparece em destaque.

### DEC-RH-102 — Tudo no Arktall; anexo do RH é item do processo · `DECIDIDO` (2026-12-05)
- O objetivo é o processo inteiro acontecer no Arktall. Quando um documento chega por fora, o RH anexa **no item**: ele
  entra na conferência como qualquer outro, com origem "enviado pelo RH" e auditoria. O sistema mostra quantos itens
  chegaram por fora (onde o processo vaza).

### DEC-RH-103 — Primeiro dia: pedido de requisitos que vira tarefas · `DECIDIDO` (2026-12-05)
- Depois de documentos e exame, o gestor ou o RH preenche um **pedido**: acessos, equipamento e o que mais a empresa usar.
  Cada item vira tarefa com responsável, prazo e evidência (modo manual guiado do Acessos). Itens vêm do modelo de
  admissão, editáveis na hora; quando o Acessos v1 chegar, vêm do catálogo e dos pacotes, na mesma tela.
- Puxa conscientemente um pedaço do Acessos para o RH (`DEC-RH-86`): só a lista de tarefas, sem catálogo nem conector.

### DEC-RH-104 — Tarefa como peça do núcleo · `DECIDIDO` (2026-12-05)
- `task`: responsável (pessoa ou papel), prazo, origem (módulo + entidade), estado, evidência e devolução. Primeiro uso:
  registro ao contador, itens do Primeiro dia e avaliação. Desenhada agora para servir ao Acessos (`provisioning_task`),
  TI e Chamados (responde a parte "tarefa com devolução" da P-10).

### DEC-RH-105 — Acompanhamento para todos os contratos · `DECIDIDO` (2026-12-05)
- Marcos por tipo de contrato (experiência: avaliação no dia 30, decisão antes dos dias 45 e 90; estágio: relatório
  semestral; aprendiz e temporário: fim de prazo; PJ: revisão antes de renovar). Cada marco gera uma avaliação curta ao
  gestor e termina em decisão (efetivar, prorrogar ou encerrar → nova vigência `CONTRACT_CHANGE` ou desligamento).
- **PJ é avaliado pela entrega do contrato** (escopo, prazo, qualidade), com modelo e vocabulário próprios, nunca como
  subordinado (risco de vínculo, `docs/CONTRATOS-E-PROCESSOS-DP.md` §2).
- Anotações entre RH e gestor sobre a pessoa, com auditoria e **sem segredo**: é registro profissional e dado pessoal do
  titular (LGPD art. 18). Vira conversa quando a mensageria chegar (Fase 3).

### DEC-RH-106 — Início do RH com cards vivos, sem área "Hoje" · `DECIDIDO` (2026-12-05)
- Receio do fundador aceito: uma área de tarefas alimentada só pela admissão ficaria vazia. O trabalho aparece onde
  acontece (quadro de Admissões com "com quem"; caminho da pessoa com "quem está devendo") e o **Início** do RH recebe
  cards do que está vivo (entradas da semana, experiências vencendo, pedidos do Primeiro dia, registros com prazo); sem
  pendência, mostra o estado da empresa (próximos 30 dias).
- O backend expõe as pendências num **formato único**, para folha, férias e desligamento entrarem depois sem tela nova.
- O painel de Admissões vira **quadro de acompanhamento**: estações contando pessoas, "com quem", filtros. Sai dele o
  bloco "precisa de você hoje".

### DEC-RH-107 — RH sem perder tempo · `DECIDIDO` (2026-12-05)
- Botão único de **próximo passo** em cada caminho (`nextAction` calculado pelo backend); ao abrir a pessoa, volta onde
  parou. Conferência por teclado (aprovar, devolver, navegar) com motivos de devolução padronizados num e-mail só.
- **Datas calculadas, nunca digitadas** (registro, fim de experiência, marcos), recalculadas quando a data de início muda.
- **As telas nunca calculam lei:** a API devolve etapas, travas, prazos e próximo passo prontos.

### DEC-RH-108 — Preparação do notebook: receita, comando e evolução até o agente · `DECIDIDO` no rumo (2026-12-05)
- Objetivo do fundador: o Arktall manda um **comando** para o notebook, que liga e se prepara sozinho. Caminho em degraus,
  do simples ao completo, todos a partir da mesma **receita de preparação** por modelo de admissão (programas pelo
  identificador do gerenciador de pacotes, ferramentas de dev, configuração do Git — **nunca credencial**):
  1. **Script gerado e executado uma vez** (PowerShell + `winget`, `brew`, `dnf`/`apt`): a TI baixa por link de uso único
     que expira, o script instala tudo (inclusive o app desktop do Arktall, que abre a boas-vindas da empresa no primeiro
     login) e avisa o Arktall (nome da máquina, sistema, número de série). Script mostrado com hash antes de rodar;
     edição da receita auditada. Custo zero.
  2. **Conector com o MDM do cliente** (Intune via Graph, Google), usando a licença que o cliente já paga (Fase 5).
  3. **Agente ou servidor MDM do Arktall** (Fase 8+): só com o investimento de segurança do item 24 do `CLAUDE.md`
     (assinatura de código, mTLS, atualização segura, pentest) e **aprovação de custo do fundador**. Avaliar integrar um
     MDM aberto antes de escrever um próprio.
- Ambiente de cada projeto fica no repositório do cliente (`devcontainer.json`); o Arktall aponta, não versiona.
- **Limite permanente:** nada de vigilância de produtividade (capturas de tela, registro de teclas, "tempo ativo"):
  LGPD, confiança e Portaria 671 (ponto só por REP-P).
- Ordem: fatia própria do módulo de TI logo depois do caminho da admissão, não no meio dele.

### DEC-RH-109 — Construção em fatias: mock completo e backend pronto para ativar · `DECIDIDO` (2026-12-05)
- Cada fatia entrega **as duas coisas**: as telas sobre os dados simulados (MSW), onde o fundador testa o máximo
  possível, e o backend da mesma fatia pronto e testado, para trocar a chave **Dados** (`DEC-RH-82`) e ativar.
- O mock segue o formato exato da API e calcula regras numa função pura testada que espelha o Java; um teste por fatia
  confere que mock e backend devolvem o mesmo formato. Resolve o atrito de 2026-12-03 (mock e backend divergindo).
- Revisa o `DEC-RH-74` (cards empilhados): tipos de página **Quadro, Caminho, Tela de foco, Assistente, Configuração**.

### DEC-RH-110 — Devolução em lote: aviso no Arktall agora, e-mail como consumidor do evento · `DECIDIDO` (2026-12-05)
- O lote de devoluções fica registrado e a pessoa vê tudo destacado no Arktall; o RH tem a **mensagem pronta**
  (assunto, HTML com a marca da empresa e texto simples, gerada pelo backend) para copiar e enviar.
- O envio grava o evento `AdmissionItemsReturned` na outbox. O e-mail pela conta da empresa (`DEC-RH-89`) entra depois
  como **consumidor desse evento**, usando a mesma mensagem, sem mexer na devolução. Depende das credenciais do
  `DEC-RH-81`.

### DEC-RH-111 — Exame e registro na rajada 2–5 · `DECIDIDO` (2026-12-05)
- **ASO:** o RH ou a pessoa anexam (a origem fica marcada) e o RH registra o resultado (apto/inapto). Sem apto, a
  pessoa não assina.
- **Registro:** o responsável pelo registro ainda **não entra** no Arktall. A tarefa de registro fica com o RH: ele
  envia o pacote ao contador como hoje e anexa o recibo quando volta. O acesso do contador chega com o Portal do
  contador (onda 3), usando a mesma tarefa.

