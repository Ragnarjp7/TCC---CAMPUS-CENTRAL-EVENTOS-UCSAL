import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "@/features/auth/context/AuthContext";
import { can } from "@/features/auth/permissions";
import { fetchMyStudentProfile, updateMyProfile, uploadMyPhoto } from "../services/studentProfileService";
import type { PickedPhoto, ProfileUpdate, StudentProfile } from "../types";

export const studentProfileKey = ["profile", "student"] as const;

/** Perfil de aluno do usuário logado (GET /alunos/me). Para outros papéis a query fica desligada. */
export function useStudentProfile() {
  const { user } = useAuth();
  return useQuery({
    queryKey: studentProfileKey,
    queryFn: () => fetchMyStudentProfile(user!),
    enabled: can(user, "profile:edit"),
    staleTime: 60_000,
  });
}

/** A resposta do backend já traz o perfil atualizado: guarda no cache e reflete o nome na sessão. */
function useApplyProfile() {
  const queryClient = useQueryClient();
  const { patchUser } = useAuth();
  return (profile: StudentProfile) => {
    queryClient.setQueryData(studentProfileKey, profile);
    patchUser({ name: profile.name });
  };
}

export function useUpdateProfile() {
  const { user } = useAuth();
  const apply = useApplyProfile();
  return useMutation({
    mutationFn: (body: ProfileUpdate) => updateMyProfile(user!, body),
    onSuccess: apply,
  });
}

export function useUploadPhoto() {
  const { user } = useAuth();
  const apply = useApplyProfile();
  return useMutation({
    mutationFn: (photo: PickedPhoto) => uploadMyPhoto(user!, photo),
    onSuccess: apply,
  });
}
