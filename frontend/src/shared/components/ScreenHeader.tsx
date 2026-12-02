import { Pressable, Text, View } from "react-native";
import { ChevronLeft } from "lucide-react-native";
import { colors } from "../theme/colors";

interface ScreenHeaderProps {
  title: string;
  onBack: () => void;
  backTestID: string;
}

/** Cabeçalho das telas de formulário em tela cheia (voltar + título). */
export const ScreenHeader = ({ title, onBack, backTestID }: ScreenHeaderProps) => (
  <View className="flex-row items-center gap-3 px-5 py-3.5">
    <Pressable
      testID={backTestID}
      accessibilityRole="button"
      accessibilityLabel="Voltar"
      onPress={onBack}
      className="size-9 items-center justify-center rounded-full bg-brand active:opacity-80"
    >
      <ChevronLeft size={20} color={colors.white} strokeWidth={2.5} />
    </Pressable>
    <Text className="text-lg font-extrabold text-slate-500">{title}</Text>
  </View>
);
