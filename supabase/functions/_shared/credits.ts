export const CHARS_PER_CREDIT = 100;

export function calculateCost(characterCount: number): number {
  const count = Math.max(0, Math.floor(characterCount));
  return Math.max(1, Math.ceil(count / CHARS_PER_CREDIT));
}
