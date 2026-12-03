import type { ReactNode } from "react";
import { Text, View } from "react-native";
import { MessageSquareText, Users } from "lucide-react-native";
import type { LucideIcon } from "lucide-react-native";
import { colors } from "@/shared/theme/colors";

/** Blocos das telas de análise e acompanhamento (eventos e publicações). */

export const InfoCard = ({ title, children, testID }: { title: string; children: ReactNode; testID?: string }) => (
  <View testID={testID} className="gap-3 rounded-2xl bg-white p-4 shadow-sm">
    <Text className="text-xs font-extrabold uppercase tracking-wide text-slate-400">{title}</Text>
    {children}
  </View>
);

interface InfoRowProps {
  Icon: LucideIcon;
  label: string;
  /** Texto simples ou conteúdo próprio (ex.: nome e e-mail em linhas separadas). */
  children: ReactNode;
  testID?: string;
}

export const InfoRow = ({ Icon, label, children, testID }: InfoRowProps) => (
  <View testID={testID} className="flex-row gap-3">
    <View className="size-8 items-center justify-center rounded-full bg-brand-soft">
      <Icon size={15} color={colors.brand} />
    </View>
    <View className="flex-1 gap-0.5">
      <Text className="text-[11px] font-semibold text-slate-400">{label}</Text>
      {typeof children === "string" ? <Text className="text-sm text-slate-700">{children}</Text> : children}
    </View>
  </View>
);

/** Feedback da última decisão (o que falta ajustar, motivo da rejeição...). */
export const FeedbackNote = ({ label, note, testID }: { label: string; note: string; testID?: string }) => (
  <View testID={testID} className="flex-row gap-3 rounded-2xl bg-white p-4 shadow-sm">
    <MessageSquareText size={18} color={colors.slate500} />
    <View className="flex-1 gap-1">
      <Text className="text-[11px] font-semibold text-slate-400">{label}</Text>
      <Text className="text-sm text-slate-700">{note}</Text>
    </View>
  </View>
);

/** Aviso para quem analisa quando a decisão já foi tomada. */
export const DecidedHint = ({ text, testID }: { text: string; testID?: string }) => (
  <View testID={testID} className="flex-row items-center gap-2 px-1">
    <Users size={14} color={colors.slate400} />
    <Text className="flex-1 text-xs text-slate-400">{text}</Text>
  </View>
);
