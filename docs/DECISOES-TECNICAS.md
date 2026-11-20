# Arktall RH — Decisões técnicas e de negócio (continuação do Modelo de Dados v2)

> Este arquivo existe porque a primeira rodada de decisões do projeto foi tomada num chat que não está mais
> acessível — só sobreviveu no `docs/modelo-de-dados-v2.md` que o fundador conseguiu exportar. Para não repetir
> isso, toda decisão fechada a partir de 2026-11-18 é registrada aqui, com o código correspondente do documento
> original quando se aplica (DM/RI/RA/DA) ou um código novo `DEC-RH-xx` quando é uma decisão nova, ainda não
> prevista no v2.
>
> Status possíveis: `DECIDIDO`, `EM ABERTO` (aguardando resposta do fundador), `BLOQUEADO` (depende de outra
> decisão ainda em aberto).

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
Criada uma tabela nova, `platform_admin`, fora do `membership` — marca quem é staff da plataforma (o fundador e
funcionários da Data System que ele autorizar), com permissão para criar empresa cliente, mudar `company.status`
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
`SUSPENDED` e `CANCELED` bloqueiam igualmente o uso do sistema pelos funcionários daquela empresa. O
`AuthorizationGuard` (ver "Mecanismo de contexto de empresa") passa a checar `company.status = ACTIVE`, além do
vínculo em si, antes de autorizar qualquer operação dentro daquela empresa.

### company_module na criação da empresa · `DECIDIDO` (2026-11-19)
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
