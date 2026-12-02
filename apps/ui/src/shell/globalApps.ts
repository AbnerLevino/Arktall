import { appPath, companyApps, platformApps, type AppDef } from './apps';
import { lastCompany, useWorkspace } from './workspace';

/**
 * Apps da navegação global (barra de apps ou cabeçalho), já separados em núcleo, módulos e plataforma.
 * Fora de uma empresa (ex.: no Painel), os apps de empresa abrem na última empresa usada.
 */
export function useGlobalApps() {
  const { me, company, role } = useWorkspace();
  const target = company ?? lastCompany(me);
  const targetRole = company ? role : (target?.role ?? null);
  const inCompany = target ? companyApps(targetRole) : [];
  return {
    core: inCompany.filter((a) => a.kind === 'core'),
    modules: inCompany.filter((a) => a.kind === 'module'),
    platform: platformApps(me),
    pathOf: (app: AppDef) => appPath(app, target?.companyId ?? null),
  };
}
