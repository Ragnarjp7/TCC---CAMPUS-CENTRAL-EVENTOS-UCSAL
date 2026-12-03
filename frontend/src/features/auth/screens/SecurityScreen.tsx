import { useMemo, useState } from "react";
import { ActivityIndicator, KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, TextInput, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { useMutation } from "@tanstack/react-query";
import { Eye, EyeOff, ShieldCheck } from "lucide-react-native";
import { getErrorMessage } from "@/shared/api/errors";
import { ErrorText, Label } from "@/shared/components/form";
import { ScreenHeader } from "@/shared/components/ScreenHeader";
import { colors } from "@/shared/theme/colors";
import type { RootScreenProps } from "@/navigation/types";
import { PASSWORD_MAX, PASSWORD_MIN, validatePasswordForm } from "../password";
import type { PasswordForm } from "../password";
import { changePassword } from "../services/authService";
import { showDialog } from "@/shared/components/dialog";

interface PasswordFieldProps {
  testID: string;
  label: string;
  value: string;
  onChangeText: (text: string) => void;
  error?: string;
  hint?: string;
  autoComplete: "current-password" | "new-password";
}

/** Campo de senha com botão de mostrar/ocultar. */
function PasswordField({ testID, label, value, onChangeText, error, hint, autoComplete }: PasswordFieldProps) {
  const [visible, setVisible] = useState(false);
  const Icon = visible ? EyeOff : Eye;

  return (
    <View className="gap-1.5">
      <Label text={label} required />
      <View
        className={`h-11 flex-row items-center rounded-xl border bg-slate-50 pl-3.5 ${error ? "border-red-400" : "border-slate-200"}`}
      >
        <TextInput
          testID={testID}
          value={value}
          onChangeText={onChangeText}
          secureTextEntry={!visible}
          autoCapitalize="none"
          autoCorrect={false}
          autoComplete={autoComplete}
          maxLength={PASSWORD_MAX}
          placeholderTextColor={colors.slate300}
          className="h-full flex-1 text-sm text-slate-500"
        />
        <Pressable
          testID={`${testID}-toggle`}
          accessibilityRole="button"
          accessibilityLabel={visible ? "Ocultar senha" : "Mostrar senha"}
          onPress={() => setVisible((v) => !v)}
          hitSlop={8}
          className="h-full items-center justify-center px-3.5"
        >
          <Icon size={18} color={colors.slate400} />
        </Pressable>
      </View>
      {error ? <ErrorText message={error} /> : hint ? <Text className="text-[11px] text-slate-400">{hint}</Text> : null}
    </View>
  );
}

const EMPTY: PasswordForm = { current: "", next: "", confirm: "" };

/** Senha e Segurança: troca da própria senha (PATCH /auth/senha). */
export default function SecurityScreen({ navigation }: RootScreenProps<"Security">) {
  const [form, setForm] = useState<PasswordForm>(EMPTY);
  const [submitted, setSubmitted] = useState(false);
  const errors = useMemo(() => (submitted ? validatePasswordForm(form) : {}), [submitted, form]);

  const mutation = useMutation({ mutationFn: () => changePassword(form.current, form.next) });

  const set = (field: keyof PasswordForm) => (text: string) => setForm((prev) => ({ ...prev, [field]: text }));

  const save = () => {
    setSubmitted(true);
    if (Object.keys(validatePasswordForm(form)).length > 0) return;
    mutation.mutate(undefined, {
      onSuccess: () => {
        showDialog("Senha alterada", "Use a nova senha no próximo acesso.");
        navigation.goBack();
      },
    });
  };

  return (
    <SafeAreaView testID="security-screen" edges={["top", "bottom"]} className="flex-1 bg-white">
      <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} className="flex-1">
        <ScreenHeader title="Senha e Segurança" onBack={() => navigation.goBack()} backTestID="security-back-button" />

        <ScrollView className="bg-slate-50" contentContainerClassName="gap-4 px-4 pb-10 pt-4" keyboardShouldPersistTaps="handled">
          <View className="flex-row gap-3 rounded-2xl border border-brand/10 bg-brand-soft p-4">
            <ShieldCheck size={20} color={colors.brand} />
            <Text className="flex-1 text-sm text-slate-600">
              Se sua conta foi criada pela CAEX ou pela coordenação, troque a senha inicial por uma só sua.
            </Text>
          </View>

          <View className="gap-4 rounded-2xl border border-slate-100 bg-white p-4">
            <PasswordField
              testID="security-current"
              label="Senha atual"
              value={form.current}
              onChangeText={set("current")}
              error={errors.current}
              autoComplete="current-password"
            />
            <PasswordField
              testID="security-next"
              label="Nova senha"
              value={form.next}
              onChangeText={set("next")}
              error={errors.next}
              hint={`Mínimo de ${PASSWORD_MIN} caracteres.`}
              autoComplete="new-password"
            />
            <PasswordField
              testID="security-confirm"
              label="Confirme a nova senha"
              value={form.confirm}
              onChangeText={set("confirm")}
              error={errors.confirm}
              autoComplete="new-password"
            />
          </View>

          {mutation.isError && (
            <View testID="security-error" className="rounded-xl border border-red-200 bg-red-50 px-4 py-3">
              <Text className="text-sm text-red-600">{getErrorMessage(mutation.error)}</Text>
            </View>
          )}

          <Pressable
            testID="security-save-button"
            accessibilityRole="button"
            accessibilityState={{ disabled: mutation.isPending }}
            disabled={mutation.isPending}
            onPress={save}
            className={`mt-2 h-12 w-full items-center justify-center rounded-full active:opacity-80 ${
              mutation.isPending ? "bg-brand/60" : "bg-brand"
            }`}
          >
            {mutation.isPending ? (
              <ActivityIndicator color={colors.white} />
            ) : (
              <Text className="text-sm font-semibold text-white">Alterar senha</Text>
            )}
          </Pressable>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
