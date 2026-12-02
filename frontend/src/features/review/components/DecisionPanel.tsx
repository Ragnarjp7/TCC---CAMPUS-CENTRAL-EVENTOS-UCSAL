import { useState } from "react";
import { ActivityIndicator, Alert, Platform, Pressable, Text, TextInput, View } from "react-native";
import { CircleAlert } from "lucide-react-native";
import type { ReviewDecision } from "@/features/events/types";
import { Button } from "@/shared/components/ui";
import { colors } from "@/shared/theme/colors";

/** Mesmo limite de DTOStatusRequest.observacao no backend. */
export const NOTE_MAX = 1000;

export interface DecisionCopy {
  title: string;
  action: string;
  confirm: string;
}

interface DecisionPanelProps {
  testID: string;
  copy: Record<ReviewDecision, DecisionCopy>;
  /** Motivo para não deixar aprovar (ex.: evento já terminou). */
  approveBlockedReason?: string | null;
  /** Decisão em andamento, para mostrar "Aprovando..." no botão certo. */
  pending?: ReviewDecision;
  isPending: boolean;
  /** Chamado depois que a CAEX confirma no alerta. */
  onDecide: (decision: ReviewDecision, note: string) => void;
}

/** Decisão da CAEX: aprovar (feedback opcional), pedir ajustes ou rejeitar (feedback obrigatório). */
export function DecisionPanel({ testID, copy, approveBlockedReason, pending, isPending, onDecide }: DecisionPanelProps) {
  const [note, setNote] = useState("");
  const [noteError, setNoteError] = useState<string | null>(null);

  const decide = (choice: ReviewDecision) => {
    // Na aprovação o feedback é opcional; ajustes e rejeição continuam exigindo justificativa.
    if (choice !== "APROVADO" && !note.trim()) {
      setNoteError(
        choice === "AJUSTES_SOLICITADOS"
          ? "Descreva o que falta ajustar. Esse texto vai para o responsável."
          : "Escreva a justificativa da rejeição. Ela será enviada ao responsável.",
      );
      return;
    }
    setNoteError(null);
    const c = copy[choice];
    // Alert.alert com botões não faz nada no react-native-web
    if (Platform.OS === "web") {
      if (window.confirm(`${c.title}\n\n${c.confirm}`)) onDecide(choice, note);
      return;
    }
    Alert.alert(c.title, c.confirm, [
      { text: "Voltar", style: "cancel" },
      { text: c.action, style: choice === "REJEITADO" ? "destructive" : "default", onPress: () => onDecide(choice, note) },
    ]);
  };

  const blocked = Boolean(approveBlockedReason);

  return (
    <View testID={testID} className="gap-3 rounded-2xl bg-white p-4 shadow-sm">
      <Text className="text-xs font-extrabold uppercase tracking-wide text-slate-400">Decisão da CAEX</Text>
      {approveBlockedReason && (
        <View className="flex-row items-center gap-2 rounded-xl bg-red-50 p-3">
          <CircleAlert size={16} color="#b91c1c" />
          <Text className="flex-1 text-xs text-red-700">{approveBlockedReason}</Text>
        </View>
      )}
      <View className="gap-1.5">
        <Text className="text-xs font-semibold text-slate-400">
          Feedback para o responsável
          <Text className="font-normal"> (obrigatório para ajustes ou rejeição)</Text>
        </Text>
        <TextInput
          testID={`${testID}-note`}
          value={note}
          onChangeText={(v) => {
            setNote(v);
            if (noteError && v.trim()) setNoteError(null);
          }}
          maxLength={NOTE_MAX}
          multiline
          textAlignVertical="top"
          placeholder="Explique a decisão ou descreva o que falta ajustar"
          placeholderTextColor={colors.slate300}
          className={`min-h-28 rounded-xl border bg-slate-50 px-3.5 py-3 text-sm text-slate-600 focus:border-brand ${
            noteError ? "border-red-400" : "border-slate-200"
          }`}
        />
        {noteError ? (
          <Text className="text-[11px] font-medium text-red-500">{noteError}</Text>
        ) : (
          <Text className="text-[11px] text-slate-400">{note.length}/{NOTE_MAX} caracteres · enviado ao responsável por notificação</Text>
        )}
      </View>

      <View className="gap-2">
        <Button
          testID={`${testID}-approve`}
          title={pending === "APROVADO" ? "Aprovando..." : "Aprovar e publicar no feed"}
          disabled={isPending || blocked}
          className={blocked ? "opacity-50" : ""}
          icon={pending === "APROVADO" ? <ActivityIndicator size="small" color={colors.white} /> : undefined}
          onPress={() => decide("APROVADO")}
        />
        <Button
          testID={`${testID}-request-changes`}
          variant="outline"
          title={pending === "AJUSTES_SOLICITADOS" ? "Enviando..." : "Solicitar ajustes"}
          disabled={isPending}
          onPress={() => decide("AJUSTES_SOLICITADOS")}
        />
        <Pressable
          testID={`${testID}-reject`}
          accessibilityRole="button"
          disabled={isPending}
          onPress={() => decide("REJEITADO")}
          className="h-12 items-center justify-center rounded-xl active:bg-red-50"
        >
          <Text className="text-sm font-semibold text-red-600">{pending === "REJEITADO" ? "Rejeitando..." : "Rejeitar"}</Text>
        </Pressable>
      </View>
    </View>
  );
}
