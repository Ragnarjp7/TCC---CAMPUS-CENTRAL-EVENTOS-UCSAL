import type { ReactNode } from "react";
import { Pressable, Text, View } from "react-native";
import { ArrowRight, MessageSquareText } from "lucide-react-native";
import type { LucideIcon } from "lucide-react-native";
import { colors } from "@/shared/theme/colors";
import type { BadgeStyle } from "../types";
import { StatusBadge } from "./StatusBadge";

interface SubmissionCardFrameProps {
  testID: string;
  title: string;
  badge: BadgeStyle;
  accessibilityLabel: string;
  /** Feedback da análise; só aparece quando informado. */
  note?: string | null;
  /** Rodapé, ex.: "Enviado em 28/11 às 14:05". */
  footer: string;
  actionLabel?: string;
  onPress: () => void;
  /** Linhas próprias de cada tipo (data e local do evento, categoria da publicação...). */
  children: ReactNode;
}

/** Card de algo enviado para análise, nas listas de "Meus envios" e na fila. */
export const SubmissionCardFrame = ({
  testID,
  title,
  badge,
  accessibilityLabel,
  note,
  footer,
  actionLabel,
  onPress,
  children,
}: SubmissionCardFrameProps) => (
  <Pressable
    testID={testID}
    accessibilityRole="button"
    accessibilityLabel={`${accessibilityLabel}. ${actionLabel ?? "Ver detalhes"}`}
    onPress={onPress}
    className="gap-3 rounded-2xl bg-white p-4 shadow-sm active:opacity-90"
  >
    <View className="flex-row items-start gap-3">
      <Text testID={`${testID}-title`} numberOfLines={2} className="flex-1 text-base font-bold text-slate-900">
        {title}
      </Text>
      <StatusBadge testID={`${testID}-status`} badge={badge} />
    </View>

    {children}

    {note && (
      <View testID={`${testID}-note`} className="flex-row gap-2 rounded-xl bg-slate-50 p-3">
        <MessageSquareText size={14} color={colors.slate500} />
        <Text numberOfLines={3} className="flex-1 text-xs text-slate-500">
          <Text className="font-semibold">CAEX: </Text>
          {note}
        </Text>
      </View>
    )}

    <View className="flex-row items-center justify-between">
      <Text className="text-[11px] text-slate-400">{footer}</Text>
      {actionLabel && (
        <View className="flex-row items-center gap-1">
          <Text className="text-xs font-semibold text-brand">{actionLabel}</Text>
          <ArrowRight size={14} color={colors.brand} />
        </View>
      )}
    </View>
  </Pressable>
);

/** Linha com ícone dentro do card. */
export const CardLine = ({ Icon, text, testID }: { Icon: LucideIcon; text: string; testID?: string }) => (
  <View className="flex-row items-center gap-1.5">
    <Icon size={14} color={colors.brand} />
    <Text testID={testID} numberOfLines={1} className="flex-1 text-xs font-medium text-slate-600">
      {text}
    </Text>
  </View>
);
