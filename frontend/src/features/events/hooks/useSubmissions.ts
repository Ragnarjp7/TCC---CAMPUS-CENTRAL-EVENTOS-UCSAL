import { useMutation, useQuery } from "@tanstack/react-query";
import { useAuth } from "@/features/auth/context/AuthContext";
import { notificationKeys } from "@/features/notifications/hooks/useNotifications";
import { useDecisionMutation } from "@/features/review/hooks/useDecision";
import { useInvalidate } from "@/shared/api/useInvalidate";
import {
  createEvent,
  decideEvent,
  fetchMyEvents,
  fetchReviewQueue,
  fetchSubmission,
  resubmitEvent,
} from "../services/submissionsService";
import { eventKeys } from "../queryKeys";
import type { EventoRequestDTO, EventStatus } from "../types";


/**
 * Mudanças de situação afetam o feed, o detalhe, a fila da CAEX e "Meus envios" (tudo sob ["events"])
 * e geram notificações para a CAEX ou para o responsável.
 */
const useInvalidateEvents = () => useInvalidate(eventKeys.all, notificationKeys.all);

/** RF27 - Eventos pelos quais o usuário responde. */
export function useMyEvents() {
  const { user } = useAuth();
  return useQuery({
    queryKey: eventKeys.mine(user?.id ?? null),
    queryFn: () => fetchMyEvents(user!),
    enabled: user !== null,
    staleTime: 15_000,
  });
}

/** RF29 - Fila de análise da CAEX por situação. */
export function useReviewQueue(status: EventStatus) {
  return useQuery({
    queryKey: eventKeys.review(status),
    queryFn: () => fetchReviewQueue(status),
    staleTime: 15_000,
  });
}

/** Evento com a proposta completa (análise ou edição). */
export function useSubmission(id: number | null) {
  return useQuery({
    queryKey: eventKeys.submission(id ?? -1),
    queryFn: () => fetchSubmission(id as number),
    enabled: id != null,
    staleTime: 0,
  });
}

/** Cria (sem `eventId`) ou reenvia após ajustes (com `eventId`). */
export function useSubmitEvent(eventId: number | null) {
  const { user } = useAuth();
  const invalidate = useInvalidateEvents();
  return useMutation({
    mutationFn: (body: EventoRequestDTO) => (eventId != null ? resubmitEvent(eventId, body) : createEvent(body, user!)),
    onSuccess: () => void invalidate(),
  });
}

/** RF29 - Aprovar, pedir ajustes ou rejeitar. */
export function useReviewDecision(eventId: number) {
  return useDecisionMutation(({ decision, note }) => decideEvent(eventId, decision, note), useInvalidateEvents());
}
