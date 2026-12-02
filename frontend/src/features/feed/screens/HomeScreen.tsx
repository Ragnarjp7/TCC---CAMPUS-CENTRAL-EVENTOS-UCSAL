import { useState } from "react";
import { ActivityIndicator, FlatList, Pressable, ScrollView, Text, View } from "react-native";
import { SafeAreaView } from "react-native-safe-area-context";
import { StatusBar } from "expo-status-bar";
import { CalendarDays, Newspaper } from "lucide-react-native";
import { useAuth } from "@/features/auth/context/AuthContext";
import { EventCard } from "@/features/events/components/EventCard";
import { useEventCategories } from "@/features/events/hooks/useEventCategories";
import { useEventsFeed } from "@/features/events/hooks/useEventsFeed";
import type { EventMode } from "@/features/events/types";
import { useFeedPosts } from "@/features/posts/hooks/usePosts";
import { getErrorMessage } from "@/shared/api/errors";
import { Segmented } from "@/shared/components/Segmented";
import type { SegmentedItem } from "@/shared/components/Segmented";
import { StateView } from "@/shared/components/StateView";
import { useDebouncedValue } from "@/shared/hooks/useDebouncedValue";
import { resolveViewState } from "@/shared/state/viewState";
import { colors } from "@/shared/theme/colors";
import type { TabScreenProps } from "@/navigation/types";
import { FeedHeader } from "../components/FeedHeader";
import { FilterChip } from "../components/FilterChip";
import { PostCard } from "../components/PostCard";
import { POST_CATEGORIES } from "../types";
import type { PostCategory } from "../types";

const MODES: readonly EventMode[] = ["Presenciais", "Online"];

type FeedKind = "events" | "posts";

const FEED_KINDS: SegmentedItem<FeedKind>[] = [
  { value: "events", label: "Eventos", icon: CalendarDays },
  { value: "posts", label: "Publicações", icon: Newspaper },
];

/**
 * Feed inicial (RF05): eventos disponíveis (RF31) e publicações aprovadas pela CAEX, com busca e filtros.
 * Aberto a visitantes; a inscrição pede login na tela de detalhe (RF33) e as publicações
 * restritas à comunidade só aparecem para quem está logado.
 */
export default function HomeScreen({ navigation }: TabScreenProps<"Início">) {
  const { user } = useAuth();
  const isAuthenticated = user !== null;
  const [headerHeight, setHeaderHeight] = useState(0);

  const [kind, setKind] = useState<FeedKind>("events");
  const [query, setQuery] = useState("");
  const [mode, setMode] = useState<EventMode | null>(null);
  const [categoryId, setCategoryId] = useState<number | null>(null);
  const [postCategory, setPostCategory] = useState<PostCategory | null>(null);
  const search = useDebouncedValue(query.trim());
  const categories = useEventCategories();

  const feed = useEventsFeed({ mode, categoryId, search });
  const posts = useFeedPosts({ search, category: postCategory, includePrivate: isAuthenticated }, kind === "posts");
  const postItems = posts.data ?? [];
  const postsViewState = resolveViewState(posts, postItems.length === 0);

  const hasFilters = search !== "" || (kind === "events" ? categoryId !== null || mode !== null : postCategory !== null);
  const viewState = kind === "events" ? feed.viewState : postsViewState;

  const clearFilters = () => {
    setQuery("");
    setMode(null);
    setCategoryId(null);
    setPostCategory(null);
  };

  const feedBg = isAuthenticated ? "bg-brand" : "bg-slate-100";
  const divider = <View className={`mx-1 h-5 w-px ${isAuthenticated ? "bg-white/40" : "bg-brand/30"}`} />;

  const filters = (
    <View className="gap-3 pb-3">
      <Segmented testID="home-feed-kind" items={FEED_KINDS} value={kind} onChange={setKind} onDark={isAuthenticated} />
      <ScrollView
        testID="home-filters"
        horizontal
        showsHorizontalScrollIndicator={false}
        keyboardShouldPersistTaps="handled"
        contentContainerClassName="items-center gap-2 px-5"
        className="-mx-5 grow-0"
      >
        {kind === "events" ? (
          <>
            {MODES.map((m) => (
              <FilterChip
                key={m}
                label={m}
                selected={mode === m}
                onPress={() => setMode((current) => (current === m ? null : m))}
                onDark={isAuthenticated}
              />
            ))}
            {categories.length > 0 && divider}
            {categories.map((c) => (
              <FilterChip
                key={c.id}
                label={c.name}
                selected={categoryId === c.id}
                onPress={() => setCategoryId((current) => (current === c.id ? null : c.id))}
                onDark={isAuthenticated}
              />
            ))}
          </>
        ) : (
          POST_CATEGORIES.map((c) => (
            <FilterChip
              key={c}
              label={c}
              selected={postCategory === c}
              onPress={() => setPostCategory((current) => (current === c ? null : c))}
              onDark={isAuthenticated}
            />
          ))
        )}
      </ScrollView>
    </View>
  );

  const emptyMessage =
    kind === "events"
      ? hasFilters ? "Nenhum evento encontrado com esses filtros." : "Nenhum evento disponível no momento."
      : hasFilters ? "Nenhuma publicação encontrada com esses filtros." : "Nenhuma publicação no momento.";

  return (
    <SafeAreaView testID="home-screen" edges={["top"]} className={`flex-1 ${feedBg}`}>
      <StatusBar style={isAuthenticated ? "light" : "dark"} />
      <View className="flex-1">
        {viewState === "ready" && kind === "events" ? (
          <FlatList
            testID="home-event-list"
            data={feed.events}
            keyExtractor={(e) => String(e.id)}
            contentContainerClassName="gap-4 px-5 pb-[110px]"
            contentContainerStyle={{ paddingTop: headerHeight }}
            keyboardShouldPersistTaps="handled"
            ListHeaderComponent={filters}
            renderItem={({ item }) => (
              <EventCard event={item} onPress={() => navigation.navigate("EventDetail", { eventId: item.id, event: item })} />
            )}
            refreshing={feed.isRefetching}
            onRefresh={feed.retry}
            progressViewOffset={headerHeight}
            onEndReached={feed.loadMore}
            onEndReachedThreshold={0.4}
            ListFooterComponent={
              feed.isFetchingNextPage ? (
                <ActivityIndicator testID="home-load-more-indicator" className="py-4" color={isAuthenticated ? colors.white : colors.brand} />
              ) : undefined
            }
          />
        ) : viewState === "ready" ? (
          <FlatList
            testID="home-post-list"
            data={postItems}
            keyExtractor={(p) => `post-${p.id}`}
            contentContainerClassName="gap-4 px-5 pb-[110px]"
            contentContainerStyle={{ paddingTop: headerHeight }}
            keyboardShouldPersistTaps="handled"
            ListHeaderComponent={filters}
            renderItem={({ item }) => (
              <PostCard
                post={item}
                onPress={item.eventId != null ? () => navigation.navigate("EventDetail", { eventId: item.eventId as number }) : undefined}
              />
            )}
            refreshing={posts.isRefetching}
            onRefresh={() => void posts.refetch()}
            progressViewOffset={headerHeight}
          />
        ) : (
          <View testID="home-state-container" className="flex-1 px-5 pb-[110px]" style={{ paddingTop: headerHeight }}>
            {filters}
            <StateView
              testID="home-state-view"
              state={viewState}
              errorMessage={kind === "events" ? feed.errorMessage : getErrorMessage(posts.error)}
              emptyMessage={emptyMessage}
              onRetry={kind === "events" ? feed.retry : () => void posts.refetch()}
              inverted={isAuthenticated}
            />
            {viewState === "empty" && hasFilters && (
              <Pressable testID="home-clear-filters" onPress={clearFilters} className="items-center pb-6">
                <Text className={`text-sm font-semibold ${isAuthenticated ? "text-white" : "text-brand"}`}>Limpar filtros</Text>
              </Pressable>
            )}
          </View>
        )}

        <View
          testID="home-header-container"
          className="absolute inset-x-0 top-0"
          pointerEvents="box-none"
          onLayout={(e) => setHeaderHeight(e.nativeEvent.layout.height)}
        >
          <FeedHeader query={query} onQueryChange={setQuery} onMenuPress={() => navigation.navigate("Menu")} />
        </View>
      </View>
    </SafeAreaView>
  );
}
