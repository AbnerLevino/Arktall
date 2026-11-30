# claudedoc.md — Passagem de contexto (2026-11-29): nova direção Arktall One

> **Para o assistente que abrir uma sessão nova:** leia `CLAUDE.md` inteiro → **este arquivo inteiro** →
> `docs/DECISOES-TECNICAS.md` (as decisões `DEC-RH-01`…`45` continuam valendo) → `docs/MVP-1-DESENHO-TECNICO.md` (o como
> fazer do MVP-1, que continua válido). Em conflito, o `CLAUDE.md` prevalece.
>
> **Ponto exato de retomada:** seção 4 ("Próximo passo").
>
> Converse em português. Ao citar uma função/tipo/componente, diga numa frase curta o que ele faz. Se o fundador
> disser **"leitura"**, ele quer a explicação didática e detalhada das etapas, não só a tabela.

---

## 1. O que aconteceu nesta sessão (2026-11-29, planejamento, sem código)

Sessão longa de estratégia de produto com o fundador. Nenhum arquivo de código foi alterado. Resultado:

1. **Nova direção:** o produto deixa de ser "Arktall RH" e passa a ser **Arktall One** — um sistema único com módulos (RH,
   Acessos, TI, Chamados internos, Desk e, no futuro, Projetos, Lousa, área de trabalho completa e BI). A empresa passa a se
   chamar **Arktall** (sem "Software").
2. **Público inicial:** software houses e empresas que desenvolvem software, servindo todos os setores dessas empresas.
3. **RH continua sendo o primeiro módulo**, com recrutamento/RH estratégico e DP burocrático (decisão do fundador de
   2026-11-18, ainda sem `DEC` registrado).
4. **Acessos** é o diferencial do RH para software houses: o Arktall é a fonte da verdade sobre quem tem acesso a quê. Duas
   camadas (dentro do Arktall; sistemas externos da empresa) e três modos de execução (manual guiado, automático via API usando
   a conta do cliente, futuro login pelo Arktall).
5. **Custo zero com terceiros agora.** Verificado: GitHub App, Google Admin SDK (domain-wide delegation) e Microsoft Graph
   (APIs padrão) não geram custo para a Arktall nesta escala. Sem e-mail próprio: o Arktall orquestra o e-mail do cliente.
6. **Desk** = suporte e atendimento a clientes da empresa, dentro do sistema (conversa e ligação), sem canal externo.
7. O repositório foi analisado. Achados: a Etapa 1 é o núcleo da plataforma e continua inteira; `MembershipService` já tem as
   operações que vão publicar eventos (`hireEmployee`, `hireCandidate`, `transfer`, `changeRole`, `terminate`); `changeRole`
   faz duas gravações sem `@Transactional` explícito (protegido hoje só pela transação do `CompanyRlsFilter` na rota HTTP);
   o vínculo não distingue CLT/PJ e os motivos de desligamento são de CLT.
8. `CLAUDE.md` reescrito com a nova direção, todas as decisões (marcadas **[F]** fundador, **[R]** recomendação pendente,
   **[E]** existente), o plano em fases (0 a 8+) e o protocolo de operação. Nota de topo adicionada em
   `docs/Arktall RH - Docs/01-visao-produto-arquitetura.md` e `02-engenharia-software.md`.
9. O repositório foi deixado público temporariamente para a análise; o fundador vai voltá-lo para privado.

## 2. Pendências (detalhe na seção "Pendências abertas" do `CLAUDE.md`)

- **P-1** — RLS × `GET /api/me` (recomendação: policy "cada pessoa vê os próprios vínculos"). Bloqueia o passo 1b do MVP-1.
- **P-2** — Ordem: Acessos v1 logo depois da base, ou mensageria → recrutamento → admissão primeiro.
- **P-3** — Nome final: "Arktall One" ou só "Arktall".
- **P-4** — Rename de pacote (`com.arktall.rh` → `com.arktall`), banco (`arktall_rh` → `arktall`) e repositório.
- **P-5** — Conversas de validação com 3–4 software houses (em paralelo à Fase 1).

## 3. Ambiente (verificado em 21/11, sem mudança conhecida)

- Já tem: Node.js 22 e npm; JDK 21 e Maven em `~/.local/opt`; podman para os testes.
- Falta para o Tauri (Fase 1, passo 5): Rust (`rustup`, sem sudo) e `webkit2gtk4.1-devel`, `libappindicator-gtk3-devel`,
  `librsvg2-devel` (via `dnf`, **precisa de sudo** — o fundador roda com `! sudo dnf install ...`).
- Testes: `systemctl --user start podman.socket` e `mvn verify` (71 verdes em 2026-11-22).

## 4. Próximo passo

Ao retomar, cumprimente, resuma em poucas linhas a nova direção (seção 1 acima) e siga esta ordem, explicando antes o que será
feito e por quê:

1. **Fase 0.1** — propor ao fundador o texto das decisões novas para `docs/DECISOES-TECNICAS.md` (a partir de `DEC-RH-46`),
   com os itens **[R]** marcados como propostos. Só escrever depois do ok.
2. **Decidir P-1, P-3 e P-4** numa rodada curta. Se o rename (P-4) for aprovado, fazê-lo num commit só, antes de qualquer
   outro código.
3. **Fase 0.5 a 0.7** — P-1 implementada, `@Transactional` no `changeRole`, `employment_type` + `contract_end_date`.
4. Depois: retomar o **MVP-1 no passo 1b** (`GET /api/me`) e seguir a tabela da Fase 1 do `CLAUDE.md`.

Cada passo = um commit com descrição por arquivo; testes verdes antes; envio ao GitHub só com o ok do fundador.
