// Firebase App Check verification for Edge Functions.
// Docs: https://firebase.google.com/docs/app-check/custom-resource-backend
import { createRemoteJWKSet, type JWTVerifyGetKey, jwtVerify } from "npm:jose@5.9.6";

export const APP_CHECK_HEADER = "X-Firebase-AppCheck";

const firebaseKeys = createRemoteJWKSet(new URL("https://firebaseappcheck.googleapis.com/v1/jwks"));

export interface AppCheckOptions {
  /** When false, every request passes (local dev, or before Firebase is set up). */
  enforce: boolean;
  /** Firebase project NUMBER (not the id), from Project settings > General. */
  projectNumber?: string;
  /** Override for tests. */
  keys?: JWTVerifyGetKey;
}

export type AppCheckResult = { ok: true } | { ok: false; reason: string };

export function appCheckOptionsFromEnv(): AppCheckOptions {
  return {
    enforce: Deno.env.get("APP_CHECK_ENFORCE") === "true",
    projectNumber: Deno.env.get("FIREBASE_PROJECT_NUMBER") ?? undefined,
  };
}

export async function verifyAppCheck(token: string | null, opts: AppCheckOptions): Promise<AppCheckResult> {
  if (!opts.enforce) return { ok: true };
  // Fail closed: enforcing without a project number would otherwise accept nothing useful.
  if (!opts.projectNumber) return { ok: false, reason: "App Check is enforced but FIREBASE_PROJECT_NUMBER is not set" };
  if (!token) return { ok: false, reason: "missing App Check token" };
  try {
    await jwtVerify(token, opts.keys ?? firebaseKeys, {
      algorithms: ["RS256"],
      issuer: `https://firebaseappcheck.googleapis.com/${opts.projectNumber}`,
      audience: `projects/${opts.projectNumber}`,
    });
    return { ok: true };
  } catch {
    return { ok: false, reason: "invalid App Check token" };
  }
}
