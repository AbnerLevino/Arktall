# Pesquisa: o Arktall no campo contábil (visão de futuro)

> Pesquisa feita em 2026-11-22 a pedido do fundador (`DEC-RH-42`). Não é decisão de produto: é material para
> decidir mais tarde. **Nada daqui entra no MVP**, exceto o cadastro da empresa já prever o escritório contábil
> (§6). Fontes no fim; boa parte delas são blogs e fornecedores do setor, por isso os números são aproximados.

## 1. O que um escritório contábil faz

Um escritório contábil típico atende dezenas ou centenas de pequenas e médias empresas, em cinco frentes:

| Área | O que faz | Exemplos de entrega |
|---|---|---|
| **Contábil** | Registra todos os fatos da empresa e fecha os balanços | Escrituração, balancete, ECD/ECF (SPED) |
| **Fiscal/tributário** | Calcula e declara impostos | Apuração do Simples, Lucro Presumido ou Real, SPED Fiscal, EFD-Contribuições, Reinf, DCTFWeb |
| **Departamento Pessoal (DP)** | Cuida da vida trabalhista dos funcionários do cliente | Admissão, folha, férias, 13º, rescisão, FGTS Digital, **eSocial** |
| **Societário/legalização** | Cuida da "certidão de nascimento" da empresa | Abertura, alteração contratual, alvarás, baixa |
| **Consultivo / BPO financeiro** | Opera ou orienta a gestão do cliente | Contas a pagar e a receber, planejamento tributário |

## 2. As dores do setor

1. **O cliente manda a informação tarde, incompleta e por canais soltos** (WhatsApp, e-mail, papel). O exemplo
   clássico é o do DP: uma admissão avisada em cima da hora ou um reajuste avisado depois de a folha fechar viram
   retrabalho. O evento de admissão precisa chegar ao eSocial até o dia anterior ao início do trabalho, ou seja, o
   prazo é apertado e depende do cliente.
2. **Excesso de obrigações acessórias**: cada uma tem prazo e leiaute próprios, e um envio errado gera notificação
   da Receita.
3. **O eSocial é complexo**: as regras cruzam o cadastro do empregador (classificação tributária, FPAS, CNAE) com
   o do trabalhador, e o erro costuma aparecer só no envio.
4. **Falta de processo, não de conhecimento técnico**: o gargalo é a ausência de fluxo claro dentro do escritório e
   com o cliente.
5. **Falta de profissionais e DP sobrecarregado.**
6. **Reforma tributária (2026–2033)**: IBS e CBS convivem com os tributos antigos durante anos, com sistemas
   configurados em dobro e ajustes constantes. Isso dá muito trabalho aos fornecedores de software fiscal e cria
   oportunidade para os escritórios.
7. **Concorrência por preço e pouca estrutura comercial**: estima-se que 79% dos escritórios não têm área comercial.

## 3. O mercado

- **Tamanho:** cerca de **90 a 100 mil organizações contábeis** e mais de **530 mil profissionais** registrados.
- **Softwares dos escritórios** (ocupados há décadas): Domínio (Thomson Reuters, que diz ter cerca de 37 mil
  clientes), Alterdata (que comprou a Prosoft), Contmatic (comprada pela Constellation), Fortes, Questor, SCI. Em
  2017, a Domínio tinha cerca de 20% e a Alterdata cerca de 12% (não há dado mais recente e confiável).
- **Os grandes já têm portal para o cliente**: Onvio/Portal do Empregado (Domínio), eContador com pré-admissão
  (Alterdata). Ou seja, "o cliente manda o documento por um portal" já existe nos líderes.
- **ERPs para pequenas e médias empresas usam o contador como canal de venda**: a Omie paga comissão mensal
  enquanto o cliente indicado continuar ativo e oferece um Painel do Contador; a Conta Azul diz ter 14 mil
  escritórios parceiros, com licenças mais baratas conforme o nível do parceiro e cobrança somada em nome do
  escritório.

## 4. É viável?

**Concorrer como sistema contábil/fiscal completo: não, pelo menos não por muitos anos.** O motor contábil e
fiscal (escrituração, apuração, SPED, reforma tributária) é enorme, muda por lei o tempo todo e tem concorrentes
com décadas de vantagem e milhares de clientes presos por migração cara. Para uma pessoa só, é o pior lugar para
entrar.

**Entrar pela ponte entre a empresa e o contador: sim, e o Arktall já está nesse caminho.** O ponto de maior atrito
entre o escritório e o cliente é exatamente o que o Arktall já faz:

- a **admissão** já foi desenhada como ponte (seção 8 do modelo v2), com o contador validando o pacote (pergunta do
  MVP-4);
- o Arktall tem **conta global única** e vínculos com várias empresas. Um contador que atende 40 empresas é,
  tecnicamente, uma pessoa com 40 vínculos, e esse é o modelo que já existe;
- o diferencial que os grandes não têm: eles começam no escritório e oferecem um portal genérico ao cliente,
  enquanto o Arktall começa na **rotina da empresa** (vaga → candidato → admissão → funcionário) e entrega ao
  contador dados já validados e no prazo.

## 5. Caminho sugerido (em fases, cada uma só depois da anterior dar certo)

| Fase | O que é | Por que nessa ordem |
|---|---|---|
| A — MVP atual | RH: recrutamento + admissão com o contador validando | Já planejado; é a prova de que a ponte funciona |
| B — Portal do contador | O **escritório contábil** como ator próprio: uma tela com todas as empresas clientes, pacotes de admissão, pendências e prazos | Usa a conta global que já existe; é aqui que o contador passa a querer o Arktall |
| C — Eventos do DP | Férias, afastamento, reajuste, rescisão: a empresa pede, o contador recebe no prazo e com checklist | Resolve a dor nº 1 (informação tarde e solta) para todo o DP, não só para a admissão |
| D — Integração com os sistemas dos escritórios | Exportar no formato que Domínio, Alterdata e outros importam | O escritório não troca de sistema e o Arktall vira a entrada de dados dele |
| E — Contador como canal de venda | Programa de parceria (comissão mensal ou desconto), como Omie e Conta Azul | Cada escritório traz dezenas de empresas; resolve o problema de "público" de quem vende sozinho |
| F — Talvez, anos depois | Folha própria e envio ao eSocial; só então avaliar fiscal/contábil | Só com receita e equipe; antes disso, integrar em vez de construir |

A frase que resume: **o Arktall não precisa "deixar o RH para virar contábil"; ele pode virar a plataforma da
rotina entre a empresa e o contador, com o RH como primeiro módulo.**

Antes da fase B, vale **validar com 5 a 10 escritórios reais**: como recebem uma admissão hoje, quanto tempo perdem
com informação atrasada, que sistema usam e se pagariam por isso ou indicariam aos clientes.

## 6. Efeito no que fazemos agora (MVP-1)

Só um: o **cadastro da empresa** já prevê o escritório contábil responsável (nome, CNPJ ou CRC, contato). Os
campos fiscais e trabalhistas que o eSocial exige (classificação tributária, CNAE principal, FPAS, regime
tributário) também ajudam a deixar o cadastro completo para a admissão. Ver `DEC-RH-41`.

## Fontes

- [Contábeis — Otimize a rotina do DP no escritório contábil](https://www.contabeis.com.br/artigos/78474/otimize-a-rotina-do-departamento-pessoal-no-escritorio-contabil/)
- [Contadores Visionários — Processos do DP contábil](https://contadoresvisionarios.com.br/blog-visionario/processos-do-departamento-pessoal-contabil/)
- [Revista Esfera Acadêmica (2025) — integração DP × contabilidade](https://multivix.edu.br/wp-content/uploads/2025/09/REVISTA_ESFERA_TECNOLOGIA_V10_N01_ARTIGO1.pdf)
- [Unifacvest — Impactos do eSocial no escritório de contabilidade](https://www.unifacvest.edu.br/assets/uploads/files/arquivos/df533-diniz,-priscila.-principais-impactos-do-esocial-na-rotina-de-um-escritorio-de-contabilidade-1-(1)-(1).pdf)
- [Jornal Contábil — Rotinas do DP e automação (prazo da admissão no eSocial)](https://jornalcontabil.com.br/noticia/rotinas-departamento-pessoal-contador-automacao/)
- [CFC — Dia do Empresário Contábil (número de empresas contábeis)](https://cfc.org.br/noticias/dia-do-empresario-contabil-a-importancia-das-empresas-de-contabilidade-para-o-crescimento-dos-negocios-no-pais/)
- [Site Contábil — 100 mil escritórios, 79% sem área comercial](https://sitecontabil.com.br/noticias_empresariais/ler/brasil-soma-mais-de-100-mil-escritorios-contabeis--mas-79--ainda-nao-tem-area-comercial-estruturada)
- [Senior — Reforma tributária em 2026](https://www.senior.com.br/blog/reforma-tributaria-em-2026)
- [Jettax — Reforma tributária na rotina do escritório](https://www.jettax.com.br/blog/reforma-tributaria-o-que-muda-na-rotina-do-escritorio-contabil/)
- [Jornal Contábil — Pesquisa nacional com empresas contábeis (participação dos sistemas)](https://jornalcontabil.com.br/noticia/pesquisa-nacional-com-empresas-contabeis-do-jornal-contabil/)
- [Baguete — Alterdata faz fusão com Prosoft](https://www.baguete.com.br/noticias/alterdata-faz-fusao-com-prosoft) · [Constellation compra Contmatic](https://www.baguete.com.br/noticias/constellation-compra-contmatic)
- [Alterdata — eContador, pré-admissão](https://ajuda.alterdata.com.br/prosoftecontador/ec81-econtador-pre-admissao-solicitacao-cliente-do-contador-284693544.html)
- [Domínio — Portal do Empregado](https://images.engage.es-pt.thomsonreuters.com/Web/LALEYSAEIMPRESORA/%7B27a0b8dc-ce6a-4af9-9093-1225c0d4945c%7D_DOMINIO_LAMINA_PORTAL_DO_EMPREGADO.pdf)
- [Omie — Programa de parceria contábil](https://www.omie.com.br/programa-parceria-contadores/) · [Baguete — Omie e o canal contador](https://www.baguete.com.br/noticias/omie-na-batalha-do-erp-na-nuvem)
- [Conta Azul — Como funciona para contadores](https://contaazul.com/contabilidade/como-funciona)
- [Omie Ajuda — Erros nos eventos S-1000/S-1005 do eSocial](https://ajuda.omie.com.br/pt-BR/articles/15621617-tratando-erros-e-alertas-dos-eventos-do-esocial-s-1000-s-1005-s-1010-e-s-1020)
- [Senior — Leiaute S-1005 (estabelecimentos)](https://documentacao.senior.com.br/gestao-de-pessoas-hcm/esocial/leiautes/tabelas/s-1005.htm)
