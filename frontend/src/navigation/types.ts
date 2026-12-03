import type { BottomTabScreenProps } from "@react-navigation/bottom-tabs";
import type { CompositeScreenProps, NavigatorScreenParams } from "@react-navigation/native";
import type { NativeStackScreenProps } from "@react-navigation/native-stack";
import type { CampusEvent, EventoRequestDTO } from "@/features/events/types";
import type { PostDraft } from "@/features/posts/types";

export type TabParamList = {
  Início: undefined;
  Perfil: undefined;
  Notificações: undefined;
};

/** O que o usuário está enviando para a CAEX. */
export type SubmissionKind = "event" | "post";

/** Dados já validados que a tela de confirmação mostra antes de enviar. */
export type ConfirmSubmissionParams =
  | { kind: "event"; body: EventoRequestDTO; /** reenvio após ajustes */ eventId?: number }
  | { kind: "post"; draft: PostDraft; /** reenvio após ajustes */ postId?: number };

export type RootStackParamList = {
  Splash: undefined;
  Login: undefined;
  Onboarding: undefined;
  Main: NavigatorScreenParams<TabParamList> | undefined;
  /** `event` é opcional: serve só para exibir na hora enquanto a tela busca pelo id. */
  EventDetail: { eventId: number; event?: CampusEvent };
  Certificates: undefined;
  Menu: undefined;
  /** RF05 - Estudante edita nome, descrição e foto do perfil. */
  EditProfile: undefined;
  /** Senha e Segurança: troca da própria senha. */
  Security: undefined;
  /**
   * Tela "Criar": evento ou publicação (escolha no topo).
   * Com `eventId`/`postId`: reenvio após a CAEX pedir ajustes (sem a escolha).
   */
  CreateEvent: { eventId?: number; postId?: number; kind?: SubmissionKind } | undefined;
  /** Revisão final antes de enviar à CAEX, e o aviso de envio concluído. */
  ConfirmSubmission: ConfirmSubmissionParams;
  /** RF27 - Eventos e publicações do usuário e a situação de cada um na análise da CAEX. */
  MyEvents: { tab?: SubmissionKind } | undefined;
  /** RF29 - Fila de análise da CAEX (eventos e publicações). */
  ReviewQueue: { tab?: SubmissionKind } | undefined;
  /** RF29 - Análise de um evento pela CAEX. */
  ReviewEvent: { eventId: number };
  /** Análise de uma publicação pela CAEX (ou acompanhamento pelo autor). */
  ReviewPost: { postId: number };
  Placeholder: { title: string };
};

export type RootScreenProps<T extends keyof RootStackParamList> = NativeStackScreenProps<RootStackParamList, T>;

export type TabScreenProps<T extends keyof TabParamList> = CompositeScreenProps<
  BottomTabScreenProps<TabParamList, T>,
  NativeStackScreenProps<RootStackParamList>
>;

declare global {
  namespace ReactNavigation {
    interface RootParamList extends RootStackParamList {}
  }
}
