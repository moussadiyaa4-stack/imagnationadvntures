// Supabase Edge Function: get-chapter-pdf-url
// Returns a short-lived signed URL for private Paid chapter PDFs only after verifying JWT + unlock entitlement.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

Deno.serve(async (req) => {
  try {
    const { chapterId } = await req.json();
    if (!chapterId) {
      return new Response(JSON.stringify({ error: "chapterId is required" }), { status: 400 });
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL")!;
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY")!;
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;

    const authHeader = req.headers.get("Authorization") ?? "";
    const userClient = createClient(supabaseUrl, anonKey, {
      global: { headers: { Authorization: authHeader } },
    });
    const adminClient = createClient(supabaseUrl, serviceRoleKey);

    const { data: chapter, error: chErr } = await adminClient
      .from("chapters")
      .select("id, access_type, pdf_storage_path, publication_status")
      .eq("id", chapterId)
      .single();

    if (chErr || !chapter || chapter.publication_status !== "PUBLISHED" || !chapter.pdf_storage_path) {
      return new Response(JSON.stringify({ error: "Chapter PDF unavailable" }), { status: 404 });
    }

    if (chapter.access_type === "LOCKED") {
      return new Response(JSON.stringify({ error: "Chapter is locked" }), { status: 403 });
    }

    if (chapter.access_type === "FREE") {
      const { data: pub } = adminClient.storage
        .from("chapter-pdfs-free")
        .getPublicUrl(chapter.pdf_storage_path);
      return new Response(JSON.stringify({ url: pub.publicUrl, signed: false }), {
        headers: { "Content-Type": "application/json" },
      });
    }

    // PAID chapter requires authenticated, non-suspended user + unlock record
    const { data: { user }, error: userErr } = await userClient.auth.getUser();
    if (userErr || !user) {
      return new Response(JSON.stringify({ error: "Authentication required" }), { status: 401 });
    }

    const { data: profile } = await adminClient
      .from("profiles")
      .select("is_suspended")
      .eq("id", user.id)
      .maybeSingle();

    if (profile?.is_suspended) {
      return new Response(JSON.stringify({ error: "Account suspended" }), { status: 403 });
    }

    const { data: unlock } = await adminClient
      .from("user_chapter_unlocks")
      .select("id")
      .eq("user_id", user.id)
      .eq("chapter_id", chapterId)
      .maybeSingle();

    if (!unlock) {
      return new Response(JSON.stringify({ error: "Chapter not unlocked" }), { status: 403 });
    }

    const { data: signed, error: signErr } = await adminClient.storage
      .from("chapter-pdfs-paid")
      .createSignedUrl(chapter.pdf_storage_path, 60);

    if (signErr || !signed?.signedUrl) {
      return new Response(JSON.stringify({ error: "Failed to create signed URL" }), { status: 500 });
    }

    return new Response(JSON.stringify({ url: signed.signedUrl, signed: true, expiresIn: 60 }), {
      headers: { "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(JSON.stringify({ error: String(err) }), { status: 500 });
  }
});
