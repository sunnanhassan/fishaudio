import { createServiceClient, requireUser } from "../_shared/auth.ts";
import { handleOptions, json, unauthorized } from "../_shared/responses.ts";

async function handler(req: Request): Promise<Response> {
  if (req.method === "OPTIONS") return handleOptions();

  const { user, denied } = await requireUser(req);
  if (denied) return denied;
  if (!user) return unauthorized();

  const service = createServiceClient();
  const { data, error } = await service.rpc("claim_reward_ad", { p_user_id: user.id });
  if (error) return json({ error: error.message }, 500);
  return json(data);
}

Deno.serve(handler);
