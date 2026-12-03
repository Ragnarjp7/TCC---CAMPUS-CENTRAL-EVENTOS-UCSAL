import { useEffect, useRef, useState } from "react";
import type { ReactNode } from "react";
import { ActivityIndicator, Pressable, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import type { LucideIcon } from "lucide-react-native";
import { Calendar, Check, CircleCheckBig, Clock, Eye, MapPin, MonitorPlay, Tag, Users, UserRound } from "lucide-react-native";
import { useAuth } from "@/features/auth/context/AuthContext";
import { can, isInstitutionalManager } from "@/features/auth/permissions";
import { EventSchedule } from "@/features/events/dates";
import { useEventCategories } from "@/features/events/hooks/useEventCategories";
import { useSubmitEvent } from "@/features/events/hooks/useSubmissions";
import { describeProposal, parseStoredProposal } from "@/features/events/proposal";
import type { EventoRequestDTO } from "@/features/events/types";
import { PostCard } from "@/features/feed/components/PostCard";
import { VISIBILIDADE_LABEL } from "@/features/posts/draft";
import { useSubmitPost } from "@/features/posts/hooks/usePosts";
import { draftToFeedPost } from "@/features/posts/services/postsService";
import type { PostDraft } from "@/features/posts/types";
import { getErrorMessage } from "@/shared/api/errors";
import { ScreenHeader } from "@/shared/components/ScreenHeader";
import { colors } from "@/shared/theme/colors";
import type { RootScreenProps, SubmissionKind } from "@/navigation/types";
import { showDialog } from "@/shared/components/dialog";

type Props = RootScreenProps<"ConfirmSubmission">;
type Navigation = Props["navigation"];

/**
 * Última etapa antes de mandar para a CAEX: o usuário revisa o que vai ser enviado e confirma.
 * Depois do envio a mesma tela vira o aviso de "enviado", com o caminho até o feed.
 */
export default function ConfirmSubmissionScreen({ navigation, route }: Props) {
  const params = route.params;
  return params.kind === "event" ? (
    <EventConfirm navigation={navigation} body={params.body} eventId={params.eventId ?? null} />
  ) : (
    <PostConfirm navigation={navigation} draft={params.draft} postId={params.postId ?? null} />
  );
}

// ---------- Evento ----------

function EventConfirm({ navigation, body, eventId }: { navigation: Navigation; body: EventoRequestDTO; eventId: number | null }) {
  const { user } = useAuth();
  const mutation = useSubmitEvent(eventId);
  const categories = useEventCategories();
  const [done, setDone] = useState(false);
  const exit = useExitAfterSubmit(navigation, done, "event");

  const resubmit = eventId != null;
  // CAEX e administração cadastram eventos já aprovados (EventoService.criar)
  const direct = isInstitutionalManager(user) && !resubmit;
  const schedule = EventSchedule.fromFields(body).describe();
  const proposal = parseStoredProposal(body.proposta);
  const sections = proposal ? describeProposal(proposal) : [];
  const category = categories.find((c) => c.id === body.categoriaId)?.name;
  const direction = proposal?.isEntidade === "sim" && proposal.entidade ? proposal.entidade : proposal?.nome;

  const confirm = () =>
    mutation.mutate(body, {
      onSuccess: () => setDone(true),
      onError: (error) => showDialog(resubmit ? "Não foi possível reenviar" : "Não foi possível enviar", getErrorMessage(error)),
    });

  if (done) {
    return (
      <SubmittedView
        testID="confirm-event-done"
        headline={direct ? "Evento publicado!" : resubmit ? "Proposta reenviada!" : "Proposta enviada!"}
        message={
          direct
            ? `"${body.titulo}" foi cadastrado já aprovado e aparece no feed.`
            : `"${body.titulo}" está na fila da CAEX. Você recebe uma notificação quando ela for analisada: se for aprovada, entra no feed; se faltar algo, a CAEX diz o quê.`
        }
        reachedStep={direct ? 3 : 1}
        onTrack={() => exit("track")}
        onHome={() => exit("home")}
      />
    );
  }

  return (
    <ConfirmLayout
      testID="confirm-event"
      title={resubmit ? "Confirmar reenvio" : "Confirmar envio"}
      intro="Confira os dados da proposta. Depois de enviada, ela só pode ser alterada se a CAEX pedir ajustes."
      confirmLabel={resubmit ? "Confirmar e reenviar à CAEX" : "Confirmar e enviar à CAEX"}
      isPending={mutation.isPending}
      onConfirm={confirm}
      onEdit={() => navigation.goBack()}
    >
      <PreviewCard title="Evento">
        <Text testID="confirm-event-title" className="text-lg font-extrabold text-slate-900">{body.titulo}</Text>
        <Text className="text-sm leading-5 text-slate-600">{body.descricao}</Text>
        <View className="gap-2.5 pt-1">
          {category && <Row Icon={Tag} label="Categoria" value={category} />}
          <Row Icon={Calendar} label="Data" value={schedule.date} />
          <Row Icon={Clock} label="Horário" value={schedule.time} />
          <Row Icon={body.modalidade === "online" ? MonitorPlay : MapPin} label="Local" value={body.local} />
          <Row Icon={Users} label="Vagas" value={body.capacidade != null ? `Até ${body.capacidade} participantes` : "Sem limite de vagas"} />
          {direction && <Row Icon={UserRound} label="Responsável" value={direction} />}
        </View>
      </PreviewCard>

      {sections.map((section) => (
        <PreviewCard key={section.title} title={section.title}>
          {section.rows.map((row) => (
            <View key={row.label} className="gap-0.5">
              <Text className="text-[11px] font-semibold text-slate-400">{row.label}</Text>
              <Text className="text-sm text-slate-700">{row.value}</Text>
            </View>
          ))}
        </PreviewCard>
      ))}
    </ConfirmLayout>
  );
}

// ---------- Publicação ----------

function PostConfirm({ navigation, draft, postId }: { navigation: Navigation; draft: PostDraft; postId: number | null }) {
  const { user } = useAuth();
  const mutation = useSubmitPost(postId);
  const [done, setDone] = useState(false);
  const exit = useExitAfterSubmit(navigation, done, "post");

  const resubmit = postId != null;
  // CAEX e administração publicam direto
  const direct = can(user, "event:review") && !resubmit;

  const confirm = () =>
    mutation.mutate(draft, {
      onSuccess: () => setDone(true),
      onError: (error) => showDialog("Não foi possível enviar", getErrorMessage(error)),
    });

  if (done) {
    return (
      <SubmittedView
        testID="confirm-post-done"
        headline={direct ? "Publicação no ar!" : resubmit ? "Publicação reenviada!" : "Publicação enviada!"}
        message={
          direct
            ? `"${draft.titulo.trim()}" já aparece no feed.`
            : `"${draft.titulo.trim()}" está na fila da CAEX. Você recebe uma notificação com a decisão: aprovada, ela entra no feed; se faltar algo, a CAEX diz o quê.`
        }
        reachedStep={direct ? 3 : 1}
        onTrack={() => exit("track")}
        onHome={() => exit("home")}
      />
    );
  }

  return (
    <ConfirmLayout
      testID="confirm-post"
      title={resubmit ? "Confirmar reenvio" : "Confirmar publicação"}
      intro={
        direct
          ? "É assim que a publicação vai aparecer no feed."
          : "É assim que a publicação vai aparecer no feed depois que a CAEX aprovar."
      }
      confirmLabel={direct ? "Confirmar e publicar" : resubmit ? "Confirmar e reenviar à CAEX" : "Confirmar e enviar à CAEX"}
      isPending={mutation.isPending}
      onConfirm={confirm}
      onEdit={() => navigation.goBack()}
    >
      <PreviewCard title="Prévia no feed">
        <View className="rounded-2xl bg-brand p-3">
          <PostCard post={draftToFeedPost(draft, user)} />
        </View>
        <Row Icon={Eye} label="Quem pode ver" value={VISIBILIDADE_LABEL[draft.visibilidade]} />
      </PreviewCard>
    </ConfirmLayout>
  );
}

// ---------- Saída depois do envio ----------

/**
 * Depois de enviado, voltar levaria ao formulário preenchido (e a um envio duplicado).
 * Então "voltar" passa a ir para o início, e os botões refazem a pilha a partir dele.
 */
function useExitAfterSubmit(navigation: Navigation, done: boolean, kind: SubmissionKind) {
  const leaving = useRef(false);

  const exit = (to: "track" | "home") => {
    leaving.current = true;
    navigation.reset({
      index: to === "track" ? 1 : 0,
      routes: to === "track" ? [{ name: "Main" }, { name: "MyEvents", params: { tab: kind } }] : [{ name: "Main" }],
    });
  };

  useEffect(() => {
    if (!done) return;
    return navigation.addListener("beforeRemove", (e) => {
      if (leaving.current) return;
      e.preventDefault();
      exit("home");
    });
    // exit só depende de navigation e kind, estáveis durante a tela
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [done, navigation]);

  return exit;
}

// ---------- Blocos ----------

const Row = ({ Icon, label, value }: { Icon: LucideIcon; label: string; value: string }) => (
  <View className="flex-row gap-3">
    <View className="size-8 items-center justify-center rounded-full bg-brand-soft">
      <Icon size={15} color={colors.brand} />
    </View>
    <View className="flex-1 gap-0.5">
      <Text className="text-[11px] font-semibold text-slate-400">{label}</Text>
      <Text className="text-sm text-slate-700">{value}</Text>
    </View>
  </View>
);

const PreviewCard = ({ title, children }: { title: string; children: ReactNode }) => (
  <View className="gap-3 rounded-2xl bg-white p-4 shadow-sm">
    <Text className="text-xs font-extrabold uppercase tracking-wide text-slate-400">{title}</Text>
    {children}
  </View>
);

interface ConfirmLayoutProps {
  testID: string;
  title: string;
  intro: string;
  confirmLabel: string;
  isPending: boolean;
  onConfirm: () => void;
  onEdit: () => void;
  children: ReactNode;
}

function ConfirmLayout({ testID, title, intro, confirmLabel, isPending, onConfirm, onEdit, children }: ConfirmLayoutProps) {
  return (
    <SafeAreaView testID={`${testID}-screen`} edges={["top", "bottom"]} className="flex-1 bg-white">
      <ScreenHeader title={title} onBack={onEdit} backTestID={`${testID}-back-button`} />
      <ScrollView className="bg-slate-50" contentContainerClassName="gap-4 px-4 pb-6 pt-4">
        <Text className="px-1 text-sm text-slate-500">{intro}</Text>
        {children}
      </ScrollView>
      <View className="gap-2 border-t border-slate-100 bg-white px-4 pb-2 pt-3">
        <Pressable
          testID={`${testID}-submit`}
          accessibilityRole="button"
          accessibilityState={{ busy: isPending, disabled: isPending }}
          disabled={isPending}
          onPress={onConfirm}
          className={`h-12 flex-row items-center justify-center gap-2 rounded-full bg-brand active:opacity-80 ${isPending ? "opacity-70" : ""}`}
        >
          {isPending && <ActivityIndicator size="small" color={colors.white} />}
          <Text className="text-sm font-semibold text-white">{isPending ? "Enviando..." : confirmLabel}</Text>
        </Pressable>
        <Pressable
          testID={`${testID}-edit`}
          accessibilityRole="button"
          disabled={isPending}
          onPress={onEdit}
          className="h-11 items-center justify-center rounded-full active:bg-slate-50"
        >
          <Text className="text-sm font-semibold text-slate-500">Voltar e editar</Text>
        </Pressable>
      </View>
    </SafeAreaView>
  );
}

const STEPS = ["Enviado", "Análise da CAEX", "No feed"] as const;

interface SubmittedViewProps {
  testID: string;
  headline: string;
  message: string;
  /** Até qual etapa já chegou (1 = enviado, 3 = já no feed). */
  reachedStep: 1 | 3;
  onTrack: () => void;
  onHome: () => void;
}

function SubmittedView({ testID, headline, message, reachedStep, onTrack, onHome }: SubmittedViewProps) {
  return (
    <SafeAreaView testID={testID} edges={["top", "bottom"]} className="flex-1 bg-white">
      <ScrollView contentContainerClassName="flex-grow items-center justify-center gap-6 px-8 py-10">
        <View className="size-20 items-center justify-center rounded-full bg-emerald-100">
          <CircleCheckBig size={40} color="#047857" />
        </View>
        <View className="items-center gap-2">
          <Text testID={`${testID}-headline`} className="text-center text-2xl font-extrabold text-slate-900">{headline}</Text>
          <Text className="text-center text-sm leading-5 text-slate-500">{message}</Text>
        </View>

        <View testID={`${testID}-steps`} className="w-full gap-3 rounded-2xl bg-slate-50 p-4">
          {STEPS.map((step, i) => {
            const reached = i + 1 <= reachedStep;
            const current = i + 1 === reachedStep + 1;
            return (
              <View key={step} className="flex-row items-center gap-3">
                <View
                  className={`size-7 items-center justify-center rounded-full ${
                    reached ? "bg-brand" : current ? "border-2 border-brand bg-white" : "border-2 border-slate-200 bg-white"
                  }`}
                >
                  {reached ? (
                    <Check size={14} color={colors.white} strokeWidth={3} />
                  ) : (
                    <Text className={`text-xs font-bold ${current ? "text-brand" : "text-slate-300"}`}>{i + 1}</Text>
                  )}
                </View>
                <Text className={`flex-1 text-sm ${reached ? "font-semibold text-slate-800" : current ? "font-semibold text-brand" : "text-slate-400"}`}>
                  {step}
                  {current ? " · agora" : ""}
                </Text>
              </View>
            );
          })}
        </View>
      </ScrollView>

      <View className="gap-2 px-4 pb-2">
        <Pressable
          testID={`${testID}-track`}
          accessibilityRole="button"
          onPress={onTrack}
          className="h-12 items-center justify-center rounded-full bg-brand active:opacity-80"
        >
          <Text className="text-sm font-semibold text-white">Acompanhar meus envios</Text>
        </Pressable>
        <Pressable
          testID={`${testID}-home`}
          accessibilityRole="button"
          onPress={onHome}
          className="h-11 items-center justify-center rounded-full active:bg-slate-50"
        >
          <Text className="text-sm font-semibold text-slate-500">Voltar ao início</Text>
        </Pressable>
      </View>
    </SafeAreaView>
  );
}
