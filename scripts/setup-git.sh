#!/bin/sh
# Configura o atalho "git push work" (DEC-RH-79): envia o commit atual para o ramo wip do GitHub, que o CI ignora.
# Rodar uma vez por clone: sh scripts/setup-git.sh
# - git push        → main, roda o CI.
# - git push work   → wip, só salva o progresso. O wip é rascunho: cada envio substitui o anterior (por isso o "+").
set -e
url=$(git remote get-url origin)
git remote add work "$url" 2>/dev/null || git remote set-url work "$url"
git config --unset-all remote.work.fetch 2>/dev/null || true  # ninguém busca do "work"; o origin já traz tudo
git config remote.work.push '+HEAD:refs/heads/wip'
echo "Pronto: 'git push work' envia para o ramo wip (sem CI)."
