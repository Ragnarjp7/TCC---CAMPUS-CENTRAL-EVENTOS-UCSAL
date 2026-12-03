/** Atraso artificial do modo mock, para as telas mostrarem o carregamento como fariam com a API. */
export const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));
