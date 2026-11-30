import { ArrowRight, ClipboardCheck, UserPlus } from 'lucide-react';
import { Link } from 'react-router';
import { Card } from '@/components/ui/card';
import { whenLabel } from './labels';
import type { AdmissionHome } from './types';

/**
 * Cards de admissão do Início (§5.3), no mesmo desenho dos cards de atenção: RH vê o que espera revisão e quem
 * começa logo com pendências; o gestor vê quem chega ao time.
 */
export function admissionHomeCards(home: AdmissionHome | undefined, companyId: string, isHr: boolean) {
  if (!home) return [];
  const cards = [];
  const base = `/c/${companyId}/rh/admissoes`;
  if (isHr && (home.awaitingReview > 0 || home.startingSoon.length > 0)) {
    cards.push(
      <Card key="adm-review" className="flex flex-col p-5" data-testid="home-admissions">
        <div className="flex items-start gap-3">
          <span className="flex size-8 shrink-0 items-center justify-center rounded-icon bg-brand-soft text-brand-light">
            <ClipboardCheck className="size-4" />
          </span>
          <div>
            <h2 className="font-semibold">
              {home.awaitingReview > 0
                ? `${home.awaitingReview} ${home.awaitingReview === 1 ? 'admissão aguardando' : 'admissões aguardando'} sua revisão`
                : 'Admissões começando em breve'}
            </h2>
            <p className="mt-0.5 text-sm text-muted">Documentos enviados esperam você aprovar ou devolver.</p>
          </div>
        </div>
        {home.startingSoon.length > 0 && (
          <ul className="mt-4 divide-y divide-border rounded-field border border-border">
            {home.startingSoon.slice(0, 4).map((s) => (
              <li key={s.admissionId}>
                <Link to={`${base}/${s.admissionId}`} className="flex items-baseline justify-between gap-3 px-3 py-2 text-sm hover:bg-elevated/60">
                  <span className="font-medium">
                    {s.name.split(' ')[0]} começa {whenLabel(s.startDate)}
                  </span>
                  <span className="shrink-0 text-xs text-warning">
                    {s.pendingItems} {s.pendingItems === 1 ? 'pendência' : 'pendências'}
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        )}
        <div className="mt-4 flex flex-1 items-end">
          <Link to={base} className="inline-flex items-center gap-1.5 text-sm font-medium text-brand-light hover:underline">
            Ver admissões <ArrowRight className="size-4" />
          </Link>
        </div>
      </Card>,
    );
  }
  if (!isHr && home.arrivingInMyTeam.length > 0) {
    cards.push(
      <Card key="adm-team" className="flex flex-col p-5" data-testid="home-arriving">
        <div className="flex items-start gap-3">
          <span className="flex size-8 shrink-0 items-center justify-center rounded-icon bg-ok-soft text-ok">
            <UserPlus className="size-4" />
          </span>
          <div>
            <h2 className="font-semibold">Chegando no seu time</h2>
            <p className="mt-0.5 text-sm text-muted">Prepare a recepção e o que a pessoa vai fazer na primeira semana.</p>
          </div>
        </div>
        <ul className="mt-4 divide-y divide-border rounded-field border border-border">
          {home.arrivingInMyTeam.map((a) => (
            <li key={a.admissionId} className="flex items-baseline justify-between gap-3 px-3 py-2 text-sm">
              <span className="truncate">
                <b className="font-medium">{a.name.split(' ')[0]}</b> começa {whenLabel(a.startDate)}
              </span>
              {a.jobTitle && <span className="truncate text-xs text-muted">{a.jobTitle}</span>}
            </li>
          ))}
        </ul>
      </Card>,
    );
  }
  return cards;
}
