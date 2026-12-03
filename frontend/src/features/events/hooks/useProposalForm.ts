import { useMemo, useRef, useState } from "react";
import type { ComponentRef } from "react";
import type { ScrollView } from "react-native";
import { useAuth } from "@/features/auth/context/AuthContext";
import { groupsWith, isInstitutional } from "@/features/auth/permissions";
import { showDialog } from "@/shared/components/dialog";
import type { RootScreenProps } from "@/navigation/types";
import { toEventoRequest } from "../mappers/eventoRequestMapper";
import { emptyProposal, proposalFromSubmission, validateProposal } from "../proposal";
import type { EventProposal, ProposalErrors, ProposalField, YesNo } from "../proposal";
import { firstSectionWithError } from "../proposalSections";
import type { SectionId } from "../proposalSections";
import type { EventSubmission } from "../types";

type Navigation = RootScreenProps<"CreateEvent">["navigation"];

/**
 * Estado e regras do formulário de proposta (RF27): preenchimento inicial, validação,
 * escolha da entidade, rolagem até o primeiro erro e saída com confirmação.
 * As seções só desenham; tudo o que decide fica aqui.
 */
export function useProposalForm(navigation: Navigation, editing: EventSubmission | null) {
  const { user } = useAuth();

  // RF27: estudante só cria pela entidade em que preside (cargo com CRIAR_EVENTO);
  // professor e coordenador podem criar sem entidade.
  const requiresGroup = !isInstitutional(user);
  const groups = groupsWith(user, "CRIAR_EVENTO");
  // No reenvio a entidade do evento não muda
  const groupLocked = editing !== null;

  const [form, setForm] = useState<EventProposal>(() => {
    const prefill: Partial<EventProposal> = { nome: user?.name ?? "", email: user?.email ?? "" };
    if (editing) return proposalFromSubmission(editing, prefill);
    if (requiresGroup) {
      // Evento de estudante é sempre de uma entidade; com uma entidade só, já vem escolhida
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
  const errors: ProposalErrors = useMemo(() => (submitted ? validateProposal(form, rules) : {}), [submitted, form, rules]);

  const set = <K extends ProposalField>(field: K, value: EventProposal[K]) => setForm((prev) => ({ ...prev, [field]: value }));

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

  // ao dizer que não é de entidade, o evento deixa de ser vinculado a uma entidade
  const setIsEntidade = (v: YesNo) => setForm((prev) => ({ ...prev, isEntidade: v, ...(v === "nao" && { entidadeId: null }) }));

  const measure = (id: SectionId, y: number) => {
    sectionY.current[id] = y;
  };

  /** Valida e leva para a tela de confirmação; o envio de fato acontece lá. */
  const review = () => {
    setSubmitted(true);
    const fields = Object.keys(validateProposal(form, rules)) as ProposalField[];

    if (fields.length > 0) {
      const section = firstSectionWithError(fields);
      const y = section ? sectionY.current[section] : undefined;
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

  return {
    editing,
    form,
    errors,
    set,
    bind,
    toggleRecurso,
    requiresGroup,
    groupLocked,
    groupOptions: groups.map((l) => ({ value: String(l.groupId), label: l.groupName })),
    selectGroup,
    setIsEntidade,
    scrollRef,
    measure,
    review,
    confirmLeave,
  };
}

export type ProposalFormState = ReturnType<typeof useProposalForm>;
