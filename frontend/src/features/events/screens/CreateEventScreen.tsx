import { useMemo, useRef, useState } from "react";
import type { ComponentRef, ReactNode } from "react";
import { KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { CalendarPlus, Check, MessageSquareWarning, Newspaper } from "lucide-react-native";
import { colors } from "@/shared/theme/colors";
import type { RootScreenProps, SubmissionKind } from "@/navigation/types";
import { useAuth } from "@/features/auth/context/AuthContext";
import { can, isInstitutional, groupsWith } from "@/features/auth/permissions";
import { getErrorMessage } from "@/shared/api/errors";
import { StateView } from "@/shared/components/StateView";
import { ErrorText, FormField, ImagePickerField, Label, OptionGroup } from "@/shared/components/form";
import { ScreenHeader } from "@/shared/components/ScreenHeader";
import { Segmented } from "@/shared/components/Segmented";
import type { SegmentedItem } from "@/shared/components/Segmented";
import { PostForm } from "@/features/posts/components/PostForm";
import { usePost } from "@/features/posts/hooks/usePosts";
import {
  ABRANGENCIAS,
  APRESENTACAO_MAX,
  AREAS_TEMATICAS,
  ESPACOS,
  INVESTIMENTOS,
  LOCAIS,
  RECURSOS,
  TIPOS_EXTENSAO,
  TITULO_MAX,
  VAGAS,
  emptyProposal,
  maskCpf,
  maskCurrency,
  maskDate,
  maskPhone,
  maskTime,
  proposalFromSubmission,
  validateProposal,
} from "../proposal";
import { toEventoRequest } from "../mappers/eventoRequestMapper";
import type { EventProposal, ProposalErrors, ProposalField, YesNo } from "../proposal";
import { useEventCategories } from "../hooks/useEventCategories";
import { useSubmission } from "../hooks/useSubmissions";
import type { EventSubmission } from "../types";
import { showDialog } from "@/shared/components/dialog";

// ---------- Seções (usadas para rolar até o primeiro erro) ----------

type SectionId = "proponente" | "evento" | "certificacao" | "investimento" | "pecas" | "observacoes" | "lgpd";

const SECTION_ORDER: SectionId[] = ["proponente", "evento", "certificacao", "investimento", "pecas", "observacoes", "lgpd"];

const FIELD_SECTION: Partial<Record<ProposalField, SectionId>> = {
  certificado: "certificacao",
  cienteCertificado: "certificacao",
  outrosPapeis: "certificacao",
  investimento: "investimento",
  valor: "investimento",
  linkInscricao: "investimento",
  imagem: "pecas",
  linkPecas: "pecas",
  observacoes: "observacoes",
  lgpd: "lgpd",
};

const PROPONENTE_FIELDS: ProposalField[] = [
  "nome", "cpf", "email", "telefone", "lattes", "miniCurriculo", "isEntidade", "entidadeId", "entidade",
  "presidenteNome", "presidenteEmail", "presidenteTelefone", "presidenteCpf",
];

const sectionOf = (field: ProposalField): SectionId =>
  FIELD_SECTION[field] ?? (PROPONENTE_FIELDS.includes(field) ? "proponente" : "evento");

const YES_NO: { value: YesNo; label: string }[] = [
  { value: "sim", label: "Sim" },
  { value: "nao", label: "Não" },
];

const asOptions = (list: readonly string[]) => list.map((v) => ({ value: v, label: v }));

// ---------- Componentes do formulário ----------

interface SectionProps {
  id: SectionId;
  number: number;
  title: string;
  children: ReactNode;
  onMeasure: (id: SectionId, y: number) => void;
}

const Section = ({ id, number, title, children, onMeasure }: SectionProps) => (
  <View
    testID={`proposal-section-${id}`}
    onLayout={(e) => onMeasure(id, e.nativeEvent.layout.y)}
    className="gap-4 rounded-2xl border border-slate-100 bg-white p-4"
  >
    <View className="flex-row items-center gap-2.5">
      <View className="size-7 items-center justify-center rounded-full bg-brand-soft">
        <Text className="text-xs font-extrabold text-brand">{number}</Text>
      </View>
      <Text className="flex-1 text-sm font-extrabold uppercase tracking-wide text-slate-500">{title}</Text>
    </View>
    {children}
  </View>
);

interface AgreeBoxProps {
  label: string;
  checked: boolean;
  error?: string;
  testID: string;
  onToggle: () => void;
}

const AgreeBox = ({ label, checked, error, testID, onToggle }: AgreeBoxProps) => (
  <View className="gap-1.5">
    <Pressable
      testID={testID}
      accessibilityRole="checkbox"
      accessibilityState={{ checked }}
      onPress={onToggle}
      className={`flex-row items-start gap-3 rounded-xl border p-3.5 active:opacity-80 ${
        checked ? "border-brand bg-brand-soft" : error ? "border-red-300 bg-slate-50" : "border-slate-200 bg-slate-50"
      }`}
    >
      <View
        className={`mt-0.5 size-5 items-center justify-center rounded-md border-2 ${
          checked ? "border-brand bg-brand" : "border-slate-300 bg-white"
        }`}
      >
        {checked && <Check size={12} color={colors.white} strokeWidth={3} />}
      </View>
      <View className="flex-1 gap-1">
        <Text className="text-sm text-slate-500">
          {label}
          <Text className="text-red-500"> *</Text>
        </Text>
        <Text className={`text-xs font-semibold ${checked ? "text-brand" : "text-slate-400"}`}>Ciente</Text>
      </View>
    </Pressable>
    <ErrorText message={error} />
  </View>
);

// ---------- Tela ----------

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

type Navigation = RootScreenProps<"CreateEvent">["navigation"];

/** Os dois formulários ficam montados: trocar de aba não perde o que já foi preenchido. */
function NewSubmission({ navigation, initialKind }: { navigation: Navigation; initialKind?: SubmissionKind }) {
  const { user } = useAuth();
  const kinds = KIND_ITEMS.filter((k) => can(user, k.value === "event" ? "event:create" : "post:create"));
  const [kind, setKind] = useState<SubmissionKind>(() =>
    kinds.some((k) => k.value === initialKind) ? (initialKind as SubmissionKind) : (kinds[0]?.value ?? "event"),
  );

  const allows = (k: SubmissionKind) => kinds.length === 0 ? k === "event" : kinds.some((i) => i.value === k);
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

interface LoadingFormProps {
  title: string;
  isError: boolean;
  error: unknown;
  onRetry: () => void;
  onBack: () => void;
}

const LoadingForm = ({ title, isError, error, onRetry, onBack }: LoadingFormProps) => (
  <SafeAreaView testID="create-event-screen" edges={["top", "bottom"]} className="flex-1 bg-white">
    <ScreenHeader title={title} onBack={onBack} backTestID="create-event-back-button" />
    <StateView
      testID="create-event-state-view"
      state={isError ? "error" : "loading"}
      errorMessage={getErrorMessage(error)}
      emptyMessage=""
      onRetry={onRetry}
    />
  </SafeAreaView>
);

/** Reenvio de evento: espera carregar para montar o formulário já preenchido. */
function EditEvent({ navigation, eventId }: { navigation: Navigation; eventId: number }) {
  const query = useSubmission(eventId);
  if (!query.data) {
    return (
      <LoadingForm
        title="Ajustar proposta"
        isError={query.isError}
        error={query.error}
        onRetry={() => void query.refetch()}
        onBack={() => navigation.goBack()}
      />
    );
  }
  return <ProposalForm navigation={navigation} editing={query.data} />;
}

function EditPost({ navigation, postId }: { navigation: Navigation; postId: number }) {
  const query = usePost(postId);
  if (!query.data) {
    return (
      <LoadingForm
        title="Ajustar publicação"
        isError={query.isError}
        error={query.error}
        onRetry={() => void query.refetch()}
        onBack={() => navigation.goBack()}
      />
    );
  }
  return <PostForm navigation={navigation} editing={query.data} />;
}

interface ProposalFormProps {
  navigation: Navigation;
  /** Evento sendo reenviado após ajustes; null = nova proposta. */
  editing: EventSubmission | null;
  /** Escolha Evento | Publicação, exibida logo abaixo do cabeçalho. */
  kindSwitch?: ReactNode;
}

function ProposalForm({ navigation, editing, kindSwitch }: ProposalFormProps) {
  const { user } = useAuth();
  const categories = useEventCategories();

  // RF27: estudante só cria pela entidade em que preside (cargo com CRIAR_EVENTO);
  // professor e coordenador podem criar sem entidade.
  const institutional = isInstitutional(user);
  const groups = groupsWith(user, "CRIAR_EVENTO");
  const requiresGroup = !institutional;
  // No reenvio a entidade do evento não muda
  const groupLocked = editing !== null;

  const [form, setForm] = useState<EventProposal>(() => {
    const prefill: Partial<EventProposal> = { nome: user?.name ?? "", email: user?.email ?? "" };
    if (editing) return proposalFromSubmission(editing, prefill);
    if (requiresGroup) {
      // Evento de estudante é sempre de uma entidade (a entidade); com uma entidade só, já vem escolhida
      const only = groups.length === 1 ? groups[0] : null;
      Object.assign(prefill, { isEntidade: "sim", entidadeId: only?.groupId ?? null, entidade: only?.groupName ?? "" });
    }
    return emptyProposal(prefill);
  });
  const [submitted, setSubmitted] = useState(false);
  const scrollRef = useRef<ComponentRef<typeof ScrollView>>(null);
  const sectionY = useRef<Partial<Record<SectionId, number>>>({});

  const mustPickGroup = requiresGroup && !groupLocked;
  const rules = useMemo(() => ({ requiresGroup: mustPickGroup }), [mustPickGroup]);
  const errors: ProposalErrors = useMemo(
    () => (submitted ? validateProposal(form, rules) : {}),
    [submitted, form, rules],
  );

  const set = <K extends ProposalField>(field: K, value: EventProposal[K]) =>
    setForm((prev) => ({ ...prev, [field]: value }));

  /** Liga um campo de texto ao estado, com máscara opcional. */
  const bind = (field: ProposalField, mask?: (v: string) => string) => ({
    value: form[field] as string,
    error: errors[field],
    onChangeText: (v: string) => set(field, (mask ? mask(v) : v) as never),
  });

  const toggleRecurso = (r: string) =>
    set("recursos", form.recursos.includes(r) ? form.recursos.filter((x) => x !== r) : [...form.recursos, r]);

  const selectGroup = (id: string) => {
    const group = groups.find((l) => String(l.groupId) === id);
    if (group) setForm((prev) => ({ ...prev, entidadeId: group.groupId, entidade: group.groupName }));
  };

  const setIsEntidade = (v: YesNo) =>
    // ao dizer que não é de entidade, o evento deixa de ser vinculado a uma entidade
    setForm((prev) => ({ ...prev, isEntidade: v, ...(v === "nao" && { entidadeId: null }) }));

  const measure = (id: SectionId, y: number) => {
    sectionY.current[id] = y;
  };

  /** Valida e leva para a tela de confirmação; o envio de fato acontece lá. */
  const review = () => {
    setSubmitted(true);
    const found = validateProposal(form, rules);
    const fields = Object.keys(found) as ProposalField[];

    if (fields.length > 0) {
      const firstSection = SECTION_ORDER.find((s) => fields.some((f) => sectionOf(f) === s));
      const y = firstSection ? sectionY.current[firstSection] : undefined;
      if (y !== undefined) scrollRef.current?.scrollTo({ y: Math.max(0, y - 12), animated: true });
      showDialog(
        "Revise a proposta",
        fields.length === 1 ? "Há 1 campo pendente ou inválido." : `Há ${fields.length} campos pendentes ou inválidos.`,
      );
      return;
    }

    navigation.navigate("ConfirmSubmission", { kind: "event", body: toEventoRequest(form), eventId: editing?.id });
  };

  const confirmLeave = () => {
    const touched = editing !== null || form.titulo.trim() !== "" || form.apresentacao.trim() !== "" || form.cpf !== "";
    if (!touched) return navigation.goBack();
    showDialog(editing ? "Descartar alterações?" : "Descartar proposta?", "Os dados preenchidos serão perdidos.", [
      { text: "Continuar editando", style: "cancel" },
      { text: "Descartar", style: "destructive", onPress: () => navigation.goBack() },
    ]);
  };

  const needsEspacoDetalhe = form.espaco === "Laboratório (especificar)" || form.espaco === "Outro";
  const groupOptions = groups.map((l) => ({ value: String(l.groupId), label: l.groupName }));
  const categoryOptions = categories.map((c) => ({ value: String(c.id), label: c.name }));

  return (
    <SafeAreaView testID="create-event-screen" edges={["top", "bottom"]} className="flex-1 bg-white">
      <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} className="flex-1">
        <ScreenHeader
          title={editing ? "Ajustar proposta" : kindSwitch ? "Criar" : "Proposta de evento"}
          onBack={confirmLeave}
          backTestID="create-event-back-button"
        />
        {kindSwitch}

        <ScrollView
          ref={scrollRef}
          className="bg-slate-50"
          contentContainerClassName="gap-4 px-4 pb-10 pt-4"
          keyboardShouldPersistTaps="handled"
        >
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

          {/* 1. PROPONENTE */}
          <Section id="proponente" number={1} title="Informações sobre o proponente" onMeasure={measure}>
            <FormField testID="proposal-nome" label="Nome completo" required placeholder="Seu nome completo" autoComplete="name" {...bind("nome")} />
            <FormField testID="proposal-cpf" label="CPF" required placeholder="000.000.000-00" keyboardType="number-pad" {...bind("cpf", maskCpf)} />
            <FormField
              testID="proposal-email"
              label="E-mail"
              required
              placeholder="nome@ucsal.edu.br"
              keyboardType="email-address"
              autoCapitalize="none"
              autoComplete="email"
              {...bind("email")}
            />
            <FormField testID="proposal-telefone" label="Telefone para contato" required placeholder="(71) 90000-0000" keyboardType="phone-pad" {...bind("telefone", maskPhone)} />
            <FormField
              testID="proposal-lattes"
              label="Link do Lattes"
              required
              placeholder="http://lattes.cnpq.br/..."
              keyboardType="url"
              autoCapitalize="none"
              {...bind("lattes")}
            />
            <FormField testID="proposal-mini-curriculo" label="Mini currículo" required placeholder="Formação, atuação e experiências relevantes" multiline {...bind("miniCurriculo")} />

            {/* Estudante: o evento é sempre da entidade que ele preside, então a pergunta não se aplica */}
            {!requiresGroup && (
              <OptionGroup
                testID="proposal-is-entidade"
                label="É um evento de alguma entidade estudantil? (Ligas, Atléticas, DAs, CAs, DCE)"
                required
                layout="row"
                options={YES_NO}
                value={form.isEntidade}
                error={errors.isEntidade}
                onChange={(v) => (groupLocked ? undefined : setIsEntidade(v))}
              />
            )}

            {form.isEntidade === "sim" && (
              <View className="gap-4 rounded-xl border border-dashed border-slate-200 p-3.5">
                {groupLocked ? (
                  <View testID="proposal-entidade-fixa" className="gap-1.5">
                    <Label text="Entidade responsável" />
                    <Text className="text-sm font-semibold text-slate-600">{editing?.groupName ?? form.entidade}</Text>
                  </View>
                ) : requiresGroup ? (
                  groupOptions.length > 0 ? (
                    <OptionGroup
                      testID="proposal-entidade"
                      label="Entidade responsável pelo evento"
                      required
                      options={groupOptions}
                      value={form.entidadeId != null ? String(form.entidadeId) : null}
                      error={errors.entidadeId}
                      onChange={selectGroup}
                    />
                  ) : (
                    <ErrorText message="Seu cargo não permite cadastrar eventos por nenhuma entidade." />
                  )
                ) : (
                  <FormField
                    testID="proposal-entidade"
                    label="Qual entidade estudantil?"
                    required
                    placeholder="Ex.: Liga Acadêmica de ..."
                    {...bind("entidade")}
                  />
                )}
                <FormField testID="proposal-presidente-nome" label="Nome do presidente da entidade" placeholder="Nome completo" {...bind("presidenteNome")} />
                <FormField
                  testID="proposal-presidente-email"
                  label="E-mail do presidente"
                  placeholder="email@exemplo.com"
                  keyboardType="email-address"
                  autoCapitalize="none"
                  {...bind("presidenteEmail")}
                />
                <FormField
                  testID="proposal-presidente-telefone"
                  label="Telefone do presidente"
                  placeholder="(71) 90000-0000"
                  keyboardType="phone-pad"
                  {...bind("presidenteTelefone", maskPhone)}
                />
                <FormField
                  testID="proposal-presidente-cpf"
                  label="CPF do presidente"
                  placeholder="000.000.000-00"
                  keyboardType="number-pad"
                  {...bind("presidenteCpf", maskCpf)}
                />
              </View>
            )}
          </Section>

          {/* 2. EVENTO */}
          <Section id="evento" number={2} title="Informações sobre o evento" onMeasure={measure}>
            <FormField
              testID="proposal-titulo"
              label="2.1 - Título do evento"
              required
              placeholder="Digite o título do evento"
              maxLength={TITULO_MAX}
              {...bind("titulo")}
            />
            {categoryOptions.length > 0 ? (
              <OptionGroup
                testID="proposal-categoria"
                label="Categoria do evento"
                required
                layout="row"
                options={categoryOptions}
                value={form.categoriaId != null ? String(form.categoriaId) : null}
                error={errors.categoriaId}
                onChange={(v) => set("categoriaId", Number(v))}
              />
            ) : (
              <View className="gap-1.5">
                <Label text="Categoria do evento" required />
                <ErrorText message={errors.categoriaId ?? "Nenhuma categoria disponível. Tente novamente em instantes."} />
              </View>
            )}
            <FormField
              testID="proposal-caracterizacao"
              label="2.2 - Caracterização da Atividade de Extensão"
              required
              placeholder="Descreva a natureza da atividade de extensão"
              multiline
              {...bind("caracterizacao")}
            />
            <OptionGroup
              testID="proposal-area"
              label="2.3 - Área temática de extensão"
              required
              options={asOptions(AREAS_TEMATICAS)}
              value={form.area}
              error={errors.area}
              onChange={(v) => set("area", v)}
            />
            <OptionGroup
              testID="proposal-abrangencia"
              label="2.4 - Abrangência do evento"
              required
              layout="row"
              options={asOptions(ABRANGENCIAS)}
              value={form.abrangencia}
              error={errors.abrangencia}
              onChange={(v) => set("abrangencia", v)}
            />
            <OptionGroup
              testID="proposal-tipo-extensao"
              label="2.5 - Tipo de evento de Extensão"
              required
              options={asOptions(TIPOS_EXTENSAO)}
              value={form.tipoExtensao}
              error={errors.tipoExtensao}
              onChange={(v) => set("tipoExtensao", v)}
            />
            <FormField
              testID="proposal-apresentacao"
              label="2.6 - Apresentação do evento (breve descrição, até 10 linhas)"
              required
              placeholder="Apresente o evento em poucas linhas"
              multiline
              maxLength={APRESENTACAO_MAX}
              hint={`${form.apresentacao.length}/${APRESENTACAO_MAX} caracteres`}
              {...bind("apresentacao")}
            />
            <OptionGroup
              testID="proposal-publicar-site"
              label="2.7 - Gostaria de publicar esse texto no site?"
              required
              layout="row"
              options={YES_NO}
              value={form.publicarSite}
              error={errors.publicarSite}
              onChange={(v) => set("publicarSite", v)}
            />
            <FormField testID="proposal-objetivo-geral" label="2.8 - Objetivo Geral" required placeholder="Qual o principal objetivo do evento?" multiline {...bind("objetivoGeral")} />
            <FormField
              testID="proposal-objetivos-especificos"
              label="Objetivos Específicos"
              required
              placeholder="Liste os objetivos específicos"
              multiline
              {...bind("objetivosEspecificos")}
            />
            <FormField testID="proposal-publico-alvo" label="2.9 - Público Alvo" required placeholder="Ex.: Estudantes de Computação" multiline {...bind("publicoAlvo")} />

            <OptionGroup
              testID="proposal-local"
              label="2.10 - Local"
              required
              options={asOptions(LOCAIS)}
              value={form.local}
              error={errors.local}
              onChange={(v) => set("local", v)}
            />
            {form.local === "Outro" && (
              <FormField testID="proposal-local-outro" label="Especifique o local" required placeholder="Endereço ou nome do local" {...bind("localOutro")} />
            )}

            <OptionGroup
              testID="proposal-espaco"
              label="2.11 - Espaço para realização (preferencialmente)"
              required
              options={asOptions(ESPACOS)}
              value={form.espaco}
              error={errors.espaco}
              onChange={(v) => set("espaco", v)}
            />
            {needsEspacoDetalhe && (
              <FormField
                testID="proposal-espaco-detalhe"
                label={form.espaco === "Outro" ? "Especifique o espaço" : "Especifique o laboratório"}
                required
                placeholder={form.espaco === "Outro" ? "Descreva o espaço" : "Ex.: Laboratório de Redes"}
                {...bind("espacoDetalhe")}
              />
            )}
            <FormField
              testID="proposal-quantidade-espacos"
              label="2.12 - Especifique a quantidade (salas, laboratórios, etc.)"
              placeholder="Ex.: 2 salas de aula"
              {...bind("quantidadeEspacos")}
            />

            <OptionGroup
              testID="proposal-vagas"
              label="2.13 - Vagas (quantitativo esperado de participantes)"
              required
              options={asOptions(VAGAS)}
              value={form.vagas}
              error={errors.vagas}
              onChange={(v) => set("vagas", v)}
            />

            <OptionGroup
              testID="proposal-recursos"
              label="2.14 - Recursos Materiais e Audiovisuais"
              required
              multiple
              layout="row"
              options={asOptions(RECURSOS)}
              value={form.recursos}
              error={errors.recursos}
              onChange={toggleRecurso}
            />
            {form.recursos.includes("Outro") && (
              <FormField testID="proposal-recursos-outro" label="Quais outros recursos?" required placeholder="Ex.: Quadro branco, extensão" {...bind("recursosOutro")} />
            )}

            <View className="flex-row gap-3">
              <FormField
                testID="proposal-inicio"
                className="flex-1"
                label="2.15 - Início do evento"
                required
                placeholder="dd/mm/aaaa"
                keyboardType="number-pad"
                {...bind("inicio", maskDate)}
              />
              <FormField
                testID="proposal-hora-inicio"
                className="w-28"
                label="Horário"
                required
                placeholder="hh:mm"
                keyboardType="number-pad"
                {...bind("horaInicio", maskTime)}
              />
            </View>
            <View className="flex-row gap-3">
              <FormField
                testID="proposal-termino"
                className="flex-1"
                label="Término do evento"
                required
                placeholder="dd/mm/aaaa"
                keyboardType="number-pad"
                {...bind("termino", maskDate)}
              />
              <FormField
                testID="proposal-hora-termino"
                className="w-28"
                label="Horário"
                required
                placeholder="hh:mm"
                keyboardType="number-pad"
                {...bind("horaTermino", maskTime)}
              />
            </View>
            <FormField
              testID="proposal-dias-horarios"
              label="2.16 - Dias e horários"
              required
              placeholder="Ex.: Dia 23/02 das 08h às 12h"
              multiline
              {...bind("diasHorarios")}
            />
            <FormField
              testID="proposal-programacao"
              label="2.17 - Programação (temas que serão trabalhados)"
              required
              placeholder="Descreva os temas e a sequência das atividades"
              multiline
              {...bind("programacao")}
            />
          </Section>

          {/* 3. CERTIFICAÇÃO */}
          <Section id="certificacao" number={3} title="Certificação" onMeasure={measure}>
            <OptionGroup
              testID="proposal-certificado"
              label="Será necessário emissão de certificado para ouvintes e palestrantes?"
              required
              layout="row"
              options={YES_NO}
              value={form.certificado}
              error={errors.certificado}
              onChange={(v) => set("certificado", v)}
            />
            <AgreeBox
              testID="proposal-ciente-certificado"
              label="3.1 - O certificado é emitido pela UCSal, por meio digital, para quem teve 75% de frequência."
              checked={form.cienteCertificado}
              error={errors.cienteCertificado}
              onToggle={() => set("cienteCertificado", !form.cienteCertificado)}
            />
            <FormField
              testID="proposal-outros-papeis"
              label="3.2 - Quais outros papéis serão certificados, além do ouvinte?"
              placeholder="Ex.: Palestrante, monitor, organizador"
              multiline
              {...bind("outrosPapeis")}
            />
          </Section>

          {/* 4. INVESTIMENTO */}
          <Section id="investimento" number={4} title="Investimento" onMeasure={measure}>
            <OptionGroup
              testID="proposal-investimento"
              label="4.1 - O evento será"
              required
              layout="row"
              options={asOptions(INVESTIMENTOS)}
              value={form.investimento}
              error={errors.investimento}
              onChange={(v) => set("investimento", v)}
            />
            {form.investimento === "Pago" && (
              <FormField
                testID="proposal-valor"
                label="4.2 - Qual valor será cobrado?"
                required
                placeholder="R$ 0,00"
                keyboardType="number-pad"
                {...bind("valor", maskCurrency)}
              />
            )}
            <FormField
              testID="proposal-link-inscricao"
              label="4.3 - Link para inscrição no evento"
              required
              placeholder="https://..."
              keyboardType="url"
              autoCapitalize="none"
              {...bind("linkInscricao")}
            />
          </Section>

          {/* 5. PEÇAS PUBLICITÁRIAS */}
          <Section id="pecas" number={5} title="Peças publicitárias" onMeasure={measure}>
            <ImagePickerField
              testID="proposal-imagem"
              label="Imagem de capa do evento"
              value={form.imagem || null}
              onChange={(uri) => set("imagem", uri ?? "")}
            />
            <FormField
              testID="proposal-link-pecas"
              label="5.1 - Link (drive) com as peças de divulgação"
              placeholder="https://drive.google.com/..."
              keyboardType="url"
              autoCapitalize="none"
              {...bind("linkPecas")}
            />
          </Section>

          {/* 6. OBSERVAÇÕES */}
          <Section id="observacoes" number={6} title="Outras observações relevantes" onMeasure={measure}>
            <FormField
              testID="proposal-observacoes"
              label="Observações relevantes sobre o evento"
              placeholder="Algo mais que a CAEX deva saber?"
              multiline
              {...bind("observacoes")}
            />
          </Section>

          {/* 7. LGPD */}
          <Section id="lgpd" number={7} title="Autorização LGPD" onMeasure={measure}>
            <AgreeBox
              testID="proposal-lgpd"
              label="Declaro que li e concordo com a coleta e o tratamento dos meus dados pessoais pela UCSal (CAEX), nos termos da LGPD (Lei nº 13.709/2018)."
              checked={form.lgpd}
              error={errors.lgpd}
              onToggle={() => set("lgpd", !form.lgpd)}
            />
          </Section>

          <Pressable
            testID="create-event-publish-button"
            accessibilityRole="button"
            onPress={review}
            className={`mt-2 h-12 w-full flex-row items-center justify-center gap-2 rounded-full bg-brand active:opacity-80 ${
              form.lgpd ? "" : "opacity-60"
            }`}
          >
            <Text className="text-sm font-semibold text-white">
              {editing ? "Revisar e reenviar" : "Revisar e enviar"}
            </Text>
          </Pressable>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
