import { Text, View } from "react-native";
import { Eye, Newspaper, UserRound } from "lucide-react-native";
import { formatDateTime } from "@/features/events/dates";
import { CardLine, SubmissionCardFrame } from "@/features/review/components/SubmissionCardFrame";
import { REVIEW_BADGE } from "@/features/review/status";
import { VISIBILIDADE_LABEL } from "../draft";
import type { PostSubmission } from "../types";

interface PostSubmissionCardProps {
  post: PostSubmission;
  /** "owner": o autor acompanha (vê o feedback); "review": a CAEX vê quem enviou. */
  variant: "owner" | "review";
  actionLabel?: string;
  onPress: () => void;
}

/** Publicação nas listas de acompanhamento (Meus envios) e na fila da CAEX. */
export const PostSubmissionCard = ({ post: p, variant, actionLabel, onPress }: PostSubmissionCardProps) => (
  <SubmissionCardFrame
    testID={`post-submission-card-${p.id}`}
    title={p.title}
    badge={REVIEW_BADGE[p.status]}
    accessibilityLabel={`Publicação ${p.title}`}
    note={variant === "owner" && p.status !== "AGUARDANDO_ANALISE" ? p.caexNote : null}
    footer={`Enviada em ${formatDateTime(p.submittedAt)}`}
    actionLabel={actionLabel}
    onPress={onPress}
  >
    <Text numberOfLines={2} className="text-xs leading-relaxed text-slate-500">{p.body}</Text>
    <View className="gap-1">
      <CardLine Icon={Newspaper} text={p.category} />
      <CardLine Icon={Eye} text={VISIBILIDADE_LABEL[p.visibility]} />
      {variant === "review" && <CardLine Icon={UserRound} text={[p.author.name, p.groupName].filter(Boolean).join(" · ")} />}
    </View>
  </SubmissionCardFrame>
);
