/** Regras de senha (espelha backend: service/PoliticaSenha.java). O backend repete a validação. */
export const PASSWORD_MIN = 6;
export const PASSWORD_MAX = 72;

export interface PasswordForm {
  current: string;
  next: string;
  confirm: string;
}

export type PasswordErrors = Partial<Record<keyof PasswordForm, string>>;

export function validatePasswordForm({ current, next, confirm }: PasswordForm): PasswordErrors {
  const errors: PasswordErrors = {};
  if (!current) errors.current = "Informe sua senha atual.";

  if (next.length < PASSWORD_MIN) errors.next = `Use pelo menos ${PASSWORD_MIN} caracteres.`;
  else if (next.length > PASSWORD_MAX) errors.next = `Use no máximo ${PASSWORD_MAX} caracteres.`;
  else if (next === current) errors.next = "A nova senha precisa ser diferente da atual.";

  if (confirm !== next) errors.confirm = "As senhas não conferem.";
  return errors;
}
