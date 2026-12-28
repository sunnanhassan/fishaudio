const BASE = "https://api.fish.audio";

export interface FishTTSInput {
  text: string;
  model?: string; // model header, default "s3-pro"
  referenceId?: string; // cloned voice model id
  format?: "mp3" | "wav" | "pcm" | "opus";
  language?: string;
  latency?: "normal" | "balanced" | "low";
  chunkLength?: number;
  speed?: number; // prosody.speed, 0.5..2.0
}

export interface FishModel {
  id: string;
  title: string;
  state: string;
  languages: string[];
}

function apiKey(): string {
  const key = Deno.env.get("FISH_AUDIO_API_KEY");
  if (!key) throw new Error("FISH_AUDIO_API_KEY is not set");
  return key;
}

export async function tts(input: FishTTSInput): Promise<Uint8Array> {
  const body: Record<string, unknown> = {
    text: input.text,
    format: input.format ?? "mp3",
  };
  if (input.referenceId) body.reference_id = input.referenceId;
  if (input.language) body.language = input.language;
  if (input.latency) body.latency = input.latency;
  if (input.chunkLength) body.chunk_length = input.chunkLength;
  if (input.speed && input.speed !== 1) body.prosody = { speed: input.speed };

  const resp = await fetch(`${BASE}/v1/tts`, {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey()}`,
      "Content-Type": "application/json",
      model: input.model ?? "s3-pro",
    },
    body: JSON.stringify(body),
  });

  if (!resp.ok) {
    const detail = await resp.text();
    throw new Error(`Fish Audio TTS failed (${resp.status}): ${detail}`);
  }
  return new Uint8Array(await resp.arrayBuffer());
}

export async function createModel(opts: {
  title: string;
  audio: Uint8Array<ArrayBuffer>;
  filename?: string;
  texts?: string[];
}): Promise<FishModel> {
  const form = new FormData();
  form.set("type", "tts");
  form.set("title", opts.title);
  form.set("train_mode", "fast");
  form.set("visibility", "private");
  // The app records 16 kHz mono WAV (a format Fish Audio lists as supported for references).
  form.set("voices", new File([opts.audio], opts.filename ?? "reference.wav", { type: "audio/wav" }));
  if (opts.texts) form.set("texts", JSON.stringify(opts.texts));

  const resp = await fetch(`${BASE}/model`, {
    method: "POST",
    headers: { Authorization: `Bearer ${apiKey()}` },
    body: form,
  });

  if (!resp.ok) {
    const detail = await resp.text();
    throw new Error(`Fish Audio create model failed (${resp.status}): ${detail}`);
  }
  const data = await resp.json();
  return {
    id: data._id as string,
    title: data.title as string,
    state: data.state as string,
    languages: (data.languages ?? []) as string[],
  };
}
