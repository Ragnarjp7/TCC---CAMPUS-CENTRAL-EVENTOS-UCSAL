import { useQuery } from "@tanstack/react-query";
import { useListState } from "@/shared/hooks/useListState";
import { fetchCertificates } from "../services/certificatesService";
import type { Certificate } from "../types";

/** Eventos mais recentes primeiro (datas ISO comparam como texto, sem depender do parser de Date). */
const newestFirst = (items: Certificate[]) => [...items].sort((a, b) => b.dataEvento.localeCompare(a.dataEvento));

export function useCertificates(enabled: boolean) {
  const query = useQuery({
    queryKey: ["certificates"],
    queryFn: fetchCertificates,
    select: newestFirst,
    enabled,
  });

  const { items, ...state } = useListState(query);
  return { certificates: items, ...state };
}
