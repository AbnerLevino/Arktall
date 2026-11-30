import { KeyRound } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { Button } from '@/components/ui/button';
import { useWorkspace, displayName } from '@/shell/workspace';

/** Quem ainda não está em nenhuma empresa (MVP-1 §6). Vagas e candidaturas chegam depois (DEC-RH-47). */
export function PersonalPage() {
  const { me } = useWorkspace();
  return (
    <div>
      <h1 className="text-2xl font-semibold tracking-tight">Olá, {displayName(me.person).split(' ')[0]}</h1>
      <p className="mt-1 mb-8 text-sm text-muted">Sua conta é sua: vale para qualquer empresa que usa o Arktall.</p>
      <EmptyState
        icon={KeyRound}
        title="Você ainda não faz parte de uma empresa"
        action={
          <Button disabled title="Chega com a ativação e o convite (MVP-1, passos 2 e 3)">
            Tenho um código
          </Button>
        }
      >
        Se a sua empresa usa o Arktall, peça o código de convite para quem cuida do RH e digite-o aqui.
      </EmptyState>
    </div>
  );
}
