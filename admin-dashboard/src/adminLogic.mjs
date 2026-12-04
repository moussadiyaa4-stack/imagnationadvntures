// Pure domain validation, RBAC role guards, storage bucket routing, and formatting helpers
// Tested independently via `node --test tests/adminLogic.test.mjs`.

export function normalizeSupabaseUrl(rawUrl) {
  const trimmed = String(rawUrl || "").trim().replace(/\/+$/, "");
  if (!trimmed || trimmed.toLowerCase().includes("supabase.com/dashboard")) {
    return trimmed;
  }
  return trimmed
    .replace(/\/(rest|auth|storage|functions|realtime)\/v1.*$/i, "")
    .replace(/\/+$/, "");
}

export function validateSupabaseCredentials(rawUrl, rawKey) {
  const url = normalizeSupabaseUrl(rawUrl);
  const key = String(rawKey || "").trim();

  if (!url || url.includes("YOUR_SUPABASE_URL")) {
    return { valid: false, error: "Supabase Project URL is required." };
  }
  if (url.includes("supabase.com/dashboard")) {
    return { valid: false, error: "Use the API Project URL (https://<ref>.supabase.co), not the dashboard URL." };
  }
  if (!url.startsWith("https://")) {
    return { valid: false, error: "Supabase Project URL must start with https://." };
  }
  if (!key || key.includes("YOUR_SUPABASE_")) {
    return { valid: false, error: "Supabase Publishable or Anon Key is required." };
  }
  if (key.startsWith("sb_secret_") || key.toLowerCase().includes("service_role")) {
    return { valid: false, error: "Never place a secret/service_role key in the browser dashboard." };
  }
  return { valid: true, url, key };
}

export function verifyOwnerAdminProfile(profile) {
  if (!profile) {
    return { allowed: false, reason: "No profile record found for authenticated user." };
  }
  if (profile.is_suspended === true) {
    return { allowed: false, reason: "This account is suspended." };
  }
  if (profile.role !== "OWNER_ADMIN") {
    return { allowed: false, reason: "Access denied: OWNER_ADMIN role required." };
  }
  return { allowed: true };
}

export function resolveChapterBucket(accessType) {
  const normalized = String(accessType || "LOCKED").toUpperCase();
  if (normalized === "FREE") return "chapter-pdfs-free";
  return "chapter-pdfs-paid";
}

export function validateWalletAdjustment({ userId, currency, amount, reason }) {
  if (!userId) return { valid: false, error: "Target user is required." };
  if (currency !== "COINS" && currency !== "DIAMONDS") {
    return { valid: false, error: "Currency must be COINS or DIAMONDS." };
  }
  const num = Number(amount);
  if (!Number.isInteger(num) || num === 0) {
    return { valid: false, error: "Amount must be a non-zero integer." };
  }
  if (!String(reason || "").trim()) {
    return { valid: false, error: "An audit reason is required for manual adjustments." };
  }
  return { valid: true, amount: num };
}

export function sanitizeStorageFileName(fileName) {
  return String(fileName || "file")
    .trim()
    .replace(/[^a-zA-Z0-9._-]/g, "_");
}
