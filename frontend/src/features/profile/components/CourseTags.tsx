import { Text, View } from "react-native";
import type { CourseLink, CourseTag } from "@/features/auth/types";

/** Prefixo de cada tipo de vínculo; para um novo vínculo, basta uma nova entrada. */
const LINK_PREFIX: Record<CourseLink, string> = {
  ALUNO: "",
  COORDENADOR: "Coordenação · ",
};

interface CourseTagsProps {
  courses: CourseTag[];
  testID?: string;
}

/** Tags dos cursos do usuário (onde estuda e o que coordena), sobre fundo escuro. */
export const CourseTags = ({ courses, testID = "course-tags" }: CourseTagsProps) =>
  courses.length === 0 ? null : (
    <View testID={testID} className="mt-2 flex-row flex-wrap gap-1.5">
      {courses.map((c) => (
        <View key={`${c.link}-${c.courseId}`} className="rounded-full bg-white/15 px-2.5 py-1">
          <Text numberOfLines={1} className="text-[11px] font-semibold text-white">
            {LINK_PREFIX[c.link]}
            {c.courseName}
          </Text>
        </View>
      ))}
    </View>
  );
