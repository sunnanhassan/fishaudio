import { createServiceClient } from "../_shared/auth.ts";
import { handleOptions, json } from "../_shared/responses.ts";

async function handler(req: Request): Promise<Response> {
  if (req.method === "OPTIONS") return handleOptions();

  const url = new URL(req.url);
  const key = url.searchParams.get("key") ?? "welcome";
  const service = createServiceClient();

  const { data, error } = await service.from("app_config").select("*").eq("key", key).single();
  if (error) return json({ error: "not_found" }, 404);

  return json({
    title: data.title,
    message: data.message,
    cancelable: data.cancelable,
    confirmText: data.confirm_text,
    dismissText: data.dismiss_text,
    action: data.action,
    version: data.version,
    enabled: data.enabled,
  });
}

Deno.serve(handler);
