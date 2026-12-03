/** Chaves de cache do perfil, num lugar só (eventos também invalidam as inscrições daqui). */
export const profileKeys = {
  posts: (groupIds: number[]) => ["profile", "posts", groupIds] as const,
  members: (groupIds: number[]) => ["profile", "members", groupIds] as const,
  enrollments: ["profile", "enrollments"] as const,
  student: ["profile", "student"] as const,
};
