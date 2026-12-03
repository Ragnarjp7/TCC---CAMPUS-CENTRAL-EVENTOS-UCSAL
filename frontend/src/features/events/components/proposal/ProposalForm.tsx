import type { ReactNode } from "react";
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { MessageSquareWarning } from "lucide-react-native";
import { ScreenHeader } from "@/shared/components/ScreenHeader";
import type { RootScreenProps } from "@/navigation/types";
import { useProposalForm } from "../../hooks/useProposalForm";
import type { EventSubmission } from "../../types";
import { EventoSection } from "./EventoSection";
import { CertificacaoSection, InvestimentoSection, LgpdSection, ObservacoesSection, PecasSection } from "./FinalSections";
import { ProponenteSection } from "./ProponenteSection";

interface ProposalFormProps {
  navigation: RootScreenProps<"CreateEvent">["navigation"];
  /** Evento sendo reenviado após ajustes; null = nova proposta. */
  editing: EventSubmission | null;
  /** Escolha Evento | Publicação, exibida logo abaixo do cabeçalho. */
  kindSwitch?: ReactNode;
}

/** RF27 - Formulário de proposta de evento (modelo da CAEX), em 7 seções. */
export function ProposalForm({ navigation, editing, kindSwitch }: ProposalFormProps) {
  const state = useProposalForm(navigation, editing);
  const { form, scrollRef, review, confirmLeave } = state;

  return (
    <SafeAreaView testID="create-event-screen" edges={["top", "bottom"]} className="flex-1 bg-white">
      <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} className="flex-1">
        <ScreenHeader
          title={editing ? "Ajustar proposta" : kindSwitch ? "Criar" : "Proposta de evento"}
          onBack={confirmLeave}
          backTestID="create-event-back-button"
        />
        {kindSwitch}

        <ScrollView ref={scrollRef} className="bg-slate-50" contentContainerClassName="gap-4 px-4 pb-10 pt-4" keyboardShouldPersistTaps="handled">
          <View className="gap-1 px-1">
            <Text className="text-sm text-slate-500">
              {editing
                ? "Faça os ajustes pedidos pela CAEX e reenvie a proposta para uma nova análise."
                : "Preencha os dados abaixo para submeter sua proposta à avaliação."}
            </Text>
            <Text className="text-xs text-slate-400">
              Campos marcados com <Text className="text-red-500">*</Text> são obrigatórios.
            </Text>
          </View>

          {editing?.caexNote && (
            <View testID="create-event-caex-note" className="flex-row gap-3 rounded-2xl border border-orange-200 bg-orange-50 p-4">
              <MessageSquareWarning size={18} color="#c2410c" />
              <View className="flex-1 gap-1">
                <Text className="text-xs font-bold uppercase tracking-wide text-orange-700">Ajustes pedidos pela CAEX</Text>
                <Text className="text-sm text-orange-800">{editing.caexNote}</Text>
              </View>
            </View>
          )}

          <ProponenteSection state={state} />
          <EventoSection state={state} />
          <CertificacaoSection state={state} />
          <InvestimentoSection state={state} />
          <PecasSection state={state} />
          <ObservacoesSection state={state} />
          <LgpdSection state={state} />

          <Pressable
            testID="create-event-publish-button"
            accessibilityRole="button"
            onPress={review}
            className={`mt-2 h-12 w-full flex-row items-center justify-center gap-2 rounded-full bg-brand active:opacity-80 ${
              form.lgpd ? "" : "opacity-60"
            }`}
          >
            <Text className="text-sm font-semibold text-white">{editing ? "Revisar e reenviar" : "Revisar e enviar"}</Text>
          </Pressable>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
