import { beforeEach, describe, expect, it } from 'vitest';
import type { AdmissionDetail } from '@/features/admission/types';
import * as store from './admissionStore';

// A store simulada precisa seguir as mesmas regras do backend: é nela que o E2E (A13) roda a história inteira.

const ARKTALL = 'company-arktall';
const hr = () => store.viewerIn(ARKTALL, 'p-marina');
const manager = () => store.viewerIn(ARKTALL, 'p-pedro');
const member = () => store.viewerIn(ARKTALL, 'p-julia');
const bea = { personId: 'p-beatriz', name: 'Beatriz Souza', email: 'beatriz.souza@gmail.com' };
const admittee = () => store.viewerIn(ARKTALL, 'p-beatriz');
const pdf = btoa('%PDF-1.4\n');

const itemId = (d: AdmissionDetail, code: string) => d.sections.flatMap((s) => s.items).find((i) => i.code === code)!.id;

function start() {
  return store.startAdmission(
    ARKTALL,
    hr(),
    {
      inviteeName: 'Beatriz Souza',
      inviteeEmail: bea.email,
      role: 'MEMBER',
      employmentType: 'CLT',
      jobTitle: 'Dev',
      salaryAmount: 8000,
      weeklyHours: 40,
      contractValue: null,
      startDate: '2026-12-14',
      endDate: null,
      departmentId: 'd-plat',
      managerMembershipId: 'm-pedro',
      firstDayNotes: null,
    },
    'http://localhost',
  );
}

function fillAll(d: AdmissionDetail) {
  const v = admittee();
  store.saveForm(ARKTALL, v, itemId(d, 'PERSONAL_DATA'), {
    fullName: 'Beatriz Souza', birthDate: '1998-04-12', cpf: '529.982.247-25', postalCode: '01310100', street: 'Av. Paulista',
    number: '1000', district: 'Bela Vista', city: 'São Paulo', state: 'sp', phone: '11999990000',
  });
  store.saveForm(ARKTALL, v, itemId(d, 'ESOCIAL_DIVERSITY'), { raceColor: 'BROWN', hasDisability: false });
  store.saveForm(ARKTALL, v, itemId(d, 'BENEFITS'), { transportVoucherOptIn: true });
  store.saveForm(ARKTALL, v, itemId(d, 'DEPENDENTS'), { noDependents: true, dependents: [] });
  store.saveForm(ARKTALL, v, itemId(d, 'BANK_ACCOUNT'), { bankCode: '260', branch: '0001', accountNumber: '123', accountType: 'CHECKING' });
  for (const code of ['ID_DOCUMENT', 'PROOF_OF_ADDRESS', 'CIVIL_CERTIFICATE', 'ASO']) {
    store.uploadFile(ARKTALL, v, itemId(d, code), `${code}.pdf`, 'application/pdf', pdf);
  }
  return store.acknowledge(ARKTALL, v, itemId(d, 'PRIVACY_NOTICE'));
}

describe('store simulada da admissão', () => {
  beforeEach(() => store.resetMockAdmissions());

  it('história completa: iniciar, aceitar, preencher, devolver, reenviar, gerar, exportar, concluir', () => {
    const started = start();
    expect(started.inviteLink).toMatch(/\/convite\/[0-9a-f]+$/);
    const token = started.inviteLink.split('/').pop()!;
    expect(store.previewInvite(token).maskedEmail).toBe('b***@gmail.com');
    expect(() => store.acceptInvite(token, { ...bea, email: 'outra@x.com' })).toThrow(/outro e-mail/);
    store.acceptInvite(token, bea);

    let d = store.myAdmission(ARKTALL, admittee());
    expect(() => store.submit(ARKTALL, admittee())).toThrow(/Ainda falta/);
    expect(() => store.uploadFile(ARKTALL, admittee(), itemId(d, 'ID_DOCUMENT'), 'rg.heic', 'image/heic', pdf)).toThrow(/HEIC/);
    fillAll(d);
    d = store.submit(ARKTALL, admittee());
    expect(d.status).toBe('IN_REVIEW');
    expect(() => store.saveForm(ARKTALL, admittee(), itemId(d, 'BENEFITS'), { transportVoucherOptIn: false })).toThrow(/revisando/);

    const id = started.admission.id;
    d = store.reviewItem(ARKTALL, hr(), id, itemId(d, 'ASO'), 'return', 'Ilegível');
    expect(d.status).toBe('RETURNED');
    store.uploadFile(ARKTALL, admittee(), itemId(d, 'ASO'), 'aso.pdf', 'application/pdf', pdf);
    expect(store.submit(ARKTALL, admittee()).status).toBe('IN_REVIEW');

    // Fatia 5: ASO só com apto; documento gerado só depois do aceite da pessoa.
    expect(() => store.reviewItem(ARKTALL, hr(), id, itemId(d, 'ASO'), 'approve')).toThrow(/apto/);
    d = store.generateDocuments(ARKTALL, hr(), id, {});
    const contract = d.sections.flatMap((s) => s.items).find((x) => x.awaitingSignature)!;
    expect(() => store.sign(ARKTALL, admittee(), contract.id)).toThrow(/NR-7/);
    d = store.examResult(ARKTALL, hr(), id, { result: 'FIT' });
    expect(() => store.reviewItem(ARKTALL, hr(), id, contract.id, 'approve')).toThrow(/aceitou/);
    for (const i of d.sections.flatMap((s) => s.items).filter((x) => x.awaitingSignature)) store.sign(ARKTALL, admittee(), i.id);
    d = store.getAdmission(ARKTALL, hr(), id);
    for (const i of d.sections.flatMap((s) => s.items).filter((x) => x.status === 'SUBMITTED')) {
      d = store.reviewItem(ARKTALL, hr(), id, i.id, 'approve');
    }
    expect(d.progress.pending).toBe(0);
    const zip = store.exportPackage(ARKTALL, hr(), id, false);
    expect(zip.fileName).toBe('admissao-beatriz-souza.zip');
    expect(zip.data[0]).toBe(0x50); // "PK"
    expect(() => store.conclude(ARKTALL, hr(), id)).toThrow(/recibo/);
    d = store.registrationReceipt(ARKTALL, hr(), id, 'recibo.pdf', 'application/pdf', pdf);
    expect(d.registration).toMatchObject({ event: 'S-2200', status: 'DONE' });
    expect(d.journey.next?.kind).toBe('CONCLUDE');
    d = store.conclude(ARKTALL, hr(), id);
    expect(d.status).toBe('CONCLUDED');
    expect(admittee()!.membership.type).toBe('EMPLOYEE');
  });

  it('gestor vê só o próprio departamento e sem salário; colaborador comum não vê', () => {
    const started = start();
    const asManager = store.getAdmission(ARKTALL, manager(), started.admission.id);
    expect(asManager.salaryAmount).toBeNull();
    expect(asManager.inviteeEmail).toBeNull();
    expect(asManager.timeline).toEqual([]);
    expect(() => store.listAdmissions(ARKTALL, member())).toThrow(/autorização/);
    expect(store.home(ARKTALL, manager()).arrivingInMyTeam.map((a) => a.name)).toContain('Beatriz Souza');
  });

  it('não conclui com obrigatório pendente e não repete admissão para o mesmo e-mail', () => {
    const started = start();
    expect(() => start()).toThrow(/em andamento/);
    expect(() => store.conclude(ARKTALL, hr(), started.admission.id)).toThrow(/etapa/);
    const carla = store.listAdmissions(ARKTALL, hr()).find((a) => a.inviteeName === 'Carla Mendes')!;
    expect(() => store.conclude(ARKTALL, hr(), carla.id)).toThrow(/obrigatórios/);
  });
});
