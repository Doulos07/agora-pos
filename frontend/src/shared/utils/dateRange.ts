const DEFAULT_TIME_ZONE = "America/Argentina/Buenos_Aires";

/**
 * Formatea un instante `Date` como `YYYY-MM-DD` en la zona horaria indicada
 * (evita la deriva de `toISOString().slice(0, 10)` entre 21:00 y 23:59 ART).
 */
export const getLocalDateString = (
  date: Date = new Date(),
  timeZone: string = DEFAULT_TIME_ZONE,
): string => {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(date);

  const year = parts.find((p) => p.type === "year")?.value ?? "1970";
  const month = parts.find((p) => p.type === "month")?.value ?? "01";
  const day = parts.find((p) => p.type === "day")?.value ?? "01";
  return `${year}-${month}-${day}`;
};

const shiftLocalDate = (ymd: string, deltaDays: number): string => {
  const [y, m, d] = ymd.split("-").map(Number);
  const utcMidday = new Date(Date.UTC(y ?? 1970, (m ?? 1) - 1, (d ?? 1) + deltaDays, 12));
  return utcMidday.toISOString().slice(0, 10);
};

export const getDefaultDateRange = (
  daysBack: number = 29,
  timeZone: string = DEFAULT_TIME_ZONE,
): { desde: string; hasta: string } => {
  const hasta = getLocalDateString(new Date(), timeZone);
  return {
    desde: shiftLocalDate(hasta, -daysBack),
    hasta,
  };
};

export const getCurrentMonthRange = (
  timeZone: string = DEFAULT_TIME_ZONE,
): { desde: string; hasta: string } => {
  const hasta = getLocalDateString(new Date(), timeZone);
  return {
    desde: `${hasta.slice(0, 8)}01`,
    hasta,
  };
};

const getTimeZoneOffsetMs = (utcMs: number, timeZone: string): number => {
  const date = new Date(utcMs);
  const parts = new Intl.DateTimeFormat("en-US", {
    timeZone,
    hour12: false,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
    second: "2-digit",
  }).formatToParts(date);

  const get = (type: string) => Number(parts.find((p) => p.type === type)?.value ?? 0);
  const hour = get("hour") === 24 ? 0 : get("hour");
  const tzAsUtc = Date.UTC(
    get("year"),
    get("month") - 1,
    get("day"),
    hour,
    get("minute"),
    get("second"),
  );
  return tzAsUtc - utcMs;
};

const zonedWallTimeToIso = (
  ymd: string,
  hour: number,
  minute: number,
  second: number,
  ms: number,
  timeZone: string,
): string => {
  const [y, m, d] = ymd.split("-").map(Number);
  const naiveUtc = Date.UTC(y ?? 1970, (m ?? 1) - 1, d ?? 1, hour, minute, second, ms);
  const firstOffset = getTimeZoneOffsetMs(naiveUtc, timeZone);
  let targetUtc = naiveUtc - firstOffset;
  const secondOffset = getTimeZoneOffsetMs(targetUtc, timeZone);
  if (secondOffset !== firstOffset) {
    targetUtc = naiveUtc - secondOffset;
  }
  return new Date(targetUtc).toISOString();
};

export const localDateToUtcRange = (
  desde: string,
  hasta: string,
  timeZone: string = DEFAULT_TIME_ZONE,
): { desdeIso: string; hastaIso: string } => ({
  desdeIso: zonedWallTimeToIso(desde, 0, 0, 0, 0, timeZone),
  hastaIso: zonedWallTimeToIso(hasta, 23, 59, 59, 999, timeZone),
});
