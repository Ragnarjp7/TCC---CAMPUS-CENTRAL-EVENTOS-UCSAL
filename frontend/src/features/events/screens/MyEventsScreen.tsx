import { useLayoutEffect, useState } from "react";
import { Pressable, RefreshControl, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { CalendarDays, Newspaper, Plus } from "lucide-react-native";
import { useCan } from "@/features/auth/hooks/useCan";
import { PostSubmissionCard } from "@/features/posts/components/PostSubmissionCard";
import { useMyPosts } from "@/features/posts/hooks/usePosts";
import type { PostSubmission } from "@/features/posts/types";
import { getErrorMessage } from "@/shared/api/errors";
import { Segmented } from "@/shared/components/Segmented";
import type { SegmentedItem } from "@/shared/components/Segmented";
import { StateView } from "@/shared/components/StateView";
import { resolveViewState } from "@/shared/state/viewState";
import { colors } from "@/shared/theme/colors";
import type { RootScreenProps, SubmissionKind } from "@/navigation/types";
import { SubmissionCard } from "../components/SubmissionCard";
import { useMyEvents } from "../hooks/useSubmissions";
import type { EventSubmission } from "../types";

const KINDS: SegmentedItem<SubmissionKind>[] = [
  { value: "event", label: "Eventos", icon: CalendarDays },
  { value: "post", label: "Publicações", icon: Newspaper },
];

const COPY: Record<SubmissionKind, { empty: string; create: string; adjustments: (n: number) => string }> = {
  event: {
    empty: "Você ainda não enviou nenhum evento para a CAEX.",
    create: "Criar proposta de evento",
    adjustments: (n) => (n === 1 ? "1 evento precisa de ajustes." : `${n} eventos precisam de ajustes.`),
  },
  post: {
    empty: "Você ainda não fez nenhuma publicação.",
    create: "Criar publicação",
    adjustments: (n) => (n === 1 ? "1 publicação precisa de ajustes." : `${n} publicações precisam de ajustes.`),
  },
};

/** RF27 - Eventos e publicações que o usuário enviou, e a situação de cada um na CAEX. */
export default function MyEventsScreen({ navigation, route }: RootScreenProps<"MyEvents">) {
  const canCreateEvent = useCan("event:create");
  const canCreatePost = useCan("post:create");
  const kinds = KINDS.filter((k) => (k.value === "event" ? canCreateEvent : canCreatePost));
  const [kind, setKind] = useState<SubmissionKind>(
    route.params?.tab ?? (canCreateEvent || !canCreatePost ? "event" : "post"),
  );

  const events = useMyEvents();
  const posts = useMyPosts(kind === "post");
  const query = kind === "event" ? events : posts;
  const items: (EventSubmission | PostSubmission)[] = (kind === "event" ? events.data : posts.data) ?? [];
  const viewState = resolveViewState(query, items.length === 0);
  const canCreate = kind === "event" ? canCreateEvent : canCreatePost;

  useLayoutEffect(() => {
    navigation.setOptions({
      headerRight: canCreate
        ? () => (
            <Pressable
              testID="my-events-new-button"
              accessibilityRole="button"
              accessibilityLabel={kind === "event" ? "Nova proposta de evento" : "Nova publicação"}
              hitSlop={8}
              onPress={() => navigation.navigate("CreateEvent", { kind })}
              className="flex-row items-center gap-1 active:opacity-70"
            >
              <Plus size={18} color={colors.brand} />
              <Text className="text-sm font-semibold text-brand">Nova</Text>
            </Pressable>
          )
        : undefined,
    });
  }, [navigation, canCreate, kind]);

  // Aprovado: página pública do evento. Demais: a proposta como a CAEX vê (com "ajustar" quando for o caso).
  const openEvent = (s: EventSubmission) =>
    s.status === "APROVADO"
      ? navigation.navigate("EventDetail", { eventId: s.id })
      : navigation.navigate("ReviewEvent", { eventId: s.id });

  const actionFor = (status: EventSubmission["status"], approvedLabel: string) =>
    status === "AJUSTES_SOLICITADOS" ? "Ver ajustes pedidos" : status === "APROVADO" ? approvedLabel : "Ver detalhes";

  const pendingAdjustments = items.filter((s) => s.status === "AJUSTES_SOLICITADOS").length;

  return (
    <SafeAreaView testID="my-events-screen" edges={["bottom"]} className="flex-1 bg-slate-50">
      {kinds.length > 1 && (
        <View className="bg-white px-4 py-3">
          <Segmented testID="my-events-kind" items={kinds} value={kind} onChange={setKind} />
        </View>
      )}

      {viewState === "ready" ? (
        <ScrollView
          testID="my-events-list"
          contentContainerClassName="gap-3 p-4 pb-10"
          refreshControl={<RefreshControl refreshing={query.isRefetching} onRefresh={() => void query.refetch()} />}
        >
          {pendingAdjustments > 0 && (
            <View testID="my-events-adjustments-banner" className="rounded-2xl bg-orange-50 p-4">
              <Text className="text-sm font-semibold text-orange-800">{COPY[kind].adjustments(pendingAdjustments)}</Text>
              <Text className="mt-0.5 text-xs text-orange-700">A CAEX deixou um feedback. Abra, ajuste e reenvie.</Text>
            </View>
          )}
          {kind === "event"
            ? events.data?.map((s) => (
                <SubmissionCard key={s.id} submission={s} variant="owner" actionLabel={actionFor(s.status, "Ver evento")} onPress={() => openEvent(s)} />
              ))
            : posts.data?.map((p) => (
                <PostSubmissionCard
                  key={p.id}
                  post={p}
                  variant="owner"
                  actionLabel={actionFor(p.status, "Ver publicação")}
                  onPress={() => navigation.navigate("ReviewPost", { postId: p.id })}
                />
              ))}
        </ScrollView>
      ) : viewState === "empty" ? (
        <View testID="my-events-empty" className="flex-1 items-center gap-4 px-8 pt-10">
          <Text className="text-center text-sm text-slate-400">{COPY[kind].empty}</Text>
          {canCreate && (
            <Pressable
              testID="my-events-empty-create"
              accessibilityRole="button"
              onPress={() => navigation.navigate("CreateEvent", { kind })}
              className="rounded-full bg-brand px-5 py-2.5 active:opacity-80"
            >
              <Text className="text-sm font-semibold text-white">{COPY[kind].create}</Text>
            </Pressable>
          )}
        </View>
      ) : (
        <StateView
          testID="my-events-state-view"
          state={viewState}
          errorMessage={getErrorMessage(query.error)}
          emptyMessage=""
          onRetry={() => void query.refetch()}
        />
      )}
    </SafeAreaView>
  );
}
