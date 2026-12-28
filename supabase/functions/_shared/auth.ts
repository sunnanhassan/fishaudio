import { createClient, SupabaseClient, User } from "jsr:@supabase/supabase-js@2";
import { APP_CHECK_HEADER, appCheckOptionsFromEnv, verifyAppCheck } from "./appcheck.ts";
import { json } from "./responses.ts";

export function createSupabase(req: Request): SupabaseClient {
  return createClient(
    Deno.env.get("SUPABASE_URL")!,
    Deno.env.get("SUPABASE_ANON_KEY")!,
    { global: { headers: { Authorization: req.headers.get("Authorization")! } } },
  );
}

export function createServiceClient(): SupabaseClient {
  return createClient(
    Deno.env.get("SUPABASE_URL")!,
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,
  );
}

/**
 * Checks App Check (when enforced), then the user's JWT.
 * `denied` is a ready 403 response when App Check fails; handlers return it as-is.
 * 403 (not 401) so the app doesn't treat it as an expired session and refresh in a loop.
 */
export async function requireUser(req: Request): Promise<{ supabase: SupabaseClient; user: User | null; denied: Response | null }> {
  const supabase = createSupabase(req);
  const check = await verifyAppCheck(req.headers.get(APP_CHECK_HEADER), appCheckOptionsFromEnv());
  if (!check.ok) return { supabase, user: null, denied: json({ error: "app_check_failed", detail: check.reason }, 403) };
  const { data: { user }, error } = await supabase.auth.getUser();
  return { supabase, user: error ? null : user, denied: null };
}
