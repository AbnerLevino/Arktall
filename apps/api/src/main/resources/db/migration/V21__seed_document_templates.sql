-- Modelos de documento da plataforma, versão 1 (A7; DEC-RH-69 itens 7 e 10). XHTML bem formado com variáveis
-- Thymeleaf (modo XML), renderizado em PDF pelo openhtmltopdf. TODOS são MODELOS DE DEMONSTRAÇÃO: o texto jurídico
-- precisa de revisão de advogado antes do uso real (portão do ADMISSAO-TECNICO §2). Correção de modelo = versão nova.
-- O app nunca grava modelo da plataforma (policies por comando da V16); aqui, como dono da tabela, a migration
-- desliga o FORCE só durante o seed.
alter table document_template no force row level security;

insert into document_template (id, company_id, code, version, name, document_type_code, body, created_at)
values (gen_random_uuid(), null, 'CLT_CONTRACT', 1, 'Contrato de trabalho (CLT)', 'EMPLOYMENT_CONTRACT', $tpl$<html xmlns:th="http://www.thymeleaf.org"><head><meta charset="UTF-8"/><title>Contrato individual de trabalho</title><style>
@page { size: A4; margin: 22mm 20mm; }
body { font-family: Helvetica, sans-serif; font-size: 10.5pt; color: #1d1d1f; line-height: 1.45; }
h1 { font-size: 15pt; margin: 0 0 4mm 0; }
h2 { font-size: 11pt; margin: 6mm 0 2mm 0; }
.demo { border: 1px solid #b45309; color: #b45309; padding: 2mm 3mm; font-size: 8.5pt; margin-bottom: 6mm; }
.meta { color: #555; font-size: 9pt; margin-bottom: 6mm; }
table { width: 100%; border-collapse: collapse; }
td { padding: 1.5mm 2mm; border-bottom: 1px solid #ddd; vertical-align: top; }
td.k { width: 38%; color: #555; }
.sign { margin-top: 18mm; table-layout: fixed; }
.sign td { border: none; padding-top: 12mm; border-top: 1px solid #333; text-align: center; font-size: 9pt; }
.gap { width: 8%; border: none !important; }
</style></head><body><div class="demo">MODELO DE DEMONSTRAÇÃO gerado pelo Arktall — o texto jurídico precisa ser revisado por advogado antes do uso real (ADMISSAO-TECNICO §9).</div><h1>Contrato individual de trabalho</h1><div class="meta">Gerado em <span th:text="${today}">data</span> · <span th:text="${company.legalName}">empresa</span> · CNPJ <span th:text="${company.taxId}">cnpj</span></div><h2>Partes</h2><table>
<tr><td class="k">EMPREGADORA</td><td><span th:text="${company.legalName}">empresa</span>, CNPJ <span th:text="${company.taxId}">cnpj</span></td></tr>
<tr><td class="k">EMPREGADO(A)</td><td><span th:text="${employee.fullName}">nome</span>, CPF <span th:text="${employee.cpf}">cpf</span>, nascido(a) em <span th:text="${employee.birthDate}">data</span>, residente em <span th:text="${employee.address}">endereço</span></td></tr>
</table>
<h2>Cláusula 1 — Função e lotação</h2><p>O(A) EMPREGADO(A) é admitido(a) para exercer a função de <b th:text="${contract.jobTitle}">cargo</b><span th:if="${contract.department}"> no departamento <span th:text="${contract.department}">dep</span></span>, a partir de <b th:text="${contract.startDate}">início</b>.</p>
<h2>Cláusula 2 — Modalidade e prazo</h2><p>Contrato na modalidade <b th:text="${contract.typeLabel}">tipo</b><span th:if="${contract.endDate}">, com término previsto em <b th:text="${contract.endDate}">fim</b> (CLT arts. 443 e 445)</span><span th:unless="${contract.endDate}">, por prazo indeterminado</span>.</p>
<h2>Cláusula 3 — Remuneração e jornada</h2><p>Salário mensal de <b th:text="${contract.salary}">salário</b>, com jornada de <b th:text="${contract.weeklyHours}">horas</b> horas semanais.</p>
<h2>Cláusula 4 — Disposições gerais</h2><p>O(A) EMPREGADO(A) declara ter recebido as orientações de segurança e o aviso de privacidade, e compromete-se a cumprir o regulamento interno da EMPREGADORA.</p>
<table class="sign"><tr><td th:text="${company.legalName}">a</td><td class="gap"></td><td th:text="${employee.fullName}">b</td></tr></table></body></html>$tpl$, now());

insert into document_template (id, company_id, code, version, name, document_type_code, body, created_at)
values (gen_random_uuid(), null, 'APPRENTICE_CONTRACT', 1, 'Contrato de aprendizagem', 'EMPLOYMENT_CONTRACT', $tpl$<html xmlns:th="http://www.thymeleaf.org"><head><meta charset="UTF-8"/><title>Contrato de aprendizagem</title><style>
@page { size: A4; margin: 22mm 20mm; }
body { font-family: Helvetica, sans-serif; font-size: 10.5pt; color: #1d1d1f; line-height: 1.45; }
h1 { font-size: 15pt; margin: 0 0 4mm 0; }
h2 { font-size: 11pt; margin: 6mm 0 2mm 0; }
.demo { border: 1px solid #b45309; color: #b45309; padding: 2mm 3mm; font-size: 8.5pt; margin-bottom: 6mm; }
.meta { color: #555; font-size: 9pt; margin-bottom: 6mm; }
table { width: 100%; border-collapse: collapse; }
td { padding: 1.5mm 2mm; border-bottom: 1px solid #ddd; vertical-align: top; }
td.k { width: 38%; color: #555; }
.sign { margin-top: 18mm; table-layout: fixed; }
.sign td { border: none; padding-top: 12mm; border-top: 1px solid #333; text-align: center; font-size: 9pt; }
.gap { width: 8%; border: none !important; }
</style></head><body><div class="demo">MODELO DE DEMONSTRAÇÃO gerado pelo Arktall — o texto jurídico precisa ser revisado por advogado antes do uso real (ADMISSAO-TECNICO §9).</div><h1>Contrato de aprendizagem</h1><div class="meta">Gerado em <span th:text="${today}">data</span> · <span th:text="${company.legalName}">empresa</span> · CNPJ <span th:text="${company.taxId}">cnpj</span></div><h2>Partes</h2><table>
<tr><td class="k">EMPREGADORA</td><td><span th:text="${company.legalName}">empresa</span>, CNPJ <span th:text="${company.taxId}">cnpj</span></td></tr>
<tr><td class="k">EMPREGADO(A)</td><td><span th:text="${employee.fullName}">nome</span>, CPF <span th:text="${employee.cpf}">cpf</span>, nascido(a) em <span th:text="${employee.birthDate}">data</span>, residente em <span th:text="${employee.address}">endereço</span></td></tr>
</table>
<h2>Cláusula 1 — Objeto</h2><p>Formação técnico-profissional metódica compatível com o desenvolvimento físico, moral e psicológico do(a) aprendiz (CLT art. 428), na função de <b th:text="${contract.jobTitle}">cargo</b>.</p>
<h2>Cláusula 2 — Prazo</h2><p>De <b th:text="${contract.startDate}">início</b> a <b th:text="${contract.endDate}">fim</b>, não superior a 2 anos.</p>
<h2>Cláusula 3 — Remuneração e jornada</h2><p>Salário de <b th:text="${contract.salary}">salário</b> e jornada de <b th:text="${contract.weeklyHours}">horas</b> horas semanais, incluídas as atividades teóricas.</p>
<table class="sign"><tr><td th:text="${company.legalName}">a</td><td class="gap"></td><td th:text="${employee.fullName}">b</td></tr></table></body></html>$tpl$, now());

insert into document_template (id, company_id, code, version, name, document_type_code, body, created_at)
values (gen_random_uuid(), null, 'INTERNSHIP_AGREEMENT', 1, 'Termo de compromisso de estágio', 'INTERNSHIP_AGREEMENT', $tpl$<html xmlns:th="http://www.thymeleaf.org"><head><meta charset="UTF-8"/><title>Termo de compromisso de estágio</title><style>
@page { size: A4; margin: 22mm 20mm; }
body { font-family: Helvetica, sans-serif; font-size: 10.5pt; color: #1d1d1f; line-height: 1.45; }
h1 { font-size: 15pt; margin: 0 0 4mm 0; }
h2 { font-size: 11pt; margin: 6mm 0 2mm 0; }
.demo { border: 1px solid #b45309; color: #b45309; padding: 2mm 3mm; font-size: 8.5pt; margin-bottom: 6mm; }
.meta { color: #555; font-size: 9pt; margin-bottom: 6mm; }
table { width: 100%; border-collapse: collapse; }
td { padding: 1.5mm 2mm; border-bottom: 1px solid #ddd; vertical-align: top; }
td.k { width: 38%; color: #555; }
.sign { margin-top: 18mm; table-layout: fixed; }
.sign td { border: none; padding-top: 12mm; border-top: 1px solid #333; text-align: center; font-size: 9pt; }
.gap { width: 8%; border: none !important; }
</style></head><body><div class="demo">MODELO DE DEMONSTRAÇÃO gerado pelo Arktall — o texto jurídico precisa ser revisado por advogado antes do uso real (ADMISSAO-TECNICO §9).</div><h1>Termo de compromisso de estágio</h1><div class="meta">Gerado em <span th:text="${today}">data</span> · <span th:text="${company.legalName}">empresa</span> · CNPJ <span th:text="${company.taxId}">cnpj</span></div><h2>Partes</h2><table>
<tr><td class="k">CONCEDENTE</td><td><span th:text="${company.legalName}">empresa</span>, CNPJ <span th:text="${company.taxId}">cnpj</span></td></tr>
<tr><td class="k">ESTAGIÁRIO(A)</td><td><span th:text="${employee.fullName}">nome</span>, CPF <span th:text="${employee.cpf}">cpf</span>, residente em <span th:text="${employee.address}">endereço</span></td></tr>
<tr><td class="k">INSTITUIÇÃO DE ENSINO</td><td>conforme declaração de matrícula anexa</td></tr></table>
<h2>Cláusula 1 — Objeto</h2><p>Estágio como ato educativo supervisionado (Lei 11.788/2008), sem vínculo empregatício, na área de <b th:text="${contract.jobTitle}">área</b>.</p>
<h2>Cláusula 2 — Vigência</h2><p>De <b th:text="${contract.startDate}">início</b> a <b th:text="${contract.endDate}">fim</b>, limitado a 2 anos na mesma concedente.</p>
<h2>Cláusula 3 — Bolsa e jornada</h2><p>Bolsa de <b th:text="${contract.salary}">valor</b> e jornada de <b th:text="${contract.weeklyHours}">horas</b> horas semanais, compatível com as atividades escolares.</p>
<table class="sign"><tr><td th:text="${company.legalName}">a</td><td class="gap"></td><td th:text="${employee.fullName}">b</td><td class="gap"></td><td>Instituição de ensino</td></tr></table></body></html>$tpl$, now());

insert into document_template (id, company_id, code, version, name, document_type_code, body, created_at)
values (gen_random_uuid(), null, 'SERVICE_AGREEMENT', 1, 'Contrato de prestação de serviços (PJ)', 'SERVICE_AGREEMENT', $tpl$<html xmlns:th="http://www.thymeleaf.org"><head><meta charset="UTF-8"/><title>Contrato de prestação de serviços</title><style>
@page { size: A4; margin: 22mm 20mm; }
body { font-family: Helvetica, sans-serif; font-size: 10.5pt; color: #1d1d1f; line-height: 1.45; }
h1 { font-size: 15pt; margin: 0 0 4mm 0; }
h2 { font-size: 11pt; margin: 6mm 0 2mm 0; }
.demo { border: 1px solid #b45309; color: #b45309; padding: 2mm 3mm; font-size: 8.5pt; margin-bottom: 6mm; }
.meta { color: #555; font-size: 9pt; margin-bottom: 6mm; }
table { width: 100%; border-collapse: collapse; }
td { padding: 1.5mm 2mm; border-bottom: 1px solid #ddd; vertical-align: top; }
td.k { width: 38%; color: #555; }
.sign { margin-top: 18mm; table-layout: fixed; }
.sign td { border: none; padding-top: 12mm; border-top: 1px solid #333; text-align: center; font-size: 9pt; }
.gap { width: 8%; border: none !important; }
</style></head><body><div class="demo">MODELO DE DEMONSTRAÇÃO gerado pelo Arktall — o texto jurídico precisa ser revisado por advogado antes do uso real (ADMISSAO-TECNICO §9).</div><h1>Contrato de prestação de serviços</h1><div class="meta">Gerado em <span th:text="${today}">data</span> · <span th:text="${company.legalName}">empresa</span> · CNPJ <span th:text="${company.taxId}">cnpj</span></div><h2>Partes</h2><table>
<tr><td class="k">CONTRATANTE</td><td><span th:text="${company.legalName}">empresa</span>, CNPJ <span th:text="${company.taxId}">cnpj</span></td></tr>
<tr><td class="k">CONTRATADA (representante)</td><td><span th:text="${employee.fullName}">nome</span>, CPF <span th:text="${employee.cpf}">cpf</span></td></tr></table>
<h2>Cláusula 1 — Objeto</h2><p>Prestação de serviços de <b th:text="${contract.jobTitle}">serviço</b>, com autonomia técnica e sem subordinação (Código Civil arts. 593 e seguintes).</p>
<h2>Cláusula 2 — Vigência</h2><p>A partir de <b th:text="${contract.startDate}">início</b><span th:if="${contract.endDate}"> até <b th:text="${contract.endDate}">fim</b></span>.</p>
<h2>Cláusula 3 — Preço</h2><p>Valor mensal de <b th:text="${contract.contractValue}">valor</b>, mediante nota fiscal.</p>
<table class="sign"><tr><td th:text="${company.legalName}">a</td><td class="gap"></td><td th:text="${employee.fullName}">b</td></tr></table></body></html>$tpl$, now());

insert into document_template (id, company_id, code, version, name, document_type_code, body, created_at)
values (gen_random_uuid(), null, 'REGISTRATION_SHEET', 1, 'Ficha de registro de empregado', 'REGISTRATION_SHEET', $tpl$<html xmlns:th="http://www.thymeleaf.org"><head><meta charset="UTF-8"/><title>Ficha de registro de empregado</title><style>
@page { size: A4; margin: 22mm 20mm; }
body { font-family: Helvetica, sans-serif; font-size: 10.5pt; color: #1d1d1f; line-height: 1.45; }
h1 { font-size: 15pt; margin: 0 0 4mm 0; }
h2 { font-size: 11pt; margin: 6mm 0 2mm 0; }
.demo { border: 1px solid #b45309; color: #b45309; padding: 2mm 3mm; font-size: 8.5pt; margin-bottom: 6mm; }
.meta { color: #555; font-size: 9pt; margin-bottom: 6mm; }
table { width: 100%; border-collapse: collapse; }
td { padding: 1.5mm 2mm; border-bottom: 1px solid #ddd; vertical-align: top; }
td.k { width: 38%; color: #555; }
.sign { margin-top: 18mm; table-layout: fixed; }
.sign td { border: none; padding-top: 12mm; border-top: 1px solid #333; text-align: center; font-size: 9pt; }
.gap { width: 8%; border: none !important; }
</style></head><body><div class="demo">MODELO DE DEMONSTRAÇÃO gerado pelo Arktall — o texto jurídico precisa ser revisado por advogado antes do uso real (ADMISSAO-TECNICO §9).</div><h1>Ficha de registro de empregado</h1><div class="meta">Gerado em <span th:text="${today}">data</span> · <span th:text="${company.legalName}">empresa</span> · CNPJ <span th:text="${company.taxId}">cnpj</span></div><table>
<tr><td class="k">Nome</td><td th:text="${employee.fullName}">nome</td></tr>
<tr><td class="k">Nome social</td><td th:text="${employee.socialName}">social</td></tr>
<tr><td class="k">CPF</td><td th:text="${employee.cpf}">cpf</td></tr>
<tr><td class="k">PIS/NIS</td><td th:text="${employee.pisNis}">pis</td></tr>
<tr><td class="k">Nascimento</td><td th:text="${employee.birthDate}">data</td></tr>
<tr><td class="k">Nacionalidade / naturalidade</td><td><span th:text="${employee.nationality}">n</span> / <span th:text="${employee.birthplace}">n</span></td></tr>
<tr><td class="k">Estado civil</td><td th:text="${employee.maritalStatus}">ec</td></tr>
<tr><td class="k">Escolaridade</td><td th:text="${employee.educationLevel}">esc</td></tr>
<tr><td class="k">Nome da mãe</td><td th:text="${employee.motherName}">mãe</td></tr>
<tr><td class="k">Endereço</td><td th:text="${employee.address}">end</td></tr>
<tr><td class="k">Telefone</td><td th:text="${employee.phone}">tel</td></tr>
<tr><td class="k">Função</td><td th:text="${contract.jobTitle}">função</td></tr>
<tr><td class="k">Departamento</td><td th:text="${contract.department}">dep</td></tr>
<tr><td class="k">Admissão</td><td th:text="${contract.startDate}">início</td></tr>
<tr><td class="k">Modalidade</td><td th:text="${contract.typeLabel}">tipo</td></tr>
<tr><td class="k">Salário / jornada</td><td><span th:text="${contract.salary}">s</span> · <span th:text="${contract.weeklyHours}">h</span> h/semana</td></tr>
<tr><td class="k">Vale-transporte</td><td th:text="${employee.transportVoucher}">vt</td></tr>
<tr><td class="k">Dependentes</td><td th:text="${employee.dependents}">dep</td></tr>
</table><table class="sign"><tr><td th:text="${company.legalName}">a</td><td class="gap"></td><td th:text="${employee.fullName}">b</td></tr></table></body></html>$tpl$, now());

insert into document_template (id, company_id, code, version, name, document_type_code, body, created_at)
values (gen_random_uuid(), null, 'EQUIPMENT_TERM', 1, 'Termo de responsabilidade de equipamento', 'EQUIPMENT_TERM', $tpl$<html xmlns:th="http://www.thymeleaf.org"><head><meta charset="UTF-8"/><title>Termo de responsabilidade de equipamento</title><style>
@page { size: A4; margin: 22mm 20mm; }
body { font-family: Helvetica, sans-serif; font-size: 10.5pt; color: #1d1d1f; line-height: 1.45; }
h1 { font-size: 15pt; margin: 0 0 4mm 0; }
h2 { font-size: 11pt; margin: 6mm 0 2mm 0; }
.demo { border: 1px solid #b45309; color: #b45309; padding: 2mm 3mm; font-size: 8.5pt; margin-bottom: 6mm; }
.meta { color: #555; font-size: 9pt; margin-bottom: 6mm; }
table { width: 100%; border-collapse: collapse; }
td { padding: 1.5mm 2mm; border-bottom: 1px solid #ddd; vertical-align: top; }
td.k { width: 38%; color: #555; }
.sign { margin-top: 18mm; table-layout: fixed; }
.sign td { border: none; padding-top: 12mm; border-top: 1px solid #333; text-align: center; font-size: 9pt; }
.gap { width: 8%; border: none !important; }
</style></head><body><div class="demo">MODELO DE DEMONSTRAÇÃO gerado pelo Arktall — o texto jurídico precisa ser revisado por advogado antes do uso real (ADMISSAO-TECNICO §9).</div><h1>Termo de responsabilidade de equipamento</h1><div class="meta">Gerado em <span th:text="${today}">data</span> · <span th:text="${company.legalName}">empresa</span> · CNPJ <span th:text="${company.taxId}">cnpj</span></div><h2>Partes</h2><table>
<tr><td class="k">EMPRESA</td><td><span th:text="${company.legalName}">empresa</span>, CNPJ <span th:text="${company.taxId}">cnpj</span></td></tr>
<tr><td class="k">COLABORADOR(A)</td><td><span th:text="${employee.fullName}">nome</span>, CPF <span th:text="${employee.cpf}">cpf</span>, nascido(a) em <span th:text="${employee.birthDate}">data</span>, residente em <span th:text="${employee.address}">endereço</span></td></tr>
</table>
<h2>Equipamento entregue</h2><p th:text="${equipment.description}">descrição</p>
<h2>Compromissos</h2><p>O(A) COLABORADOR(A) recebe o equipamento acima para uso no trabalho, compromete-se a zelar por ele, a não instalar software sem autorização e a devolvê-lo no desligamento ou quando solicitado. Perda ou dano por culpa será apurado conforme a lei.</p>
<table class="sign"><tr><td th:text="${company.legalName}">a</td><td class="gap"></td><td th:text="${employee.fullName}">b</td></tr></table></body></html>$tpl$, now());

alter table document_template force row level security;
