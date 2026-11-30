// Cliente HTTP único. O app fala com o backend só por HTTP (DEC-RH-27), na web e no desktop.

const BASE_URL = import.meta.env.VITE_API_URL ?? '';

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

async function fail(res: Response): Promise<never> {
  const body = (await res.json().catch(() => null)) as { message?: string } | null;
  throw new ApiError(res.status, body?.message ?? `Erro ${res.status}`);
}

export async function apiGet<T>(path: string): Promise<T> {
  const res = await fetch(`${BASE_URL}${path}`, { headers: { Accept: 'application/json' } });
  if (!res.ok) return fail(res);
  return (await res.json()) as T;
}

/** POST/PUT com corpo JSON (ou sem corpo). */
export async function apiSend<T>(method: 'POST' | 'PUT' | 'DELETE', path: string, body?: unknown): Promise<T> {
  const res = await fetch(`${BASE_URL}${path}`, {
    method,
    headers: { Accept: 'application/json', ...(body === undefined ? {} : { 'Content-Type': 'application/json' }) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!res.ok) return fail(res);
  return (await res.json()) as T;
}

/** Envio de arquivo (multipart, campo "file"). */
export async function apiUpload<T>(path: string, file: Blob, name: string): Promise<T> {
  const form = new FormData();
  form.append('file', file, name);
  const res = await fetch(`${BASE_URL}${path}`, { method: 'POST', body: form, headers: { Accept: 'application/json' } });
  if (!res.ok) return fail(res);
  return (await res.json()) as T;
}

/** Resposta binária (download, ZIP). O nome vem do Content-Disposition quando houver. */
export async function apiBlob(method: 'GET' | 'POST', path: string): Promise<{ blob: Blob; fileName: string | null }> {
  const res = await fetch(`${BASE_URL}${path}`, { method });
  if (!res.ok) return fail(res);
  const disposition = res.headers.get('Content-Disposition') ?? '';
  const match = /filename\*=UTF-8''([^;]+)|filename="?([^";]+)"?/i.exec(disposition);
  const fileName = match ? decodeURIComponent(match[1] ?? match[2]) : null;
  return { blob: await res.blob(), fileName };
}
