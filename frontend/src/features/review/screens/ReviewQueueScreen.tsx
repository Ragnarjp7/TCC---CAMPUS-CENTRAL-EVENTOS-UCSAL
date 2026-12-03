import { useState } from "react";
import { RefreshControl, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { CalendarDays, Newspaper } from "lucide-react-native";
import { getErrorMessage } from "@/shared/api/errors";
import { Segmented } from "@/shared/components/Segmented";
import type { SegmentedItem } from "@/shared/components/Segmented";
import { StateView } from "@/shared/components/StateView";
import { Tabs } from "@/shared/components/ui";
import { resolveViewState } from "@/shared/state/viewState";
import type { RootScreenProps, SubmissionKind } from "@/navigation/types";
import { SubmissionCard } from "@/features/events/components/SubmissionCard";
import { useReviewQueue } from "@/features/events/hooks/useSubmissions";
import { PostSubmissionCard } from "@/features/posts/components/PostSubmissionCard";
import { usePostQueue } from "@/features/posts/hooks/usePosts";
import type { PostStatus } from "@/features/posts/types";

const KINDS: SegmentedItem<SubmissionKind>[] = [
  { value: "event", label: "Eventos", icon: CalendarDays },
  { value: "post", label: "Publicações", icon: Newspaper },
];

const TABS = ["Pendentes", "Ajustes", "Aprovados", "Rejeitados"] as const;
type Tab = (typeof TABS)[number];

const TAB_STATUS: Record<Tab, PostStatus> = {
  Pendentes: "AGUARDANDO_ANALISE",
  Ajustes: "AJUSTES_SOLICITADOS",
  Aprovados: "APROVADO",
  Rejeitados: "REJEITADO",
};

const EMPTY_MESSAGE: Record<SubmissionKind, Record<Tab, string>> = {
  event: {
    Pendentes: "Nenhum evento aguardando análise.",
    Ajustes: "Nenhum evento aguardando ajustes do responsável.",
    Aprovados: "Nenhum evento aprovado.",
    Rejeitados: "Nenhum evento rejeitado.",
  },
  post: {
    Pendentes: "Nenhuma publicação aguardando análise.",
    Ajustes: "Nenhuma publicação aguardando ajustes do autor.",
    Aprovados: "Nenhuma publicação aprovada.",
    Rejeitados: "Nenhuma publicação rejeitada.",
  },
};

/** RF29 - Fila da CAEX: eventos e publicações enviados por entidades, professores e coordenadores, por situação. */
export default function ReviewQueueScreen({ navigation, route }: RootScreenProps<"ReviewQueue">) {
  const [kind, setKind] = useState<SubmissionKind>(route.params?.tab ?? "event");
  const [tab, setTab] = useState<Tab>("Pendentes");
  const status = TAB_STATUS[tab];
  const events = useReviewQueue(status);
  const posts = usePostQueue(status, kind === "post");

  const query = kind === "event" ? events : posts;
  const count = (kind === "event" ? events.data : posts.data)?.length ?? 0;
  const viewState = resolveViewState(query, count === 0);
  const noun = kind === "event" ? ["evento", "eventos"] : ["publicação", "publicações"];

  return (
    <SafeAreaView testID="review-queue-screen" edges={["bottom"]} className="flex-1 bg-slate-50">
      <View className="bg-white px-4 pt-3">
        <Segmented testID="review-queue-kind" items={KINDS} value={kind} onChange={setKind} />
      </View>
      <Tabs testID="review-queue-tabs" items={TABS} value={tab} onChange={setTab} className="bg-white" />

      {viewState === "ready" ? (
        <ScrollView
          testID="review-queue-list"
          contentContainerClassName="gap-3 p-4 pb-10"
          refreshControl={<RefreshControl refreshing={query.isRefetching} onRefresh={() => void query.refetch()} />}
        >
          {tab === "Pendentes" && (
            <View className="px-1">
              <Text testID="review-queue-count" className="text-xs text-slate-400">
                {count === 1 ? `1 ${noun[0]} na fila` : `${count} ${noun[1]} na fila`} · os mais antigos primeiro
              </Text>
            </View>
          )}
          {kind === "event"
            ? events.data?.map((s) => (
                <SubmissionCard
                  key={s.id}
                  submission={s}
                  variant="review"
                  actionLabel={tab === "Pendentes" ? "Analisar" : "Ver"}
                  onPress={() => navigation.navigate("ReviewEvent", { eventId: s.id })}
                />
              ))
            : posts.data?.map((p) => (
                <PostSubmissionCard
                  key={p.id}
                  post={p}
                  variant="review"
                  actionLabel={tab === "Pendentes" ? "Analisar" : "Ver"}
                  onPress={() => navigation.navigate("ReviewPost", { postId: p.id })}
                />
              ))}
        </ScrollView>
      ) : (
        <StateView
          testID="review-queue-state-view"
          state={viewState}
          errorMessage={getErrorMessage(query.error)}
          emptyMessage={EMPTY_MESSAGE[kind][tab]}
          onRetry={() => void query.refetch()}
        />
      )}
    </SafeAreaView>
  );
}
