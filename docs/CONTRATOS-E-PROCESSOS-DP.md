# Contratos e processos de DP — planejamento (2026-11-29)

> **Status: planejamento, a validar.** Escrito na rodada da Fase 0 (`DEC-RH-53`, passo 0.7 do `CLAUDE.md`). O conteúdo
> jurídico-trabalhista abaixo é o entendimento do assistente sobre a legislação, **não é parecer de contador nem de
> advogado**. Tudo que vira regra no banco (`CHECK`) fica `PROPOSTA` até a validação com contadores (pendência **P-6**,
> roteiro em `docs/PESQUISA-FUTURO-CONTABIL.md` §5). Corrigir antes do deploy zero é barato (`DEC-RH-22`); depois, é
> migração de dados reais.

## 1. Por que este documento existe

O tipo de contrato não é só "qual motivo de desligamento vale". Ele decide **quais processos se aplicam à pessoa** em todos
os módulos: se ela tem ponto, férias ou recesso, se o acesso dela expira, que documentos a admissão pede, que prazos o RH
precisa vigiar e o que o contador recebe. Planejar isso agora evita descobrir depois que o modelo só sabia pensar em CLT.

Princípios já decididos:
- **Termo geral nas telas: colaborador** (`DEC-RH-52`). "Funcionário" só para empregado de fato (CLT e aprendiz).
- **O tipo mora no contrato, não no vínculo** (`employment_contract` com vigência, v2 §8). Trocar de contrato fecha uma
  vigência e abre outra no mesmo vínculo.
- **O contrato termina com o seu motivo**, amarrado ao tipo por `CHECK` na mesma linha (escolha (b) do fundador).
- **Lei fixa × política configurável:** o que a lei fixa o sistema impõe; o que é política da empresa, ela configura.
- **O Arktall não é sistema de contabilidade** (`DEC-RH-42`): folha, cálculo de encargos e envio ao eSocial são do contador.
  O Arktall captura os dados certos, gera documentos, vigia prazos e entrega ao contador um pacote limpo.

## 2. Os tipos de contrato

| Tipo (nome provisório no código) | O que é | Quem é o empregador | Prazo (lei) | Base legal (a validar) |
|---|---|---|---|---|
| CLT por prazo indeterminado (`CLT`) | Emprego comum | A empresa | Sem fim | CLT |
| CLT de experiência (`CLT_TRIAL`) | Prazo determinado curto, para avaliação | A empresa | Até 90 dias no total, uma prorrogação | CLT art. 443 §2º "c", 445 parágrafo único, 451 |
| CLT por prazo determinado (`CLT_FIXED_TERM`) | Serviço transitório ou atividade temporária da empresa | A empresa | Até 2 anos | CLT art. 443 §2º, 445 |
| Aprendiz (`APPRENTICE`) | Formação técnico-profissional, de 14 a 24 anos (sem limite de idade para PcD) | A empresa | Até 2 anos | CLT art. 428 a 433; Lei 10.097/2000 |
| Estágio (`INTERN`) | Ato educativo; **não é emprego** | Ninguém (termo de compromisso entre estudante, empresa e escola) | Até 2 anos na mesma empresa (exceto PcD) | Lei 11.788/2008 |
| Temporário (`TEMPORARY`) | Trabalhador de agência de trabalho temporário cedido à empresa | **A agência**, não a software house | 180 dias + até 90 de prorrogação | Lei 6.019/1974 (alterada pela Lei 13.429/2017) |
| PJ (`CONTRACTOR`) | Prestação de serviços por pessoa jurídica | Ninguém (contrato civil entre empresas) | O que o contrato definir | Código Civil art. 593 e seguintes |

Fora por enquanto, registrados para não serem esquecidos: **CLT intermitente** (CLT art. 452-A), **autônomo** e
**cooperado**. Entram se as conversas com software houses (P-5) mostrarem uso real.

**Cuidado com o PJ (pejotização):** se a relação tiver subordinação, pessoalidade, habitualidade e onerosidade (CLT art. 3º),
a Justiça do Trabalho pode reconhecer vínculo de emprego. O sistema **não deve tratar PJ como funcionário**: nada de ponto,
férias, avaliação de desempenho como subordinado ou "desligamento por justa causa". É risco jurídico para o cliente e
motivo de reclamação contra o produto.

## 3. Quais processos se aplicam a cada tipo

| Processo / módulo | CLT (todos) | Aprendiz | Estágio | Temporário | PJ |
|---|---|---|---|---|---|
| Admissão completa de DP (ficha, documentos, exame admissional, pacote ao contador) | Sim | Sim + matrícula no programa de aprendizagem | Parcial: termo de compromisso, seguro contra acidentes, supervisor | Não (é da agência); só cadastro e documentos de acesso | Não; só contrato e dados da empresa prestadora |
| Ponto (futuro) | Sim | Sim (jornada reduzida) | Controle de jornada do estágio (até 6 h/dia e 30 h/semana no ensino superior) | Conforme a agência | **Nunca** |
| Férias | Sim | Sim | **Recesso** (30 dias após 1 ano, proporcional), não férias | Da agência | **Nunca** |
| Acessos (Fase 2) | Sim | Sim | Sim, com expiração | Sim, com expiração | Sim, com expiração |
| TI / equipamentos (Fase 6) | Sim | Sim | Sim | Sim | Sim (com termo) |
| Desligamento com plano ordenado de acessos e comprovante | Sim | Sim | Sim | Sim | Sim |
| Aviso de fim de prazo | Experiência e prazo determinado | Fim do contrato e limite de idade | Fim do termo e limite de 2 anos | Fim dos 180/270 dias | Fim do contrato, se houver |

Consequência para o código: **cada módulo pergunta ao contrato vigente o que se aplica**, nunca o contrário. É a regra
"feature que cruza módulos pertence a quem executa" (`DEC-RH-51`) aplicada aos contratos.

## 4. Lei fixa × política da empresa

| Regra | Quem decide | Exemplo |
|---|---|---|
| Duração máxima de experiência, prazo determinado, aprendiz, estágio e temporário | **Lei** (sistema impõe) | Estágio não passa de 2 anos na mesma empresa |
| Número de prorrogações da experiência | **Lei** | Uma só |
| Data de fim obrigatória | **Lei** para experiência, prazo determinado, aprendiz, estágio e temporário | — |
| Padrão de experiência | **Empresa** | 45 + 45 ou 90 dias direto |
| Data de fim obrigatória para PJ | **Empresa** | Contrato PJ sempre com prazo de 12 meses |
| Antecedência dos avisos de fim de prazo | **Empresa** | Avisar 15 dias antes |
| Quais tipos a empresa usa | **Empresa** | Software house que não contrata aprendiz esconde o tipo |

Como fica no sistema: os limites da lei ficam **como dado por tipo de contrato** (regra como dado, decisão 32 do
`CLAUDE.md`), versionados por data de vigência da lei. A política da empresa fica numa configuração por empresa. **Quando
implementar a configuração da empresa** (já no 0.8 ou só nas telas) é pergunta da rodada do 0.8.

## 5. Matriz provisória: motivo de término × tipo

Valores técnicos atuais do `EndReason`, mantidos (escolha (b): amarrar e combinar, sem tabela de motivos). Na tela, cada
valor ganha **rótulo por tipo** (`DEC-RH-52`).

| Motivo (`EndReason`) | CLT | Experiência / prazo determinado | Aprendiz | Estágio | Temporário | PJ |
|---|---|---|---|---|---|---|
| `RESIGNATION` (saída por iniciativa da pessoa) | ✅ | ✅ | ✅ | ✅ "Encerramento pelo estagiário" | ✅ | ✅ "Encerramento pelo prestador" |
| `DISMISSAL_WITHOUT_CAUSE` (saída por iniciativa da empresa) | ✅ | ✅ (rescisão antecipada) | ✅ (a validar: art. 433 limita as hipóteses) | ✅ "Encerramento pela empresa" | ✅ | ✅ "Encerramento pela empresa" |
| `DISMISSAL_WITH_CAUSE` (justa causa) | ✅ | ✅ | ✅ (falta disciplinar grave) | ❌ | ✅ | ❌ |
| `MUTUAL_AGREEMENT` (acordo, CLT art. 484-A) | ✅ | ✅ (a validar) | ❌ (a validar) | ✅ "Encerramento de comum acordo" | ❌ | ✅ "Distrato" |
| `CONTRACT_END` (fim do prazo) | ❌ | ✅ | ✅ | ✅ | ✅ | ✅ |
| `RETIREMENT` (aposentadoria) | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ |
| Novo: troca de contrato (ex.: experiência → indeterminado, estágio → CLT) | Fecha a vigência sem desligar o vínculo. **Valor e nome a decidir no 0.8** | | | | | |

Perguntas para os contadores (P-6): as células marcadas "a validar"; se aprendiz tem rescisão por iniciativa da empresa fora
das hipóteses do art. 433; se o temporário deve aparecer no Arktall como colaborador ou como "terceiro"; o que o escritório
precisa receber em cada término.

## 6. O que o Arktall faz e o que fica com o contador

> **2026-12-03:** fronteira refinada e catálogo completo do RH/DP em `docs/PLANO-RH-DP.md` §2 e §6 (`DEC-RH-75`,
> `PROPOSTA`). A tabela abaixo continua válida como resumo.

| O Arktall faz | Fica com o contador |
|---|---|
| Cadastro com os dados certos por tipo de contrato | Folha de pagamento e encargos |
| Documentos gerados a partir dos dados (contrato, termo de estágio, termo de equipamento) | Cálculo oficial da rescisão |
| Avisos de prazo (experiência, estágio, aprendiz, temporário, PJ) | Envio de eventos ao eSocial |
| Checklist de admissão e de desligamento por tipo | Guias e obrigações acessórias |
| Pacote de admissão e de desligamento entregue ao contador | Validação legal do que o sistema gerou |
| Acessos e equipamentos concedidos e revogados com comprovante | — |

## 7. Impacto no modelo de dados (resumo para o passo 0.8)

- **`employment_contract`** (v2 §8): `id`, `company_id`, `membership_id`, `employment_type`, `job_title`, `salary_amount`,
  `weekly_hours`, `valid_from`, `valid_to`, `end_reason`, `created_by`, `created_at`. RI-16 (vigências sem sobreposição, com
  `btree_gist`) e RA-14 (nova vigência fecha a anterior na véspera, na mesma transação).
- **`CHECK` da matriz** dentro do `employment_contract` (tipo × motivo), e `CHECK` de "data de fim obrigatória" para os
  tipos em que a lei exige.
- **Perguntas da rodada do 0.8:** nomes finais dos tipos; se `membership.end_reason` sai (o motivo passa a ser o do último
  contrato) ou fica como espelho; se `membership.job_title` deixa de ser a fonte da verdade (já previsto no v2, DA-01);
  configuração da empresa agora ou nas telas; se os limites da lei entram já no 0.8 ou num passo próprio.
