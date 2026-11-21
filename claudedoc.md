# claudedoc.md — Passagem de contexto (2026-11-21, noite): mudança de foco para o MVP

> **Para o assistente que abrir uma sessão nova:** leia `CLAUDE.md` → **este arquivo inteiro** →
> `docs/DECISOES-TECNICAS.md` (seção "Mudança de foco para o MVP — 2026-11-21", `DEC-RH-24`…`26`).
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

**MVP-1 (app desktop):**
- Confirmar Tauri 2 + React + TypeScript (ou outra opção de `DEC-RH-26`) e a biblioteca de componentes
  (proposta: shadcn/ui + Tailwind).
- Onde o app guarda a sessão (access/refresh token) no computador do usuário.
- Primeiro `platform_admin`: hoje só existe semeando à mão no banco — para o MVP, um script/seed de
  desenvolvimento cria o primeiro admin e uma empresa de demonstração (vídeos, `DEC-RH-22`).
- Uma janela só para todos os perfis (admin da plataforma, RH, funcionário, candidato) ou telas por perfil.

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
- Falta, se Tauri for confirmado: Rust (`rustup`, instala sem sudo) e as bibliotecas de sistema do Tauri no
  Fedora — `webkit2gtk4.1-devel`, `libappindicator-gtk3-devel`, `librsvg2-devel` (via `dnf`, **precisa de sudo** —
  o fundador roda com `! sudo dnf install ...`).

## 5. Próximo passo

1. Cumprimentar e resumir em 3–4 linhas onde paramos.
2. Fazer a rodada de decisão do **MVP-1** (seção 3), começando pela confirmação do framework.
3. Registrar as respostas em `docs/DECISOES-TECNICAS.md` antes de codar.
4. Preparar o ambiente (seção 4) e começar o MVP-1.
