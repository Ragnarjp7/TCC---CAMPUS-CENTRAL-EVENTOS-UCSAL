import { apiRequest } from "@/shared/api/client";
import { isMockApi } from "@/shared/api/config";
import { CERTIFICATES } from "../data/mock";
import type { Certificate, CertificadoDTO } from "../types";

const delay = (ms: number) => new Promise<void>((resolve) => setTimeout(resolve, ms));

/** Origem dos certificados do usuário logado (API real ou mock). */
export interface CertificatesGateway {
  listMine(): Promise<Certificate[]>;
}

/** DTOCertificadoResponse → Certificate. */
export const toCertificate = (dto: CertificadoDTO): Certificate => ({
  id: dto.id,
  nome: dto.nomeEvento,
  eventoId: dto.eventoId,
  dataEvento: dto.dataEvento ?? dto.dataGeracao,
  // o backend ainda não calcula carga horária
  cargaHoraria: null,
});

export class ApiCertificatesGateway implements CertificatesGateway {
  /** GET /certificados/meus */
  async listMine(): Promise<Certificate[]> {
    return (await apiRequest<CertificadoDTO[]>("/certificados/meus")).map(toCertificate);
  }
}

export class MockCertificatesGateway implements CertificatesGateway {
  async listMine(): Promise<Certificate[]> {
    await delay(400);
    return CERTIFICATES.map((c) => ({ ...c }));
  }
}

const gateway: CertificatesGateway = isMockApi ? new MockCertificatesGateway() : new ApiCertificatesGateway();

export const fetchCertificates = (): Promise<Certificate[]> => gateway.listMine();
