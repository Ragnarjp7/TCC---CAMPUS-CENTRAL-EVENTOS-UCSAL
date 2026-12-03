import { Text, View } from "react-native";
import { ErrorText, FormField, Label, OptionGroup } from "@/shared/components/form";
import type { ProposalFormState } from "../../hooks/useProposalForm";
import { maskCpf, maskPhone } from "../../proposal";
import { Section, YES_NO } from "./parts";

/** 1. Informações sobre o proponente (e a entidade, quando o evento é de uma). */
export function ProponenteSection({ state }: { state: ProposalFormState }) {
  const { form, errors, bind, editing, requiresGroup, groupLocked, groupOptions, selectGroup, setIsEntidade, measure } = state;

  return (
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
            <FormField testID="proposal-entidade" label="Qual entidade estudantil?" required placeholder="Ex.: Liga Acadêmica de ..." {...bind("entidade")} />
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
  );
}
