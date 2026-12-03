import { useMemo, useState } from "react";
import { ActivityIndicator, KeyboardAvoidingView, Platform, Pressable, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import * as ImagePicker from "expo-image-picker";
import { Camera } from "lucide-react-native";
import { useAuth } from "@/features/auth/context/AuthContext";
import { can } from "@/features/auth/permissions";
import { getErrorMessage } from "@/shared/api/errors";
import { FormField, Label } from "@/shared/components/form";
import { ScreenHeader } from "@/shared/components/ScreenHeader";
import { StateView } from "@/shared/components/StateView";
import { resolveViewState } from "@/shared/state/viewState";
import { colors } from "@/shared/theme/colors";
import type { RootScreenProps } from "@/navigation/types";
import { Avatar } from "../components/Avatar";
import { useStudentProfile, useUpdateProfile, useUploadPhoto } from "../hooks/useStudentProfile";
import { DESCRICAO_MAX, NOME_MAX, SITUACAO_LABEL, photoFileName, validatePhoto, validateProfileForm } from "../rules";
import type { PickedPhoto, ProfileUpdate, StudentProfile } from "../types";
import { showDialog } from "@/shared/components/dialog";

type Navigation = RootScreenProps<"EditProfile">["navigation"];

const guessMimeType = (uri: string) => (/\.png($|\?)/i.test(uri) ? "image/png" : "image/jpeg");

/** Abre a galeria com recorte quadrado. null = cancelado ou sem permissão (já avisado). */
async function pickSquarePhoto(): Promise<PickedPhoto | null> {
  const permission = await ImagePicker.requestMediaLibraryPermissionsAsync();
  if (!permission.granted) {
    showDialog("Sem acesso às fotos", "Permita o acesso à galeria nas configurações do aparelho para escolher uma foto.");
    return null;
  }
  const result = await ImagePicker.launchImageLibraryAsync({
    mediaTypes: ["images"],
    allowsEditing: true,
    aspect: [1, 1],
    quality: 0.85,
  });
  const asset = result.canceled ? undefined : result.assets[0];
  if (!asset) return null;
  const mimeType = asset.mimeType ?? guessMimeType(asset.uri);
  return { uri: asset.uri, mimeType, fileName: photoFileName(mimeType, asset.fileName), fileSize: asset.fileSize ?? null };
}

const InfoRow = ({ label, value, last }: { label: string; value: string; last?: boolean }) => (
  <View className={`flex-row items-center justify-between gap-4 py-3 ${last ? "" : "border-b border-slate-100"}`}>
    <Text className="text-xs font-semibold text-slate-400">{label}</Text>
    <Text numberOfLines={1} className="flex-1 text-right text-sm text-slate-600">
      {value}
    </Text>
  </View>
);

function PhotoSection({ profile }: { profile: StudentProfile }) {
  const upload = useUploadPhoto();
  // prévia local enquanto o envio não termina
  const [pending, setPending] = useState<string | null>(null);

  const change = async () => {
    const photo = await pickSquarePhoto();
    if (!photo) return;
    const problem = validatePhoto(photo);
    if (problem) {
      showDialog("Foto não enviada", problem);
      return;
    }
    setPending(photo.uri);
    upload.mutate(photo, {
      onError: (error) => showDialog("Não foi possível trocar a foto", getErrorMessage(error)),
      onSettled: () => setPending(null),
    });
  };

  const busy = upload.isPending;
  return (
    <View className="items-center gap-3 rounded-2xl border border-slate-100 bg-white p-5">
      <Pressable
        testID="edit-profile-photo-button"
        accessibilityRole="button"
        accessibilityLabel="Trocar foto de perfil"
        disabled={busy}
        onPress={() => void change()}
        className="active:opacity-80"
      >
        <Avatar
          testID="edit-profile-avatar"
          name={profile.name}
          photoUrl={pending ?? profile.photoUrl}
          className="size-28 border-4 border-brand-soft"
          textClassName="text-3xl"
        />
        {busy ? (
          <View className="absolute inset-0 items-center justify-center rounded-full bg-black/40">
            <ActivityIndicator color={colors.white} />
          </View>
        ) : (
          <View className="absolute bottom-0 right-0 size-9 items-center justify-center rounded-full border-2 border-white bg-brand">
            <Camera size={16} color={colors.white} />
          </View>
        )}
      </Pressable>
      <Pressable testID="edit-profile-photo-link" accessibilityRole="button" disabled={busy} onPress={() => void change()} hitSlop={8}>
        <Text className={`text-sm font-semibold ${busy ? "text-slate-400" : "text-brand"}`}>
          {busy ? "Enviando foto..." : profile.photoUrl ? "Trocar foto" : "Adicionar foto"}
        </Text>
      </Pressable>
      <Text className="text-[11px] text-slate-400">JPG ou PNG, até 5 MB. A foto é salva assim que você escolhe.</Text>
    </View>
  );
}

function EditProfileForm({ profile, navigation }: { profile: StudentProfile; navigation: Navigation }) {
  const update = useUpdateProfile();
  const [name, setName] = useState(profile.name);
  const [bio, setBio] = useState(profile.bio);
  const [submitted, setSubmitted] = useState(false);

  const errors = useMemo(() => (submitted ? validateProfileForm({ name, bio }) : {}), [submitted, name, bio]);

  // só os campos alterados vão no PATCH
  const changes = useMemo<ProfileUpdate>(() => {
    const body: ProfileUpdate = {};
    if (name.trim() !== profile.name) body.nome = name.trim();
    if (bio.trim() !== profile.bio) body.descricao = bio.trim();
    return body;
  }, [name, bio, profile.name, profile.bio]);
  const dirty = Object.keys(changes).length > 0;

  const save = () => {
    setSubmitted(true);
    if (Object.keys(validateProfileForm({ name, bio })).length > 0) return;
    if (!dirty) return navigation.goBack();
    update.mutate(changes, {
      onSuccess: () => navigation.goBack(),
      onError: (error) => showDialog("Não foi possível salvar", getErrorMessage(error)),
    });
  };

  const confirmLeave = () => {
    if (!dirty) return navigation.goBack();
    showDialog("Descartar alterações?", "As mudanças no nome e na descrição serão perdidas.", [
      { text: "Continuar editando", style: "cancel" },
      { text: "Descartar", style: "destructive", onPress: () => navigation.goBack() },
    ]);
  };

  return (
    <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} className="flex-1">
      <ScreenHeader title="Editar perfil" onBack={confirmLeave} backTestID="edit-profile-back-button" />

      <ScrollView className="bg-slate-50" contentContainerClassName="gap-4 px-4 pb-10 pt-4" keyboardShouldPersistTaps="handled">
        <PhotoSection profile={profile} />

        <View className="gap-4 rounded-2xl border border-slate-100 bg-white p-4">
          <FormField
            testID="edit-profile-name"
            label="Nome"
            required
            value={name}
            onChangeText={setName}
            maxLength={NOME_MAX}
            autoCapitalize="words"
            autoComplete="name"
            error={errors.name}
          />
          <FormField
            testID="edit-profile-bio"
            label="Sobre você"
            value={bio}
            onChangeText={setBio}
            maxLength={DESCRICAO_MAX}
            multiline
            placeholder="Conte um pouco sobre você, seus interesses e projetos."
            error={errors.bio}
            hint={`${bio.length}/${DESCRICAO_MAX}`}
          />
        </View>

        <View className="rounded-2xl border border-slate-100 bg-white px-4 pt-3">
          <Label text="Dados acadêmicos" />
          <InfoRow label="E-mail" value={profile.email} />
          <InfoRow label="Matrícula" value={profile.registration} />
          <InfoRow label="Curso" value={profile.courseName} />
          <InfoRow label="Situação" value={SITUACAO_LABEL[profile.academicStatus]} last />
        </View>
        <Text className="px-1 text-[11px] text-slate-400">
          Esses dados são mantidos pela universidade e não podem ser alterados pelo app.
        </Text>

        <Pressable
          testID="edit-profile-save-button"
          accessibilityRole="button"
          accessibilityState={{ disabled: update.isPending }}
          disabled={update.isPending}
          onPress={save}
          className={`mt-2 h-12 w-full items-center justify-center rounded-full active:opacity-80 ${
            update.isPending ? "bg-brand/60" : "bg-brand"
          }`}
        >
          {update.isPending ? (
            <ActivityIndicator color={colors.white} />
          ) : (
            <Text className="text-sm font-semibold text-white">Salvar alterações</Text>
          )}
        </Pressable>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

/** RF05 - Estudante edita nome, descrição e foto do próprio perfil. */
export default function EditProfileScreen({ navigation }: RootScreenProps<"EditProfile">) {
  const { user } = useAuth();
  const query = useStudentProfile();
  const allowed = can(user, "profile:edit");

  if (!allowed || query.data === undefined) {
    const state = allowed ? resolveViewState(query, false) : "empty";
    return (
      <SafeAreaView testID="edit-profile-screen" edges={["top", "bottom"]} className="flex-1 bg-white">
        <ScreenHeader title="Editar perfil" onBack={() => navigation.goBack()} backTestID="edit-profile-back-button" />
        <View className="flex-1 bg-slate-50">
          <StateView
            testID="edit-profile-state-view"
            state={state === "ready" ? "loading" : state}
            errorMessage={query.isError ? getErrorMessage(query.error) : undefined}
            emptyMessage="A edição de perfil está disponível para estudantes."
            onRetry={() => void query.refetch()}
          />
        </View>
      </SafeAreaView>
    );
  }

  return (
    <SafeAreaView testID="edit-profile-screen" edges={["top", "bottom"]} className="flex-1 bg-white">
      <EditProfileForm profile={query.data} navigation={navigation} />
    </SafeAreaView>
  );
}
