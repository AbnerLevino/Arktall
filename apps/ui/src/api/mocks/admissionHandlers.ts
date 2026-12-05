// Rotas simuladas da admissão: mesmas URLs e formatos do backend (AdmissionController, MyAdmissionController,
// InviteController, FileController, AdmissionHomeController). As regras vivem em admissionStore.ts.

import { delay, http, HttpResponse } from 'msw';
import { currentPersona, currentPersonaId, personaForEmail, switchPersona } from './persona';
import * as store from './admissionStore';
import * as combos from './comboStore';

const viewer = (companyId: string) => store.viewerIn(companyId, currentPersonaId());

function run<T>(work: () => T) {
  try {
    return HttpResponse.json(work() as object);
  } catch (e) {
    if (e instanceof store.MockError) return HttpResponse.json({ status: e.status, message: e.message }, { status: e.status });
    throw e;
  }
}

async function fileOf(request: Request) {
  const form = await request.formData();
  const file = form.get('file') as File;
  const bytes = new Uint8Array(await file.arrayBuffer());
  let bin = '';
  bytes.forEach((b) => (bin += String.fromCharCode(b)));
  return { name: file.name, type: file.type || 'application/octet-stream', base64: btoa(bin) };
}

function binary(name: string, type: string, data: Uint8Array) {
  return new HttpResponse(data, {
    headers: { 'Content-Type': type, 'Content-Disposition': `attachment; filename*=UTF-8''${encodeURIComponent(name)}` },
  });
}

const C = '/api/companies/:companyId';
const A = `${C}/admissions/:admissionId`;
const M = `${C}/my-admission`;
const cid = (p: Record<string, unknown>) => String(p.companyId);
const aid = (p: Record<string, unknown>) => String(p.admissionId);
const iid = (p: Record<string, unknown>) => String(p.itemId);

/** Só RH e administrador mexem nos combos (como o @RequireRole do ContractComboController). */
function hrOnly(companyId: string) {
  const v = viewer(companyId);
  if (!v || v.membership.type !== 'EMPLOYEE' || (v.membership.role !== 'HR' && v.membership.role !== 'ADMIN')) {
    throw new store.MockError(403, 'Sem permissão nesta empresa.');
  }
}

function anyMember(companyId: string) {
  if (!viewer(companyId)) throw new store.MockError(403, 'Sem permissão nesta empresa.');
}

export const admissionHandlers = [
  // Combos de contrato e cargos (DEC-RH-100)
  http.get(`${C}/contract-combos`, async ({ params }) => {
    await delay(100);
    return run(() => (hrOnly(cid(params)), combos.listCombos(cid(params))));
  }),
  http.put(`${C}/contract-combos/:type`, async ({ params, request }) => {
    const body = await request.json();
    return run(() => (hrOnly(cid(params)), combos.updateCombo(cid(params), params.type as never, body as never)));
  }),
  http.get(`${C}/job-positions`, async ({ params }) => run(() => (anyMember(cid(params)), combos.listPositions(cid(params))))),
  http.post(`${C}/job-positions`, async ({ params, request }) => {
    const body = await request.json();
    return run(() => (hrOnly(cid(params)), combos.createPosition(cid(params), body as never)));
  }),

  http.get(`${C}/admissions`, async ({ params, request }) => {
    await delay(120);
    return run(() => store.listAdmissions(cid(params), viewer(cid(params)), new URL(request.url).searchParams.get('status')));
  }),
  http.post(`${C}/admissions/groups`, async ({ params, request }) => {
    await delay(250);
    const body = await request.json();
    return run(() => store.startGroup(cid(params), viewer(cid(params)), body as never, location.origin));
  }),
  http.get(`${C}/admissions/groups/:groupId`, async ({ params }) =>
    run(() => store.getGroup(cid(params), viewer(cid(params)), params.groupId as string)),
  ),
  http.post(`${C}/admissions`, async ({ params, request }) => {
    await delay(200);
    const body = await request.json();
    return run(() => store.startAdmission(cid(params), viewer(cid(params)), body as never, location.origin));
  }),
  http.get(A, async ({ params }) => {
    await delay(100);
    return run(() => store.getAdmission(cid(params), viewer(cid(params)), aid(params)));
  }),
  http.get(`${A}/record`, async ({ params }) => run(() => store.recordForHr(cid(params), viewer(cid(params)), aid(params), false))),
  http.get(`${A}/record/sensitive`, async ({ params }) => run(() => store.recordForHr(cid(params), viewer(cid(params)), aid(params), true))),
  http.post(`${A}/invite`, async ({ params }) => run(() => store.reissueInvite(cid(params), viewer(cid(params)), aid(params), location.origin))),
  http.post(`${A}/items/:itemId/approve`, async ({ params }) =>
    run(() => store.reviewItem(cid(params), viewer(cid(params)), aid(params), iid(params), 'approve')),
  ),
  http.post(`${A}/items/:itemId/return`, async ({ params, request }) => {
    const { text } = (await request.json()) as { text: string };
    return run(() => store.reviewItem(cid(params), viewer(cid(params)), aid(params), iid(params), 'return', text));
  }),
  http.post(`${A}/items/:itemId/waive`, async ({ params, request }) => {
    const { text } = (await request.json()) as { text: string };
    return run(() => store.reviewItem(cid(params), viewer(cid(params)), aid(params), iid(params), 'waive', text));
  }),
  http.put(`${A}/items/:itemId/return-mark`, async ({ params, request }) => {
    const body = (await request.json()) as { text?: string };
    return run(() => store.markReturn(cid(params), viewer(cid(params)), aid(params), params.itemId as string, body.text));
  }),
  http.delete(`${A}/items/:itemId/return-mark`, async ({ params }) =>
    run(() => store.unmarkReturn(cid(params), viewer(cid(params)), aid(params), params.itemId as string)),
  ),
  http.post(`${A}/return-batch`, async ({ params }) => {
    await delay(150);
    return run(() => store.sendReturnBatch(cid(params), viewer(cid(params)), aid(params)));
  }),
  http.put(`${A}/medical-exam`, async ({ params, request }) => {
    const body = await request.json();
    return run(() => store.scheduleExam(cid(params), viewer(cid(params)), aid(params), body as never));
  }),
  http.post(`${A}/medical-exam/result`, async ({ params, request }) => {
    const body = await request.json();
    return run(() => store.examResult(cid(params), viewer(cid(params)), aid(params), body as never));
  }),
  http.get(`${A}/return-message`, async ({ params }) => run(() => store.returnMessage(cid(params), viewer(cid(params)), aid(params), location.origin))),
  http.post(`${A}/registration-receipt`, async ({ params, request }) => {
    const f = await fileOf(request);
    return run(() => store.registrationReceipt(cid(params), viewer(cid(params)), aid(params), f.name, f.type, f.base64));
  }),
  http.post(`${A}/items/:itemId/files`, async ({ params, request }) => {
    const f = await fileOf(request);
    return run(() => store.uploadSigned(cid(params), viewer(cid(params)), aid(params), iid(params), f.name, f.type, f.base64));
  }),
  http.post(`${A}/documents/generate`, async ({ params, request }) => {
    await delay(300);
    const body = ((await request.json().catch(() => ({}))) ?? {}) as { itemIds?: string[]; equipmentDescription?: string };
    return run(() => store.generateDocuments(cid(params), viewer(cid(params)), aid(params), body));
  }),
  http.post(`${A}/export`, async ({ params, request }) => {
    await delay(300);
    try {
      const sensitive = new URL(request.url).searchParams.get('includeSensitive') === 'true';
      const zip = store.exportPackage(cid(params), viewer(cid(params)), aid(params), sensitive);
      return binary(zip.fileName, 'application/zip', zip.data);
    } catch (e) {
      if (e instanceof store.MockError) return HttpResponse.json({ message: e.message }, { status: e.status });
      throw e;
    }
  }),
  http.post(`${A}/reopen`, async ({ params, request }) => {
    const body = (await request.json().catch(() => null)) as { text?: string } | null;
    return run(() => store.reopen(cid(params), viewer(cid(params)), aid(params), body?.text));
  }),
  http.post(`${A}/conclude`, async ({ params }) => {
    await delay(250);
    return run(() => store.conclude(cid(params), viewer(cid(params)), aid(params)));
  }),
  http.post(`${A}/cancel`, async ({ params, request }) => {
    const { text } = (await request.json()) as { text: string };
    return run(() => store.cancel(cid(params), viewer(cid(params)), aid(params), text));
  }),
  http.get(`${C}/home/admissions`, async ({ params }) => run(() => store.home(cid(params), viewer(cid(params))))),

  // admitido
  http.get(M, async ({ params }) => {
    await delay(120);
    return run(() => store.myAdmission(cid(params), viewer(cid(params))));
  }),
  http.get(`${M}/record`, async ({ params }) => run(() => store.ownRecord(cid(params), viewer(cid(params))))),
  http.put(`${M}/items/:itemId/form`, async ({ params, request }) => {
    await delay(150);
    const body = (await request.json()) as Record<string, unknown>;
    return run(() => store.saveForm(cid(params), viewer(cid(params)), iid(params), body));
  }),
  http.post(`${M}/items/:itemId/files`, async ({ params, request }) => {
    await delay(250);
    const f = await fileOf(request);
    return run(() => store.uploadFile(cid(params), viewer(cid(params)), iid(params), f.name, f.type, f.base64));
  }),
  http.post(`${M}/items/:itemId/sign`, async ({ params }) => run(() => store.sign(cid(params), viewer(cid(params)), iid(params)))),
  http.post(`${M}/items/:itemId/acknowledge`, async ({ params }) =>
    run(() => store.acknowledge(cid(params), viewer(cid(params)), iid(params))),
  ),
  http.post(`${M}/submit`, async ({ params }) => {
    await delay(200);
    return run(() => store.submit(cid(params), viewer(cid(params))));
  }),

  // convite
  http.post('/api/invites/preview', async ({ request }) => {
    await delay(120);
    const { token } = (await request.json()) as { token: string };
    return run(() => store.previewInvite(token));
  }),
  http.post('/api/invites/accept', async ({ request }) => {
    await delay(200);
    const { token } = (await request.json()) as { token: string };
    const p = currentPersona();
    return run(() => store.acceptInvite(token, { personId: p.personId, name: p.name, email: p.email }));
  }),

  // Só no modo simulado: "entrar" como a pessoa do convite (no real, ela cria a conta com o e-mail do convite).
  http.post('/api/mock/invite-persona', async ({ request }) => {
    const { token } = (await request.json()) as { token: string };
    return run(() => {
      const invitee = store.inviteeOf(token);
      const persona = personaForEmail(invitee.name, invitee.email);
      switchPersona(persona.personId);
      return persona;
    });
  }),

  // download autorizado
  http.get(`${C}/files/:fileId`, async ({ params }) => {
    try {
      const f = store.readFile(cid(params), viewer(cid(params)), String(params.fileId));
      return binary(f.name, f.type, f.data);
    } catch (e) {
      if (e instanceof store.MockError) return HttpResponse.json({ message: e.message }, { status: e.status });
      throw e;
    }
  }),
];
