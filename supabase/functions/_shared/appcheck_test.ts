import { assertEquals } from "jsr:@std/assert@1";
import { createLocalJWKSet, exportJWK, generateKeyPair, type KeyLike, SignJWT } from "npm:jose@5.9.6";
import { verifyAppCheck } from "./appcheck.ts";

const PROJECT = "123456789";
const { publicKey, privateKey } = await generateKeyPair("RS256");
const jwk = { ...(await exportJWK(publicKey)), kid: "k1", alg: "RS256" };
const keys = createLocalJWKSet({ keys: [jwk] });

function token(opts: { aud?: string; iss?: string; exp?: string; key?: KeyLike } = {}) {
  return new SignJWT({ sub: "1:123456789:android:abc" })
    .setProtectedHeader({ alg: "RS256", kid: "k1", typ: "JWT" })
    .setIssuer(opts.iss ?? `https://firebaseappcheck.googleapis.com/${PROJECT}`)
    .setAudience(opts.aud ?? `projects/${PROJECT}`)
    .setIssuedAt()
    .setExpirationTime(opts.exp ?? "1h")
    .sign(opts.key ?? privateKey);
}

const enforced = { enforce: true, projectNumber: PROJECT, keys };

Deno.test("not enforced: everything passes, even no token", async () => {
  assertEquals((await verifyAppCheck(null, { enforce: false })).ok, true);
});

Deno.test("valid token passes", async () => {
  assertEquals((await verifyAppCheck(await token(), enforced)).ok, true);
});

Deno.test("missing token is rejected", async () => {
  assertEquals(await verifyAppCheck(null, enforced), { ok: false, reason: "missing App Check token" });
});

Deno.test("wrong project (audience) is rejected", async () => {
  assertEquals((await verifyAppCheck(await token({ aud: "projects/999" }), enforced)).ok, false);
});

Deno.test("wrong issuer is rejected", async () => {
  assertEquals((await verifyAppCheck(await token({ iss: "https://evil.example" }), enforced)).ok, false);
});

Deno.test("expired token is rejected", async () => {
  assertEquals((await verifyAppCheck(await token({ exp: "-1m" }), enforced)).ok, false);
});

Deno.test("token signed by another key is rejected", async () => {
  const other = await generateKeyPair("RS256");
  assertEquals((await verifyAppCheck(await token({ key: other.privateKey }), enforced)).ok, false);
});

Deno.test("garbage token is rejected", async () => {
  assertEquals((await verifyAppCheck("not.a.jwt", enforced)).ok, false);
});

Deno.test("enforced without project number fails closed", async () => {
  assertEquals((await verifyAppCheck(await token(), { enforce: true, keys })).ok, false);
});
