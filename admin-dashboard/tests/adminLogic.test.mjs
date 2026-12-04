import test from "node:test";
import assert from "node:assert/strict";
import {
  normalizeSupabaseUrl,
  resolveChapterBucket,
  sanitizeStorageFileName,
  validateSupabaseCredentials,
  validateWalletAdjustment,
  verifyOwnerAdminProfile
} from "../src/adminLogic.mjs";

test("normalizeSupabaseUrl strips whitespace, trailing slashes, and API paths like /rest/v1", () => {
  assert.equal(normalizeSupabaseUrl("  https://abc.supabase.co/// "), "https://abc.supabase.co");
  assert.equal(normalizeSupabaseUrl("https://abc.supabase.co/rest/v1/"), "https://abc.supabase.co");
  assert.equal(normalizeSupabaseUrl("https://abc.supabase.co/auth/v1"), "https://abc.supabase.co");
});

test("validateSupabaseCredentials rejects dashboard URLs and secret keys", () => {
  const dash = validateSupabaseCredentials("https://supabase.com/dashboard/project/abc", "sb_publishable_123");
  assert.equal(dash.valid, false);

  const secret = validateSupabaseCredentials("https://abc.supabase.co", "sb_secret_xyz");
  assert.equal(secret.valid, false);

  const ok = validateSupabaseCredentials("https://abc.supabase.co/", "sb_publishable_123");
  assert.equal(ok.valid, true);
  assert.equal(ok.url, "https://abc.supabase.co");
});

test("verifyOwnerAdminProfile enforces OWNER_ADMIN and blocks suspended accounts", () => {
  assert.equal(verifyOwnerAdminProfile(null).allowed, false);
  assert.equal(verifyOwnerAdminProfile({ role: "USER", is_suspended: false }).allowed, false);
  assert.equal(verifyOwnerAdminProfile({ role: "OWNER_ADMIN", is_suspended: true }).allowed, false);
  assert.equal(verifyOwnerAdminProfile({ role: "OWNER_ADMIN", is_suspended: false }).allowed, true);
});

test("resolveChapterBucket routes FREE to public bucket and PAID/LOCKED to private bucket", () => {
  assert.equal(resolveChapterBucket("FREE"), "chapter-pdfs-free");
  assert.equal(resolveChapterBucket("PAID"), "chapter-pdfs-paid");
  assert.equal(resolveChapterBucket("LOCKED"), "chapter-pdfs-paid");
});

test("validateWalletAdjustment requires valid currency, non-zero integer, and reason", () => {
  assert.equal(validateWalletAdjustment({ userId: "u1", currency: "COINS", amount: 0, reason: "test" }).valid, false);
  assert.equal(validateWalletAdjustment({ userId: "u1", currency: "GOLD", amount: 10, reason: "test" }).valid, false);
  assert.equal(validateWalletAdjustment({ userId: "u1", currency: "DIAMONDS", amount: 25, reason: "" }).valid, false);
  const valid = validateWalletAdjustment({ userId: "u1", currency: "DIAMONDS", amount: -10, reason: "Refund" });
  assert.equal(valid.valid, true);
  assert.equal(valid.amount, -10);
});

test("sanitizeStorageFileName strips unsafe path characters", () => {
  assert.equal(sanitizeStorageFileName("my chapter #1 (final).pdf"), "my_chapter__1__final_.pdf");
});
