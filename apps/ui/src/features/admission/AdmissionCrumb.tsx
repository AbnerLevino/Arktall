import { useParams } from 'react-router';
import { useCompanyWorkspace } from '@/shell/workspace';
import { useAdmission } from './api';

/** Nome da pessoa na trilha contextual do detalhe da admissão. Usa a mesma consulta da tela (sem pedir de novo). */
export function AdmissionCrumb() {
  const { company } = useCompanyWorkspace();
  const { admissionId = '' } = useParams();
  const { data } = useAdmission(company.companyId, admissionId);
  return <>{data?.inviteeName ?? '…'}</>;
}
