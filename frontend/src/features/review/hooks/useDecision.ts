import { useMutation } from "@tanstack/react-query";
import type { UseMutationResult } from "@tanstack/react-query";
import { getErrorMessage } from "@/shared/api/errors";
import { showDialog } from "@/shared/components/dialog";
import type { DecisionCopy, ReviewDecision } from "../types";

export interface DecisionInput {
  decision: ReviewDecision;
  note: string;
}

/** Registra a decisão. Mesmo em erro (ex.: outro analista já decidiu) atualiza, para mostrar a situação real. */
export function useDecisionMutation(
  decide: (input: DecisionInput) => Promise<void>,
  invalidate: () => Promise<unknown>,
): UseMutationResult<void, Error, DecisionInput> {
  return useMutation({ mutationFn: decide, onSettled: () => void invalidate() });
}

/** Liga o DecisionPanel à mutação: avisa o resultado e, no sucesso, chama `onDone` (ex.: voltar à fila). */
export function useDecisionPanel(
  mutation: UseMutationResult<void, Error, DecisionInput>,
  copy: Record<ReviewDecision, DecisionCopy>,
  onDone: () => void,
) {
  return {
    copy,
    isPending: mutation.isPending,
    pending: mutation.isPending ? mutation.variables?.decision : undefined,
    onDecide: (decision: ReviewDecision, note: string) =>
      mutation.mutate(
        { decision, note },
        {
          onSuccess: () => showDialog("Decisão registrada", copy[decision].done, [{ text: "OK", onPress: onDone }]),
          onError: (error) => showDialog("Não foi possível registrar a decisão", getErrorMessage(error)),
        },
      ),
  };
}
