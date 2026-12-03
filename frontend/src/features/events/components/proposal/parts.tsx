import type { ReactNode } from "react";
import { Pressable, Text, View } from "react-native";
import { Check } from "lucide-react-native";
import { ErrorText } from "@/shared/components/form";
import { colors } from "@/shared/theme/colors";
import type { YesNo } from "../../proposal";
import type { SectionId } from "../../proposalSections";

export const YES_NO: { value: YesNo; label: string }[] = [
  { value: "sim", label: "Sim" },
  { value: "nao", label: "Não" },
];

export const asOptions = (list: readonly string[]) => list.map((v) => ({ value: v, label: v }));

interface SectionProps {
  id: SectionId;
  number: number;
  title: string;
  children: ReactNode;
  onMeasure: (id: SectionId, y: number) => void;
}

/** Bloco numerado do formulário; informa a própria posição para a rolagem até o primeiro erro. */
export const Section = ({ id, number, title, children, onMeasure }: SectionProps) => (
  <View
    testID={`proposal-section-${id}`}
    onLayout={(e) => onMeasure(id, e.nativeEvent.layout.y)}
    className="gap-4 rounded-2xl border border-slate-100 bg-white p-4"
  >
    <View className="flex-row items-center gap-2.5">
      <View className="size-7 items-center justify-center rounded-full bg-brand-soft">
        <Text className="text-xs font-extrabold text-brand">{number}</Text>
      </View>
      <Text className="flex-1 text-sm font-extrabold uppercase tracking-wide text-slate-500">{title}</Text>
    </View>
    {children}
  </View>
);

interface AgreeBoxProps {
  label: string;
  checked: boolean;
  error?: string;
  testID: string;
  onToggle: () => void;
}

/** Caixa de "Ciente" obrigatória (certificado, LGPD). */
export const AgreeBox = ({ label, checked, error, testID, onToggle }: AgreeBoxProps) => (
  <View className="gap-1.5">
    <Pressable
      testID={testID}
      accessibilityRole="checkbox"
      accessibilityState={{ checked }}
      onPress={onToggle}
      className={`flex-row items-start gap-3 rounded-xl border p-3.5 active:opacity-80 ${
        checked ? "border-brand bg-brand-soft" : error ? "border-red-300 bg-slate-50" : "border-slate-200 bg-slate-50"
      }`}
    >
      <View
        className={`mt-0.5 size-5 items-center justify-center rounded-md border-2 ${
          checked ? "border-brand bg-brand" : "border-slate-300 bg-white"
        }`}
      >
        {checked && <Check size={12} color={colors.white} strokeWidth={3} />}
      </View>
      <View className="flex-1 gap-1">
        <Text className="text-sm text-slate-500">
          {label}
          <Text className="text-red-500"> *</Text>
        </Text>
        <Text className={`text-xs font-semibold ${checked ? "text-brand" : "text-slate-400"}`}>Ciente</Text>
      </View>
    </Pressable>
    <ErrorText message={error} />
  </View>
);
