import { useMemo, useState } from "react";
import type { ReactNode } from "react";
import { Alert, KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { MessageSquareWarning } from "lucide-react-native";
import { useAuth } from "@/features/auth/context/AuthContext";
import { can, isInstitutional, leaguesWith } from "@/features/auth/permissions";
import { POST_CATEGORIES } from "@/features/feed/types";
import type { PostVisibility } from "@/features/feed/types";
import { ErrorText, FormField, ImagePickerField, Label, OptionGroup } from "@/shared/components/form";
import { ScreenHeader } from "@/shared/components/ScreenHeader";
import type { RootScreenProps } from "@/navigation/types";
import {
  POST_CONTEUDO_MAX,
  POST_TITULO_MAX,
  VISIBILIDADE_LABEL,
  draftFromPost,
  emptyPostDraft,
  validatePostDraft,
} from "../draft";
import type { PostDraft, PostSubmission } from "../types";

const VISIBILITY_OPTIONS: { value: PostVisibility; label: string }[] = [
  { value: "public", label: VISIBILIDADE_LABEL.public },
  { value: "private", label: VISIBILIDADE_LABEL.private },
];

interface PostFormProps {
  navigation: RootScreenProps<"CreateEvent">["navigation"];
  /** Publicação sendo reenviada após ajustes; null = nova. */
  editing: PostSubmission | null;
  /** Escolha Evento | Publicação, exibida logo abaixo do cabeçalho. */
  kindSwitch?: ReactNode;
}

/**
 * RF05/RF06 - Nova publicação para o feed (ou reenvio após ajustes).
 * Estudantes publicam em nome da liga (cargo com PUBLICAR); professores e coordenadores, em nome próprio.
 */
export function PostForm({ navigation, editing, kindSwitch }: PostFormProps) {
  const { user } = useAuth();
  const leagues = leaguesWith(user, "PUBLICAR");
  // professor, coordenador, CAEX e administração publicam sem liga
  const requiresLeague = !isInstitutional(user) && !can(user, "event:review") && editing === null;
  const autoApprove = can(user, "event:review");

  const [draft, setDraft] = useState<PostDraft>(() => {
    if (editing) return draftFromPost(editing);
    const only = requiresLeague && leagues.length === 1 ? leagues[0] : null;
    return emptyPostDraft({ ligaId: only?.leagueId ?? null, ligaNome: only?.leagueName ?? null });
  });
  const [submitted, setSubmitted] = useState(false);
  const errors = useMemo(() => (submitted ? validatePostDraft(draft, { requiresLeague }) : {}), [submitted, draft, requiresLeague]);

  const set = <K extends keyof PostDraft>(field: K, value: PostDraft[K]) => setDraft((prev) => ({ ...prev, [field]: value }));

  const selectLeague = (id: string) => {
    const league = leagues.find((l) => String(l.leagueId) === id);
    if (league) setDraft((prev) => ({ ...prev, ligaId: league.leagueId, ligaNome: league.leagueName }));
  };

  const review = () => {
    setSubmitted(true);
    const found = validatePostDraft(draft, { requiresLeague });
    const count = Object.keys(found).length;
    if (count > 0) {
      Alert.alert("Revise a publicação", count === 1 ? "Há 1 campo pendente." : `Há ${count} campos pendentes.`);
      return;
    }
    navigation.navigate("ConfirmSubmission", { kind: "post", draft, postId: editing?.id });
  };

  const confirmLeave = () => {
    const touched = editing !== null || draft.titulo.trim() !== "" || draft.conteudo.trim() !== "" || draft.imagem !== null;
    if (!touched) return navigation.goBack();
    Alert.alert(editing ? "Descartar alterações?" : "Descartar publicação?", "O texto escrito será perdido.", [
      { text: "Continuar editando", style: "cancel" },
      { text: "Descartar", style: "destructive", onPress: () => navigation.goBack() },
    ]);
  };

  const leagueOptions = leagues.map((l) => ({ value: String(l.leagueId), label: l.leagueName }));

  return (
    <SafeAreaView testID="create-post-screen" edges={["top", "bottom"]} className="flex-1 bg-white">
      <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} className="flex-1">
        <ScreenHeader
          title={editing ? "Ajustar publicação" : kindSwitch ? "Criar" : "Nova publicação"}
          onBack={confirmLeave}
          backTestID="create-post-back-button"
        />
        {kindSwitch}

        <ScrollView className="bg-slate-50" contentContainerClassName="gap-4 px-4 pb-10 pt-4" keyboardShouldPersistTaps="handled">
          <View className="gap-1 px-1">
            <Text className="text-sm text-slate-500">
              {editing
                ? "Faça os ajustes pedidos pela CAEX e reenvie a publicação."
                : autoApprove
                  ? "Divulgue projetos, oportunidades e avisos. Como CAEX, sua publicação vai direto para o feed."
                  : "Divulgue projetos, oportunidades e avisos. A CAEX revisa antes de a publicação entrar no feed."}
            </Text>
            <Text className="text-xs text-slate-400">
              Campos marcados com <Text className="text-red-500">*</Text> são obrigatórios.
            </Text>
          </View>

          {editing?.caexNote && (
            <View testID="create-post-caex-note" className="flex-row gap-3 rounded-2xl border border-orange-200 bg-orange-50 p-4">
              <MessageSquareWarning size={18} color="#c2410c" />
              <View className="flex-1 gap-1">
                <Text className="text-xs font-bold uppercase tracking-wide text-orange-700">Ajustes pedidos pela CAEX</Text>
                <Text className="text-sm text-orange-800">{editing.caexNote}</Text>
              </View>
            </View>
          )}

          <View className="gap-4 rounded-2xl border border-slate-100 bg-white p-4">
            {editing ? (
              editing.leagueName && (
                <View className="gap-1.5">
                  <Label text="Publicando como" />
                  <Text className="text-sm font-semibold text-slate-600">{editing.leagueName}</Text>
                </View>
              )
            ) : requiresLeague ? (
              leagueOptions.length > 0 ? (
                <OptionGroup
                  testID="post-liga"
                  label="Publicar em nome de"
                  required
                  options={leagueOptions}
                  value={draft.ligaId != null ? String(draft.ligaId) : null}
                  error={errors.ligaId}
                  onChange={selectLeague}
                />
              ) : (
                <ErrorText message="Seu cargo não permite publicar por nenhuma liga." />
              )
            ) : null}

            <FormField
              testID="post-titulo"
              label="Título"
              required
              placeholder="Ex.: Inscrições abertas para o projeto de extensão"
              maxLength={POST_TITULO_MAX}
              value={draft.titulo}
              error={errors.titulo}
              onChangeText={(v) => set("titulo", v)}
            />
            <FormField
              testID="post-conteudo"
              label="Texto da publicação"
              required
              placeholder="Conte do que se trata, para quem é e como participar"
              multiline
              maxLength={POST_CONTEUDO_MAX}
              value={draft.conteudo}
              error={errors.conteudo}
              hint={`${draft.conteudo.length}/${POST_CONTEUDO_MAX} caracteres`}
              onChangeText={(v) => set("conteudo", v)}
            />
            <ImagePickerField
              testID="post-imagem"
              label="Imagem da publicação"
              value={draft.imagem}
              onChange={(uri) => set("imagem", uri)}
            />
            <OptionGroup
              testID="post-categoria"
              label="Categoria"
              required
              layout="row"
              options={POST_CATEGORIES.map((c) => ({ value: c, label: c }))}
              value={draft.categoria}
              error={errors.categoria}
              onChange={(v) => set("categoria", v)}
            />
            <OptionGroup
              testID="post-visibilidade"
              label="Quem pode ver"
              required
              options={VISIBILITY_OPTIONS}
              value={draft.visibilidade}
              onChange={(v) => set("visibilidade", v)}
            />
          </View>

          <Pressable
            testID="create-post-review-button"
            accessibilityRole="button"
            onPress={review}
            className="mt-2 h-12 w-full items-center justify-center rounded-full bg-brand active:opacity-80"
          >
            <Text className="text-sm font-semibold text-white">{editing ? "Revisar e reenviar" : "Revisar e publicar"}</Text>
          </Pressable>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
