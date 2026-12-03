import { useEffect, useState } from "react";
import { Image, Text, View } from "react-native";

interface AvatarProps {
  name: string;
  photoUrl?: string | null;
  /** Classes de tamanho e borda, ex.: "size-16 border-2 border-white/40". */
  className?: string;
  /** Classe do tamanho da fonte das iniciais. */
  textClassName?: string;
  testID?: string;
}

const initials = (name: string) => {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "?";
  const first = parts[0][0];
  const last = parts.length > 1 ? parts[parts.length - 1][0] : "";
  return `${first}${last}`.toUpperCase();
};

/** Foto de perfil redonda; sem foto (ou se ela não carregar), mostra as iniciais do nome. */
export const Avatar = ({ name, photoUrl, className = "size-16", textClassName = "text-xl", testID = "avatar" }: AvatarProps) => {
  const [failed, setFailed] = useState(false);
  useEffect(() => setFailed(false), [photoUrl]);

  const showPhoto = !!photoUrl && !failed;
  return (
    <View testID={testID} className={`items-center justify-center overflow-hidden rounded-full bg-brand-soft ${className}`}>
      {showPhoto ? (
        <Image
          testID={`${testID}-image`}
          source={{ uri: photoUrl }}
          resizeMode="cover"
          onError={() => setFailed(true)}
          accessibilityLabel={`Foto de ${name}`}
          className="h-full w-full"
        />
      ) : (
        <Text testID={`${testID}-initials`} className={`font-extrabold text-brand ${textClassName}`}>
          {initials(name)}
        </Text>
      )}
    </View>
  );
};
