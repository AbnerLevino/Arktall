# CLAUDE.md — Arktall

> Arquivo de entrada para qualquer assistente de IA (ou pessoa) trabalhando neste repositório. Leia inteiro antes de agir.
> Arktall é o produto da **Arktall**, empresa do próprio fundador. Não tem relação com nenhum empregador do fundador nem
> com outros projetos pessoais dele — **não cite esse contexto aqui nem em nenhum arquivo do repositório**.
> Legenda de status das decisões: **[F]** decidido pelo fundador · **[R]** recomendação do assistente, aguardando confirmação
> do fundador (não vira código sem confirmação registrada) · **[E]** decisão existente no repositório, mantida.
> **Precedência:** em caso de conflito, este `CLAUDE.md` prevalece sobre `claudedoc.md` e sobre os documentos em `docs/`
> escritos antes de 2026-11-29 (eles descrevem a direção antiga "Arktall RH"). `docs/DECISOES-TECNICAS.md` continua sendo o
> registro oficial de cada decisão individual.

---

# Visão Geral e Nova Direção

## Objetivo central

Arktall é **um sistema único para a empresa inteira**: as pessoas no centro, e todos os módulos (RH, acessos, TI, chamados
internos, Desk, projetos, BI) compartilhando os mesmos dados, a mesma identidade, as mesmas permissões e a mesma área de
trabalho. A tese que o fundador quer pregar: **tudo compõe um só sistema; a empresa usa só o Arktall**. Não é integração
"colada" entre ferramentas separadas — é um núcleo comum com módulos por cima.

- **Público inicial:** software houses e empresas que desenvolvem software (faixa de referência: 15 a 100 pessoas), servindo
  **todos os setores dessas empresas** (dev, comercial, financeiro, suporte, administrativo) — não só os devs. Outros
  segmentos depois, via pacotes de configuração por segmento (não via código específico).
- **Princípio de crescimento:** começar pequeno e com a cabeça no chão, com liberdade para pensar o futuro. Cada módulo novo só
  começa quando o anterior estiver usável (e, a partir da fase comercial, com cliente usando).
- **Diferencial central:** a pessoa é o gatilho. Admitir, realocar e desligar alguém dispara automaticamente o que cada módulo
  precisa fazer (acessos, equipamentos, tarefas, comunicação), com histórico e auditoria.

## O que mudou em relação ao estado atual do repositório

| Antes (repo até 2026-11-22) | Agora |
|---|---|
| Produto "Arktall RH", plataforma SaaS de RH | Produto **Arktall** (nome final, `DEC-RH-72`), sistema único com módulos; RH é o primeiro módulo |
| Empresa "Arktall Software" | Empresa **Arktall** |
| Público: pequenas e médias empresas em geral | Público inicial: **software houses e empresas de desenvolvimento**, com todos os seus setores |
| Vínculo só `CANDIDATE`/`EMPLOYEE`, desligamento com motivos de CLT | **CLT, PJ, estágio, temporário e aprendiz**: tipo, vigência, fim e motivo de término no `employment_contract` (`DEC-RH-53`); termo geral **colaborador** (`DEC-RH-52`) |
| Nenhum evento de domínio | Admissão, realocação, troca de papel e desligamento passam a **publicar eventos** consumidos pelos módulos (outbox proposta, `DEC-RH-56`) |
| Sem conceito de acessos externos | Módulo **Acessos**: o Arktall é a fonte da verdade sobre os acessos da empresa |
| Mensageria planejada como "conversa da candidatura" | Mensageria como **motor de conversas genérico** (base do chat interno e do Desk) |
| Etapa 2 (planos/features) adiada como cobrança | Etapa 2 vira também o **licenciamento de módulos** (`@RequireFeature` = módulo contratado) |

**Continua valendo integralmente:** toda a Etapa 1 (agora entendida como **núcleo da plataforma**, não "o RH"), todo o plano
do MVP-1 (`docs/MVP-1-DESENHO-TECNICO.md`), o MVP-2/3/4, o Portal do contador e todas as decisões `DEC-RH-01`…`DEC-RH-45` em
`docs/DECISOES-TECNICAS.md`, salvo onde este arquivo disser explicitamente o contrário. As decisões da nova direção são
`DEC-RH-46`…`58` (rodada de 2026-11-29).

**Fora do escopo desta versão do arquivo:** documentação de arquitetura, de segurança e de modelagem de dados da nova direção
— será feita numa etapa separada. Até lá, o modelo de dados vigente é o de `docs/modelo-de-dados-v2.md` +
`docs/DECISOES-TECNICAS.md`.

## Organização atual dos módulos (pacotes)

```
com.arktall               (renomeado de com.arktall.rh em 2026-11-29 — DEC-RH-55; reorganizado em 2026-11-30 — DEC-RH-73)
  identity/      pessoa (person/), sessão (session/), autenticação, "quem sou eu" (me/)
  platform/      platform_admin — administração das empresas clientes
  company/       empresa (raiz) e department/
  membership/    vínculo (raiz), assignment/, contract/ (employment_contract), invite/ (convite), record/ (ficha)
  core/          peças compartilhadas: file/ (arquivo), audit/ (auditoria), document/ (documento, modelo, retenção)
  admission/     módulo de Admissão (raiz) e requirement/ (catálogo) — DEC-RH-65…71
  shared/        authorization/ (contextos, RLS), web/ (ApiException, handler, CORS), events/ (outbox), tenancy/
  demo/          dados de demonstração (só com o perfil Spring `demo`; nunca em produção)

Dentro de cada assunto (DEC-RH-73, verificado pelo ArchitectureTest no build):
  (raiz)       domínio: entidades, serviços, repositórios, máquina de estados — o que é de pacote fica protegido
  web/         borda HTTP: controllers e montadores de resposta; web/dto/ = um record por arquivo
  exception/   exceções do assunto (estendem shared/web/ApiException)
Regras: controller só em web/; web/ nunca usa repository; o domínio nunca depende de web/; o núcleo nunca depende de
admission/ (módulo se pendura no núcleo e fala por evento).
apps/            (criado em 2026-11-30 — DEC-RH-59; backend movido para cá em 2026-12-03 — DEC-RH-78)
  api/           backend Java (Maven: pom.xml, mvnw, src/) — o pacote com.arktall acima
  ui/            todas as telas (React); nunca importa Tauri — usa a interface Platform
    src/shell/     casca: manifesto de apps (apps.ts), barra de apps, navegação, seletor de empresa (DEC-RH-60)
    src/api/       tipos espelhando o Java, consultas (TanStack Query) e mocks/ (MSW, dados simulados)
    src/platform/  porta Platform + implementação web
    src/features/  telas por assunto: home, organization, hr, painel, personal
  desktop/       moldura Tauri 2 (ainda não criado — passo 5)
  web/           mesma ui/ publicada como site (ainda não criado)
```

Telas: `npm install` e `npm run dev` na raiz (http://localhost:5173, dados simulados); `npm test` e `npm run lint`.
Backend: `cd apps/api && ./mvnw verify` (JDK 21 + `podman.socket`). Passo a passo completo no `README.md`.

## Mapa dos documentos

**Status (o que está acontecendo)** — só dois, nunca crie um terceiro:

| Documento | Para que serve |
|---|---|
| `CLAUDE.md` | Entrada do projeto: visão, decisões resumidas, plano em fases, protocolo, "Onde paramos" |
| `claudedoc.md` | Passagem de contexto e **ponto exato de retomada**; também é o resumo para colar em outra IA |

**Ativos (consultar no trabalho de agora):**

| Documento | Para que serve |
|---|---|
| `docs/DECISOES-TECNICAS.md` | Registro oficial de cada decisão (`DEC-RH-xx`); vale mais que o v2 em conflito |
| `docs/modelo-de-dados-v2.md` | Modelo de dados: entidades, `DM`/`RI`/`RA`/`DA`; o `employment_contract` do passo 0.8 está na §8 |
| `docs/CONTRATOS-E-PROCESSOS-DP.md` | Tipos de contrato, processos por tipo, matriz provisória; base do passo 0.8 |
| `docs/MVP-1-DESENHO-TECNICO.md` | Como fazer a Fase 1 (backend, telas, Tauri, `Platform`) |
| `docs/ADMISSAO-TECNICO.md` | Especificação da fase Admissão (fluxo, estados, telas, modelo, retenção, API, passos A0–A13); decisões em `DEC-RH-65`…`71` |
| `docs/PLANO-RH-DP.md` | **Plano completo do RH/DP**: fronteira RH × contador, atores, catálogo de funcionalidades por processo, prazos legais, ondas de construção; `PROPOSTA` (`DEC-RH-75`) |

**Referência (abrir quando o assunto chegar):**

| Documento | Quando |
|---|---|
| `docs/PESQUISA-FUTURO-CONTABIL.md` | Conversas com contadores (P-6) e Portal do contador (Fase 7) |
| `docs/Arktall RH - Docs/02-engenharia-software.md` | Explicação para humanos de como o núcleo é construído (continua correta) |
| `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md` | **Dormente** até a Fase 7 (licenciamento de módulos); guarda decisões que não podem se perder |

**Histórico (não guia trabalho novo):**

| Documento | Observação |
|---|---|
| `docs/Arktall RH - Docs/01-visao-produto-arquitetura.md` | Visão do produto "Arktall RH"; vale só como visão do módulo de RH. A visão atual está neste arquivo |

Regra: documento novo só quando nenhum dos acima comporta o assunto; ao criar, inclua-o neste mapa.

---

# Decisões Tomadas

## 1. Produto, nome e posicionamento

1. **[F]** Um sistema só. RH, Acessos, TI, Chamados internos, Desk e demais são **módulos (apps) dentro do Arktall**, sem
   sub-marcas próprias ("Arktall Pessoas", "Arktall Desk" etc. não são produtos).
2. **[F]** Nome do produto: **Arktall** — empresa e produto com o mesmo nome (P-3 resolvida em 2026-11-30, `DEC-RH-72`).
   "Arktall" foi o nome de trabalho de 2026-11-29 a 2026-11-30; o "Software" de "Arktall Software" também saiu.
3. **[R]** Antes de divulgar: garantir domínios (`.com.br`, `.com`), perfis em redes sociais (incluindo variações de grafia
   como "Arctall"/"Arktal") e registro no INPI nas classes de software e serviços de tecnologia. Definir uma pronúncia única.
4. **[F]** Posicionamento: o sistema operacional da empresa — painel e área de trabalho onde as pessoas trabalham todo dia,
   com atendimento, RH, devs e organização de projetos no mesmo lugar.
5. **[F]** Foco do momento: software houses e empresas que denominam o desenvolvimento de software. O sistema tem que deixar
   claro que **supre todos os setores** da empresa, não só o desenvolvimento.

## 2. Módulos e ordem macro

6. **[F]** Ordem macro: **RH (com todas as funcionalidades de RH + DP gradual) → Acessos + TI + Chamados internos → Desk →
   demais módulos**. Todos se compõem num só sistema. **P-2 resolvida (`DEC-RH-47`):** Acessos v1 logo depois da base;
   **recrutamento depois** (o vendável agora é admissão + Acessos + TI). A modelagem do candidato fica. A história do MVP
   passa a ser admissão → acessos no primeiro dia → realocação → desligamento seguro com comprovante.
7. **[F]** RH continua com os dois lados decididos pelo fundador em 2026-11-18 (`DEC-RH-48`): recrutamento/RH estratégico e DP burocrático. A visão de longo prazo do RH permanece: documentos gerados a partir
   dos dados (admissão, rescisão com cálculo, férias, ponto, atestados validados digitalmente), desligamento completo com
   assinatura digital, ponto pelo celular com biometria, promoção com confirmação humana após ver o desempenho. **O contador é
   ator do sistema, mas o Arktall não vira sistema de contabilidade** (`DEC-RH-42`, `DEC-RH-44`).
7b. **[F]** O RH faz no Arktall **tudo o que um RH/DP faz**; o contador faz **só o que é dele** (pedido do fundador em
   2026-12-03). **[R]** Fronteira: o RH decide, registra, documenta, acompanha e cobra prazos; o contador calcula, transmite
   ao governo e emite guias, e **devolve os comprovantes** ao Arktall, que confere e fecha o ciclo. Plano completo, com
   todas as funcionalidades e a ordem em ondas: `docs/PLANO-RH-DP.md` (`DEC-RH-75`, `PROPOSTA`).
8. **[F]** **Acessos** é o diferencial do RH para software houses, não o produto inteiro. A jornada é do **colaborador** (todo
   cargo), e o dev é o caso mais forte para o marketing.
9. **[F]** **Chamados internos** (solicitações de funcionários: TI, e depois férias, compras etc.) são área própria, separada do
   Desk.
10. **[F]** **Desk** = central de suporte e atendimento a **clientes da empresa** (ex.: clientes de uma software house com
    problemas): conversar e **ligar de dentro do sistema**, com tudo integrado (mensagens, áudios, imagens, vídeos, quem é o
    cliente, de onde, histórico). **Nada de canal externo** (não é integração com WhatsApp). **[R]** WhatsApp oficial pode virar
    adaptador opcional no futuro, se clientes pedirem; o motor de conversas já deve permitir isso.
11. **[R]** Desk embutido no produto do cliente da software house (widget/SDK), para o chamado nascer com contexto técnico
    (usuário, empresa cliente, versão, tela, logs com permissão, print/gravação). Chamada de voz/vídeo e compartilhamento de
    tela via WebRTC (exige TURN; gravação exige aviso e consentimento — LGPD). Acesso remoto com controle da máquina: muito
    depois.
12. **[F]** **Área de trabalho (painel)**: lugar onde a pessoa abre os apps do Arktall (RH, TI, Desk…). Conecta
    **informações e ações** da empresa — não é lista de links nem conteúdo estático (crítica ao modelo SharePoint: construtor de
    sites que alguém precisa manter, conteúdo digitado à mão, portal de saída, igual para todos, só leitura).
    **[R]** Detalhes propostos: abre na tela "Hoje" (caixa de ações unificada: o que precisa de mim); cards com ação dentro;
    informação viva vinda do núcleo; visão por papel; busca única e barra de comando (Ctrl+K); painel de contexto compartilhado
    entre apps; apps aparecem por permissão e plano contratado; abas + tela dividida primeiro, janelas livres só no desktop
    depois. O "Início" com "o que precisa da sua atenção" do `DEC-RH-35` é o embrião disso.
13. **[F]** **Lousa**: espaço de pensamento (não parte obrigatória do processo) para desenhar uma funcionalidade, guardar e
    transformar o pensamento em documento e fluxo do sistema, linkando ao repositório. Futuro. **[R]** Não construir canvas do
    zero (usar Excalidraw, licença MIT); o valor está na ponte desenho → documento → tarefas → repositório.
14. **[F]** **Projetos/organização do desenvolvimento** (documentos, tarefas, fluxos, planejamento da software house, tudo
    conectado): futuro, depois do Desk. **[R]** História de venda: "do chamado ao deploy" (chamado no Desk → tarefa → issue/PR →
    deploy → resposta ao cliente na mesma conversa).
15. **[F]** **BI**: futuro, como camada que lê os dados de toda a estrutura da empresa. Ler o financeiro (sem ser contabilidade)
    e permitir análise e decisão. **[R]** Confiança em degraus (começa com dados dos próprios módulos; financeiro via integração
    com ERP/contador depois); camada semântica de métricas; nunca rodar análise no banco transacional; decisão sempre humana.
15b. **[F]** **Módulo, feature e núcleo** (`DEC-RH-51`): módulo = um sistema (RH, Acessos, TI, Desk…), agrupamento do que o
    sistema oferece, aparece como app; feature = funcionalidade dentro de **um** módulo; o plano lista features e um módulo
    está contratado quando a empresa tem ao menos uma feature dele. Regras: (1) **o núcleo não é módulo** (pessoa, empresa,
    departamento, identidade, permissões sempre ligados, nunca vendidos à parte); (2) **feature que cruza módulos pertence a
    quem executa** (ação → reação: "admissão dispara acessos" é do Acessos); (3) **módulo não é produto**.

## 3. Acessos — conceito

16. **[F]** **Os acessos são da Arktall**: o Arktall é a fonte da verdade sobre quem tem acesso a quê, desde quando, por quê
    e quem aprovou. A qualidade está em cobrir **os acessos gerais dos sistemas da empresa**, não só os internos.
17. **[F/R]** Duas camadas:
    - **Camada 1 — acessos dentro do Arktall:** permissões por papel (hoje `MembershipRole` + `@RequireRole`), evoluindo
      para departamento e projeto. 100% próprio, custo zero.
    - **Camada 2 — acessos aos sistemas externos da empresa:** catálogo, pacotes, concessões e histórico guardados no Arktall;
      execução em três modos: **(a) manual guiado** (tarefa com responsável, prazo e evidência — vale para qualquer sistema,
      inclusive VPN de cliente e servidor legado); **(b) automático via API**, usando a conta que o cliente já paga (GitHub,
      Google Workspace, Microsoft 365); **(c) futuro: login pelo Arktall** (SSO/SCIM), quando o acesso passa a ser literalmente
      do Arktall. **Primeiro conector: GitHub** (`DEC-RH-49`).
    - **Papéis × pacotes (`DEC-RH-58`, [R] para a rodada da Fase 2):** pacote = **função + acréscimo por nível + acréscimo por
      projeto** (no GitHub: times da organização); precisa de **catálogo de funções** (hoje `job_title` é texto livre).
      Prova feita: os papéis atuais cobrem tudo do Acessos v1 **menos** cadastrar sistemas/pacotes e conectar o GitHub App
      (CTO/tech lead/DevOps). Como `MembershipRole` tem um valor por vínculo, a recomendação é uma concessão separada,
      **administrador do módulo**, e não um papel novo no enum.
18. **[R]** Diferenciais da jornada com acessos: pacote de acessos por cargo/projeto; **realocação interna** remove o acesso
    antigo e concede o novo (evita acúmulo de privilégios); desligamento com plano ordenado (encerrar sessões, suspender e-mail
    sem excluir, remover do GitHub/nuvem, transferir arquivos ao gestor, resposta automática, devolução de equipamento com
    termo, **lista de segredos compartilhados que a pessoa conhecia para rotação**); **comprovante de desligamento** datado para
    a software house apresentar aos clientes dela; contratos com data de fim (PJ, temporário, estágio, experiência) com acesso que **expira com o contrato**; detecção de
    desvio (acesso criado fora do Arktall); revisão periódica de acessos pelo gestor; dev pronto no primeiro dia.
19. **[R]** Funcionalidade derivada: alerta de **licença ociosa** (removido do GitHub não reduz licenças pagas
    automaticamente — avisar o cliente).

## 4. Custos e terceiros

20. **[F]** **Nenhum custo com sistemas de terceiros agora.** O Arktall precisa se manter por ele mesmo. Qualquer serviço pago
    novo só com aprovação explícita do fundador.
21. Verificado em 2026-11-29: gestão de membros do GitHub funciona com GitHub App (gratuito); Google Admin SDK via
    domain-wide delegation (o super admin do cliente registra o client ID e os escopos; escopos sensíveis podem exigir
    verificação do app pelo Google, que é revisão e não cobrança; avaliação paga CASA é para escopos restritos — **confirmar na
    implementação**); Microsoft Graph: APIs padrão (gestão de usuários) sem custo adicional; as tarifadas são de
    exportação/importação em massa. Custos reais agora: hospedagem do próprio Arktall e tempo de desenvolvimento.
22. **[R → aceito sem objeção]** **Não hospedar e-mail próprio** (entregabilidade, SPF/DKIM/DMARC, reputação, armazenamento,
    ninguém migra e-mail). O Arktall **orquestra** o e-mail do cliente (criar, agrupar, suspender, transferir) e usa provedor
    transacional só para notificações do próprio sistema quando houver orçamento aprovado.
23. **[F]** Ambiente corporativo desde já (área de trabalho, mensageria interna, identidade da pessoa no Arktall). **[R]** Login
    corporativo com Google/Microsoft primeiro; Arktall como provedor de identidade (SSO/SCIM, ex.: Keycloak ou Spring
    Authorization Server, ambos gratuitos) só quando houver dinheiro para auditoria de segurança.
24. **[R]** Quando houver dinheiro: SSO/SCIM próprio; mais conectores (Slack, Jira, Figma, AWS, Azure, ferramentas
    brasileiras); pentest anual e depois ISO 27001/SOC 2; cofre de segredos gerenciado com rotação; agente nos equipamentos com
    certificado de assinatura de código; equipe de suporte/plantão.

## 5. Regras técnicas novas (da nova direção)

25. **[R]** Núcleo separado dos módulos: organização (empresa, pessoas CLT/PJ, departamentos, cargos, alocação), identidade e
    permissões, workflow de solicitações, eventos de domínio com outbox, documentos e assinatura, motor de conversas, manifesto
    de apps e contrato de cards. **O RH usa a pessoa; não é dono dela.**
26. **[R]** Eventos de domínio publicados nas operações que já existem em `MembershipService`: `hireEmployee`,
    `hireCandidate`, `transfer`, `changeRole`, `terminate` → `PessoaAdmitida`, `PessoaRealocada`, `PapelAlterado`,
    `PessoaDesligada` (nomes finais em inglês no código, seguindo a convenção). **Revisto (`DEC-RH-56`, [R]):** usar
    **tabela de outbox desde o início**, gravada na mesma transação da operação. Motivo: o `CompanyRlsFilter` aplica
    `app.current_company_id` só dentro da transação da requisição; um listener `AFTER_COMMIT` rodaria sem esse contexto e
    falharia fechado ao gravar em tabela com RLS.
27. **[R] Regra de segurança fixa (`DEC-RH-57`):** **nunca chamar API externa dentro da transação do banco.** Provisionamento é tarefa
    assíncrona, idempotente, com retry e máquina de estados (pendente → executando → concluída/falhou). Reconciliação compara
    o estado esperado com o real.
28. **[R]** Conectores atrás de uma interface comum (`provisionar`, `revogar`, `listarEstadoReal`); tokens criptografados,
    permissão mínima por conector, auditoria de tudo. O Arktall guarda tokens com poder de administrador — **segurança é
    existencial**.
29. **[F]** **Contratos (`DEC-RH-53`):** tipo (`employment_type`: CLT, experiência/prazo determinado, aprendiz, estágio,
    temporário, PJ), vigência, data de fim e **motivo de término** moram no **`employment_contract`** com vigência (v2 §8),
    não no vínculo; mudança de contrato abre nova vigência no mesmo vínculo. Um `CHECK` no próprio contrato amarra motivo ×
    tipo (matriz **provisória** até validação com contador). **O que a lei fixa o sistema impõe; a política da empresa ela
    configura.** Planejamento completo: `docs/CONTRATOS-E-PROCESSOS-DP.md`.
30. **[R]** Alocação em projeto/cliente separada de departamento (acessos dependem do projeto). Pode entrar na segunda versão
    do módulo de Acessos, mas o desenho deve prever.
31. **[R]** Mensageria modelada genericamente: conversa, participante (interno ou externo), mensagem, anexo, canal (interno,
    webchat, e futuramente outros). Candidato e cliente do Desk são participantes externos no mesmo modelo.
32. **[R]** Diferenças entre segmentos tratadas por **configuração** (regras como dado, campos e fluxos personalizáveis, pacotes
    por segmento), nunca por `if` de segmento no código.
33. **[F]** Rename (`DEC-RH-55`): pacote `com.arktall.rh` → `com.arktall`, classe principal, artefato Maven, banco
    `arktall_rh` → `arktall`. Não depende da P-3. Repositório no GitHub renomeado para `AbnerLevino/Arktall` (P-3 resolvida,
    `DEC-RH-72`); pasta local do Fedora renomeada para `~/Arktall` (2026-11-30).
33b. **[F]** **P-1 resolvida (`DEC-RH-54`):** os vínculos da própria pessoa saem por **uma função do banco** que liga
    `app.current_person_id`, lê e desliga, com uma policy nova em `membership`. Nenhum filtro Java mexe nessa configuração (teste
    de salvaguarda). `SECURITY DEFINER` simples não funciona aqui: o app é dono das tabelas, sem `BYPASSRLS`, e o `FORCE` aplica
    o RLS ao dono. O mesmo vale para a `company_has_feature` do `DEC-RH-17`, que fica revista.

## 6. Decisões existentes mantidas (resumo técnico do repositório) **[E]**

34. Stack: Java 21, Spring Boot 3.3.4, PostgreSQL 16, Flyway, Spring Security Crypto (BCrypt), JJWT. Interface: **Tauri 2 +
    React + TypeScript** (shadcn/ui + Tailwind, fonte Instrument Sans — `DEC-RH-61`, lucide, React Router, TanStack Query, React Hook Form + Zod) —
    desktop para a empresa, web para candidato e PC fraco, mesmas telas, mesma API (`DEC-RH-26`…`28`). Trocável por Electron
    sem retrabalho via porta `Platform` (`docs/MVP-1-DESENHO-TECNICO.md` §2–4). Nenhum `import '@tauri-apps/...'` fora de
    `apps/desktop/`; nenhuma regra de negócio em Rust; app fala com backend só por HTTP.
35. Monólito modular (`DM-01`), sem microsserviços. Controller sem lógica de negócio nem acesso direto a repository; um módulo
    não acessa o interior de outro; sem dependência circular.
36. Código, tabelas e colunas em inglês. UUID como PK (`DM-08`); `TIMESTAMPTZ` para instantes, `DATE` para datas civis
    (`DM-09`); enum como `VARCHAR` + `CHECK` (`DM-07`); FKs compostas `(id, company_id)` entre tabelas de negócio (`DM-05`) —
    toda tabela nova de negócio carrega `company_id`.
37. Sessão sem empresa: access token carrega só `personId`; ação dentro de empresa leva `companyId` na URL e é autorizada por
    requisição (`CompanyContext`).
38. RLS como defesa em profundidade atrás do filtro explícito por `company_id` (`CompanyRlsFilter` abre transação para rotas
    `/api/companies/{id}/...` e aplica `set_config('app.current_company_id', ..., true)`). RLS nunca decide permissão dentro da
    mesma empresa.
39. Três checagens independentes por requisição (`DEC-RH-09`): empresa `ACTIVE`; vínculo e papel (`@RequireRole`); direito à
    funcionalidade (`@RequireFeature` — Etapa 2, adiada; no MVP toda empresa `ACTIVE` usa tudo).
40. Estado comercial derivado, nunca guardado na empresa (`DEC-RH-03`); `company.status` só operacional
    (`ACTIVE`/`SUSPENDED`/`CLOSED`, `CLOSED` definitivo).
41. Histórico só de acréscimo: vigência fecha, nunca é reescrita; status e concessões guardam autor e motivo.
42. Regras específicas do Postgres testadas contra Postgres real (Testcontainers), nunca H2.
43. Cobrança e gateway fora do sistema; operação comercial manual pelo `platform_admin`.
44. MVP enxuto, mas completo e caprichado (`DEC-RH-36`). MVP pronto = a história funciona de ponta a ponta — agora
    admissão → acessos → realocação → desligamento seguro (`DEC-RH-47`, substitui a história do `DEC-RH-34`). Admissão com dado real só depois de `DA-07`/`DA-08` e orientação jurídica.
45. Migrations editáveis até o deploy zero (`DEC-RH-22`); depois, imutáveis.

## 7. Pendências abertas

> Resolvidas em 2026-11-29: **P-1** (`DEC-RH-54`), **P-2** (`DEC-RH-47`), **P-4** (`DEC-RH-55`). Em 2026-11-30: **P-3**
> (nome do produto: **Arktall**, `DEC-RH-72`).

- **P-5** — Validação: conversar com 3–4 software houses sobre como fazem hoje entrada e saída de pessoas e o que mais dói
  (pessoas, suporte ou desenvolvimento). O resultado pode reordenar as fases a partir da Fase 2.
- **P-6** — Validar com contadores a matriz de contratos e os nomes finais de `employment_type`
  (`docs/CONTRATOS-E-PROCESSOS-DP.md`, `DEC-RH-53`).
- **P-7** — Confirmar a proposta `DEC-RH-57` (API externa fora da transação). A `DEC-RH-56` foi confirmada no `DEC-RH-68`.
- **P-8** — Rodada da Fase 2: `DEC-RH-58` (administrador do módulo, catálogo de funções com nível).
- **P-10** — Rodada do plano de RH/DP (`DEC-RH-75`, `docs/PLANO-RH-DP.md`): confirmar a fronteira RH × contador, a ordem
  das ondas em relação ao Acessos v1 e as peças novas do núcleo (prazo legal, tarefa com devolução). Ponto oficial (REP-P)
  fica para decisão própria.
- **P-9** · prioridade **média** · **adiada pelo `DEC-RH-65`** (depois da Admissão; as regras de integração já valem) — Rodada do **modelo de dados de plataforma** (pedido do fundador em 2026-11-30): um banco só,
  muitas tabelas penduradas num núcleo comum, deixando prontos os **pontos de encaixe** dos módulos futuros (Desk, TI, BI…) sem
  construí-los agora. Proposta a discutir, em três camadas: (1) núcleo completo, tabela por tabela (empresa, pessoa interna e
  externa, vínculo, contrato, departamento, função, alocação em projeto, permissões); (2) peças compartilhadas no conceito
  (outbox, conversa, tarefa/solicitação, documento e anexo, auditoria); (3) mapa por módulo (entidades principais e onde se
  penduram no núcleo). Regras de integração a decidir: módulo só referencia o **núcleo** por FK e fala com outro módulo por
  **evento**; toda tabela tem um módulo dono; toda tabela de negócio com `company_id`, FK composta e RLS; BI nunca lê o banco
  transacional. Resultado esperado: modelo de dados v3 (plataforma) substituindo o v2 como documento ativo, **antes** dos
  passos 0.5 e 0.8.

---

# Plano de Execução em Fases

> Cada fase termina numa **demo que roda**, nunca só num documento. Cada passo = um commit. Status possíveis: `A fazer`,
> `Em andamento`, `Concluído`. Atualize o status aqui ao fim de cada passo.

## Fase 0 — Arrumar a casa · `Em andamento`

**Objetivo:** registrar a nova direção e preparar o código para virar plataforma, antes de qualquer módulo novo.

| Passo | O quê | Arquivos/áreas impactados | Status |
|---|---|---|---|
| 0.1 | Registrar decisões novas (`DEC-RH-46`…`58`). Itens **[R]** entram como `PROPOSTA` | `docs/DECISOES-TECNICAS.md` | Concluído (2026-11-29) |
| 0.2 | Atualizar passagem de contexto para a nova direção | `claudedoc.md` | Concluído (2026-11-29) |
| 0.3 | Nota de topo nos docs antigos apontando a nova direção (sem reescrever) | `docs/Arktall RH - Docs/01-visao-produto-arquitetura.md`, `docs/Arktall RH - Docs/02-engenharia-software.md` | Concluído (2026-11-29) |
| 0.4 | Rename (P-4, `DEC-RH-55`) num commit só. Repositório e pasta local esperam a P-3 | `pom.xml` (artifactId/nome), `src/main/java/com/arktall/rh/**` → `src/main/java/com/arktall/**`, `ArktallRhApplication.java` → `ArktallApplication.java`, `src/test/java/com/arktall/rh/**`, `application.yml` (nome e banco) | Concluído (2026-11-29) |
| 0.5 | Implementar P-1 (`DEC-RH-54`): policy `person_id = app.current_person_id` + função do banco que liga, lê e desliga a configuração | `V6__create_membership_table.sql` (policy + função, editável pela `DEC-RH-22`), `MembershipRepository` (consulta nativa à função), teste de integração contra Postgres real (pessoa A não vê vínculos da pessoa B; fora da função a policy não libera nada), teste de salvaguarda (nenhum `.java` cita `app.current_person_id`) | Concluído (2026-11-30, `6289870`) |
| 0.6 | `@Transactional` explícito em `changeRole` (duas gravações: vínculo + encerramento de gerências) | `membership/membership/MembershipService.java`, `MembershipServiceTest.java` | Concluído (2026-11-30, `3800cb1`) |
| 0.7 | Planejamento de contratos e processos de DP (substitui "colunas no vínculo") | `docs/CONTRATOS-E-PROCESSOS-DP.md` | Concluído (2026-11-29) — matriz provisória (P-6) |
| 0.8 | `employment_contract` com vigência (v2 §8) + `employment_type`, data de fim e motivo de término com `CHECK` da matriz | nova migration (`employment_contract`, `btree_gist` para RI-16), novo subpacote `membership/contract/` (entidade, enum `EmploymentType`, repositório), `MembershipService` (`hireEmployee`/`hireCandidate` abrem o contrato; `terminate` fecha com motivo), `MembershipController` (DTOs), `DemoDataSeeder`, testes. **Rodada antes:** nomes finais dos tipos, se `membership.end_reason` sai, configuração da empresa (lei × política) agora ou depois | Concluído (2026-11-30, `be2bbb4`; rodada no `DEC-RH-66`) |

**Pronto quando:** decisões escritas, código renomeado, P-1 implementada, `changeRole` transacional, contrato com vigência no
lugar, `mvn verify` verde.

## Fase 1 — Base usável (MVP-1 já planejado) · `Em andamento` (passo 1 feito, falta 1b; telas adiantadas — `DEC-RH-59`)

**Objetivo:** a Arktall cadastra a empresa e gera o código → o cliente ativa e vira `ADMIN` → Primeiros passos → convida o RH
→ o RH monta departamentos e equipe. No app desktop (Fedora e Windows) e na web. **A própria Arktall é a primeira empresa.**
Detalhe completo em `docs/MVP-1-DESENHO-TECNICO.md`.

| Passo | O quê | Arquivos/áreas impactados | Status |
|---|---|---|---|
| 1 | Leituras + CORS + seed demo | feito (`00f8d17`) | Concluído |
| 1b | `GET /api/me` (usa a função do banco do passo 0.5) | `identity/me/` | Concluído (2026-11-30, junto do 0.5) |
| 2 | Cadastro completo da empresa + CNPJ normalizado alfanumérico com raiz + `activated_at` + código de ativação | `V3__create_company_table.sql`, `company/company/*` (`Company`, `CnpjValidator`, `CompanyService`, `CompanyController`), nova migration `company_activation_code`, novo pacote de ativação, testes | A fazer |
| 3 | Convite de equipe + Primeiros passos (progresso derivado) | nova migration `company_invite`, novo pacote de convite, `MembershipService` (aceite cria vínculo ou converte candidato via `hireCandidate`), testes | A fazer |
| 3b | Acesso de suporte + "lembrar de mim" | nova migration `support_access_grant`, `V2__create_session_table.sql` (`remember_me`), `identity/session/*`, `platform/*`, testes | A fazer |
| 4 | Monorepo de telas | `package.json` (raiz, npm workspaces), `apps/ui/` (tema, componentes, `src/platform/web.ts`, `src/api/`, `src/features/auth`) | Em andamento (2026-11-30): workspace, tema, componentes, `Platform` web, API com dados simulados; falta `features/auth` (login) |
| 5 | App desktop Tauri 2 (pré-requisito: Rust via `rustup` + `sudo dnf install webkit2gtk4.1-devel libappindicator-gtk3-devel librsvg2-devel`, rodado pelo fundador) | `apps/desktop/` (config, `src/platform/tauri.ts`), CORS das origens Tauri | A fazer |
| 6 | Telas do MVP-1, incluindo **Início com "o que precisa da sua atenção"** (embrião da área de trabalho "Hoje") | `apps/ui/src/features/{painel,activation,onboarding,people,departments,company}` | Em andamento (2026-11-30): casca + Início com cards, listas de Organização, Painel e área pessoal, com dados simulados; faltam ativação, Primeiros passos e as ações |
| 7 | Qualidade: Playwright (Chromium + WebKit), CI com build Windows, roteiro manual Windows | `.github/workflows/`, `apps/ui` (testes e2e), `.gitattributes` | A fazer |

**Em paralelo:** P-5 (conversas de validação com software houses).

## Fase Admissão · `Concluído` (2026-11-30 — `DEC-RH-65`; especificação em `docs/ADMISSAO-TECNICO.md`)

**Objetivo:** a pessoa escolhida vira colaborador ativo e regularizado: o RH inicia, o admitido entra por link e preenche
por seções, o RH revisa item a item, gera os documentos, exporta o pacote ao contador e conclui (vínculo `EMPLOYEE` +
`employment_contract` + eventos). **Portão:** nenhum dado real antes da criptografia, da retenção validada e da
orientação jurídica (dados de demonstração até lá).
**Pré-requisitos (feitos nesta fase):** 0.6, 0.5 + 1b, 0.8, convite por link (`3800cb1`…`92820f0`), outbox 2.1 (`df3e277`).

| Passo | O quê | Status |
|---|---|---|
| A0 | Rodada de decisões (`DEC-RH-65`…`71`), documento no mapa, esta fase | Concluído (2026-11-30) |
| A1 | `stored_file` + `FileStorage` (disco local) + download autorizado; `audit_log` com gatilho + `AuditService` | Concluído (2026-11-30) |
| A2 | `retention_policy` (seed `PROPOSTA`), `document_template`, `document` com gatilho de imutabilidade | Concluído (2026-11-30) |
| A3 | `admission_requirement` + ligação por tipo de contrato + seed por seções | Concluído (2026-11-30) |
| A4 | `admission`, `admission_item`, `AdmissionService`, máquina de estados pura, convite | Concluído (2026-11-30) |
| A5 | Ficha (`employee_record`, `employee_sensitive_data`, `employee_bank_account`, `employee_dependent`) | Concluído (2026-11-30) |
| A6 | Upload por item + aceites | Concluído (2026-11-30) |
| A7 | Modelos + geração de PDF | Concluído (2026-11-30) |
| A8 | Exportação ZIP + conclusão + cancelamento | Concluído (2026-11-30) |
| A9 | Rotina de retenção + `legal_hold` + descarte aprovado | Concluído (2026-11-30) |
| A10 | Endpoints dos cards do Início | Concluído (2026-11-30) |
| A11 | Frontend RH (lista, assistente, detalhe por seções) | Concluído (2026-11-30) |
| A12 | Frontend do admitido (mobile first) | Concluído (2026-11-30) |
| A13 | Playwright: história completa sobre os mocks MSW | Concluído (2026-11-30; Chromium desktop e celular — WebKit sem dependências no Fedora) |

## Fundação de engenharia · `Concluído` (2026-12-03 — `DEC-RH-78`…`84`)

**Objetivo:** pôr o entorno do código no padrão de mercado antes de crescer: estrutura, CI, segurança negando por padrão,
login real nas telas, operação básica.

| Passo | O quê | Status |
|---|---|---|
| F1 | Rodada de decisões `DEC-RH-78`…`84` | Concluído (2026-12-03) |
| F2 | Backend em `apps/api` + Maven Wrapper | Concluído (2026-12-03) |
| F3 | CI no GitHub Actions + `git push work` (ramo `wip`, sem CI) | Concluído (2026-12-03) |
| F4 | Spring Security negando por padrão + `/actuator/health` + teste que cruza rotas reais com `PublicRoutes` | Concluído (2026-12-03) |
| F5 | README + banco de desenvolvimento em container Podman (`scripts/dev-db.sh`, `scripts/dev-api.sh`) | Concluído (2026-12-03) |
| F6 | Telas: login (senha), sessão com renovação, chave Dados simulados/backend real em Aparência, React Hook Form + Zod | Concluído (2026-12-03) |
| F7 | Login com Google e Microsoft (backend + telas); falta o fundador criar as credenciais (passo a passo no `DEC-RH-81`) | Concluído (2026-12-03) |

## Fase Caminho do RH · `Em andamento` (2026-12-05 — `DEC-RH-99`…`109`)

**Objetivo:** a admissão vira um caminho por tipo de contrato (Proposta → Coleta → Exame → Assinaturas → Registro →
Primeiro dia), com cargos e modelos de admissão, turmas, tarefas no núcleo e acompanhamento depois da entrada. Absorve a
onda 1 da Trilha RH/DP. **Cada fatia entrega as telas sobre o mock e o backend pronto para ativar** (`DEC-RH-109`).

| Fatia | O quê | Status |
|---|---|---|
| R | Rodada `DEC-RH-99`…`111` e este plano | Concluído (2026-12-05) |
| 1 | Contrato do caminho (tipos, regra por tipo de contrato, `nextAction`) + tipos de página (Quadro, Caminho, Tela de foco, Assistente, Configuração) + componente de etapas | Concluído (2026-12-05): `journey` na resposta da admissão (`JourneyCalculator.java` + espelho `journey/calculate.ts`, mesmos 13 casos); regra de proposta e registro no código até a fatia 5 |
| 2 | **Combos de contrato** (pacote pronto por tipo; a empresa liga e ajusta a política) + cargo em lista com nível (`DEC-RH-100`) | Concluído (2026-12-05): V23 (`contract_step_rule`, `company_contract_setting`, `job_position`), RH › Configurações |
| 3 | Nova admissão: combo → pessoa ou turma | Concluído (2026-12-05): V24 (`admission_group`), `POST/GET /admissions/groups` (tudo ou nada), assistente Contrato → Termos → Lotação → Pessoas → Revisão |
| 4 | Caminho, etapas 1–2: proposta, coleta, conferência em foco com teclado, devolução em lote, anexo do RH como item | Concluído (2026-12-05): V25, conferência ao chegar, tela de foco (A/D/setas), lote com evento `AdmissionItemsReturned` e mensagem pronta (Thymeleaf), anexo do RH com origem |
| 5 | `task` no núcleo + etapas 3–5: exame com trava, assinaturas (aceite simples), registro com prazo e recibo | Concluído (2026-12-05): V26 (`task`, `admission_medical_exam`), `core/task/`, `AdmissionStepService` (NR-7, aceite antes de aprovar, tarefa S-2200 aberta no envio ao contador, recibo para concluir) |
| 6 | Primeiro dia: pedido de requisitos que vira tarefas | A fazer |
| 7 | Quadro de Admissões + turma (matriz e ações em grupo) | A fazer |
| 8 | Início do RH com cards vivos (pendências em formato único) | A fazer |
| 9 | Tela do admitido por tipo de contrato | A fazer |
| 10 | Acompanhamento: marcos por contrato, avaliação (PJ pela entrega), decisão, anotações RH × gestor | A fazer |
| 11 | Configuração: tipos usados, padrões da empresa, checklist, lembretes | A fazer |
| 12 | TI: receita do notebook + script de uso único (`DEC-RH-108`, degrau 1) | A fazer |

## Trilha RH/DP · `Proposta` (`DEC-RH-75`; detalhe em `docs/PLANO-RH-DP.md` §7)

**Objetivo:** o RH faz tudo o que um RH/DP faz; o contador recebe tarefas com dados prontos e prazo e devolve comprovantes.
As ondas se encaixam entre as fases (ordem a confirmar na P-10):

| Onda | O quê | Status |
|---|---|---|
| 0 | Admissão | Concluído (Fase Admissão) |
| 1 | Completar a admissão (RH em nome do admitido, presencial, campos do eSocial, dados para Acessos/TI, checklist de conferência) + motor de prazos legais com experiência | A fazer |
| 2 | Desligamento do lado do DP + movimentações (junto da Fase 2) | A fazer |
| 3 | Portal do contador mínimo: fila, prazo, devolução de comprovantes, conferência | A fazer |
| 4 | Cadastro vivo (alterações com aprovação) + autoatendimento do colaborador | A fazer |
| 5 | Férias, ausências e atestados (Atesta CFM), benefícios | A fazer |
| 6 | Fechamento mensal, holerites, 13º | A fazer |
| 7 | Saúde e segurança, cotas, indicadores | A fazer |
| 8 | RH estratégico: recrutamento (Fase 4), onboarding 30/60/90, desempenho, cargos e salários, pesquisas | A fazer |
| 9 | Ponto: integração com fornecedor ou REP-P (Portaria 671) — decisão própria | A fazer |

## Fase 2 — Acessos v1, manual e custo zero · `A fazer` (vem logo depois da Fase 1 — `DEC-RH-47`)

**Rodada antes:** `DEC-RH-58` (administrador do módulo, catálogo de funções com nível), confirmação da `DEC-RH-56`.

**Objetivo:** admitir, realocar e desligar alguém gera e fecha todas as tarefas de acesso, com histórico e comprovante.
Demonstrável para software house **sem nenhum conector**.

| Passo | O quê | Arquivos/áreas impactados |
|---|---|---|
| 2.1 | Eventos de domínio do vínculo e do contrato, gravados em **tabela de outbox** na mesma transação (`DEC-RH-56`) | **Concluído (2026-11-30, `df3e277`, adiantado pela Admissão — `DEC-RH-68`)** |
| 2.2 | Catálogo de sistemas da empresa (responsável, modo `MANUAL`/`AUTOMATIC`) + concessão **administrador do módulo** (`DEC-RH-58`) | novo pacote `access/`, novas migrations (`access_resource`, concessão de administrador de módulo), RLS e FKs compostas no padrão |
| 2.3 | Catálogo de funções com nível + pacotes de acesso por **função + nível + projeto** (`DEC-RH-58`) | núcleo (catálogo de funções), `access/`, migrations (`access_package`, `access_package_item`) |
| 2.4 | Concessões com histórico só de acréscimo + tarefas de conceder/revogar com responsável, prazo e evidência | `access/`, migrations (`access_grant`, `provisioning_task`), listeners dos eventos da 2.1 |
| 2.5 | Plano de desligamento ordenado (incluindo segredos compartilhados para rotação e devolução de equipamento) + **comprovante PDF** | `access/`, biblioteca de PDF a decidir na rodada (custo zero) |
| 2.6 | Expiração por fim de contrato (PJ, temporário, estágio, experiência) | `access/` (rotina agendada), usa a data de fim do `employment_contract` (passo 0.8) |
| 2.7 | Telas + cards de pendência no Início | `apps/ui/src/features/access`, Início |

## Fase 3 — Mensageria (MVP-2) · `A fazer`

**Objetivo:** motor de conversas genérico, começando pela conversa da candidatura. **Rodada antes:** tempo real (WebSocket) ou
ao abrir a tela; confirmação de leitura; conversas `DIRECT`/`GROUP` entre funcionários agora ou depois (`RA-17`).
**Impacto:** novo pacote `messaging/`, migrations (conversa, participante interno/externo, mensagem, anexo, canal),
`apps/ui/src/features/messaging`.

## Fase 4 — Recrutamento e admissão (MVP-3 e MVP-4) · `A fazer`

> **Revisto em 2026-11-29 (`DEC-RH-47`):** a **admissão** faz parte do vendável (admissão + Acessos + TI) e o **recrutamento**
> vem depois, no tempo certo. A divisão desta fase (admissão antes, recrutamento depois de TI) e a posição da Fase 3 entram na
> rodada antes da Fase 3. O texto abaixo é o planejamento original, ainda válido no conteúdo.

**Objetivo:** vaga → candidatura → funil → contratação → admissão, e a pessoa admitida dispara o pacote de acessos da Fase 2.
A história completa existe: da vaga ao primeiro dia com acessos e ao desligamento seguro. **Portão:** pelo menos uma empresa
piloto usando de verdade. **Rodadas antes:** RLS de `job_opening` entre empresas (`DEC-RH-17` resolveu só o lado do direito da
empresa), vitrine de histórico profissional (`DA-05`), funil fixo `NEW`…`REJECTED` (PA-08); contador no MVP ou não, onde ficam
os arquivos (`DA-08`), `document_template` ou só upload, prazos de retenção (`DA-07`).
**Impacto:** novos pacotes `recruitment/` e `admission/`, migrations (`job_opening`, `application`, seção 8 do v2),
`MembershipService.hireCandidate` (já existe; passa a publicar evento), telas web do candidato (transparência: linha do tempo,
aviso de fase, reprovação comunicada — `DEC-RH-31`; perfil global básico — `DEC-RH-32`).

## Fase 5 — Automação de acessos · `A fazer`

**Objetivo:** executar automaticamente os acessos que têm API, sem custo para a Arktall.
**Impacto:** tabela de outbox + worker de provisionamento (retry, idempotência, máquina de estados); interface de conector;
conector **GitHub App** primeiro; depois **Google Workspace** (domain-wide delegation) e **Microsoft 365** (Graph);
criptografia de tokens; reconciliação (detecção de desvio); alerta de licença ociosa. Pacote `access/connector/`.

## Fase 6 — TI e chamados internos · `A fazer`

**Objetivo:** ativos de TI com termo de responsabilidade assinado; workflow genérico de solicitações (TI primeiro, depois
férias, compras e outros pedidos), com aprovador resolvido pela hierarquia e SLA, tudo aparecendo no Início.
**Impacto:** novos pacotes `asset/` e `requests/` (ou `workflow/` no núcleo), migrations, telas.

## Fase 7 — Comercial · `A fazer`

**Objetivo:** poder vender e operar.
**Impacto:** Portal do contador (`DEC-RH-42`, `DEC-RH-44`; antes: 5–10 escritórios, `docs/PESQUISA-FUTURO-CONTABIL.md` §5);
Etapa 2 como licenciamento de módulos (retomar `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md`, passos 0–1 já feitos); produção
(hospedagem, backup, monitoramento, contrato e termo LGPD, certificado de assinatura do app Windows) — **todo custo com
aprovação do fundador**.

## Fase 8+ — Visão · `Futuro`

Desk (suporte embutido, chamada e tela via WebRTC) → Projetos (lousa → documento → tarefas → repositório, "do chamado ao
deploy") → área de trabalho completa (manifesto de apps, cards por contrato, contexto compartilhado, Ctrl+K) → BI cruzado
(custo por pessoa, rentabilidade por cliente, custo por feature/bug) → SSO/SCIM próprio → agente nos equipamentos → outros
segmentos via pacotes de configuração.

---

# Protocolo de Operação (Regras para o Claude)

## Antes de agir

1. **Sempre leia este arquivo inteiro antes de qualquer ação.** Depois, leia `claudedoc.md` (passagem de contexto da última
   sessão e ponto exato de retomada). Em conflito, vale a regra de precedência do topo deste arquivo. Para colocar outra IA
   no contexto rapidamente, copie o `claudedoc.md` a partir da linha `---`.
1b. **Comando de retomada:** quando o fundador disser **"arktall"** (ou usar `/arktall`), leia este arquivo, o `claudedoc.md`
   (§6), cumprimente, resuma em poucas linhas onde paramos e o que falta, e proponha o
   próximo passo explicando o quê e o porquê — sem escrever código antes do ok.
2. Antes de criar tabela, regra, endpoint ou módulo: confira `docs/DECISOES-TECNICAS.md` (vale mais que o v2 em caso de
   conflito) e `docs/modelo-de-dados-v2.md`. Se não houver decisão registrada, **pare e pergunte ao fundador** — nunca assuma.
3. Itens **[R]** deste arquivo não viram código sem confirmação do fundador registrada em `docs/DECISOES-TECNICAS.md`.
4. Antes de cada fase ou etapa, faça **uma rodada curta de decisão** com o fundador e registre o resultado. Pergunta nova no
   meio de um passo: pare, pergunte, registre.

## Regra de ouro

5. **Uma decisão só existe se estiver escrita.** Toda decisão de arquitetura ou regra de negócio, mesmo pequena, vai para
   `docs/DECISOES-TECNICAS.md` no momento em que é tomada, com código (`DEC-RH-xx`, ou `DM`/`RI`/`RA`/`DA` do v2) e o porquê.
   Confira o código citado no próprio arquivo antes de referenciá-lo — nunca cite um `DEC` de memória.

## Arquivos críticos — pedir confirmação antes de alterar

6. Peça confirmação explícita antes de alterar: qualquer migration em `apps/api/src/main/resources/db/migration/`; qualquer arquivo em
   `shared/authorization/` (RLS, `CompanyContext`, `@RequireRole`); `identity/session/` e `identity/authentication/`;
   `pom.xml`; `application*.yml`; este `CLAUDE.md` (seções de decisões); e qualquer coisa que envolva segredos, tokens ou
   custo com terceiros.

## Durante o trabalho

7. **Cada passo = um commit**, com mensagem que descreve a alteração de cada arquivo. Testes verdes antes de commitar:
   `systemctl --user start podman.socket` e depois `cd apps/api && ./mvnw verify`. **Envio ao GitHub só com o ok do fundador.**
8. Antes de mudar código, explique em linguagem simples **o que** será feito e **por quê**. Depois de toda mudança técnica
   relevante, entregue um **bloco de changelog**: o que mudou, por quê e em qual arquivo.
9. **Não gere projeto ou código inteiro sem o fundador pedir.** O trabalho padrão aqui é documentação, engenharia de software e
   requisitos; código quando solicitado, passo a passo.
10. **Nunca chame API externa dentro de transação do banco.** Provisionamento é sempre assíncrono, idempotente e com retry.
11. **Nenhum serviço pago de terceiros** sem aprovação explícita do fundador.
12. Mantenha as convenções da seção "Decisões existentes mantidas" (UUID, `TIMESTAMPTZ`/`DATE`, enum `VARCHAR` + `CHECK`, FKs
    compostas com `company_id`, RLS em toda tabela de negócio, histórico só de acréscimo, testes contra Postgres real).
13. Nas telas, nunca use "vínculo"/"membership": use "pessoa", "colaborador" (termo geral), "equipe" (`DEC-RH-35`,
    `DEC-RH-52`). "Funcionário" só para quem é empregado de fato (CLT e aprendiz); rótulo de motivo de término por tipo.

## Comunicação com o fundador

14. Converse em **português**. Tom amigável, com precisão e detalhe; elabore e pense com profundidade, sem ser seco.
15. Trate o fundador como **engenheiro de software de nível intermediário**: não explique o básico, foque no que não é trivial.
    Ao citar uma função, tipo ou componente, diga numa frase curta o que ele faz.
16. **Feedback direto e sincero**, sem suavizar: aponte quando algo estiver errado e explique o caminho certo.
17. Se o fundador disser **"leitura"**, ele quer a explicação didática e detalhada das etapas (o que cada uma entrega, por que
    nessa ordem, o que depende do quê), não só a tabela.
18. Proteja o foco: a visão grande orienta a arquitetura; a entrega é sempre o recorte da fase atual. Sinalize quando um pedido
    puxar trabalho de fase futura.

## Ao terminar cada passo

19. Atualize o status do passo e da fase em "Plano de Execução em Fases" deste arquivo.
20. Atualize o `claudedoc.md` com o que foi feito, decisões tomadas, pendências e o **ponto exato de retomada** (§6). Ele é o
    **único** documento de status: serve à próxima sessão e para colar em outra IA. Não crie outro resumo paralelo.
21. Registre no `docs/DECISOES-TECNICAS.md` as decisões tomadas durante o passo antes de seguir para o próximo.

## Onde paramos

- **Fase Admissão concluída em 2026-11-30 (A0–A13 + ajustes de uso, commits `f58b9cc`…`c2fa70b`, enviados ao GitHub).** Junto
  saíram os passos 0.5, 0.6 e 0.8 da Fase 0, o 1b da Fase 1 e o 2.1 da Fase 2 (pré-requisitos). Resumo e pendências no
  `claudedoc.md` (§4, §5); decisões `DEC-RH-65`…`71`.
- **2026-12-01:** telas da admissão reorganizadas pelo uso do fundador (`DEC-RH-74`: card Vaga, Ficha, Documentos com
  seleção e visualização do arquivo) e logo novo na barra de apps. Quando o fundador disser **"revisão"**, faça a revisão
  da fase Admissão commit a commit (detalhe no `claudedoc.md` §6).
- **2026-12-03 — fundação de engenharia (`DEC-RH-78`…`84`):** backend em `apps/api`, CI, Spring Security negando por
  padrão, login real nas telas (chave Dados em Aparência), Google/Microsoft prontos esperando credenciais, README e banco
  de desenvolvimento em container. Detalhe e atritos encontrados no `claudedoc.md` §6.
- **2026-12-03:** pesquisa e plano completo do RH/DP em `docs/PLANO-RH-DP.md` (`DEC-RH-75`, `PROPOSTA`; trilha em ondas
  no "Plano de Execução"). Antes de qualquer onda: rodada P-10.
- **2026-12-03/04 — rodada da experiência do RH/DP (`DEC-RH-85`…`98`):** admissão redesenhada como **caminho único por
  pessoa** (o painel é a porta), convite por e-mail pela conta da empresa, conferência em tela de foco com devolução em
  lote, modelos editáveis com a marca da empresa, assinatura eletrônica própria, dados prontos para o eSocial.
  Protótipo clicável e ordem de implementação no `claudedoc.md` §6. **Ao retomar, comece por ali** (vale mais que o
  item abaixo).
- **2026-12-05 — plano de implementação (`DEC-RH-99`…`109`):** caminho por tipo de contrato, cargo e modelo de
  admissão, turma, tarefa no núcleo, Primeiro dia, acompanhamento, Início com cards vivos, notebook em degraus até o
  agente, fatias com mock completo e backend pronto para ativar. **Ao retomar, siga a fase "Caminho do RH"** (vale
  mais que os itens acima e abaixo).
- **Próximo passo (anterior à rodada):** perguntar ao fundador (opções no `claudedoc.md` §6): revisar a fase commit a commit, login
  nas telas para ligar no backend real, portão do dado real (criptografia + contador/jurídico), Acessos v1 ou mural.
  Fase 0 ainda tem pendente só a P-9 (adiada) — 0.5, 0.6 e 0.8 estão feitos.
- **Testes:** backend com o **JDK 21** (`~/.local/opt/jdk-21.0.13.1+2`; o `java` 25 do Fedora quebra o Mockito):
  `systemctl --user start podman.socket` e `cd apps/api && ./mvnw verify` (**174 verdes** em 2026-12-05, com as regras do ArchUnit e o `PublicRoutesTest`). Telas: `npm test` (47),
  `npm run lint`, `npm run build`; E2E `cd apps/ui && npm run e2e` (8 verdes, Chromium; WebKit só fora do Fedora).
