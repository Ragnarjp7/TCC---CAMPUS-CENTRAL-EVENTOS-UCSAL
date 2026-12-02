import { Pressable, Text, View } from "react-native";
import { ArrowRight, Eye, MessageSquareText, Newspaper, UserRound } from "lucide-react-native";
import { StatusBadge } from "@/features/events/components/StatusBadge";
import { formatDateTime } from "@/features/events/dates";
import { colors } from "@/shared/theme/colors";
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
export const PostSubmissionCard = ({ post: p, variant, actionLabel, onPress }: PostSubmissionCardProps) => {
  const id = `post-submission-card-${p.id}`;
  const showNote = variant === "owner" && p.caexNote && p.status !== "AGUARDANDO_ANALISE";

  return (
    <Pressable
      testID={id}
      accessibilityRole="button"
      accessibilityLabel={`Publicação ${p.title}. ${actionLabel ?? "Ver detalhes"}`}
      onPress={onPress}
      className="gap-3 rounded-2xl bg-white p-4 shadow-sm active:opacity-90"
    >
      <View className="flex-row items-start gap-3">
        <Text testID={`${id}-title`} numberOfLines={2} className="flex-1 text-base font-bold text-slate-900">
          {p.title}
        </Text>
        <StatusBadge testID={`${id}-status`} status={p.status} />
      </View>

      <Text numberOfLines={2} className="text-xs leading-relaxed text-slate-500">{p.body}</Text>

      <View className="gap-1">
        <View className="flex-row items-center gap-1.5">
          <Newspaper size={14} color={colors.brand} />
          <Text className="flex-1 text-xs font-medium text-slate-600">{p.category}</Text>
        </View>
        <View className="flex-row items-center gap-1.5">
          <Eye size={14} color={colors.brand} />
          <Text className="flex-1 text-xs font-medium text-slate-600">{VISIBILIDADE_LABEL[p.visibility]}</Text>
        </View>
        {variant === "review" && (
          <View className="flex-row items-center gap-1.5">
            <UserRound size={14} color={colors.brand} />
            <Text numberOfLines={1} className="flex-1 text-xs font-medium text-slate-600">
              {[p.author.name, p.leagueName].filter(Boolean).join(" · ")}
            </Text>
          </View>
        )}
      </View>

      {showNote && (
        <View testID={`${id}-note`} className="flex-row gap-2 rounded-xl bg-slate-50 p-3">
          <MessageSquareText size={14} color={colors.slate500} />
          <Text numberOfLines={3} className="flex-1 text-xs text-slate-500">
            <Text className="font-semibold">CAEX: </Text>
            {p.caexNote}
          </Text>
        </View>
      )}

      <View className="flex-row items-center justify-between">
        <Text className="text-[11px] text-slate-400">Enviada em {formatDateTime(p.submittedAt)}</Text>
        {actionLabel && (
          <View className="flex-row items-center gap-1">
            <Text className="text-xs font-semibold text-brand">{actionLabel}</Text>
            <ArrowRight size={14} color={colors.brand} />
          </View>
        )}
      </View>
    </Pressable>
  );
};
