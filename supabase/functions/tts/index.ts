import { createServiceClient, requireUser } from "../_shared/auth.ts";
import { badRequest, handleOptions, json, unauthorized } from "../_shared/responses.ts";
import { calculateCost } from "../_shared/credits.ts";
import { tts as fishTts } from "../_shared/fishaudio.ts";

async function handler(req: Request): Promise<Response> {
  if (req.method === "OPTIONS") return handleOptions();

  const { user, denied } = await requireUser(req);
  if (denied) return denied;
  if (!user) return unauthorized();

  const body = await req.json().catch(() => null);
  const text = (body?.text ?? "").toString().trim();
  if (!text) return badRequest("text is required");
  if (text.length > 1000) return badRequest("text is longer than 1000 characters");
  const voiceId = body?.voice_id as number | undefined;
  const title = (body?.title ?? "").toString().trim().slice(0, 80) || null;
  const speedRaw = Number(body?.speed ?? 1);
  if (!Number.isFinite(speedRaw) || speedRaw < 0.5 || speedRaw > 2) return badRequest("speed must be between 0.5 and 2.0");
  const format: "mp3" | "wav" = body?.format === "wav" ? "wav" : "mp3";

  const service = createServiceClient();

  let referenceId: string | undefined;
  if (voiceId) {
    const { data: voice } = await service
      .from("voices")
      .select("fish_model_id")
      .eq("id", voiceId)
      .single();
    referenceId = voice?.fish_model_id ?? undefined;
    if (!referenceId) return badRequest("voice not found or has no fish_model_id");
  }

  const cost = calculateCost(text.length);
  const { data: deducted } = await service.rpc("deduct_credits", {
    p_user_id: user.id,
    p_amount: cost,
    p_reason: "tts",
  });
  if (!deducted) return json({ error: "insufficient_credits" }, 402);

  const jobId = crypto.randomUUID();
  await service.from("jobs").insert({
    id: jobId,
    user_id: user.id,
    voice_id: voiceId ?? null,
    type: "tts",
    title,
    transcript: text,
    status: "processing",
  });

  try {
    const audio = await fishTts({ text, referenceId, speed: speedRaw, format });
    const path = `${user.id}/${jobId}.${format}`;
    const { error: uploadErr } = await service.storage.from("audio").upload(path, audio, {
      contentType: format === "wav" ? "audio/wav" : "audio/mpeg",
    });
    if (uploadErr) throw uploadErr;

    const publicUrl = service.storage.from("audio").getPublicUrl(path).data.publicUrl;
    await service.from("jobs").update({ status: "completed", audio_url: publicUrl }).eq("id", jobId);
    return json({ jobId, message: "completed", audioUrl: publicUrl });
  } catch (err) {
    const detail = err instanceof Error ? err.message : String(err);
    await service.rpc("refund_credits", { p_user_id: user.id, p_amount: cost, p_reason: "refund" });
    await service.from("jobs").update({ status: "failed", error: detail }).eq("id", jobId);
    return json({ error: "tts_failed", detail }, 500);
  }
}

Deno.serve(handler);
