import { useState } from "react";
import { Image, Pressable, Text, TextInput, View } from "react-native";
import type { TextInputProps } from "react-native";
import * as ImagePicker from "expo-image-picker";
import { Check, ImagePlus, RefreshCw, Trash2 } from "lucide-react-native";
import { colors } from "../theme/colors";
import { showDialog } from "@/shared/components/dialog";

/** Campos dos formulários de envio (proposta de evento e publicação). */

export const Label = ({ text, required }: { text: string; required?: boolean }) => (
  <Text className="text-xs font-semibold text-slate-400">
    {text}
    {required && <Text className="text-red-500"> *</Text>}
  </Text>
);

export const ErrorText = ({ message }: { message?: string }) =>
  message ? <Text className="text-[11px] font-medium text-red-500">{message}</Text> : null;

interface FormFieldProps extends TextInputProps {
  label: string;
  required?: boolean;
  error?: string;
  hint?: string;
  className?: string;
  testID: string;
}

export const FormField = ({ label, required, error, hint, className = "", testID, multiline, ...props }: FormFieldProps) => (
  <View className={`gap-1.5 ${className}`}>
    <Label text={label} required={required} />
    <TextInput
      testID={testID}
      placeholderTextColor={colors.slate300}
      multiline={multiline}
      textAlignVertical={multiline ? "top" : "center"}
      className={`w-full rounded-xl border bg-slate-50 px-3.5 text-sm text-slate-500 focus:border-brand ${
        error ? "border-red-400" : "border-slate-200"
      } ${multiline ? "min-h-24 py-3" : "h-11"}`}
      {...props}
    />
    {error ? <ErrorText message={error} /> : hint ? <Text className="text-[11px] text-slate-400">{hint}</Text> : null}
  </View>
);

interface OptionGroupProps<T extends string> {
  label: string;
  required?: boolean;
  error?: string;
  options: { value: T; label: string }[];
  testID: string;
  /** "row" para poucas opções curtas (Sim/Não), "list" para opções longas. */
  layout?: "row" | "list";
  multiple?: boolean;
  value: T | null | T[];
  onChange: (value: T) => void;
}

export function OptionGroup<T extends string>({
  label,
  required,
  error,
  options,
  testID,
  layout = "list",
  multiple = false,
  value,
  onChange,
}: OptionGroupProps<T>) {
  const isSelected = (v: T) => (Array.isArray(value) ? value.includes(v) : value === v);

  return (
    <View className="gap-2" testID={testID}>
      <Label text={label} required={required} />
      <View className={layout === "row" ? "flex-row flex-wrap gap-2" : "gap-2"}>
        {options.map((opt) => {
          const selected = isSelected(opt.value);
          return (
            <Pressable
              key={opt.value}
              testID={`${testID}-${opt.value}`}
              accessibilityRole={multiple ? "checkbox" : "radio"}
              accessibilityState={multiple ? { checked: selected } : { selected }}
              onPress={() => onChange(opt.value)}
              className={`flex-row items-center gap-2.5 rounded-xl border px-3.5 py-3 active:opacity-80 ${
                layout === "row" ? "min-w-24 flex-1" : ""
              } ${selected ? "border-brand bg-brand-soft" : error ? "border-red-300 bg-slate-50" : "border-slate-200 bg-slate-50"}`}
            >
              <View
                className={`size-5 items-center justify-center border-2 ${multiple ? "rounded-md" : "rounded-full"} ${
                  selected ? "border-brand bg-brand" : "border-slate-300 bg-white"
                }`}
              >
                {selected && (multiple ? <Check size={12} color={colors.white} strokeWidth={3} /> : <View className="size-2 rounded-full bg-white" />)}
              </View>
              <Text className={`flex-1 text-sm ${selected ? "font-semibold text-brand" : "text-slate-500"}`}>{opt.label}</Text>
            </Pressable>
          );
        })}
      </View>
      <ErrorText message={error} />
    </View>
  );
}

// ---------- Imagem de capa ----------

/**
 * Resolução sugerida para capas: 16:9, o mesmo formato dos cards do feed e do topo do evento.
 * 1280×720 fica nítida em telas de alta densidade sem pesar no envio.
 */
export const COVER_IMAGE = { width: 1280, height: 720, aspect: [16, 9] as [number, number] };

interface ImagePickerFieldProps {
  label: string;
  required?: boolean;
  error?: string;
  testID: string;
  /** URI local (file://, content://, blob:) ou URL da imagem já enviada; null = sem imagem. */
  value: string | null;
  onChange: (uri: string | null) => void;
}

/** Escolhe uma imagem da galeria, já recortada em 16:9, com prévia e a resolução sugerida. */
export function ImagePickerField({ label, required, error, testID, value, onChange }: ImagePickerFieldProps) {
  const [small, setSmall] = useState(false);

  const pick = async () => {
    const permission = await ImagePicker.requestMediaLibraryPermissionsAsync();
    if (!permission.granted) {
      showDialog("Sem acesso às fotos", "Permita o acesso à galeria nas configurações do aparelho para escolher uma imagem.");
      return;
    }
    const result = await ImagePicker.launchImageLibraryAsync({
      mediaTypes: ["images"],
      allowsEditing: true,
      aspect: COVER_IMAGE.aspect,
      quality: 0.85,
    });
    if (result.canceled || !result.assets[0]) return;
    const asset = result.assets[0];
    // width/height podem vir 0 no web antes de carregar; só avisa quando a medida é conhecida
    setSmall(asset.width > 0 && asset.width < COVER_IMAGE.width * 0.75);
    onChange(asset.uri);
  };

  const remove = () => {
    setSmall(false);
    onChange(null);
  };

  return (
    <View className="gap-1.5" testID={testID}>
      <Label text={label} required={required} />
      {value ? (
        <View className="gap-2">
          <View className="aspect-video w-full overflow-hidden rounded-xl border border-slate-200 bg-slate-100">
            <Image testID={`${testID}-preview`} source={{ uri: value }} resizeMode="cover" className="h-full w-full" />
          </View>
          <View className="flex-row gap-2">
            <Pressable
              testID={`${testID}-change`}
              accessibilityRole="button"
              onPress={pick}
              className="h-10 flex-1 flex-row items-center justify-center gap-2 rounded-xl border border-slate-200 bg-slate-50 active:opacity-80"
            >
              <RefreshCw size={14} color={colors.brand} />
              <Text className="text-xs font-semibold text-brand">Trocar imagem</Text>
            </Pressable>
            <Pressable
              testID={`${testID}-remove`}
              accessibilityRole="button"
              accessibilityLabel="Remover imagem"
              onPress={remove}
              className="h-10 flex-row items-center justify-center gap-2 rounded-xl border border-slate-200 bg-slate-50 px-4 active:opacity-80"
            >
              <Trash2 size={14} color="#ef4444" />
              <Text className="text-xs font-semibold text-red-500">Remover</Text>
            </Pressable>
          </View>
        </View>
      ) : (
        <Pressable
          testID={`${testID}-pick`}
          accessibilityRole="button"
          onPress={pick}
          className={`aspect-video w-full items-center justify-center gap-2 rounded-xl border-2 border-dashed bg-slate-50 active:opacity-80 ${
            error ? "border-red-300" : "border-slate-200"
          }`}
        >
          <View className="size-11 items-center justify-center rounded-full bg-brand-soft">
            <ImagePlus size={20} color={colors.brand} />
          </View>
          <Text className="text-sm font-semibold text-brand">Adicionar imagem</Text>
          <Text className="text-[11px] text-slate-400">Toque para escolher da galeria</Text>
        </Pressable>
      )}
      {error ? (
        <ErrorText message={error} />
      ) : small ? (
        <Text className="text-[11px] font-medium text-amber-600">
          Imagem pequena: pode ficar sem nitidez no feed. Prefira {COVER_IMAGE.width}×{COVER_IMAGE.height} px.
        </Text>
      ) : null}
      <Text className="text-[10px] leading-snug text-slate-400">
        Sugerido: {COVER_IMAGE.width}×{COVER_IMAGE.height} px (horizontal 16:9), JPG ou PNG. Deixe textos importantes
        longe das bordas.
      </Text>
    </View>
  );
}
