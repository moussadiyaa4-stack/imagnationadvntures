-- 003_storage_buckets.sql
-- Supabase Storage buckets for novel covers, free chapter PDFs, and private paid chapter PDFs.

insert into storage.buckets (id, name, public)
values
  ('novel-covers', 'novel-covers', true),
  ('chapter-pdfs-free', 'chapter-pdfs-free', true),
  ('chapter-pdfs-paid', 'chapter-pdfs-paid', false)
on conflict (id) do nothing;

-- Novel Covers: Public read, Owner Admin write
create policy "novel_covers_public_read"
  on storage.objects for select
  using (bucket_id = 'novel-covers');

create policy "novel_covers_admin_write"
  on storage.objects for all
  using (bucket_id = 'novel-covers' and public.is_owner_admin())
  with check (bucket_id = 'novel-covers' and public.is_owner_admin());

-- Free Chapter PDFs: Public read for guests & users, Owner Admin write
create policy "free_pdfs_public_read"
  on storage.objects for select
  using (bucket_id = 'chapter-pdfs-free');

create policy "free_pdfs_admin_write"
  on storage.objects for all
  using (bucket_id = 'chapter-pdfs-free' and public.is_owner_admin())
  with check (bucket_id = 'chapter-pdfs-free' and public.is_owner_admin());

-- Paid Chapter PDFs: STRICTLY PRIVATE bucket.
-- No public read policy! Only Owner Admin can upload/manage objects directly.
-- Authorized users receive short-lived signed URLs from the get-chapter-pdf-url Edge Function
-- after server-side verification of user_chapter_unlocks.
create policy "paid_pdfs_admin_only"
  on storage.objects for all
  using (bucket_id = 'chapter-pdfs-paid' and public.is_owner_admin())
  with check (bucket_id = 'chapter-pdfs-paid' and public.is_owner_admin());
