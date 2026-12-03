import { useQuery } from "@tanstack/react-query";
import { eventKeys } from "../queryKeys";
import { fetchEventCategories } from "../services/eventsService";

/** Categorias para o filtro da lista de eventos; falha aqui só esconde o filtro. */
export function useEventCategories() {
  const query = useQuery({
    queryKey: eventKeys.categories,
    queryFn: fetchEventCategories,
    staleTime: 10 * 60_000,
  });
  return query.data ?? [];
}
