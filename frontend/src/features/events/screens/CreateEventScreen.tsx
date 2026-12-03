import { useState } from "react";
import type { ReactNode } from "react";
import { View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { CalendarPlus, Newspaper } from "lucide-react-native";
import type { RootScreenProps, SubmissionKind } from "@/navigation/types";
import { useAuth } from "@/features/auth/context/AuthContext";
import { can } from "@/features/auth/permissions";
import { PostForm } from "@/features/posts/components/PostForm";
import { usePost } from "@/features/posts/hooks/usePosts";
import { getErrorMessage } from "@/shared/api/errors";
import { ScreenHeader } from "@/shared/components/ScreenHeader";
import { Segmented } from "@/shared/components/Segmented";
import type { SegmentedItem } from "@/shared/components/Segmented";
import { StateView } from "@/shared/components/StateView";
import { ProposalForm } from "../components/proposal/ProposalForm";
import { useSubmission } from "../hooks/useSubmissions";

type Navigation = RootScreenProps<"CreateEvent">["navigation"];

const KIND_ITEMS: SegmentedItem<SubmissionKind>[] = [
  { value: "event", label: "Evento", icon: CalendarPlus },
  { value: "post", label: "Publicação", icon: Newspaper },
];

/**
 * Tela "Criar": no topo o usuário escolhe entre propor um evento (RF27) ou fazer uma publicação (RF05/RF06).
 * Com `eventId` ou `postId` na rota, é o reenvio após a CAEX pedir ajustes (sem a escolha).
 * Em todos os casos, "Revisar e enviar" leva à tela de confirmação antes de mandar para a CAEX.
 */
export default function CreateEventScreen({ navigation, route }: RootScreenProps<"CreateEvent">) {
  const eventId = route.params?.eventId ?? null;
  const postId = route.params?.postId ?? null;

  if (postId != null) return <EditPost navigation={navigation} postId={postId} />;
  if (eventId != null) return <EditEvent navigation={navigation} eventId={eventId} />;
  return <NewSubmission navigation={navigation} initialKind={route.params?.kind} />;
}

/** Os dois formulários ficam montados: trocar de aba não perde o que já foi preenchido. */
function NewSubmission({ navigation, initialKind }: { navigation: Navigation; initialKind?: SubmissionKind }) {
  const { user } = useAuth();
  const kinds = KIND_ITEMS.filter((k) => can(user, k.value === "event" ? "event:create" : "post:create"));
  const [kind, setKind] = useState<SubmissionKind>(() =>
    kinds.some((k) => k.value === initialKind) ? (initialKind as SubmissionKind) : (kinds[0]?.value ?? "event"),
  );

  const allows = (k: SubmissionKind) => (kinds.length === 0 ? k === "event" : kinds.some((i) => i.value === k));
  const switcher =
    kinds.length > 1 ? (
      <View className="px-5 pb-3">
        <Segmented testID="create-kind" items={kinds} value={kind} onChange={setKind} />
      </View>
    ) : null;

  return (
    <View className="flex-1 bg-white">
      {allows("event") && (
        <View className="flex-1" style={{ display: kind === "event" ? "flex" : "none" }}>
          <ProposalForm navigation={navigation} editing={null} kindSwitch={switcher} />
        </View>
      )}
      {allows("post") && (
        <View className="flex-1" style={{ display: kind === "post" ? "flex" : "none" }}>
          <PostForm navigation={navigation} editing={null} kindSwitch={switcher} />
        </View>
      )}
    </View>
  );
}

interface WhenLoadedProps<T> {
  navigation: Navigation;
  title: string;
  query: { data: T | undefined; isError: boolean; error: unknown; refetch: () => unknown };
  children: (data: T) => ReactNode;
}

/** Reenvio: espera carregar para montar o formulário já preenchido. */
function WhenLoaded<T>({ navigation, title, query, children }: WhenLoadedProps<T>) {
  if (query.data !== undefined) return <>{children(query.data)}</>;
  return (
    <SafeAreaView testID="create-event-screen" edges={["top", "bottom"]} className="flex-1 bg-white">
      <ScreenHeader title={title} onBack={() => navigation.goBack()} backTestID="create-event-back-button" />
      <StateView
        testID="create-event-state-view"
        state={query.isError ? "error" : "loading"}
        errorMessage={getErrorMessage(query.error)}
        emptyMessage=""
        onRetry={() => void query.refetch()}
      />
    </SafeAreaView>
  );
}

function EditEvent({ navigation, eventId }: { navigation: Navigation; eventId: number }) {
  return (
    <WhenLoaded navigation={navigation} title="Ajustar proposta" query={useSubmission(eventId)}>
      {(submission) => <ProposalForm navigation={navigation} editing={submission} />}
    </WhenLoaded>
  );
}

function EditPost({ navigation, postId }: { navigation: Navigation; postId: number }) {
  return (
    <WhenLoaded navigation={navigation} title="Ajustar publicação" query={usePost(postId)}>
      {(post) => <PostForm navigation={navigation} editing={post} />}
    </WhenLoaded>
  );
}
