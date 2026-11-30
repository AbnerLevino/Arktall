# Arktall RH — Visão de Produto e Arquitetura

> **Nota de 2026-11-29 — direção atualizada.** Este documento descreve a visão do "Arktall RH" como produto de RH. Desde
> 2026-11-29, o produto é o **Arktall** (nome final desde 2026-11-30, `DEC-RH-72`; antes, "Arktall One"): um sistema único com módulos (RH é o primeiro; depois Acessos, TI, Chamados
> internos, Desk e outros), com público inicial em software houses. O conteúdo abaixo continua válido como visão do **módulo
> de RH**; a visão geral, as decisões novas e o plano estão no `CLAUDE.md`, que prevalece em caso de conflito.

Base conceitual: `Arktall RH — Visão (v1)`, de 18/11/2026. Esta versão amplia, atualiza contra o que já foi
construído, e separa explicitamente **visão de longo prazo** de **estado atual real** — as duas coisas estavam
misturadas no v1, e misturá-las é a forma mais fácil de alguém novo achar que o sistema já faz mais do que faz.

---

## 1. Resumo executivo

O Arktall RH quer ser o sistema único de RH de empresas pequenas e médias: o dado nasce na vaga e segue pela
admissão, pela vida do funcionário e pelo desligamento sem ser digitado de novo — e o contador da empresa faz
parte desse caminho, em vez de receber uma pilha de PDFs no fim do mês.

**Status em uma frase (20/11/2026):** a fundação de identidade, empresa, departamento e vínculo está construída
e testada contra Postgres real (Etapa 1); os módulos que entregam a visão de fato — entitlement, mensageria,
recrutamento e a admissão como ponte — ainda não existem em código.

## 2. O problema e a oportunidade

Em empresas pequenas e médias, o RH estratégico (vagas, avaliação, clima) e o Departamento Pessoal burocrático
(admissão, ponto, férias, atestados, rescisão) costumam viver em ferramentas separadas, ou em planilha e
WhatsApp. O mesmo dado — nome, cargo, salário, data de admissão — é digitado mais de uma vez, e o papel que
sobra ninguém sabe se pode descartar.

Essa é uma **hipótese de partida, não um fato validado**. Nenhuma conversa com empresa real ou contador real
aconteceu ainda (seção 9 trata disso em detalhe). Tratar isso como problema comprovado antes da validação seria
o primeiro erro de produto do projeto.

**Para quem:** empresas pequenas e médias, começando pela praça de Limeira (SP), e os contadores que as
atendem. O contador não é um público secundário — é tratado como ator do sistema (seção 5), porque a aposta do
produto é que ele valida e às vezes até vende o Arktall RH para os próprios clientes.

## 3. Proposta de valor

Quatro pilares, nenhum deles trivial de construir:

- **Um registro por pessoa em cada empresa.** O candidato vira funcionário no mesmo registro, sem recadastro.
  Isso não é só UX — é uma decisão de modelagem que já está em produção hoje: `membership` tem um
  `MembershipType` (`CANDIDATE` ou `EMPLOYEE`) na mesma linha, em vez de duas tabelas separadas ligadas por uma
  migração manual.
- **Documentos que nascem dos dados.** Admissão, férias e rescisão são gerados pelo sistema a partir do que já
  está cadastrado — sem planilha, sem editor de imagem, sem alguém preenchendo o mesmo nome e CPF pela quinta
  vez.
- **Contador como parte do sistema, não como destinatário de e-mail.** Ele entra como um tipo de acesso
  próprio (vínculo externo, convidado pelo `ADMIN` da empresa), valida o que o sistema gera e, nas fases mais
  avançadas, o que o sistema calcula.
- **Aberto a quem já tem equipamento.** O ponto, quando existir (fase 5), aceita marcações de aplicativo e de
  relógio físico já instalado na empresa; atestados são validados em plataforma oficial, não por foto de papel.

## 4. Princípios de produto e engenharia

O Arktall RH ousa onde o erro é barato e segue o padrão onde o erro é caro. "Ousar" e "ser convencional" não são
estilos — são decisões de **onde colocar o risco**. A pergunta que separa os dois casos: *se eu errar aqui,
quem paga, e quanto?*

| Postura | Quando usar | Exemplos no Arktall RH |
| --- | --- | --- |
| **Ousado** | Quem paga o erro é o próprio produto, com retrabalho | Vínculo único que vira funcionário; documentos que nascem dos dados; experiência pensada para empresa muito pequena; contador como ator do sistema; vender pela contabilidade |
| **Convencional, ou com parceiro** | Lei ou órgão já fixou a regra, e quem paga o erro é o cliente, com multa | Cálculo de verbas e folha; ponto conforme a Portaria 671; eSocial; assinatura com validade jurídica; validação de atestado em plataforma oficial; segurança e LGPD |
| **Cautela mesmo sendo ousado** | A decisão é difícil de desfazer depois | Identidade e multiempresa; histórico do contrato; trilha de auditoria; guarda de documentos por prazo |

"Convencional" não quer dizer copiar o concorrente mais próximo — quer dizer seguir o padrão que o mundo já
fixou, de forma correta e testada até "chata". Ninguém ganha nada inovando no cálculo de rescisão.

**Três perguntas antes de decidir algo novo:**

1. **Quem paga se eu errar?** O produto, com retrabalho, aponta para ousar. O cliente, com multa, aponta para o
   padrão.
2. **Consigo explicar em uma frase por que a convenção está errada aqui?** Se não, é novidade por novidade —
   não é motivo suficiente para fugir do padrão.
3. **É fácil desfazer?** Se não, a ousadia fica restrita ao conceito do produto, e a engenharia por baixo fica
   deliberadamente cuidadosa (ver seção 6 — isso é, em boa parte, o que `DECISOES-TECNICAS.md` registra).

Esses mesmos princípios já aparecem em decisões técnicas concretas tomadas na Etapa 1 — por exemplo, Row Level
Security no Postgres foi adotado desde o primeiro módulo (cautela num ponto difícil de desfazer: isolamento
entre empresas), enquanto o papel único por vínculo (`MembershipRole` como coluna simples, sem tabela de
múltiplos papéis) foi uma aposta deliberadamente simples, fácil de revisitar se a necessidade real aparecer.

## 5. Atores

São sete atores pensados na visão. O contador externo é o ator novo em relação a um RH tradicional: ele não é
funcionário de nenhuma empresa cliente e pode atuar em várias ao mesmo tempo.

| Ator | Quem é | O que faz | O que vê | Papel no código hoje |
| --- | --- | --- | --- | --- |
| Candidato | Pessoa com vínculo do tipo `CANDIDATE` | Candidata-se, conversa com a equipe, envia os documentos da admissão | Só as próprias candidaturas, conversas e documentos | `MembershipType.CANDIDATE` existe; fluxo de candidatura ainda não (Etapa 4, não iniciada) |
| Funcionário | Pessoa contratada, sem função de gestão | Ponto, férias, atestados (visão); hoje, só o próprio cadastro | Os próprios dados | `MembershipRole.MEMBER` |
| Gerente | Funcionário que lidera um departamento | Acompanha a equipe (visão); hoje, aparece em `department_manager` com histórico de atribuição | Os dados da própria equipe | `MembershipRole.MANAGER` |
| RH | Quem conduz recrutamento e admissão | Cria vagas, move candidaturas, contrata, prepara a admissão (visão); hoje, opera empresa/departamento/vínculo | Toda a empresa, menos dado de saúde | `MembershipRole.HR` |
| Administrador | Responsável pela conta da empresa | Configura a empresa, convida o contador, habilita módulos; tem tudo do RH | Toda a empresa | `MembershipRole.ADMIN` |
| Contador externo | Profissional ou escritório convidado pelo `ADMIN` | Valida dados de admissão e, depois, o que o sistema calcula | Dados contratuais e de remuneração das empresas que o convidaram; nunca dado de saúde | Ainda não existe — é o motivo de `MembershipType` já prever um terceiro valor possível no desenho, mesmo não implementado |
| Sistema | O próprio Arktall RH | Gera documentos, registra a trilha de auditoria, controla prazos | Age dentro de uma operação | Parcialmente: trilha de auditoria ainda não existe como módulo (Etapa 1 não a incluiu) |

O contador entra por convite do `ADMIN` e pode ser revogado por ele. Se, no futuro, um escritório de
contabilidade passar a ser uma entidade com carteira de clientes e vários usuários próprios, isso fica para uma
fase posterior — mas o desenho de identidade da Etapa 1 (pessoa única, multiempresa por natureza, nunca um
login por empresa) já permite essa evolução sem redesenho.

**Nota de hierarquia de risco:** `RH` e `MANAGER` nunca têm a mesma autoridade — um `MANAGER` do mesmo
departamento de uma vaga não pode operar recrutamento (ver `RA-16` em `DECISOES-TECNICAS.md`). Isso é
deliberado: liderar pessoas e decidir contratação são responsabilidades diferentes, mesmo quando a mesma pessoa
acumula os dois chapéus via dois vínculos ou duas atribuições.

## 6. Arquitetura macro da visão

O v1 descrevia a arquitetura como "3 camadas" numa imagem que não sobreviveu à exportação. A ideia por trás
dela, porém, é verificável no código e nas decisões já tomadas — e vale descrevê-la em texto, sem fingir que a
imagem existe:

```
┌─────────────────────────────────────────────────────────────┐
│  Módulos de domínio (o que o usuário vê e usa)               │
│  identity · company · membership · (futuro: entitlement,     │
│  messaging, recruitment, admissão como ponte)                 │
└───────────────────────────┬───────────────────────────────────┘
                             │ compartilham o mesmo núcleo de
                             │ identidade e empresa — por isso o
                             │ dado da vaga chega à admissão sem
                             │ ser digitado de novo
┌───────────────────────────┴───────────────────────────────────┐
│  Núcleo (shared)                                              │
│  autorização por recurso (CompanyContext/PlatformAdminContext)│
│  RLS como defesa em profundidade · tratamento de erro comum   │
└───────────────────────────┬───────────────────────────────────┘
                             │ tudo que depende de lei ou de
                             │ fornecedor externo fica atrás de
                             │ um adaptador — para poder trocar
                             │ sem tocar no núcleo
┌───────────────────────────┴───────────────────────────────────┐
│  Fronteira de integrações (ainda não construída)              │
│  eSocial · assinatura com validade jurídica · ponto (REP-P) · │
│  validação de atestado em plataforma oficial                  │
└─────────────────────────────────────────────────────────────┘
```

A regra de ouro desta arquitetura, já em vigor desde a Etapa 1: **os módulos de domínio compartilham identidade
e empresa, mas não acessam o interior um do outro** (regra explícita em `CLAUDE.md`, seção 4). Isso é o que
permite, por exemplo, que o módulo de recrutamento (quando existir) e o módulo de admissão leiam o mesmo
`membership` sem duplicar cadastro — mas sem que um módulo abra uma dependência direta no repositório interno
do outro.

A fronteira de integrações ainda é conceito puro — nenhum adaptador para eSocial, assinatura, ponto ou
validação de atestado existe hoje. Ela está desenhada desde já (ver "terreno preparado", seção 7) justamente
para que essas integrações entrem mais tarde sem reabrir o núcleo.

## 7. Fluxos principais

### 7.1 O fluxo de longo prazo: admissão como ponte (visão, ainda não construído)

A primeira entrega pensada no v1 é uma fatia fina que atravessa os dois lados do produto: a vaga e o candidato
(estratégico) viram o pacote de admissão (burocrático), validado pelo contador, sem ninguém redigitar nada.

1. A empresa cria a conta e convida o contador.
2. O RH publica uma vaga e a pessoa se candidata.
3. A equipe conduz a candidatura pelas etapas e conversa com o candidato.
4. O RH contrata: o vínculo do candidato vira funcionário (`MembershipType` muda de `CANDIDATE` para
   `EMPLOYEE`).
5. O sistema monta o pacote de admissão: ficha de dados e documentos gerados a partir dela. O novo funcionário
   completa os dados e envia os documentos.
6. O contador valida o pacote, e tudo fica registrado na trilha de auditoria.

**Critério de pronto proposto no v1:** uma empresa real contrata uma pessoa a partir de uma vaga, e o contador
dela recebe o pacote de admissão validado, sem redigitar dados. Esse critério ainda está de pé — nenhuma parte
dele foi entregue.

Escolher a admissão (em vez do recrutamento puro, ou de qualquer outra porta) como entrada é, em si, uma
hipótese a validar (H-02, seção 9) — a lógica é que ela tem risco legal baixo (gera documentos a partir de
dados que o sistema já tem, sem cálculo) e é o ponto onde os dois lados do produto se encostam de verdade.

### 7.2 O que já funciona hoje de fato (Etapa 1, construído e testado)

Nenhuma parte do fluxo 7.1 está implementada ainda. O que existe hoje é a fundação sobre a qual ele vai ser
construído:

1. Uma pessoa se registra (`identity/person`) e autentica (`identity/authentication` + `identity/session`) —
   sessão não carrega empresa, só `personId` (ver seção 8 do doc de engenharia).
2. Um `platform_admin` (staff do Arktall Software, não um cliente) cria uma empresa cliente
   (`company/company`), com CNPJ validado por dígito verificador.
3. O `ADMIN` daquela empresa organiza departamentos (`company/department`), com prevenção de ciclo na
   hierarquia.
4. Pessoas entram como `membership` (`membership/membership`) com um papel (`MEMBER`, `MANAGER`, `HR`,
   `ADMIN`) e, opcionalmente, um departamento e cargo.
5. Promoção, transferência e desligamento são operações orquestradas (`MembershipService`) que fecham e abrem
   vigências em `membership_assignment` e em `department_manager` na mesma transação — nada fica inconsistente
   mesmo se o processo for interrompido no meio.

Isso é deliberadamente **menos** do que o fluxo da visão: candidatura, admissão, documentos e contador ainda não
existem. Quem lê só a seção 7.1 e assume que isso já funciona vai se surpreender ao abrir o código.

## 8. Roadmap por fases

As fases do v1 vão do menor ao maior risco legal, sem datas — ainda não há velocidade medida para estimar
prazo. A ordem da fase 2 em diante é hipótese: o que as primeiras empresas e contadores pedirem pode reordenar.

| Fase | O que entrega | Risco legal | O que precisa existir antes | Status (20/11/2026) |
| --- | --- | --- | --- | --- |
| 0. Validar | Conversas com empresas e contadores de Limeira; decidir perguntas abertas | Nenhum | Roteiro de entrevista e uma empresa disposta a testar | Não iniciado |
| 1. Primeira entrega | Admissão como ponte, com contador e auditoria | Baixo | Fundações da seção 7.1 | Não iniciado — é o MVP (etapas técnicas MVP-1 a MVP-4: app desktop, mensagens, recrutamento, admissão); planos e assinaturas adiados |
| 2. Atestados | Envio pelo funcionário e validação em plataforma oficial | Médio (dado de saúde) | Auditoria e acesso separado por tipo de dado | Não iniciado |
| 3. Férias | Geração dos documentos de férias | Médio | Contrato com histórico e motor de regras versionadas | Não iniciado |
| 4. Desligamento | Checklist, documentos e cálculo supervisionado de verbas, com envio ao eSocial | Alto | Motor de regras, conferência do contador, adaptador do eSocial, prazo de 10 dias corridos, estado de recusa de assinatura | Não iniciado |
| 5. Ponto | Marcações por aplicativo e relógio físico, padrão REP-P | Alto | Adaptador por fabricante, registro no INPI, cuidado com biometria (LGPD) | Não iniciado |
| 6. RH estratégico | Desempenho e promoção, sempre confirmada por uma pessoa | Médio | Histórico de contrato e salário com acesso restrito | Promoção/transferência já existem tecnicamente (`MembershipService`), mas sem a camada de desempenho |
| 7. Folha | Cálculo de folha de pagamento | Máximo | Estudo próprio; considerar parceiro ou integração com a folha do contador | Não iniciado |

**Importante:** este roadmap de produto não é o mesmo que o plano de etapas técnicas do `CLAUDE.md` (seção 6
daquele arquivo, e seção 10 do doc de engenharia deste conjunto). O plano técnico entrega a fundação
(identidade, empresa, entitlement, mensageria, recrutamento) *antes* de chegar na fase 1 deste roadmap de
produto — "Etapa 1 técnica" não corresponde a "Fase 1 de produto".

## 9. Hipóteses e riscos aceitos

Nada nesta visão foi validado com cliente real. As hipóteses abaixo são o que a primeira entrega de produto
precisa confirmar ou derrubar — de preferência antes de escrever código do fluxo de admissão.

### Hipóteses

| ID | Hipótese | Como validar | Se for falsa |
| --- | --- | --- | --- |
| H-01 | Manter documentos de RH em dia é uma dor aguda em empresas pequenas de Limeira | Conversas sobre a última admissão e a última demissão: quem fez, quanto levou, o que deu errado, onde estão os papéis | Rever o problema antes de construir |
| H-02 | A admissão é uma porta de entrada melhor que o recrutamento puro | Perguntar qual das duas dores é maior e quem já paga para resolver alguma | Trocar a ordem da primeira entrega |
| H-03 | Contadores topam validar dentro do sistema e indicar a clientes | Conversas com contadores sobre o que precisam receber e o que hoje refazem | Reduzir o contador a quem recebe exportações |
| H-04 | Empresas pequenas trocam planilha e WhatsApp por um sistema | Observar como contratam hoje e o que as faria mudar | Simplificar ainda mais ou mudar o público |
| H-05 | A conferência do contador é viável como forma de controlar o risco de cálculo | Perguntar se ele aceita conferir cálculos feitos pelo sistema e como cobraria | Buscar parceiro de cálculo ou adiar a fase 4 |

### Riscos aceitos pelo fundador

| Risco | Como se reduz |
| --- | --- |
| Escopo grande para uma pessoa construir | Fases por risco e uma primeira entrega fina (seções 7–8) |
| Erro de cálculo ou de documento gera multa ao cliente | Regras versionadas, casos de teste conferidos por contador, conferência humana e memória de cálculo |
| Exigências legais mudam (ponto, eSocial, atestado) | Integrações isoladas em adaptadores, para trocar sem tocar o núcleo (seção 6) |
| Responsabilidade por erro | Contrato com o cliente e revisão de advogado trabalhista antes das fases 4 a 7 |
| Dado sensível (salário, saúde, biometria) | Acesso por tipo de dado, trilha de auditoria e LGPD desde a primeira entrega |

### Perguntas para as primeiras conversas de validação

1. Da última vez que contratou, o que foi feito em papel, planilha ou mensagem, e quanto tempo levou?
2. Da última vez que demitiu, quem calculou a rescisão e o que deu errado?
3. Onde estão guardados os documentos de quem já passou pela empresa, e por quanto tempo?
4. (Contador) O que você mais refaz quando recebe os dados de uma admissão?
5. (Contador) Você conferiria dados e cálculos dentro de um sistema da empresa cliente?

## 10. Estado atual e próximos passos

Em 21/11/2026: a Etapa 1 técnica (identidade, empresa, departamento, vínculo, autorização por recurso, RLS)
está construída, testada contra Postgres real e committada. No mesmo dia o foco mudou para um MVP usável: um
aplicativo desktop (depois web) com recrutamento, admissão e mensagens simples. Planos e assinaturas foram
adiados, com tudo o que foi decidido guardado para retomar depois. Nenhuma parte do roadmap de produto (seção 8)
começou — a primeira entrega de produto (admissão) agora faz parte do próprio MVP (etapas técnicas MVP-1 a MVP-4).

Para o detalhe de como essa fundação foi construída, as convenções de código, a estratégia de testes e o plano
técnico etapa por etapa, veja `02-engenharia-software.md`, neste mesmo diretório.

## 11. Referências

As exigências de ponto, rescisão e validação de atestado citadas na seção 8 vieram de fontes de mercado e
normas públicas, e devem ser conferidas com um especialista antes de cada fase correspondente:

- [Portaria 671 e REP-P (Pontotel)](https://www.pontotel.com.br/aplicativo-de-ponto-eletronico)
- [Registro no INPI (Genyo)](https://genyo.com.br/?p=82663)
- [Prazos da rescisão (Contábeis)](https://www.contabeis.com.br/noticias/76159/homologacao-trabalhista-regras-prazos-e-mudancas-na-lei/)
- [Resolução CFM 2299/2021](https://abmes.org.br/public/arquivos/legislacoes/Resolucao-CFM-2299-2021-09-30.pdf)
- [Decreto 10.278/2020](https://planalto.gov.br/ccivil_03/_ato2019-2022/2020/decreto/d10278.htm)
