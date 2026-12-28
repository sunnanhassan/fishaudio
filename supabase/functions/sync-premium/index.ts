import { createServiceClient, requireUser } from "../_shared/auth.ts";
import { handleOptions, json, unauthorized } from "../_shared/responses.ts";

async function handler(req: Request): Promise<Response> {
  if (req.method === "OPTIONS") return handleOptions();

  const { user, denied } = await requireUser(req);
  if (denied) return denied;
  if (!user) return unauthorized();

  const body = await req.json().catch(() => null);
  const rcAppUserId = (body?.rcAppUserId ?? body?.rc_app_user_id ?? "").toString();

  const service = createServiceClient();
  if (rcAppUserId) {
    await service.from("profiles").update({ rc_app_user_id: rcAppUserId }).eq("id", user.id);
  }

  const { data: profile } = await service.from("profiles").select("premium").eq("id", user.id).single();
  return json({ isPremium: profile?.premium ?? false });
}

Deno.serve(handler);
