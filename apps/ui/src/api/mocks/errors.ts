// Erro de regra do servidor simulado: vira resposta HTTP com status e mensagem, como o ApiException do backend.
// Em arquivo próprio para os stores simulados (admissão, combos) usarem sem importar um ao outro.

export class MockError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}
