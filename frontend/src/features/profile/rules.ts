import type { PickedPhoto, SituacaoAcademica } from "./types";

/** Limites de DTOAlunoPerfilRequest. */
export const NOME_MAX = 150;
export const DESCRICAO_MAX = 500;

/** Limites de FotoPerfilStorageService: JPG/PNG de até 5 MB. */
export const PHOTO_MAX_BYTES = 5 * 1024 * 1024;
const PHOTO_TYPES: Record<string, string> = { "image/jpeg": "jpg", "image/jpg": "jpg", "image/png": "png" };

export const SITUACAO_LABEL: Record<SituacaoAcademica, string> = {
  EM_ANDAMENTO: "Cursando",
  CONCLUIDO: "Concluído",
  TRANCADO: "Trancado",
};

export interface ProfileFormErrors {
  name?: string;
  bio?: string;
}

export function validateProfileForm(form: { name: string; bio: string }): ProfileFormErrors {
  const errors: ProfileFormErrors = {};
  const name = form.name.trim();
  if (!name) errors.name = "Informe seu nome.";
  else if (name.length > NOME_MAX) errors.name = `Use no máximo ${NOME_MAX} caracteres.`;
  if (form.bio.trim().length > DESCRICAO_MAX) errors.bio = `Use no máximo ${DESCRICAO_MAX} caracteres.`;
  return errors;
}

/** Mensagem de erro, ou null se a foto pode ser enviada. O backend repete estas validações. */
export function validatePhoto(photo: PickedPhoto): string | null {
  if (!PHOTO_TYPES[photo.mimeType.toLowerCase()]) return "Formato inválido. Escolha uma imagem JPG ou PNG.";
  if (photo.fileSize != null && photo.fileSize > PHOTO_MAX_BYTES) return "A foto deve ter no máximo 5 MB.";
  return null;
}

/**
 * O backend exige que o nome do arquivo termine em .jpg, .jpeg ou .png;
 * a galeria nem sempre informa um nome, então ele é montado a partir do tipo.
 */
export function photoFileName(mimeType: string, original: string | null | undefined): string {
  if (original && /\.(jpe?g|png)$/i.test(original)) return original;
  return `perfil.${PHOTO_TYPES[mimeType.toLowerCase()] ?? "jpg"}`;
}
