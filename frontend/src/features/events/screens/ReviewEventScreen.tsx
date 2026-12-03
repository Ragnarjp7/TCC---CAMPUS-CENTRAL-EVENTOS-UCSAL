import { useLayoutEffect } from "react";
import { Text, View } from "react-native";
import { Calendar, Clock, FileText, MapPin, MonitorPlay, Tag, UserRound } from "lucide-react-native";
import { useCan } from "@/features/auth/hooks/useCan";
import { DecidedHint, FeedbackNote, InfoCard, InfoRow } from "@/features/review/components/blocks";
import { DecisionPanel } from "@/features/review/components/DecisionPanel";
import { ReviewLayout } from "@/features/review/components/ReviewLayout";
import { StatusBadge } from "@/features/review/components/StatusBadge";
import { useDecisionPanel } from "@/features/review/hooks/useDecision";
import type { DecisionCopy, ReviewDecision } from "@/features/review/types";
import { Button } from "@/shared/components/ui";
import type { RootScreenProps } from "@/navigation/types";
import { EventSchedule, formatDateTime } from "../dates";
import { useReviewDecision, useSubmission } from "../hooks/useSubmissions";
import { describeProposal, parseStoredProposal } from "../proposal";
import { EVENT_STATUS } from "../status";

const DECISION_COPY: Record<ReviewDecision, DecisionCopy> = {
  APROVADO: {
    title: "Aprovar evento",
    action: "Aprovar",
    confirm: "O evento será publicado para a comunidade e o responsável será notificado.",
    done: "Evento aprovado e publicado.",
  },
  AJUSTES_SOLICITADOS: {
    title: "Solicitar ajustes",
    action: "Solicitar ajustes",
    confirm: "O responsável será notificado para ajustar e reenviar a proposta.",
    done: "Ajustes solicitados ao responsável.",
  },
  REJEITADO: {
    title: "Rejeitar evento",
    action: "Rejeitar",
    confirm: "A rejeição é definitiva: o evento não poderá ser reenviado.",
    done: "Evento rejeitado.",
  },
};

/**
 * RF29 - A CAEX analisa o evento (nome, descrição, data, horário, local e quem está na direção)
 * e o aprova, pede ajustes ou rejeita, sempre com justificativa.
 * Quem enviou também abre esta tela para acompanhar a proposta (somente leitura).
 */
export default function ReviewEventScreen({ navigation, route }: RootScreenProps<"ReviewEvent">) {
  const { eventId } = route.params;
  const canReview = useCan("event:review");
  const query = useSubmission(eventId);
  const decision = useDecisionPanel(useReviewDecision(eventId), DECISION_COPY, () => navigation.goBack());

  useLayoutEffect(() => {
    navigation.setOptions({ title: canReview ? "Análise do evento" : "Proposta do evento" });
  }, [navigation, canReview]);

  return (
    <ReviewLayout id="review-event" query={query}>
      {(s) => {
        const eventSchedule = EventSchedule.fromIso(s.startsAt, s.endsAt);
        const schedule = eventSchedule.describe();
        const proposal = parseStoredProposal(s.proposal);
        const sections = proposal ? describeProposal(proposal) : [];

        return (
          <>
            <View className="gap-2 px-1">
              <StatusBadge testID="review-event-status" badge={EVENT_STATUS[s.status]} />
              <Text testID="review-event-title" className="text-xl font-extrabold text-slate-900">{s.title}</Text>
              {s.submittedAt && (
                <Text className="text-xs text-slate-400">Enviado para análise em {formatDateTime(s.submittedAt)}</Text>
              )}
              {!canReview && <Text className="text-xs text-slate-500">{EVENT_STATUS[s.status].hint}</Text>}
            </View>

            {s.caexNote && (
              <FeedbackNote
                testID="review-event-last-note"
                label={s.status === "AGUARDANDO_ANALISE" ? "Observação da análise anterior" : "Justificativa da CAEX"}
                note={s.caexNote}
              />
            )}

            <InfoCard title="Dados para análise" testID="review-event-criteria">
              <InfoRow testID="review-event-name" Icon={Tag} label="Nome do evento">
                <Text className="text-sm font-semibold text-slate-800">{s.title}</Text>
                {s.categoryName && <Text className="text-xs text-slate-400">{s.categoryName}</Text>}
              </InfoRow>
              <InfoRow testID="review-event-description" Icon={FileText} label="Descrição">{s.description}</InfoRow>
              <InfoRow testID="review-event-date" Icon={Calendar} label="Data">{schedule.date}</InfoRow>
              <InfoRow testID="review-event-time" Icon={Clock} label="Horário">{schedule.time}</InfoRow>
              <InfoRow testID="review-event-place" Icon={s.mode === "Online" ? MonitorPlay : MapPin} label="Local">
                <Text className="text-sm text-slate-700">{s.place}</Text>
                <Text className="text-xs text-slate-400">
                  {s.mode === "Online" ? "Online" : "Presencial"}
                  {s.capacity != null ? ` · até ${s.capacity} participantes` : " · sem limite de vagas"}
                </Text>
              </InfoRow>
              <InfoRow testID="review-event-direction" Icon={UserRound} label="Direção do evento">
                <Text className="text-sm font-semibold text-slate-800">{s.responsible.name}</Text>
                {s.responsible.email && <Text className="text-xs text-slate-500">{s.responsible.email}</Text>}
                <Text className="text-xs text-slate-400">
                  {s.groupName ? `Pela ${s.groupName}` : "Evento institucional (professor ou coordenador)"}
                </Text>
                {proposal?.isEntidade === "sim" && proposal.presidenteNome.trim() !== "" && (
                  <Text className="text-xs text-slate-400">Presidente da entidade: {proposal.presidenteNome.trim()}</Text>
                )}
              </InfoRow>
            </InfoCard>

            {sections.length > 0 ? (
              sections.map((section) => (
                <InfoCard key={section.title} title={section.title} testID={`review-event-proposal-${section.title}`}>
                  {section.rows.map((row) => (
                    <View key={row.label} className="gap-0.5">
                      <Text className="text-[11px] font-semibold text-slate-400">{row.label}</Text>
                      <Text selectable className="text-sm text-slate-700">{row.value}</Text>
                    </View>
                  ))}
                </InfoCard>
              ))
            ) : (
              <InfoCard title="Proposta completa" testID="review-event-no-proposal">
                <Text className="text-sm text-slate-400">Este evento foi cadastrado sem o formulário completo de proposta.</Text>
              </InfoCard>
            )}

            {canReview && s.status === "AGUARDANDO_ANALISE" && (
              <DecisionPanel
                testID="review-event-decision"
                {...decision}
                approveBlockedReason={eventSchedule.hasEnded() ? "Este evento já terminou e não pode mais ser aprovado." : null}
              />
            )}

            {!canReview && s.status === "AJUSTES_SOLICITADOS" && (
              <Button testID="review-event-edit" title="Ajustar e reenviar" onPress={() => navigation.navigate("CreateEvent", { eventId: s.id })} />
            )}

            {canReview && s.status !== "AGUARDANDO_ANALISE" && (
              <DecidedHint
                testID="review-event-decided"
                text={
                  s.status === "AJUSTES_SOLICITADOS"
                    ? "Aguardando o responsável reenviar com os ajustes."
                    : "A análise deste evento já foi concluída."
                }
              />
            )}
          </>
        );
      }}
    </ReviewLayout>
  );
}
