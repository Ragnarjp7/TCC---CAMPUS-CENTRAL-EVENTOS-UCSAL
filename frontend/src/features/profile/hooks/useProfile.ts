import { useQuery } from "@tanstack/react-query";
import { useListState } from "@/shared/hooks/useListState";
import { fetchGroupMembers, fetchGroupPosts, fetchMyEnrollments } from "../services/profileService";

export function useGroupPosts(groupIds: number[], enabled: boolean) {
  return useListState(
    useQuery({ queryKey: ["profile", "posts", groupIds], queryFn: () => fetchGroupPosts(groupIds), enabled }),
  );
}

export function useGroupMembers(groupIds: number[], enabled: boolean) {
  return useListState(
    useQuery({ queryKey: ["profile", "members", groupIds], queryFn: () => fetchGroupMembers(groupIds), enabled }),
  );
}

export function useMyEnrollments(enabled: boolean) {
  return useListState(useQuery({ queryKey: ["profile", "enrollments"], queryFn: fetchMyEnrollments, enabled }));
}
