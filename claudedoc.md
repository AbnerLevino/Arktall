# claudedoc.md — Passagem de contexto (2026-11-29, noite): rodada da Fase 0 e rename

> **Para o assistente que abrir uma sessão nova:** leia `CLAUDE.md` inteiro → **este arquivo inteiro** →
> `docs/DECISOES-TECNICAS.md` (seção "Nova direção Arktall One — 2026-11-29", `DEC-RH-46`…`58`) →
> `docs/CONTRATOS-E-PROCESSOS-DP.md` → `docs/MVP-1-DESENHO-TECNICO.md` (continua válido). Em conflito, o `CLAUDE.md` prevalece.
> Resumo pronto para enviar a outra IA (o que foi feito e o que falta): `docs/PROMPT-CONTEXTO-IA.md`.
>
> **Ponto exato de retomada:** seção 4 ("Próximo passo").
>
> Converse em português. Ao citar uma função/tipo/componente, diga numa frase curta o que ele faz. Se o fundador
> disser **"leitura"**, ele quer a explicação didática e detalhada das etapas, não só a tabela.

---

## 1. O que aconteceu em 2026-11-29

**Sessão 1 (planejamento, sem código):** nova direção **Arktall One** — sistema único com núcleo e módulos (RH, Acessos, TI,
Chamados internos, Desk; no futuro Projetos, Lousa, área de trabalho completa e BI); empresa **Arktall**; público inicial
software houses, todos os setores. `CLAUDE.md` reescrito, notas de topo nos docs antigos. Commit `71005aa`.

**Sessão 2 (rodada de decisão da Fase 0 + rename):**
1. O assistente analisou o código à luz da nova direção. Achados que o `CLAUDE.md` não tinha:
   - **`AFTER_COMMIT` × RLS:** o `CompanyRlsFilter` aplica `app.current_company_id` só dentro da transação da requisição;
     um listener `AFTER_COMMIT` rodaria sem contexto e falharia fechado. → outbox desde o início (`DEC-RH-56`, proposta).
   - **`SECURITY DEFINER` × `FORCE`:** o app (`arktall_app`) é dono das tabelas, sem `BYPASSRLS`, e o `FORCE` aplica o RLS ao
     dono; uma função `SECURITY DEFINER` simples voltaria vazia. Vale também para a `company_has_feature` do `DEC-RH-17`.
   - **Fim de contrato** não é só PJ/temporário (estágio, aprendiz, experiência também).
   - **PJ não é funcionário** (risco de vínculo empregatício); motivos de desligamento são de CLT.
   - **Papéis:** a "prova" de que os papéis atuais bastavam **falhou** num ponto — cadastrar sistemas, montar pacotes e
     conectar o GitHub App (CTO/tech lead/DevOps). `MembershipRole` tem um valor por vínculo. → concessão "administrador do
     módulo" (`DEC-RH-58`, proposta para a Fase 2). O fundador tinha desconfiado disso; ele concordou "passivamente" e pediu
     prova — a prova está no `DEC-RH-58`.
2. Decisões registradas (`docs/DECISOES-TECNICAS.md`):
   - `DEC-RH-46` direção Arktall One · `47` ordem dos módulos, **P-2 resolvida: recrutamento depois**, nova história do MVP
     (admissão → acessos → realocação → desligamento seguro), substitui o `DEC-RH-34` · `48` RH com dois lados (18/11) ·
     `49` Acessos fonte da verdade, GitHub primeiro · `50` custo zero, sem e-mail próprio · `51` módulo × feature × núcleo
     (3 regras) · `52` **"colaborador"** como termo geral · `53` contratos no `employment_contract`, motivo de término no
     contrato com `CHECK`, lei fixa × política configurável, matriz **provisória** · `54` **P-1 por função do banco** +
     policy própria + teste de salvaguarda · `55` rename para `com.arktall`.
   - Propostas: `56` outbox · `57` API externa fora da transação · `58` papéis/pacotes/administrador do módulo.
3. Novo `docs/CONTRATOS-E-PROCESSOS-DP.md`: tipos de contrato, base legal (a validar), processos por tipo, lei × política,
   matriz provisória de término, o que é do Arktall e do contador, impacto no modelo (passo 0.8).
4. `docs/PROMPT-SISTEMA.md` (direção antiga, nunca commitado) foi apagado a pedido do fundador.
5. **Rename (`DEC-RH-55`)** feito num commit próprio: `com.arktall.rh` → `com.arktall`, `ArktallRhApplication` →
   `ArktallApplication`, artefato `arktall`, banco `arktall`. Repositório no GitHub e pasta `~/Arktall-RH` **não** foram
   renomeados (esperam a P-3).

## 2. Pendências (detalhe em "Pendências abertas" do `CLAUDE.md`)

- **P-3** — nome final ("Arktall One" ou "Arktall"); depois, renomear repositório e pasta local.
- **P-5** — conversas com 3–4 software houses.
- **P-6** — validar a matriz de contratos com contadores.
- **P-7** — confirmar `DEC-RH-56` (outbox) e `DEC-RH-57`.
- **P-8** — rodada da Fase 2: `DEC-RH-58` e catálogo de funções com nível.

## 3. Ambiente

- Node.js 22 e npm; JDK 21 e Maven em `~/.local/opt`; podman para os testes.
- Falta para o Tauri (Fase 1, passo 5): Rust (`rustup`) e `webkit2gtk4.1-devel libappindicator-gtk3-devel librsvg2-devel`
  (o fundador roda com `! sudo dnf install ...`).
- Testes: `systemctl --user start podman.socket` e `mvn verify`.
- Banco local de desenvolvimento, se for criado: nome `arktall` (antes `arktall_rh`).

## 4. Próximo passo

Ao retomar, cumprimente, resuma em poucas linhas a seção 1 e siga, **explicando antes o que será feito e por quê**:

1. **0.6** — `@Transactional` no `MembershipService.changeRole` (duas gravações: vínculo + encerramento de gerências) e
   teste. É o menor; bom para aquecer.
2. **0.5** — P-1 (`DEC-RH-54`): policy em `V6__create_membership_table.sql` + função do banco que liga
   `app.current_person_id`, lê e desliga; consulta no `MembershipRepository`; testes contra Postgres real (A não vê B; fora
   da função nada é liberado) e teste de salvaguarda. **Migration = arquivo crítico: mostrar o SQL ao fundador antes.**
3. **Rodada curta do 0.8** — perguntas da seção 7 de `docs/CONTRATOS-E-PROCESSOS-DP.md`.
4. **0.8** — `employment_contract` com vigência, tipo, fim e motivo de término com `CHECK`.
5. Depois: Fase 1, passo 1b (`GET /api/me`, usando a função do 0.5).

Cada passo = um commit com descrição por arquivo; testes verdes antes; envio ao GitHub só com o ok do fundador.
