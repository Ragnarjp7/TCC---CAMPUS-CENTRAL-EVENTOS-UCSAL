import { Alert, Platform } from "react-native";
import type { AlertButton } from "react-native";

/**
 * Mesmo contrato de Alert.alert, mas também funciona na web: no react-native-web, Alert.alert não faz nada.
 * Na web, com "cancelar" + uma ação, vira window.confirm; nos demais casos, window.alert.
 */
export function showDialog(title: string, message?: string, buttons?: AlertButton[]): void {
  if (Platform.OS !== "web") {
    Alert.alert(title, message, buttons);
    return;
  }

  const text = message ? `${title}\n\n${message}` : title;
  const cancel = buttons?.find((b) => b.style === "cancel");
  const action = buttons?.find((b) => b.style !== "cancel");

  if (cancel && action) {
    (window.confirm(text) ? action : cancel).onPress?.();
    return;
  }
  window.alert(text);
  (action ?? cancel)?.onPress?.();
}
