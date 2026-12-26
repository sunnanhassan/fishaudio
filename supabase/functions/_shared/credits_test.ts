import { assertEquals } from "jsr:@std/assert@1";
import { CHARS_PER_CREDIT, calculateCost } from "./credits.ts";

Deno.test("calculateCost: minimum is 1 credit", () => {
  assertEquals(calculateCost(0), 1);
  assertEquals(calculateCost(1), 1);
});

Deno.test("calculateCost: boundary at CHARS_PER_CREDIT", () => {
  assertEquals(calculateCost(CHARS_PER_CREDIT), 1);
  assertEquals(calculateCost(CHARS_PER_CREDIT + 1), 2);
});

Deno.test("calculateCost: rounds up", () => {
  assertEquals(calculateCost(250), 3);
});

Deno.test("calculateCost: negative input clamps to minimum", () => {
  assertEquals(calculateCost(-5), 1);
});
