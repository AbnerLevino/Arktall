/**
 * Modo simulado: ligado por padrão enquanto o backend das telas não existe.
 * Para apontar para o backend real: `VITE_USE_MOCKS=false` e `VITE_API_URL=http://localhost:8080`.
 */
export const MOCKS_ENABLED = import.meta.env.VITE_USE_MOCKS !== 'false';
