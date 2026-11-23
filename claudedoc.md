# claudedoc.md — Passagem de contexto (2026-11-21, noite): mudança de foco para o MVP

> **Para o assistente que abrir uma sessão nova:** leia `CLAUDE.md` → **este arquivo inteiro** →
> `docs/DECISOES-TECNICAS.md` (seção "Mudança de foco para o MVP — 2026-11-21", `DEC-RH-24`…`35`) →
> `docs/MVP-1-DESENHO-TECNICO.md` (o como fazer do MVP-1).
> A Etapa 2 (planos e assinaturas) está **adiada**; o dossiê completo dela está em
> `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md`. Só leia esse dossiê se o assunto for planos/assinaturas.
>
> **Ponto exato de retomada:** seção 5 ("Próximo passo").
>
> Converse em português. Ao citar uma função/tipo/componente, diga numa frase curta o que ele faz. Se o fundador
> disser **"leitura"**, ele quer a explicação didática e detalhada das etapas (o que cada uma entrega, por que
> nessa ordem, o que depende do quê) — não só a tabela.

---

## 1. O que aconteceu nesta sessão

1. Passo 1 da Etapa 2 implementado e enviado ao GitHub (`7afdf1e`): `company.status` com `CLOSED` **definitivo**
   (empresa que volta = cadastro novo; CNPJ único só entre empresas não encerradas), histórico de status em
   `company_status_change` (criação + toda mudança, com motivo e autor), `platform_admin` com uma linha por
   concessão. `DEC-RH-17` (exceção de RLS) e `DEC-RH-22` confirmadas. 62 testes passando.
2. Repositório `AbnerLevino/Arktall-RH` passou a ser **privado** (estava público).
3. O fundador decidiu **adiar a Etapa 2** e focar num **MVP usável**, amadurecendo as regras durante o
   desenvolvimento (`DEC-RH-24`). Motivo dele: vínhamos fechando regras de negócio cada vez mais finas antes de
   existir algo para mexer.
4. Escopo do MVP (`DEC-RH-25`): **recrutamento + admissão** ("as duas partes: pessoas e burocrática") +
   **mensageria simples** + telas da base da Etapa 1.
5. Interface (`DEC-RH-26`): **app desktop primeiro, web depois**, com framework moderno e interface limpa e
   bonita, migrável para web sem reescrever. Razão: o Arktall RH nasce da ambição de unificar os sistemas da
   empresa — ela usar só o Arktall para os processos de RH. Proposta do assistente, **ainda não confirmada**:
   Tauri 2 + React + TypeScript (alternativas e porquês em `DEC-RH-26`).

6. Segunda conversa (planejamento com o fundador), registrada em `DEC-RH-27`…`35`:
   - **Tauri 2 confirmado**, com a condição de funcionar em Fedora e Windows e ficar fácil trocar por Electron
     (medidas em `docs/MVP-1-DESENHO-TECNICO.md`, seções 2–4).
   - **Canais:** empresa no desktop (web como alternativa); candidato na web (desktop também); conta global única.
   - **Sem e-mail:** a Arktall cadastra a empresa completa no **Painel Arktall** e gera um **código de ativação**;
     o cliente cria a conta, digita o código, vira `ADMIN` e cai em Primeiros passos. A equipe entra por **código de
     convite por pessoa** (o admin convida o RH, o RH monta a estrutura).
   - **Transparência ao candidato** (linha do tempo, aviso de fase, reprovação comunicada com mensagem padrão ou
     escrita) — implementa no MVP-3.
   - **Perfil global básico** no MVP, para candidatos em geral; **rede profissional** registrada como futuro.
   - **MVP pronto = a história do vídeo funciona de ponta a ponta** (`DEC-RH-34`).
   - O fundador perguntou se está no caminho certo; resposta sincera do assistente: sim no conceito (processo
     contínuo num sistema só é diferencial real), com cuidado de escopo (uma pessoa só) e de público.

## 2. Nova ordem das etapas (detalhe na seção 6 do `CLAUDE.md`)

| Etapa | Entrega | Observação |
|---|---|---|
| MVP-1 | App desktop + telas da base (entrar/cadastrar, criar empresa, departamentos, funcionários) | Usa a API que já existe |
| MVP-2 | Mensageria simples | Antes do recrutamento: candidatura cria conversa na mesma transação |
| MVP-3 | Recrutamento | Pendências antigas da "Etapa 4" no `DECISOES-TECNICAS.md` |
| MVP-4 | Admissão | Só para demonstração até `DA-07`/`DA-08` + orientação jurídica |
| 2 | Planos e assinaturas | Adiada; enquanto isso, toda empresa `ACTIVE` usa tudo |
| Web | Versão web do mesmo app | Depois do MVP |

## 3. Perguntas para as rodadas de decisão (uma rodada curta antes de cada etapa)

**MVP-1:** as perguntas estão na seção 9 de `docs/MVP-1-DESENHO-TECNICO.md` (campos do cadastro da empresa,
validade dos códigos, quem convida, sessão na web, quem edita os dados da empresa).

**MVP-2 (mensageria simples):**
- "Simples" = só a conversa contextual da candidatura (RH ↔ candidato)? Conversas `DIRECT`/`GROUP` entre
  funcionários (`RA-17`) ficam para depois?
- Atualização: ao abrir/atualizar a tela (simples) ou em tempo real (WebSocket, mais trabalho).
- Confirmação de leitura (`message_read_receipt`) entra ou fica de fora.

**MVP-3 (recrutamento):**
- Listagem de vagas do candidato cruza empresas e bate no RLS (`DEC-RH-17` resolveu só o lado do direito da
  empresa; `job_opening` precisa de solução própria).
- Quando a vitrine de histórico profissional (`DA-05`) aparece para outra empresa.
- Etapas do funil fixas (`NEW`…`REJECTED`, PA-08) — confirmar para o MVP.

**MVP-4 (admissão):**
- Contador entra no MVP (convite, validação do pacote) ou o RH valida sozinho na primeira versão.
- Onde ficam os arquivos enviados (`DA-08`): banco, disco ou armazenamento de objetos.
- Documentos gerados por modelo (`document_template`) entram ou só upload.
- Prazos de retenção (`DA-07`) — pode ficar provisório, já que é demonstração.

## 4. Ambiente para o app desktop (verificado em 21/11)

- Já tem: Node.js 22 e npm; JDK 21 e Maven em `~/.local/opt` (ver `docs/Arktall RH - Docs/02-engenharia-software.md`
  seção 11); podman para os testes.
- Falta (Tauri confirmado): Rust (`rustup`, instala sem sudo) e as bibliotecas de sistema do Tauri no
  Fedora — `webkit2gtk4.1-devel`, `libappindicator-gtk3-devel`, `librsvg2-devel` (via `dnf`, **precisa de sudo** —
  o fundador roda com `! sudo dnf install ...`).

## 5. Próximo passo (atualizado em 2026-11-22, noite)

**O plano de ação completo e o "onde paramos" ficam na seção 7 do `CLAUDE.md`** — leia lá primeiro.

Resumo: rodada do MVP-1 fechada (`DEC-RH-36`…`45`). Passo 1 feito e commitado (busca do Painel, lista de pessoas,
CORS, seed `demo`), menos o `GET /api/me`, que espera a decisão **P-1** (RLS × vínculos da própria pessoa,
`CLAUDE.md` 7.1). Testes: `systemctl --user start podman.socket` e `mvn verify` (71 verdes).

**Achados para o passo 2 (validados pelo fundador, `DEC-RH-45`):**
- **Bug latente:** `tax_id` é comparado como texto cru, então `11.222.333/0001-81` e `11222333000181` passam como
  CNPJs diferentes (a unicidade não pega). O passo 2 já guarda só os 14 caracteres sem máscara (`DEC-RH-41`) —
  normalizar na entrada e migrar a V3.
- O Painel precisa mostrar "ativada ou não": `company.activated_at` (a tabela `company` não tem RLS;
  ler `membership`/`company_activation_code` de todas as empresas esbarraria no RLS).

Depois: passo 2 (cadastro completo + CNPJ alfanumérico + `company_activation_code` + resgate com raiz do CNPJ),
passo 3 (convite com e-mail), 3b (acesso de suporte + "lembrar de mim"). Antes do passo 5, o fundador instala as
dependências do Tauri (seção 4 acima).

## 6. Última conversa (2026-11-22, noite) — o que repetir quando o fundador disser "arktall"

Ao retomar, cumprimente e **reapresente este resumo** (é o que o assistente escreveu por último), depois peça a
resposta da P-1:

1. **O que estamos implementando:** não é só o Painel. O MVP-1 é a base do sistema — lado da Arktall (Painel:
   cadastrar empresa e gerar código) + lado do cliente (ativar com o código, Primeiros passos, convidar o RH,
   montar departamentos e equipe) — dentro do app desktop (primeiro) e da web. Estamos no **backend**.
2. **Respostas do fundador já registradas:** Painel por busca, não lista (`DEC-RH-43`, implementado; proposta do
   bloco "precisa de atenção" a confirmar na tela do passo 6); Portal do contador antes da Etapa 2
   (`DEC-RH-44`); achados validados — CNPJ sem pontuação e `company.activated_at` (`DEC-RH-45`, passo 2).
3. **Commits enviados ao GitHub:** `785416f` (decisões, plano, pesquisa) e `00f8d17` (passo 1, 71 testes).
4. **Plano:** `CLAUDE.md` seção 7 (tabela do MVP-1 passos 1–7, depois MVP-2…4, Contador, Etapa 2, Web).
5. **Pergunta pendente P-1** (o fundador respondeu à pergunta 1 com a ideia da busca, que era outra coisa —
   a P-1 continua aberta; explique em palavras simples): depois do login, o app precisa saber em quais empresas a
   pessoa trabalha, mas o RLS só deixa ver uma empresa por vez. Recomendação: uma regra de RLS "cada pessoa vê os
   próprios vínculos". Alternativa: função `SECURITY DEFINER` só para isso. **Posso seguir assim?**
6. **Depois da P-1:** passo 1b (`GET /api/me`) → passo 2 (cadastro completo + ativação), explicando antes ao
   fundador o que será implementado, como e por quê. Commits com descrição de cada arquivo.

