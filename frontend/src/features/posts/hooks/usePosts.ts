import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "@/features/auth/context/AuthContext";
import { can } from "@/features/auth/permissions";
import type { ReviewDecision } from "@/features/events/types";
import { notificationKeys } from "@/features/notifications/hooks/useNotifications";
import {
  createPost,
  decidePost,
  fetchFeedPosts,
  fetchMyPosts,
  fetchPost,
  fetchPostQueue,
  resubmitPost,
} from "../services/postsService";
import type { FeedPostFilters } from "../services/postsService";
import type { PostDraft, PostStatus } from "../types";

export const postKeys = {
  all: ["posts"] as const,
  feed: (f: FeedPostFilters) => ["posts", "feed", f] as const,
  mine: (email: string | null) => ["posts", "mine", email] as const,
  queue: (status: PostStatus) => ["posts", "queue", status] as const,
  detail: (id: number) => ["posts", "detail", id] as const,
};

/** Envio e decisão mexem no feed, nas filas, em "Meus envios" e nas notificações. */
const useInvalidatePosts = () => {
  const queryClient = useQueryClient();
  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: postKeys.all }),
      queryClient.invalidateQueries({ queryKey: notificationKeys.all }),
    ]);
};

export function useFeedPosts(filters: FeedPostFilters, enabled = true) {
  return useQuery({ queryKey: postKeys.feed(filters), queryFn: () => fetchFeedPosts(filters), enabled, staleTime: 10_000 });
}

export function useMyPosts(enabled = true) {
  const { user } = useAuth();
  return useQuery({
    queryKey: postKeys.mine(user?.email ?? null),
    queryFn: () => fetchMyPosts(user!),
    enabled: enabled && user !== null,
  });
}

export function usePostQueue(status: PostStatus, enabled = true) {
  return useQuery({ queryKey: postKeys.queue(status), queryFn: () => fetchPostQueue(status), enabled });
}

export function usePost(id: number | null) {
  return useQuery({ queryKey: postKeys.detail(id ?? -1), queryFn: () => fetchPost(id as number), enabled: id != null, staleTime: 0 });
}

/** Cria (sem `postId`) ou reenvia após ajustes (com `postId`). */
export function useSubmitPost(postId: number | null) {
  const { user } = useAuth();
  const invalidate = useInvalidatePosts();
  return useMutation({
    mutationFn: (draft: PostDraft) =>
      postId != null ? resubmitPost(postId, draft) : createPost(draft, user!, { autoApprove: can(user, "event:review") }),
    onSuccess: () => void invalidate(),
  });
}

export function usePostDecision(postId: number) {
  const invalidate = useInvalidatePosts();
  return useMutation({
    mutationFn: ({ decision, note }: { decision: ReviewDecision; note: string }) => decidePost(postId, decision, note),
    onSettled: () => void invalidate(),
  });
}
