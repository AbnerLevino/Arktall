import { ArrowRight, CircleCheck, Loader2, TriangleAlert } from 'lucide-react';
import { Link } from 'react-router';
import { useDepartmentManagers, useDepartments, useMembers } from '@/api/queries';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { companyName, useCompanyWorkspace, displayName } from '@/shell/workspace';
import { useAdmissionHome } from '@/features/admission/api';
import { admissionHomeCards } from '@/features/admission/HomeCards';
import { computeAttention, type AttentionCard } from './attention';

function greeting(date = new Date()) {
  const h = date.getHours();
  return h < 12 ? 'Bom dia' : h < 18 ? 'Boa tarde' : 'Boa noite';
}

export function HomePage() {
  const { me, company, role } = useCompanyWorkspace();
  const canSeePeople = role === 'HR' || role === 'ADMIN';
  const departments = useDepartments(company.companyId);
  const managers = useDepartmentManagers(company.companyId);
  const members = useMembers(company.companyId, canSeePeople);
  const admissionHome = useAdmissionHome(company.companyId, role === 'HR' || role === 'ADMIN' || role === 'MANAGER');
  const admissionCards = admissionHomeCards(admissionHome.data, company.companyId, canSeePeople);

  const loading = departments.isPending || managers.isPending || (canSeePeople && members.isPending);
  const failed = departments.isError || managers.isError || members.isError;
  const cards =
    loading || failed
      ? []
      : computeAttention({
          role: role!,
          departments: departments.data!,
          managers: managers.data!,
          members: members.data ?? [],
        });

  return (
    <div>
      <h1 className="text-2xl font-semibold tracking-tight">
        {greeting()}, {displayName(me.person).split(' ')[0]}
      </h1>
      <p className="mt-1 text-sm text-muted">Isto é o que precisa da sua atenção em {companyName(company)}.</p>

      <section className="mt-8" aria-label="O que precisa da sua atenção">
        {loading && (
          <p className="flex items-center gap-2 text-sm text-muted">
            <Loader2 className="size-4 animate-spin" /> Verificando a empresa…
          </p>
        )}
        {failed && <p className="text-sm text-muted">Não foi possível verificar a empresa agora. Tente de novo em instantes.</p>}
        {!loading && !failed && cards.length === 0 && admissionCards.length === 0 && <AllClear />}
        {(cards.length > 0 || admissionCards.length > 0) && (
          <div className="grid gap-4 md:grid-cols-2">
            {admissionCards}
            {cards.map((card) => (
              <AttentionCardView key={card.id} card={card} companyId={company.companyId} />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}

const MAX_ENTRIES = 4;

function AttentionCardView({ card, companyId }: { card: AttentionCard; companyId: string }) {
  const hidden = card.entries.length - MAX_ENTRIES;
  return (
    <Card className="flex flex-col p-5">
      <div className="flex items-start gap-3">
        <span className="flex size-8 shrink-0 items-center justify-center rounded-icon bg-warning-soft text-warning">
          <TriangleAlert className="size-4" />
        </span>
        <div>
          <h2 className="font-semibold">{card.title}</h2>
          <p className="mt-0.5 text-sm text-muted">{card.description}</p>
        </div>
      </div>

      {card.entries.length > 0 && (
        <ul className="mt-4 divide-y divide-border rounded-field border border-border">
          {card.entries.slice(0, MAX_ENTRIES).map((e) => (
            <li key={e.id} className="flex items-baseline justify-between gap-3 px-3 py-2 text-sm">
              <span className="truncate font-medium">{e.label}</span>
              {e.detail && <span className="truncate text-xs text-muted">{e.detail}</span>}
            </li>
          ))}
          {hidden > 0 && <li className="px-3 py-2 text-xs text-muted">e mais {hidden}</li>}
        </ul>
      )}

      <div className="mt-4 flex flex-1 items-end">
        {'to' in card.action ? (
          <Link
            to={`/c/${companyId}/${card.action.to}`}
            className="inline-flex items-center gap-1.5 text-sm font-medium text-brand-light hover:underline"
          >
            {card.action.label} <ArrowRight className="size-4" />
          </Link>
        ) : (
          <Button size="sm" variant="outline" disabled>
            {card.action.label} <Badge>em breve</Badge>
          </Button>
        )}
      </div>
    </Card>
  );
}

function AllClear() {
  return (
    <Card className="flex items-center gap-4 p-6">
      <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-ok-soft text-ok">
        <CircleCheck className="size-5" />
      </span>
      <div>
        <h2 className="font-semibold">Tudo em dia</h2>
        <p className="text-sm text-muted">
          Nada precisa da sua atenção agora. Quando algo depender de você, aparece aqui primeiro.
        </p>
      </div>
    </Card>
  );
}
