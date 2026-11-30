import { FileText, UserMinus, UserPlus, type LucideIcon } from 'lucide-react';
import { PageHeader } from '@/components/PageHeader';
import { Badge } from '@/components/ui/badge';
import { Card } from '@/components/ui/card';

// O RH usa as pessoas e departamentos do núcleo (Organização); aqui ficam os processos que são dele (DEC-RH-51).
const upcoming: { icon: LucideIcon; title: string; text: string }[] = [
  {
    icon: UserPlus,
    title: 'Admissão',
    text: 'Do aceite ao primeiro dia: contrato, documentos e o que cada área precisa preparar.',
  },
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
  return (
    <div>
      <PageHeader
        title="RH"
        description="Os processos de pessoas da empresa. Quem são as pessoas e onde estão fica em Organização, compartilhado com todos os apps."
      />
      <div className="grid gap-4 md:grid-cols-3">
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
