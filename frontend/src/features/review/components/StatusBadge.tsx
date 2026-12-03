import { Text, View } from "react-native";
import type { BadgeStyle } from "../types";

interface StatusBadgeProps {
  badge: BadgeStyle;
  testID?: string;
}

export const StatusBadge = ({ badge, testID }: StatusBadgeProps) => (
  <View testID={testID} className={`self-start rounded-full px-3 py-1 ${badge.box}`}>
    <Text className={`text-[11px] font-semibold ${badge.text}`}>{badge.label}</Text>
  </View>
);
