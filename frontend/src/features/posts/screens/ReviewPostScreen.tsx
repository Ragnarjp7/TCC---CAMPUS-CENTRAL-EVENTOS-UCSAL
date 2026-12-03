import { useLayoutEffect } from "react";
import type { ReactNode } from "react";
import { KeyboardAvoidingView, Platform, RefreshControl, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { Eye, MessageSquareText, Newspaper, UserRound, Users } from "lucide-react-native";
import type { LucideIcon } from "lucide-react-native";
import { useCan } from "@/features/auth/hooks/useCan";
import { StatusBadge } from "@/features/events/components/StatusBadge";
import { formatDateTime } from "@/features/events/dates";
import type { ReviewDecision } from "@/features/events/types";
import { PostCard } from "@/features/feed/components/PostCard";
import { DecisionPanel } from "@/features/review/components/DecisionPanel";
import type { DecisionCopy } from "@/features/review/components/DecisionPanel";
import { getErrorMessage } from "@/shared/api/errors";
import { StateView } from "@/shared/components/StateView";
import { Button } from "@/shared/components/ui";
import { colors } from "@/shared/theme/colors";
import type { RootScreenProps } from "@/navigation/types";
import { VISIBILIDADE_LABEL } from "../draft";
import { usePost, usePostDecision } from "../hooks/usePosts";
import { toFeedPost } from "../services/postsService";
import type { PostStatus } from "../types";
import { showDialog } from "@/shared/components/dialog";

const DECISION_COPY: Record<ReviewDecision, DecisionCopy & { done: string }> = {
  APROVADO: {
    title: "Aprovar publicação",
    action: "Aprovar",
    confirm: "A publicação entra no feed agora e o autor é notificado.",
    done: "Publicação aprovada e no feed.",
  },
  AJUSTES_SOLICITADOS: {
    title: "Solicitar ajustes",
    action: "Solicitar ajustes",
    confirm: "O autor recebe o seu feedback e pode ajustar e reenviar.",
    done: "Ajustes solicitados ao autor.",
  },
  REJEITADO: {
    title: "Rejeitar publicação",
    action: "Rejeitar",
    confirm: "A rejeição é definitiva. O autor recebe o seu feedback por notificação.",
    done: "Publicação rejeitada. O autor foi notificado.",
  },
};

const OWNER_HINT: Record<PostStatus, string> = {
  AGUARDANDO_ANALISE: "A CAEX ainda vai avaliar esta publicação.",
  AJUSTES_SOLICITADOS: "A CAEX pediu ajustes. Edite a publicação e reenvie.",
  APROVADO: "Publicação no feed.",
  REJEITADO: "A CAEX não aprovou esta publicação.",
};

const Card = ({ title, children }: { title: string; children: ReactNode }) => (
  <View className="gap-3 rounded-2xl bg-white p-4 shadow-sm">
    <Text className="text-xs font-extrabold uppercase tracking-wide text-slate-400">{title}</Text>
    {children}
  </View>
);

const Row = ({ Icon, label, value }: { Icon: LucideIcon; label: string; value: string }) => (
  <View className="flex-row gap-3">
    <View className="size-8 items-center justify-center rounded-full bg-brand-soft">
      <Icon size={15} color={colors.brand} />
    </View>
    <View className="flex-1 gap-0.5">
      <Text className="text-[11px] font-semibold text-slate-400">{label}</Text>
      <Text className="text-sm text-slate-700">{value}</Text>
    </View>
  </View>
);

/**
 * A CAEX analisa a publicação e aprova (entra no feed), pede ajustes ou rejeita, sempre com feedback.
 * O autor também abre esta tela (pela notificação ou por "Meus envios") para ver a decisão e reenviar.
 */
export default function ReviewPostScreen({ navigation, route }: RootScreenProps<"ReviewPost">) {
  const { postId } = route.params;
  const canReview = useCan("event:review");
  const query = usePost(postId);
  const decision = usePostDecision(postId);

  useLayoutEffect(() => {
    navigation.setOptions({ title: canReview ? "Análise da publicação" : "Sua publicação" });
  }, [navigation, canReview]);

  const p = query.data;

  if (!p) {
    return (
      <SafeAreaView testID="review-post-screen" edges={["bottom"]} className="flex-1 bg-slate-50">
        <StateView
          testID="review-post-state-view"
          state={query.isError ? "error" : "loading"}
          errorMessage={getErrorMessage(query.error)}
          emptyMessage=""
          onRetry={() => void query.refetch()}
        />
      </SafeAreaView>
    );
  }

  const canDecide = canReview && p.status === "AGUARDANDO_ANALISE";
  const pending = decision.isPending ? decision.variables?.decision : undefined;

  const decide = (choice: ReviewDecision, note: string) =>
    decision.mutate(
      { decision: choice, note },
      {
        onSuccess: () =>
          showDialog("Decisão registrada", DECISION_COPY[choice].done, [{ text: "OK", onPress: () => navigation.goBack() }]),
        onError: (error) => showDialog("Não foi possível registrar a decisão", getErrorMessage(error)),
      },
    );

  return (
    <SafeAreaView testID="review-post-screen" edges={["bottom"]} className="flex-1 bg-slate-50">
      <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} keyboardVerticalOffset={90} className="flex-1">
        <ScrollView
          contentContainerClassName="gap-4 p-4 pb-10"
          keyboardShouldPersistTaps="handled"
          refreshControl={<RefreshControl refreshing={query.isRefetching} onRefresh={() => void query.refetch()} />}
        >
          <View className="gap-2 px-1">
            <StatusBadge testID="review-post-status" status={p.status} />
            <Text testID="review-post-title" className="text-xl font-extrabold text-slate-900">{p.title}</Text>
            <Text className="text-xs text-slate-400">Enviada para análise em {formatDateTime(p.submittedAt)}</Text>
            {!canReview && <Text className="text-xs text-slate-500">{OWNER_HINT[p.status]}</Text>}
          </View>

          {p.caexNote && (
            <View testID="review-post-last-note" className="flex-row gap-3 rounded-2xl bg-white p-4 shadow-sm">
              <MessageSquareText size={18} color={colors.slate500} />
              <View className="flex-1 gap-1">
                <Text className="text-[11px] font-semibold text-slate-400">
                  {p.status === "AGUARDANDO_ANALISE" ? "Feedback da análise anterior" : "Feedback da CAEX"}
                </Text>
                <Text className="text-sm text-slate-700">{p.caexNote}</Text>
              </View>
            </View>
          )}

          <Card title="Como aparece no feed">
            <View className="rounded-2xl bg-brand p-3">
              <PostCard post={toFeedPost(p)} />
            </View>
          </Card>

          <Card title="Dados para análise">
            <Row Icon={UserRound} label="Autor" value={[p.author.name, p.author.email].join(" · ")} />
            <Row Icon={Users} label="Publicando como" value={p.groupName ?? "Em nome próprio"} />
            <Row Icon={Newspaper} label="Categoria" value={p.category} />
            <Row Icon={Eye} label="Quem pode ver" value={VISIBILIDADE_LABEL[p.visibility]} />
          </Card>

          {canDecide && (
            <DecisionPanel
              testID="review-post-decision"
              copy={DECISION_COPY}
              pending={pending}
              isPending={decision.isPending}
              onDecide={decide}
            />
          )}

          {!canReview && p.status === "AJUSTES_SOLICITADOS" && (
            <Button testID="review-post-edit" title="Ajustar e reenviar" onPress={() => navigation.navigate("CreateEvent", { postId: p.id })} />
          )}

          {canReview && p.status !== "AGUARDANDO_ANALISE" && (
            <Text testID="review-post-decided" className="px-1 text-xs text-slate-400">
              {p.status === "AJUSTES_SOLICITADOS"
                ? "Aguardando o autor reenviar com os ajustes."
                : "A análise desta publicação já foi concluída."}
            </Text>
          )}
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
