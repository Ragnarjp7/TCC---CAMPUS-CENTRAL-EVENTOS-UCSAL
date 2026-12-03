import { FormField, ImagePickerField, OptionGroup } from "@/shared/components/form";
import type { ProposalFormState } from "../../hooks/useProposalForm";
import { INVESTIMENTOS, maskCurrency } from "../../proposal";
import { AgreeBox, asOptions, Section, YES_NO } from "./parts";

type Props = { state: ProposalFormState };

/** 3. Certificação. */
export function CertificacaoSection({ state: { form, errors, set, bind, measure } }: Props) {
  return (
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
  );
}

/** 4. Investimento. */
export function InvestimentoSection({ state: { form, errors, set, bind, measure } }: Props) {
  return (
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
  );
}

/** 5. Peças publicitárias. */
export function PecasSection({ state: { form, set, bind, measure } }: Props) {
  return (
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
  );
}

/** 6. Outras observações. */
export function ObservacoesSection({ state: { bind, measure } }: Props) {
  return (
    <Section id="observacoes" number={6} title="Outras observações relevantes" onMeasure={measure}>
      <FormField
        testID="proposal-observacoes"
        label="Observações relevantes sobre o evento"
        placeholder="Algo mais que a CAEX deva saber?"
        multiline
        {...bind("observacoes")}
      />
    </Section>
  );
}

/** 7. Autorização LGPD. */
export function LgpdSection({ state: { form, errors, set, measure } }: Props) {
  return (
    <Section id="lgpd" number={7} title="Autorização LGPD" onMeasure={measure}>
      <AgreeBox
        testID="proposal-lgpd"
        label="Declaro que li e concordo com a coleta e o tratamento dos meus dados pessoais pela UCSal (CAEX), nos termos da LGPD (Lei nº 13.709/2018)."
        checked={form.lgpd}
        error={errors.lgpd}
        onToggle={() => set("lgpd", !form.lgpd)}
      />
    </Section>
  );
}
