import { badRequest, handleOptions, json } from "../_shared/responses.ts";
import { calculateCost } from "../_shared/credits.ts";

async function handler(req: Request): Promise<Response> {
  if (req.method === "OPTIONS") return handleOptions();

  const body = await req.json().catch(() => null);
  const characterCount = body?.characterCount;
  if (typeof characterCount !== "number" || characterCount < 0) {
    return badRequest("characterCount is required and must be >= 0");
  }

  return json({ characterCount, creditCost: calculateCost(characterCount) });
}

Deno.serve(handler);
