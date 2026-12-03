/// <reference types="node" />
import { describe, it } from "node:test";
import assert from "node:assert/strict";
import { EventSchedule, formatDateTime, LocalDateTime } from "./dates";

describe("LocalDateTime", () => {
  it("lê data com e sem horário, sem passar por fuso", () => {
    assert.equal(LocalDateTime.parse("2026-12-10T19:05:00")?.toIso(), "2026-12-10T19:05:00");
    assert.equal(LocalDateTime.parse("2026-12-10")?.toIso(), "2026-12-10");
    assert.equal(LocalDateTime.parse("10/12/2026"), null);
  });

  it("junta data e horário que o backend manda separados", () => {
    assert.equal(LocalDateTime.of("2026-12-10", "19:00:00")?.toIso(), "2026-12-10T19:00:00");
  });
});

describe("formatDateTime", () => {
  it("mostra data e hora no formato das telas", () => {
    assert.equal(formatDateTime("2026-11-20T10:15:00"), "20/11/2026 às 10h15");
    assert.equal(formatDateTime(null), "");
  });
});

describe("EventSchedule", () => {
  it("mesmo dia: uma data e o intervalo de horas", () => {
    const s = EventSchedule.fromIso("2026-11-22T19:00:00", "2026-11-22T22:00:00");
    assert.deepEqual(s.describe(), { date: "22/11/2026", time: "19h às 22h" });
  });

  it("vários dias: período e horários de início e término", () => {
    const s = EventSchedule.fromIso("2026-11-22T19:00:00", "2026-11-24T22:00:00");
    assert.deepEqual(s.describe(), { date: "22/11/2026 a 24/11/2026", time: "Início 19h · término 22h" });
  });

  it("sem horário de término, o evento dura até o fim do dia (mesma regra do backend)", () => {
    const s = EventSchedule.fromIso("2026-12-10", "2026-12-10");
    assert.equal(s.hasEnded(new Date(2026, 11, 10, 23, 59)), false);
    assert.equal(s.hasEnded(new Date(2026, 11, 11, 0, 1)), true);
  });
});
