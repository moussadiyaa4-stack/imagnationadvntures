# imgntionadvnturs Owner Admin Dashboard

Standalone web-based Owner Admin Console decoupled from the Android APK and connected to the same Supabase project.

## Security Architecture
- **No Hardcoded Passwords / Service Keys**: Authentication uses Supabase Auth (`signInWithPassword`) and immediately verifies `profiles.role === 'OWNER_ADMIN'` and `profiles.is_suspended === false` on the client AND inside PostgreSQL Row Level Security (`public.is_owner_admin()`).
- **Private Paid PDFs**: `PAID` and `LOCKED` chapters upload to the private `chapter-pdfs-paid` bucket; `FREE` chapters upload to `chapter-pdfs-free`.
- **Mandatory Audit Logging**: Wallet adjustments (`admin_adjust_wallet`), account suspensions (`admin_set_user_suspension`), and content/settings updates record entries in `public.admin_audit_logs`.

## Running Locally
```bash
cd admin-dashboard
SUPABASE_URL="https://<your-project-ref>.supabase.co" \
SUPABASE_PUBLISHABLE_KEY="<your-publishable-or-anon-key>" \
npm start
```
Then open `http://localhost:4173` in your browser (or enter your Supabase Project URL and Publishable/Anon Key directly in the connection form).

## Running Dashboard Tests
```bash
cd admin-dashboard
npm test
```
