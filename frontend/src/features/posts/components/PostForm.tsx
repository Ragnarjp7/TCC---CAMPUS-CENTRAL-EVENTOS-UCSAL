import { useMemo, useState } from "react";
import type { ReactNode } from "react";
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { MessageSquareWarning } from "lucide-react-native";
import { useAuth } from "@/features/auth/context/AuthContext";
import { can, isInstitutional, groupsWith } from "@/features/auth/permissions";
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
import { showDialog } from "@/shared/components/dialog";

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
 * Estudantes publicam em nome da entidade (cargo com PUBLICAR); professores e coordenadores, em nome próprio.
 */
export function PostForm({ navigation, editing, kindSwitch }: PostFormProps) {
  const { user } = useAuth();
  const groups = groupsWith(user, "PUBLICAR");
  // professor, coordenador, CAEX e administração publicam sem entidade
  const requiresGroup = !isInstitutional(user) && !can(user, "event:review") && editing === null;
  const autoApprove = can(user, "event:review");

  const [draft, setDraft] = useState<PostDraft>(() => {
    if (editing) return draftFromPost(editing);
    const only = requiresGroup && groups.length === 1 ? groups[0] : null;
    return emptyPostDraft({ entidadeId: only?.groupId ?? null, entidadeNome: only?.groupName ?? null });
  });
  const [submitted, setSubmitted] = useState(false);
  const errors = useMemo(() => (submitted ? validatePostDraft(draft, { requiresGroup }) : {}), [submitted, draft, requiresGroup]);

  const set = <K extends keyof PostDraft>(field: K, value: PostDraft[K]) => setDraft((prev) => ({ ...prev, [field]: value }));

  const selectGroup = (id: string) => {
    const group = groups.find((l) => String(l.groupId) === id);
    if (group) setDraft((prev) => ({ ...prev, entidadeId: group.groupId, entidadeNome: group.groupName }));
  };

  const review = () => {
    setSubmitted(true);
    const found = validatePostDraft(draft, { requiresGroup });
    const count = Object.keys(found).length;
    if (count > 0) {
      showDialog("Revise a publicação", count === 1 ? "Há 1 campo pendente." : `Há ${count} campos pendentes.`);
      return;
    }
    navigation.navigate("ConfirmSubmission", { kind: "post", draft, postId: editing?.id });
  };

  const confirmLeave = () => {
    const touched = editing !== null || draft.titulo.trim() !== "" || draft.conteudo.trim() !== "" || draft.imagem !== null;
    if (!touched) return navigation.goBack();
    showDialog(editing ? "Descartar alterações?" : "Descartar publicação?", "O texto escrito será perdido.", [
      { text: "Continuar editando", style: "cancel" },
      { text: "Descartar", style: "destructive", onPress: () => navigation.goBack() },
    ]);
  };

  const groupOptions = groups.map((l) => ({ value: String(l.groupId), label: l.groupName }));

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
              editing.groupName && (
                <View className="gap-1.5">
                  <Label text="Publicando como" />
                  <Text className="text-sm font-semibold text-slate-600">{editing.groupName}</Text>
                </View>
              )
            ) : requiresGroup ? (
              groupOptions.length > 0 ? (
                <OptionGroup
                  testID="post-entidade"
                  label="Publicar em nome de"
                  required
                  options={groupOptions}
                  value={draft.entidadeId != null ? String(draft.entidadeId) : null}
                  error={errors.entidadeId}
                  onChange={selectGroup}
                />
              ) : (
                <ErrorText message="Seu cargo não permite publicar por nenhuma entidade." />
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
