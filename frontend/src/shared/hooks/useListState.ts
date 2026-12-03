import { useCallback } from "react";
import type { UseQueryResult } from "@tanstack/react-query";
import { getErrorMessage } from "@/shared/api/errors";
import { resolveViewState } from "@/shared/state/viewState";

/** Formato comum das listas: itens + estado da tela (carregando, erro, vazio, pronto) + tentar de novo. */
export function useListState<T>(query: UseQueryResult<T[]>) {
  const items = query.data ?? [];
  const { refetch } = query;
  const retry = useCallback(() => {
    void refetch();
  }, [refetch]);

  return {
    items,
    viewState: resolveViewState(query, items.length === 0),
    errorMessage: query.isError ? getErrorMessage(query.error) : undefined,
    retry,
    isRefetching: query.isRefetching,
  };
}
