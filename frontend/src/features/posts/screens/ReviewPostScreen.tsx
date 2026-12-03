import { useLayoutEffect } from "react";
import { Text, View } from "react-native";
import { Eye, Newspaper, UserRound, Users } from "lucide-react-native";
import { useCan } from "@/features/auth/hooks/useCan";
import { formatDateTime } from "@/features/events/dates";
import { PostCard } from "@/features/feed/components/PostCard";
import { DecidedHint, FeedbackNote, InfoCard, InfoRow } from "@/features/review/components/blocks";
import { DecisionPanel } from "@/features/review/components/DecisionPanel";
import { ReviewLayout } from "@/features/review/components/ReviewLayout";
import { StatusBadge } from "@/features/review/components/StatusBadge";
import { useDecisionPanel } from "@/features/review/hooks/useDecision";
import { REVIEW_BADGE } from "@/features/review/status";
import type { DecisionCopy, ReviewDecision } from "@/features/review/types";
import { Button } from "@/shared/components/ui";
import type { RootScreenProps } from "@/navigation/types";
import { VISIBILIDADE_LABEL } from "../draft";
import { usePost, usePostDecision } from "../hooks/usePosts";
import { toFeedPost } from "../services/postsService";
import type { PostStatus } from "../types";

const DECISION_COPY: Record<ReviewDecision, DecisionCopy> = {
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

/**
 * A CAEX analisa a publicação e aprova (entra no feed), pede ajustes ou rejeita, sempre com feedback.
 * O autor também abre esta tela (pela notificação ou por "Meus envios") para ver a decisão e reenviar.
 */
export default function ReviewPostScreen({ navigation, route }: RootScreenProps<"ReviewPost">) {
  const { postId } = route.params;
  const canReview = useCan("post:review");
  const query = usePost(postId);
  const decision = useDecisionPanel(usePostDecision(postId), DECISION_COPY, () => navigation.goBack());

  useLayoutEffect(() => {
    navigation.setOptions({ title: canReview ? "Análise da publicação" : "Sua publicação" });
  }, [navigation, canReview]);

  return (
    <ReviewLayout id="review-post" query={query}>
      {(p) => (
        <>
          <View className="gap-2 px-1">
            <StatusBadge testID="review-post-status" badge={REVIEW_BADGE[p.status]} />
            <Text testID="review-post-title" className="text-xl font-extrabold text-slate-900">{p.title}</Text>
            <Text className="text-xs text-slate-400">Enviada para análise em {formatDateTime(p.submittedAt)}</Text>
            {!canReview && <Text className="text-xs text-slate-500">{OWNER_HINT[p.status]}</Text>}
          </View>

          {p.caexNote && (
            <FeedbackNote
              testID="review-post-last-note"
              label={p.status === "AGUARDANDO_ANALISE" ? "Feedback da análise anterior" : "Feedback da CAEX"}
              note={p.caexNote}
            />
          )}

          <InfoCard title="Como aparece no feed">
            <View className="rounded-2xl bg-brand p-3">
              <PostCard post={toFeedPost(p)} />
            </View>
          </InfoCard>

          <InfoCard title="Dados para análise">
            <InfoRow Icon={UserRound} label="Autor">{[p.author.name, p.author.email].join(" · ")}</InfoRow>
            <InfoRow Icon={Users} label="Publicando como">{p.groupName ?? "Em nome próprio"}</InfoRow>
            <InfoRow Icon={Newspaper} label="Categoria">{p.category}</InfoRow>
            <InfoRow Icon={Eye} label="Quem pode ver">{VISIBILIDADE_LABEL[p.visibility]}</InfoRow>
          </InfoCard>

          {canReview && p.status === "AGUARDANDO_ANALISE" && <DecisionPanel testID="review-post-decision" {...decision} />}

          {!canReview && p.status === "AJUSTES_SOLICITADOS" && (
            <Button testID="review-post-edit" title="Ajustar e reenviar" onPress={() => navigation.navigate("CreateEvent", { postId: p.id })} />
          )}

          {canReview && p.status !== "AGUARDANDO_ANALISE" && (
            <DecidedHint
              testID="review-post-decided"
              text={
                p.status === "AJUSTES_SOLICITADOS"
                  ? "Aguardando o autor reenviar com os ajustes."
                  : "A análise desta publicação já foi concluída."
              }
            />
          )}
        </>
      )}
    </ReviewLayout>
  );
}
