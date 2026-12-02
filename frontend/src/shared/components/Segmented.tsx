import { Pressable, Text, View } from "react-native";
import type { LucideIcon } from "lucide-react-native";
import { colors } from "../theme/colors";

export interface SegmentedItem<T extends string> {
  value: T;
  label: string;
  icon?: LucideIcon;
}

interface SegmentedProps<T extends string> {
  items: readonly SegmentedItem<T>[];
  value: T;
  onChange: (value: T) => void;
  testID: string;
  /** Sobre fundo escuro (feed logado). */
  onDark?: boolean;
  className?: string;
}

/** Escolha entre poucas opções do mesmo nível (ex.: Evento | Publicação), em formato de pílula. */
export function Segmented<T extends string>({ items, value, onChange, testID, onDark = false, className = "" }: SegmentedProps<T>) {
  return (
    <View
      testID={testID}
      accessibilityRole="tablist"
      className={`flex-row rounded-full p-1 ${onDark ? "bg-white/15" : "bg-slate-100"} ${className}`}
    >
      {items.map(({ value: v, label, icon: Icon }) => {
        const on = v === value;
        const tint = on ? colors.brand : onDark ? colors.white : colors.slate500;
        return (
          <Pressable
            key={v}
            testID={`${testID}-${v}`}
            accessibilityRole="tab"
            accessibilityState={{ selected: on }}
            accessibilityLabel={label}
            onPress={() => onChange(v)}
            className={`h-10 flex-1 flex-row items-center justify-center gap-1.5 rounded-full ${on ? "bg-white shadow-sm" : ""}`}
          >
            {Icon && <Icon size={16} color={tint} strokeWidth={2.25} />}
            <Text className={`text-sm font-semibold ${on ? "text-brand" : onDark ? "text-white/90" : "text-slate-500"}`}>{label}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}
