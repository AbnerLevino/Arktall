import { ArrowRight, FileText, UserMinus, UserPlus, type LucideIcon } from 'lucide-react';
import { Link } from 'react-router';
import { PageHeader } from '@/components/PageHeader';
import { Badge } from '@/components/ui/badge';
import { Card } from '@/components/ui/card';
import { useAdmissionHome } from '@/features/admission/api';
import { useCompanyWorkspace } from '@/shell/workspace';

// O RH usa as pessoas e departamentos do núcleo (Organização); aqui ficam os processos que são dele (DEC-RH-51).
// Mínimo verdadeiro até a rodada do esqueleto das telas: a Admissão existe e leva à lista com os números reais; o que
// ainda não existe continua marcado "em breve".
const upcoming: { icon: LucideIcon; title: string; text: string }[] = [
  {
    icon: FileText,
    title: 'Contratos',
    text: 'CLT, PJ, estágio, temporário e aprendiz, com vigência e data de fim (DEC-RH-53).',
  },
  {
    icon: UserMinus,
    title: 'Desligamento',
    text: 'Plano ordenado e comprovante, com o motivo certo para cada tipo de contrato.',
  },
];

export function HrOverviewPage() {
  const { company, role } = useCompanyWorkspace();
  const canAdmit = role === 'HR' || role === 'ADMIN';
  const home = useAdmissionHome(company.companyId, canAdmit);
  const h = home.data;
  const summary = !canAdmit
    ? 'Do convite ao primeiro dia: ficha, documentos, revisão e contrato.'
    : !h
      ? 'Carregando…'
      : h.awaitingReview + h.awaitingAdmittee === 0
        ? 'Nenhuma admissão em andamento.'
        : [
            h.awaitingReview > 0 && `${h.awaitingReview} esperando sua revisão`,
            h.awaitingAdmittee > 0 && `${h.awaitingAdmittee} com a pessoa admitida`,
          ]
            .filter(Boolean)
            .join(' · ');

  return (
    <div>
      <PageHeader
        title="RH"
        description="Os processos de pessoas da empresa. Quem são as pessoas e onde estão fica em Organização, compartilhado com todos os apps."
      />
      <div className="grid gap-4 md:grid-cols-3">
        {canAdmit && (
          <Link to={`/c/${company.companyId}/rh/admissoes`} className="group">
            <Card className="h-full p-5 transition-colors group-hover:border-border-active">
              <span className="flex size-9 items-center justify-center rounded-icon bg-brand-soft text-brand-light">
                <UserPlus className="size-5" />
              </span>
              <h2 className="mt-4 font-semibold">Admissões</h2>
              <p className="mt-1 text-sm text-muted" data-testid="hr-admissions-summary">
                {summary}
              </p>
              <p className="mt-3 inline-flex items-center gap-1.5 text-sm font-medium text-brand-light">
                Abrir <ArrowRight className="size-4 transition-transform group-hover:translate-x-0.5" />
              </p>
            </Card>
          </Link>
        )}
        {upcoming.map(({ icon: Icon, title, text }) => (
          <Card key={title} className="p-5">
            <div className="flex items-center justify-between">
              <span className="flex size-9 items-center justify-center rounded-icon bg-brand-soft text-brand-light">
                <Icon className="size-5" />
              </span>
              <Badge>em breve</Badge>
            </div>
            <h2 className="mt-4 font-semibold">{title}</h2>
            <p className="mt-1 text-sm text-muted">{text}</p>
          </Card>
        ))}
      </div>
    </div>
  );
}
