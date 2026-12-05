// Catálogo de exigências simulado: cópia do seed da V18 (admission_requirement). Mudou lá, muda aqui.

import type { EmploymentType } from '@/api/types';
import type { FormCode, RequirementKind, RequirementSection } from '@/features/admission/types';

export interface MockRequirement {
  code: string;
  section: RequirementSection;
  label: string;
  helpText: string;
  kind: RequirementKind;
  formCode: FormCode | null;
  templateCode: string | null;
  required: boolean;
  sortOrder: number;
  types: EmploymentType[];
}

const EMP: EmploymentType[] = ['CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE'];
const CLT_ALL: EmploymentType[] = ['CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM'];
const ALL: EmploymentType[] = [...EMP, 'INTERN', 'TEMPORARY', 'CONTRACTOR'];

const r = (
  code: string,
  section: RequirementSection,
  label: string,
  helpText: string,
  kind: RequirementKind,
  required: boolean,
  sortOrder: number,
  types: EmploymentType[],
  extra: { formCode?: FormCode; templateCode?: string } = {},
): MockRequirement => ({
  code,
  section,
  label,
  helpText,
  kind,
  required,
  sortOrder,
  types,
  formCode: extra.formCode ?? null,
  templateCode: extra.templateCode ?? null,
});

export const catalog: MockRequirement[] = [
  r('PERSONAL_DATA', 'PERSONAL', 'Seus dados', 'Nome, nascimento, CPF, endereço e contatos. Vão para o contrato, a ficha de registro e o cadastro que o contador envia ao governo. Usamos só para a sua contratação.', 'FORM_SECTION', true, 10, ALL, { formCode: 'PERSONAL_DATA' }),
  r('ESOCIAL_DIVERSITY', 'PERSONAL', 'Informações para o eSocial', 'Raça/cor e deficiência são exigidas pelo eSocial. São dados sensíveis pela LGPD: ficam guardados à parte, só o RH vê e todo acesso fica registrado. Você pode responder "prefiro não informar" na raça/cor.', 'FORM_SECTION', true, 20, [...EMP, 'INTERN'], { formCode: 'SENSITIVE_DATA' }),
  r('PRIVACY_NOTICE', 'PERSONAL', 'Aviso de privacidade', 'Explica quais dados a empresa guarda sobre você, por quanto tempo e por quê. Pedimos a sua ciência.', 'ACKNOWLEDGEMENT', true, 30, ALL),
  r('ID_DOCUMENT', 'DOCUMENTS', 'RG ou CNH', 'Documento com foto para confirmar a sua identidade no contrato. Pode ser foto pela câmera do celular.', 'FILE', true, 10, ALL),
  r('CPF_DOCUMENT', 'DOCUMENTS', 'CPF', 'Só se o número do CPF não aparecer no RG ou na CNH.', 'FILE', false, 20, ALL),
  r('PROOF_OF_ADDRESS', 'DOCUMENTS', 'Comprovante de residência', 'Conta de consumo recente no seu nome ou declaração. O endereço vai para a ficha de registro.', 'FILE', true, 30, ALL),
  r('CIVIL_CERTIFICATE', 'DOCUMENTS', 'Certidão de nascimento ou casamento', 'Exigida para o registro do emprego.', 'FILE', true, 40, EMP),
  r('ENROLLMENT_PROOF', 'DOCUMENTS', 'Declaração de matrícula', 'O estágio só existe com matrícula ativa (Lei 11.788/2008).', 'FILE', true, 50, ['INTERN']),
  r('CNPJ_CARD', 'DOCUMENTS', 'Cartão CNPJ', 'Comprovante da sua empresa, para o contrato de prestação de serviços.', 'FILE', true, 60, ['CONTRACTOR']),
  r('EMPLOYMENT_CONTRACT', 'CONTRACT', 'Contrato de trabalho', 'Gerado pelo RH com os termos combinados. Você lê e aceita aqui no Arktall, depois do exame apto.', 'GENERATED_DOCUMENT', true, 10, CLT_ALL, { templateCode: 'CLT_CONTRACT' }),
  r('APPRENTICE_CONTRACT', 'CONTRACT', 'Contrato de aprendizagem', 'Gerado pelo RH com os termos combinados (CLT art. 428).', 'GENERATED_DOCUMENT', true, 10, ['APPRENTICE'], { templateCode: 'APPRENTICE_CONTRACT' }),
  r('INTERNSHIP_AGREEMENT', 'CONTRACT', 'Termo de compromisso de estágio', 'Gerado pelo RH; é assinado por você, pela empresa e pela instituição de ensino.', 'GENERATED_DOCUMENT', true, 10, ['INTERN'], { templateCode: 'INTERNSHIP_AGREEMENT' }),
  r('SERVICE_AGREEMENT', 'CONTRACT', 'Contrato de prestação de serviços', 'Gerado pelo RH com o escopo e o valor combinados.', 'GENERATED_DOCUMENT', true, 10, ['CONTRACTOR'], { templateCode: 'SERVICE_AGREEMENT' }),
  r('REGISTRATION_SHEET', 'CONTRACT', 'Ficha de registro', 'Gerada dos seus dados; é o registro do emprego que a lei exige.', 'GENERATED_DOCUMENT', true, 20, EMP, { templateCode: 'REGISTRATION_SHEET' }),
  r('EQUIPMENT_TERM', 'CONTRACT', 'Termo de responsabilidade de equipamento', 'Se você receber notebook ou outro equipamento, o RH gera o termo e você confirma o recebimento aqui.', 'ACKNOWLEDGEMENT', false, 30, ALL, { templateCode: 'EQUIPMENT_TERM' }),
  r('ASO', 'HEALTH', 'Exame admissional (ASO)', 'O atestado de saúde ocupacional é obrigatório antes do início (NR-7). O RH indica a clínica.', 'FILE', true, 10, [...EMP, 'INTERN']),
  r('BENEFITS', 'BENEFITS', 'Vale-transporte', 'Diga se quer receber vale-transporte. Por lei, pode haver desconto de até 6% do salário.', 'FORM_SECTION', true, 10, EMP, { formCode: 'BENEFITS' }),
  r('DEPENDENTS', 'DEPENDENTS', 'Dependentes', 'Para salário-família e imposto de renda. Pedimos o mínimo sobre cada dependente. Se não tiver, é só confirmar.', 'FORM_SECTION', true, 10, EMP, { formCode: 'DEPENDENTS' }),
  r('BANK_ACCOUNT', 'BANK', 'Dados bancários', 'Conta para receber o pagamento. No PJ, a conta da sua empresa.', 'FORM_SECTION', true, 10, [...EMP, 'INTERN', 'CONTRACTOR'], { formCode: 'BANK_ACCOUNT' }),
  r('FIRST_DAY', 'FIRST_DAY', 'Orientações do primeiro dia', 'Onde ir, a que horas e por quem chamar. Confirme quando tiver lido.', 'ACKNOWLEDGEMENT', false, 10, ALL),
];

export const SECTION_ORDER: RequirementSection[] = ['PERSONAL', 'DOCUMENTS', 'CONTRACT', 'HEALTH', 'BENEFITS', 'DEPENDENTS', 'BANK', 'FIRST_DAY'];

export const forType = (t: EmploymentType) =>
  catalog
    .filter((x) => x.types.includes(t))
    .sort((a, b) => SECTION_ORDER.indexOf(a.section) - SECTION_ORDER.indexOf(b.section) || a.sortOrder - b.sortOrder);

export const byCode = (code: string) => catalog.find((x) => x.code === code)!;
