# Arktall

Sistema único para a empresa inteira: pessoas no centro e módulos (RH, Acessos, TI, Desk…) sobre o mesmo núcleo.
Visão, decisões e plano: [`CLAUDE.md`](CLAUDE.md). Ponto de retomada: [`claudedoc.md`](claudedoc.md). Cada decisão:
[`docs/DECISOES-TECNICAS.md`](docs/DECISOES-TECNICAS.md).

## Estrutura

```
apps/api/   backend — Java 21, Spring Boot 3.3, PostgreSQL 16, Flyway (Maven: ./mvnw)
apps/ui/    telas — React + TypeScript + Vite (npm workspaces a partir da raiz)
scripts/    banco e backend de desenvolvimento, atalho do git
docs/       decisões e especificações
```

## Pré-requisitos

- **JDK 21.** No Fedora o `java` padrão é o 25, que quebra o Mockito do Boot 3.3. Aponte o `JAVA_HOME` para um JDK 21
  (ex.: `export JAVA_HOME=~/.local/opt/jdk-21.0.13.1+2; export PATH=$JAVA_HOME/bin:$PATH`).
- **Podman** (ou Docker): banco de desenvolvimento e testes de integração (Testcontainers). No Fedora:
  `systemctl --user start podman.socket`.
- **Node.js 22** e npm (versão em `.nvmrc`).
- O Maven não precisa estar instalado: o `./mvnw` baixa a versão certa.

## Rodar

**Só as telas, com dados simulados** (o jeito de cuidar do visual, sem backend):

```sh
npm install
npm run dev            # http://localhost:5173
```

**Telas + backend real:**

```sh
sh scripts/dev-api.sh  # sobe o Postgres (container, porta 5433) e o backend em http://localhost:8080, perfil demo
npm run dev            # em outro terminal
```

Nas telas: Configurações → Aparência → **Dados → Backend real**. Login de demonstração: `painel@arktall.demo` /
`demo-arktall-123` (senha pública de propósito; só no perfil `demo`, nunca em produção). Para voltar ao simulado, a
mesma chave. `VITE_USE_MOCKS=true|false` fixa o modo e esconde a chave.

## Testar

```sh
cd apps/api && ./mvnw verify      # backend: unidade, integração contra Postgres real, regras de arquitetura
npm run lint && npm test           # telas (na raiz)
npm run build
cd apps/ui && npm run e2e          # ponta a ponta no Chromium, sobre os dados simulados
```

## Enviar para o GitHub

- `git push` envia para a `main` e roda o **CI** (`.github/workflows/ci.yml`: backend e telas).
- `git push work` **só salva o progresso** no ramo `wip`, sem CI. Configure uma vez por clone: `sh scripts/setup-git.sh`.
  Alternativa: `[skip ci]` na mensagem do commit.

## Banco de desenvolvimento

`scripts/dev-db.sh` cria (na primeira vez) e liga o container `arktall-db`: Postgres 16, porta 5433, banco e usuário
`arktall`, dados no volume `arktall-db-data`. O usuário não é superusuário nem ignora RLS — igual a produção. Apagar e
recomeçar: `podman rm -f arktall-db && podman volume rm arktall-db-data`.
