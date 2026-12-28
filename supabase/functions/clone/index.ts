import { createServiceClient, requireUser } from "../_shared/auth.ts";
import { badRequest, handleOptions, json, unauthorized } from "../_shared/responses.ts";
import { createModel } from "../_shared/fishaudio.ts";

const CLONE_COST = 20;

function decodeBase64(s: string): Uint8Array<ArrayBuffer> {
  const bin = atob(s);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
  return bytes;
}

async function handler(req: Request): Promise<Response> {
  if (req.method === "OPTIONS") return handleOptions();

  const { user, denied } = await requireUser(req);
  if (denied) return denied;
  if (!user) return unauthorized();

  const body = await req.json().catch(() => null);
  const name = (body?.name ?? "").toString().trim();
  const base64 = body?.referenceAudioBase64 as string | undefined;
  if (!name) return badRequest("name is required");
  if (!base64) return badRequest("referenceAudioBase64 is required");
  // ~60 s of AAC is about 1 MB; reject anything far larger before decoding.
  if (base64.length > 7_000_000) return badRequest("reference audio is too large (max ~5 MB)");
  if (name.length > 60) return badRequest("name is longer than 60 characters");

  const service = createServiceClient();

  const { data: deducted } = await service.rpc("deduct_credits", {
    p_user_id: user.id,
    p_amount: CLONE_COST,
    p_reason: "clone",
  });
  if (!deducted) return json({ error: "insufficient_credits" }, 402);

  const jobId = crypto.randomUUID();
  await service.from("jobs").insert({
    id: jobId,
    user_id: user.id,
    type: "clone",
    title: name,
    transcript: name,
    status: "processing",
  });

  try {
    const model = await createModel({ title: name, audio: decodeBase64(base64) });
    const { data: voice, error: voiceErr } = await service
      .from("voices")
      .insert({
        type: "tts",
        owner_id: user.id, // private to the user who cloned it
        name,
        fish_model_id: model.id,
        is_active: true,
        searchable_text: name.toLowerCase(),
      })
      .select("id")
      .single();
    if (voiceErr) throw voiceErr;

    await service.from("jobs").update({ status: "completed", voice_id: voice.id }).eq("id", jobId);
    return json({ jobId, message: "completed", voiceId: voice.id, fishModelId: model.id });
  } catch (err) {
    const detail = err instanceof Error ? err.message : String(err);
    await service.rpc("refund_credits", { p_user_id: user.id, p_amount: CLONE_COST, p_reason: "refund" });
    await service.from("jobs").update({ status: "failed", error: detail }).eq("id", jobId);
    return json({ error: "clone_failed", detail }, 500);
  }
}

Deno.serve(handler);
