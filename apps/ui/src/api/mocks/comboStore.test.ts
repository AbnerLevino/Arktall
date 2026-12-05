import { beforeEach, describe, expect, it } from 'vitest';
import * as store from './admissionStore';
import * as combos from './comboStore';

// Mesmas regras do ContractComboIntegrationTest.java (fatia 2, DEC-RH-100).

const ARKTALL = 'company-arktall';
const hr = () => store.viewerIn(ARKTALL, 'p-marina');

const startIntern = () =>
  store.startAdmission(
    ARKTALL,
    hr(),
    {
      inviteeName: 'Igor Lima',
      inviteeEmail: 'igor@example.com',
      role: 'MEMBER',
      employmentType: 'INTERN',
      jobTitle: 'Estagiário',
      salaryAmount: 1500,
      weeklyHours: 30,
      contractValue: null,
      startDate: '2026-12-14',
      endDate: '2027-12-13',
      departmentId: null,
      managerMembershipId: null,
      firstDayNotes: null,
    },
    'http://localhost',
  );

describe('combos de contrato (mock)', () => {
  beforeEach(() => {
    combos.resetCombos();
    store.resetMockAdmissions();
  });

  it('combosComeFromTheRulesWithLawLockedSteps', () => {
    const list = combos.listCombos(ARKTALL);
    expect(list).toHaveLength(7);
    expect(list.find((c) => c.employmentType === 'CONTRACTOR')!.steps.map((s) => s.code)).toEqual(['PROPOSAL', 'COLLECTION', 'SIGNATURES', 'FIRST_DAY']);
    expect(list.find((c) => c.employmentType === 'INTERN')!.requirements.map((r) => r.code)).not.toContain('ASO');
    expect(list.find((c) => c.employmentType === 'CLT_TRIAL')!.trialFirstDays).toBe(45);
  });

  it('companyTurnsOnTheInternExamButCannotTurnOffWhatTheLawRequires', () => {
    expect(() => combos.updateCombo(ARKTALL, 'CLT', { enabled: true, medicalExam: false })).toThrow(/não decide/);
    expect(() => combos.updateCombo(ARKTALL, 'CLT_TRIAL', { enabled: true, trialFirstDays: 60, trialSecondDays: 40 })).toThrow(/90 dias/);
    combos.updateCombo(ARKTALL, 'INTERN', { enabled: true, medicalExam: true });
    const started = startIntern();
    expect(started.admission.sections.flatMap((s) => s.items).map((i) => i.code)).toContain('ASO');
    expect(started.admission.journey.steps.map((s) => s.code)).toContain('MEDICAL_EXAM');
  });

  it('disabledComboBlocksNewAdmissions', () => {
    combos.updateCombo(ARKTALL, 'INTERN', { enabled: false });
    expect(() => startIntern()).toThrow(/não está ligado/);
  });

  it('positionsAreAListWithoutDuplicates', () => {
    const created = combos.createPosition(ARKTALL, { name: 'SRE', family: 'Infraestrutura' });
    expect(combos.listPositions(ARKTALL).map((p) => p.id)).toContain(created.id);
    expect(() => combos.createPosition(ARKTALL, { name: 'sre' })).toThrow(/Já existe/);
  });
});
