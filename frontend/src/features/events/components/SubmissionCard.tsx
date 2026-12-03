import { View } from "react-native";
import { Calendar, Clock, MapPin, MonitorPlay, UserRound } from "lucide-react-native";
import { CardLine, SubmissionCardFrame } from "@/features/review/components/SubmissionCardFrame";
import { formatDateTime, formatEventSchedule } from "../dates";
import { EVENT_STATUS } from "../status";
import type { EventSubmission } from "../types";

interface SubmissionCardProps {
  submission: EventSubmission;
  /** "owner": quem enviou acompanha; "review": a CAEX vê quem dirige o evento e quando chegou. */
  variant: "owner" | "review";
  actionLabel?: string;
  onPress: () => void;
}

export const SubmissionCard = ({ submission: s, variant, actionLabel, onPress }: SubmissionCardProps) => {
  const id = `submission-card-${s.id}`;
  const schedule = formatEventSchedule(s.startsAt, s.endsAt);
  const direction = [s.responsible.name, s.groupName].filter(Boolean).join(" · ");

  return (
    <SubmissionCardFrame
      testID={id}
      title={s.title}
      badge={EVENT_STATUS[s.status]}
      accessibilityLabel={s.title}
      note={variant === "owner" && s.status !== "AGUARDANDO_ANALISE" ? s.caexNote : null}
      footer={s.submittedAt ? `Enviado em ${formatDateTime(s.submittedAt)}` : ""}
      actionLabel={actionLabel}
      onPress={onPress}
    >
      <View className="gap-1">
        <CardLine Icon={Calendar} text={schedule.date} testID={`${id}-date`} />
        <CardLine Icon={Clock} text={schedule.time} testID={`${id}-time`} />
        <CardLine Icon={s.mode === "Online" ? MonitorPlay : MapPin} text={s.place} testID={`${id}-place`} />
        {variant === "review" && <CardLine Icon={UserRound} text={direction} testID={`${id}-direction`} />}
      </View>
    </SubmissionCardFrame>
  );
};
