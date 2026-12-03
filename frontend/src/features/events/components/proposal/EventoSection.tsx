import { View } from "react-native";
import { ErrorText, FormField, Label, OptionGroup } from "@/shared/components/form";
import { useEventCategories } from "../../hooks/useEventCategories";
import type { ProposalFormState } from "../../hooks/useProposalForm";
import {
  ABRANGENCIAS,
  APRESENTACAO_MAX,
  AREAS_TEMATICAS,
  ESPACOS,
  LOCAIS,
  RECURSOS,
  TIPOS_EXTENSAO,
  TITULO_MAX,
  VAGAS,
  maskDate,
  maskTime,
} from "../../proposal";
import { asOptions, Section, YES_NO } from "./parts";

/** 2. Informações sobre o evento. */
export function EventoSection({ state }: { state: ProposalFormState }) {
  const { form, errors, set, bind, toggleRecurso, measure } = state;
  const categories = useEventCategories();
  const categoryOptions = categories.map((c) => ({ value: String(c.id), label: c.name }));
  const needsEspacoDetalhe = form.espaco === "Laboratório (especificar)" || form.espaco === "Outro";

  return (
    <Section id="evento" number={2} title="Informações sobre o evento" onMeasure={measure}>
      <FormField testID="proposal-titulo" label="2.1 - Título do evento" required placeholder="Digite o título do evento" maxLength={TITULO_MAX} {...bind("titulo")} />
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
        <FormField testID="proposal-hora-inicio" className="w-28" label="Horário" required placeholder="hh:mm" keyboardType="number-pad" {...bind("horaInicio", maskTime)} />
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
        <FormField testID="proposal-hora-termino" className="w-28" label="Horário" required placeholder="hh:mm" keyboardType="number-pad" {...bind("horaTermino", maskTime)} />
      </View>
      <FormField testID="proposal-dias-horarios" label="2.16 - Dias e horários" required placeholder="Ex.: Dia 23/02 das 08h às 12h" multiline {...bind("diasHorarios")} />
      <FormField
        testID="proposal-programacao"
        label="2.17 - Programação (temas que serão trabalhados)"
        required
        placeholder="Descreva os temas e a sequência das atividades"
        multiline
        {...bind("programacao")}
      />
    </Section>
  );
}
