import type { ReactNode } from "react";
import { KeyboardAvoidingView, Platform, RefreshControl, ScrollView } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { getErrorMessage } from "@/shared/api/errors";
import { StateView } from "@/shared/components/StateView";

interface QueryLike<T> {
  data: T | undefined;
  isError: boolean;
  error: unknown;
  isRefetching: boolean;
  refetch: () => unknown;
}

interface ReviewLayoutProps<T> {
  /** Prefixo dos testIDs: `${id}-screen`, `${id}-state-view`, `${id}-scroll`. */
  id: string;
  query: QueryLike<T>;
  children: (data: T) => ReactNode;
}

/** Casca das telas de análise: carregamento/erro, teclado (o painel de decisão tem campo de texto) e "puxar para atualizar". */
export function ReviewLayout<T>({ id, query, children }: ReviewLayoutProps<T>) {
  return (
    <SafeAreaView testID={`${id}-screen`} edges={["bottom"]} className="flex-1 bg-slate-50">
      {query.data === undefined ? (
        <StateView
          testID={`${id}-state-view`}
          state={query.isError ? "error" : "loading"}
          errorMessage={getErrorMessage(query.error)}
          emptyMessage=""
          onRetry={() => void query.refetch()}
        />
      ) : (
        <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} keyboardVerticalOffset={90} className="flex-1">
          <ScrollView
            testID={`${id}-scroll`}
            contentContainerClassName="gap-4 p-4 pb-10"
            keyboardShouldPersistTaps="handled"
            refreshControl={<RefreshControl refreshing={query.isRefetching} onRefresh={() => void query.refetch()} />}
          >
            {children(query.data)}
          </ScrollView>
        </KeyboardAvoidingView>
      )}
    </SafeAreaView>
  );
}
