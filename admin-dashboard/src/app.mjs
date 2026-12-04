import { createClient } from "https://cdn.jsdelivr.net/npm/@supabase/supabase-js@2/+esm";
import {
  resolveChapterBucket,
  sanitizeStorageFileName,
  validateSupabaseCredentials,
  validateWalletAdjustment,
  verifyOwnerAdminProfile
} from "./adminLogic.mjs";

const STORAGE_CFG_KEY = "imgntionadvnturs_admin_supabase_cfg";

let supabase = null;
let currentAdminUser = null;
const cache = {
  stats: null,
  users: [],
  wallets: [],
  novels: [],
  chapters: [],
  transactions: [],
  packages: [],
  shop: [],
  inventory: [],
  achievements: [],
  invitations: [],
  friendships: [],
  settings: [],
  auditLogs: []
};

const $ = (id) => document.getElementById(id);

function escapeHtml(val) {
  return String(val ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function showAuthMessage(msg, type = "error") {
  const el = $("auth-status-msg");
  el.textContent = msg;
  el.className = `status-banner ${type}`;
}

function showToast(msg, type = "ok") {
  const el = $("toast-banner");
  el.textContent = msg;
  el.className = `toast ${type}`;
  clearTimeout(showToast._timer);
  showToast._timer = setTimeout(() => {
    el.className = "toast hidden";
  }, 4200);
}

async function loadInitialConfig() {
  let cfg = { supabaseUrl: "", supabaseKey: "" };
  try {
    const res = await fetch("/config.json");
    if (res.ok) {
      const serverCfg = await res.json();
      if (serverCfg.supabaseUrl && serverCfg.supabaseKey) {
        cfg = serverCfg;
      }
    }
  } catch {
    // Static file host without /config.json endpoint — fall back to localStorage input.
  }

  if (!cfg.supabaseUrl || !cfg.supabaseKey) {
    try {
      const saved = JSON.parse(localStorage.getItem(STORAGE_CFG_KEY) || "{}");
      if (saved.supabaseUrl && saved.supabaseKey) {
        cfg = saved;
      }
    } catch {
      // Ignore malformed localStorage
    }
  }

  $("cfg-url").value = cfg.supabaseUrl || "";
  $("cfg-key").value = cfg.supabaseKey || "";

  if (cfg.supabaseUrl && cfg.supabaseKey) {
    initSupabaseClient(cfg.supabaseUrl, cfg.supabaseKey, true);
  }
}

function initSupabaseClient(rawUrl, rawKey, silent = false) {
  const check = validateSupabaseCredentials(rawUrl, rawKey);
  if (!check.valid) {
    if (!silent) showAuthMessage(check.error, "error");
    return false;
  }
  supabase = createClient(check.url, check.key, {
    auth: { persistSession: true, autoRefreshToken: true }
  });
  localStorage.setItem(STORAGE_CFG_KEY, JSON.stringify({ supabaseUrl: check.url, supabaseKey: check.key }));
  $("connected-project-label").textContent = check.url;
  if (!silent) {
    showAuthMessage("تم حفظ إعدادات الاتصال. سجّل الدخول الآن بحساب OWNER_ADMIN.", "ok");
  }
  return true;
}

async function verifyAndEnterDashboard() {
  if (!supabase) return;
  const { data: { user }, error: userErr } = await supabase.auth.getUser();
  if (userErr || !user) return;

  const { data: profile, error: profErr } = await supabase
    .from("profiles")
    .select("id, display_name, public_user_id, role, is_suspended")
    .eq("id", user.id)
    .maybeSingle();

  if (profErr) {
    showAuthMessage(`فشل التحقق من الصلاحية: ${profErr.message}`, "error");
    return;
  }

  const guard = verifyOwnerAdminProfile(profile);
  if (!guard.allowed) {
    await supabase.auth.signOut();
    showAuthMessage(guard.reason, "error");
    return;
  }

  currentAdminUser = { ...user, profile };
  $("admin-identity-label").textContent = `${profile.display_name || user.email} • OWNER_ADMIN`;
  $("auth-gate").classList.add("hidden");
  $("admin-shell").classList.remove("hidden");
  await refreshAllData();
}

async function logAdminAction(action, targetTable, targetId = null, metadata = {}) {
  if (!supabase) return;
  await supabase.rpc("admin_log_action", {
    p_action: action,
    p_target_table: targetTable,
    p_target_id: targetId ? String(targetId) : null,
    p_metadata: metadata
  });
}

async function refreshAllData() {
  if (!supabase) return;
  try {
    const [
      statsRes,
      profilesRes,
      walletsRes,
      novelsRes,
      chaptersRes,
      txRes,
      pkgRes,
      shopRes,
      invRes,
      achRes,
      invitesRes,
      friendsRes,
      settingsRes,
      auditRes
    ] = await Promise.all([
      supabase.rpc("admin_get_dashboard_stats"),
      supabase.from("profiles").select("*").order("created_at", { ascending: false }),
      supabase.from("user_wallets").select("*"),
      supabase.from("novels").select("*").order("created_at", { ascending: false }),
      supabase.from("chapters").select("*").order("chapter_number", { ascending: true }),
      supabase.from("currency_transactions").select("*").order("created_at", { ascending: false }).limit(150),
      supabase.from("diamond_packages").select("*").order("diamonds_amount", { ascending: true }),
      supabase.from("shop_products").select("*").order("created_at", { ascending: false }),
      supabase.from("user_inventory").select("*").order("created_at", { ascending: false }).limit(100),
      supabase.from("achievements").select("*").order("created_at", { ascending: false }),
      supabase.from("friend_invitations").select("*").order("created_at", { ascending: false }).limit(100),
      supabase.from("friendships").select("*").order("created_at", { ascending: false }).limit(100),
      supabase.from("app_settings").select("*").order("key", { ascending: true }),
      supabase.from("admin_audit_logs").select("*").order("created_at", { ascending: false }).limit(200)
    ]);

    if (statsRes.error) throw statsRes.error;
    cache.stats = statsRes.data || {};
    cache.users = profilesRes.data || [];
    cache.wallets = walletsRes.data || [];
    cache.novels = novelsRes.data || [];
    cache.chapters = chaptersRes.data || [];
    cache.transactions = txRes.data || [];
    cache.packages = pkgRes.data || [];
    cache.shop = shopRes.data || [];
    cache.inventory = invRes.data || [];
    cache.achievements = achRes.data || [];
    cache.invitations = invitesRes.data || [];
    cache.friendships = friendsRes.data || [];
    cache.settings = settingsRes.data || [];
    cache.auditLogs = auditRes.data || [];

    renderOverview();
    renderUsers();
    renderNovels();
    renderChapters();
    renderCurrency();
    renderShop();
    renderRewards();
    renderFriends();
    renderSettings();
    renderAuditLogs();
  } catch (err) {
    showToast(`خطأ أثناء تحميل البيانات: ${err.message || err}`, "error");
  }
}

function renderOverview() {
  const s = cache.stats || {};
  const cards = [
    ["إجمالي المستخدمين", s.total_users ?? 0],
    ["المستخدمون النشطون (7 أيام)", s.active_users_7d ?? 0],
    ["الحسابات الموقوفة", s.suspended_users ?? 0],
    ["الروايات المنشورة / الكل", `${s.published_novels ?? 0} / ${s.total_novels ?? 0}`],
    ["إجمالي الفصول / المدفوعة", `${s.total_chapters ?? 0} / ${s.paid_chapters ?? 0}`],
    ["مجموع Coins المتداول", s.total_coins_circulation ?? 0],
    ["مجموع Diamonds المتداول", s.total_diamonds_circulation ?? 0],
    ["منتجات المتجر المفعلة", s.active_shop_products ?? 0],
    ["الصداقات المؤكدة", s.total_friendships ?? 0]
  ];
  $("overview-metrics").innerHTML = cards
    .map(([label, val]) => `<div class="card"><h3>${escapeHtml(label)}</h3><p class="metric">${escapeHtml(val)}</p></div>`)
    .join("");

  renderTransactionsTable($("overview-transactions-table"), cache.transactions.slice(0, 15));
}

function renderTransactionsTable(container, rows) {
  if (!rows.length) {
    container.innerHTML = `<p class="muted">لا توجد معاملات مسجلة بعد.</p>`;
    return;
  }
  container.innerHTML = `
    <table>
      <thead>
        <tr><th>المستخدم</th><th>العملة</th><th>النوع</th><th>المبلغ</th><th>الوصف</th><th>التاريخ</th></tr>
      </thead>
      <tbody>
        ${rows.map((tx) => `
          <tr>
            <td><code>${escapeHtml(String(tx.user_id).slice(0, 8))}</code></td>
            <td><span class="badge ${tx.currency_type === "DIAMONDS" ? "accent" : "ok"}">${escapeHtml(tx.currency_type)}</span></td>
            <td>${escapeHtml(tx.transaction_type)}</td>
            <td><strong>${tx.amount > 0 ? `+${tx.amount}` : tx.amount}</strong></td>
            <td>${escapeHtml(tx.description)}</td>
            <td>${escapeHtml(String(tx.created_at || "").slice(0, 19).replace("T", " "))}</td>
          </tr>
        `).join("")}
      </tbody>
    </table>
  `;
}

function renderUsers() {
  const q = ($("user-search-input").value || "").trim().toLowerCase();
  const walletByUser = new Map(cache.wallets.map((w) => [w.user_id, w]));
  const filtered = cache.users.filter((u) =>
    !q ||
    (u.display_name || "").toLowerCase().includes(q) ||
    (u.public_user_id || "").toLowerCase().includes(q) ||
    (u.id || "").toLowerCase().includes(q)
  );

  if (!filtered.length) {
    $("users-table").innerHTML = `<p class="muted">لا يوجد مستخدمون مطابقون.</p>`;
    return;
  }

  $("users-table").innerHTML = `
    <table>
      <thead>
        <tr><th>الاسم</th><th>Public ID</th><th>الدور</th><th>Coins</th><th>Diamonds</th><th>الحالة</th><th>إجراءات</th></tr>
      </thead>
      <tbody>
        ${filtered.map((u) => {
          const w = walletByUser.get(u.id) || { coins_balance: 0, diamonds_balance: 0 };
          return `
            <tr>
              <td>${escapeHtml(u.display_name || "Reader")}</td>
              <td><code>${escapeHtml(u.public_user_id)}</code></td>
              <td><span class="badge ${u.role === "OWNER_ADMIN" ? "accent" : ""}">${escapeHtml(u.role)}</span></td>
              <td>${escapeHtml(w.coins_balance)}</td>
              <td>${escapeHtml(w.diamonds_balance)}</td>
              <td>${u.is_suspended ? '<span class="badge danger">موقوف</span>' : '<span class="badge ok">نشط</span>'}</td>
              <td class="actions-row">
                <button class="btn-secondary btn-sm" data-pick-user="${escapeHtml(u.id)}">تحديد للرصيد</button>
                <button class="btn-secondary btn-sm" data-history-user="${escapeHtml(u.id)}">عرض السجل</button>
                ${u.role !== "OWNER_ADMIN" ? `<button class="${u.is_suspended ? "btn-secondary" : "btn-danger"} btn-sm" data-toggle-suspend="${escapeHtml(u.id)}" data-suspended="${u.is_suspended}">${u.is_suspended ? "إعادة تفعيل" : "إيقاف"}</button>` : ""}
              </td>
            </tr>
          `;
        }).join("")}
      </tbody>
    </table>
  `;
}

function renderNovels() {
  const novelSelect = $("chapter-novel-id");
  const prevNovel = novelSelect.value;
  novelSelect.innerHTML = cache.novels.length
    ? cache.novels.map((n) => `<option value="${escapeHtml(n.id)}">${escapeHtml(n.title)}</option>`).join("")
    : `<option value="">أضف رواية أولاً</option>`;
  if (prevNovel) novelSelect.value = prevNovel;

  if (!cache.novels.length) {
    $("novels-table").innerHTML = `<p class="muted">لا توجد روايات بعد. أضف أول رواية عبر النموذج أعلاه.</p>`;
    return;
  }

  $("novels-table").innerHTML = `
    <table>
      <thead>
        <tr><th>العنوان</th><th>الكاتب</th><th>الفئة</th><th>الحالة</th><th>النشر</th><th>الغلاف</th><th>إجراءات</th></tr>
      </thead>
      <tbody>
        ${cache.novels.map((n) => `
          <tr>
            <td><strong>${escapeHtml(n.title)}</strong></td>
            <td>${escapeHtml(n.author)}</td>
            <td>${escapeHtml(n.genre)}</td>
            <td>${escapeHtml(n.novel_status)}</td>
            <td><span class="badge ${n.publication_status === "PUBLISHED" ? "ok" : ""}">${escapeHtml(n.publication_status)}</span></td>
            <td><code>${escapeHtml(n.cover_image_path || "—")}</code></td>
            <td class="actions-row">
              <button class="btn-secondary btn-sm" data-edit-novel="${escapeHtml(n.id)}">تعديل</button>
              <button class="btn-danger btn-sm" data-delete-novel="${escapeHtml(n.id)}">حذف</button>
            </td>
          </tr>
        `).join("")}
      </tbody>
    </table>
  `;
}

function renderChapters() {
  const novelTitles = new Map(cache.novels.map((n) => [n.id, n.title]));
  if (!cache.chapters.length) {
    $("chapters-table").innerHTML = `<p class="muted">لا توجد فصول مضافة بعد.</p>`;
    return;
  }

  $("chapters-table").innerHTML = `
    <table>
      <thead>
        <tr><th>الرواية</th><th>#</th><th>عنوان الفصل</th><th>الوصول</th><th>الألماس</th><th>النشر</th><th>ملف PDF</th><th>إجراءات</th></tr>
      </thead>
      <tbody>
        ${cache.chapters.map((ch) => `
          <tr>
            <td>${escapeHtml(novelTitles.get(ch.novel_id) || ch.novel_id)}</td>
            <td>${escapeHtml(ch.chapter_number)}</td>
            <td>${escapeHtml(ch.chapter_title)}</td>
            <td><span class="badge ${ch.access_type === "PAID" ? "accent" : ch.access_type === "FREE" ? "ok" : "danger"}">${escapeHtml(ch.access_type)}</span></td>
            <td>${escapeHtml(ch.diamond_price)}</td>
            <td>${escapeHtml(ch.publication_status)}</td>
            <td><code>${escapeHtml(ch.pdf_storage_path || "—")}</code></td>
            <td class="actions-row">
              <button class="btn-secondary btn-sm" data-edit-chapter="${escapeHtml(ch.id)}">تعديل</button>
              <button class="btn-danger btn-sm" data-delete-chapter="${escapeHtml(ch.id)}">حذف</button>
            </td>
          </tr>
        `).join("")}
      </tbody>
    </table>
  `;
}

function renderCurrency() {
  if (!cache.packages.length) {
    $("packages-table").innerHTML = `<p class="muted">لا توجد باقات ألماس معرفة بعد.</p>`;
  } else {
    $("packages-table").innerHTML = `
      <table>
        <thead><tr><th>الاسم</th><th>الألماس</th><th>البونص</th><th>السعر</th><th>SKU</th><th>الحالة</th><th>إجراءات</th></tr></thead>
        <tbody>
          ${cache.packages.map((p) => `
            <tr>
              <td>${escapeHtml(p.title_ar || p.title_en)}</td>
              <td>${escapeHtml(p.diamonds_amount)}</td>
              <td>+${escapeHtml(p.bonus_diamonds)}</td>
              <td>${escapeHtml(p.price_display || "—")}</td>
              <td><code>${escapeHtml(p.store_sku || "—")}</code></td>
              <td>${p.is_active ? '<span class="badge ok">Active</span>' : '<span class="badge">Inactive</span>'}</td>
              <td class="actions-row">
                <button class="btn-secondary btn-sm" data-edit-pkg="${escapeHtml(p.id)}">تعديل</button>
                <button class="btn-danger btn-sm" data-delete-pkg="${escapeHtml(p.id)}">حذف</button>
              </td>
            </tr>
          `).join("")}
        </tbody>
      </table>
    `;
  }

  const filter = $("tx-currency-filter").value;
  const rows = filter === "ALL" ? cache.transactions : cache.transactions.filter((t) => t.currency_type === filter);
  renderTransactionsTable($("currency-transactions-table"), rows);
}

function renderShop() {
  if (!cache.shop.length) {
    $("shop-table").innerHTML = `<p class="muted">لا توجد منتجات في المتجر بعد.</p>`;
  } else {
    $("shop-table").innerHTML = `
      <table>
        <thead><tr><th>المنتج</th><th>النوع</th><th>السعر (Coins)</th><th>الكمية</th><th>الحالة</th><th>إجراءات</th></tr></thead>
        <tbody>
          ${cache.shop.map((p) => `
            <tr>
              <td><strong>${escapeHtml(p.name_ar)}</strong><br><small class="muted">${escapeHtml(p.name_en)}</small></td>
              <td><span class="badge accent">${escapeHtml(p.product_type)}</span></td>
              <td>${p.is_free ? '<span class="badge ok">FREE</span>' : escapeHtml(p.coin_price)}</td>
              <td>${escapeHtml(p.limited_quantity_remaining ?? "∞")}</td>
              <td>${p.is_active ? '<span class="badge ok">Active</span>' : '<span class="badge">Hidden</span>'}</td>
              <td class="actions-row">
                <button class="btn-secondary btn-sm" data-edit-shop="${escapeHtml(p.id)}">تعديل</button>
                <button class="btn-danger btn-sm" data-delete-shop="${escapeHtml(p.id)}">حذف</button>
              </td>
            </tr>
          `).join("")}
        </tbody>
      </table>
    `;
  }

  if (!cache.inventory.length) {
    $("inventory-table").innerHTML = `<p class="muted">لا توجد مقتنيات للمستخدمين بعد.</p>`;
  } else {
    const prodNames = new Map(cache.shop.map((p) => [p.id, p.name_ar]));
    $("inventory-table").innerHTML = `
      <table>
        <thead><tr><th>المستخدم</th><th>المنتج</th><th>الكمية</th><th>مُجهّز</th><th>مُفعّل</th><th>تاريخ الانتهاء</th></tr></thead>
        <tbody>
          ${cache.inventory.map((i) => `
            <tr>
              <td><code>${escapeHtml(String(i.user_id).slice(0, 8))}</code></td>
              <td>${escapeHtml(prodNames.get(i.product_id) || i.product_id)}</td>
              <td>${escapeHtml(i.quantity)}</td>
              <td>${i.is_equipped ? "نعم" : "لا"}</td>
              <td>${i.is_activated ? "نعم" : "لا"}</td>
              <td>${escapeHtml(i.expires_at ? String(i.expires_at).slice(0, 19).replace("T", " ") : "—")}</td>
            </tr>
          `).join("")}
        </tbody>
      </table>
    `;
  }
}

function getSettingVal(key, field, fallback) {
  const found = cache.settings.find((s) => s.key === key);
  if (!found || found.value == null) return fallback;
  return found.value[field] ?? fallback;
}

function renderRewards() {
  $("rw-daily-enabled").checked = Boolean(getSettingVal("daily_login_rewards_enabled", "enabled", true));
  $("rw-daily-amount").value = getSettingVal("daily_login_reward_coins", "amount", 40);
  $("rw-reading-enabled").checked = Boolean(getSettingVal("reading_rewards_enabled", "enabled", true));
  $("rw-reading-amount").value = getSettingVal("reading_reward_coins", "amount", 15);
  $("rw-ach-enabled").checked = Boolean(getSettingVal("achievements_enabled", "enabled", true));
  $("rw-mini-enabled").checked = Boolean(getSettingVal("mini_games_enabled", "enabled", true));
  $("rw-mini-cap").value = getSettingVal("mini_game_daily_cap_coins", "amount", 100);

  if (!cache.achievements.length) {
    $("achievements-table").innerHTML = `<p class="muted">لا توجد إنجازات مضافة بعد.</p>`;
  } else {
    $("achievements-table").innerHTML = `
      <table>
        <thead><tr><th>Code</th><th>العنوان</th><th>المكافأة</th><th>الهدف</th><th>الحالة</th><th>إجراءات</th></tr></thead>
        <tbody>
          ${cache.achievements.map((a) => `
            <tr>
              <td><code>${escapeHtml(a.code)}</code></td>
              <td>${escapeHtml(a.title_ar)}</td>
              <td>${escapeHtml(a.reward_coins)} Coins</td>
              <td>${escapeHtml(a.target_value)}</td>
              <td>${a.is_active ? '<span class="badge ok">Active</span>' : '<span class="badge">Off</span>'}</td>
              <td class="actions-row">
                <button class="btn-secondary btn-sm" data-edit-ach="${escapeHtml(a.id)}">تعديل</button>
                <button class="btn-danger btn-sm" data-delete-ach="${escapeHtml(a.id)}">حذف</button>
              </td>
            </tr>
          `).join("")}
        </tbody>
      </table>
    `;
  }
}

function renderFriends() {
  $("inv-enabled").checked = Boolean(getSettingVal("whatsapp_invites_enabled", "enabled", true));
  $("inv-reward-coins").value = getSettingVal("invite_reward_coins", "amount", 50);

  $("invitations-table").innerHTML = cache.invitations.length
    ? `<table><thead><tr><th>الكود</th><th>الداعي</th><th>المُدعو</th><th>المكافأة</th></tr></thead><tbody>
      ${cache.invitations.map((inv) => `
        <tr>
          <td><code>${escapeHtml(inv.invite_code)}</code></td>
          <td><code>${escapeHtml(String(inv.inviter_user_id).slice(0, 8))}</code></td>
          <td>${inv.accepted_by_user_id ? `<code>${escapeHtml(String(inv.accepted_by_user_id).slice(0, 8))}</code>` : "بانتظار القبول"}</td>
          <td>${inv.reward_granted ? '<span class="badge ok">مُسلّمة</span>' : "—"}</td>
        </tr>
      `).join("")}
    </tbody></table>`
    : `<p class="muted">لا توجد دعوات مسجلة بعد.</p>`;

  $("friendships-table").innerHTML = cache.friendships.length
    ? `<table><thead><tr><th>User A</th><th>User B</th><th>التاريخ</th></tr></thead><tbody>
      ${cache.friendships.map((f) => `
        <tr>
          <td><code>${escapeHtml(String(f.user_a).slice(0, 8))}</code></td>
          <td><code>${escapeHtml(String(f.user_b).slice(0, 8))}</code></td>
          <td>${escapeHtml(String(f.created_at || "").slice(0, 10))}</td>
        </tr>
      `).join("")}
    </tbody></table>`
    : `<p class="muted">لا توجد صداقات بعد.</p>`;
}

function renderSettings() {
  $("setting-shop-enabled").checked = Boolean(getSettingVal("shop_enabled", "enabled", true));
  $("settings-table").innerHTML = cache.settings.length
    ? `<table><thead><tr><th>المفتاح</th><th>القيمة (JSON)</th><th>آخر تحديث</th></tr></thead><tbody>
      ${cache.settings.map((s) => `
        <tr>
          <td><code>${escapeHtml(s.key)}</code></td>
          <td><code>${escapeHtml(JSON.stringify(s.value))}</code></td>
          <td>${escapeHtml(String(s.updated_at || "").slice(0, 19).replace("T", " "))}</td>
        </tr>
      `).join("")}
    </tbody></table>`
    : `<p class="muted">لا توجد إعدادات مخزنة بعد.</p>`;
}

function renderAuditLogs() {
  const q = ($("audit-filter-input").value || "").trim().toLowerCase();
  const rows = cache.auditLogs.filter((l) =>
    !q || (l.action || "").toLowerCase().includes(q) || (l.target_table || "").toLowerCase().includes(q)
  );
  $("audit-table").innerHTML = rows.length
    ? `<table><thead><tr><th>الإجراء</th><th>الجدول</th><th>المعرّف</th><th>المنفّذ</th><th>التفاصيل</th><th>التوقيت</th></tr></thead><tbody>
      ${rows.map((l) => `
        <tr>
          <td><span class="badge accent">${escapeHtml(l.action)}</span></td>
          <td><code>${escapeHtml(l.target_table)}</code></td>
          <td><code>${escapeHtml(String(l.target_id || "—").slice(0, 12))}</code></td>
          <td><code>${escapeHtml(String(l.actor_user_id).slice(0, 8))}</code></td>
          <td><code>${escapeHtml(JSON.stringify(l.metadata || {}))}</code></td>
          <td>${escapeHtml(String(l.created_at || "").slice(0, 19).replace("T", " "))}</td>
        </tr>
      `).join("")}
    </tbody></table>`
    : `<p class="muted">لا توجد سجلات تدقيق مطابقة.</p>`;
}

async function upsertSetting(key, value) {
  const { error } = await supabase.from("app_settings").upsert({
    key,
    value,
    updated_by: currentAdminUser?.id || null
  });
  if (error) throw error;
}

// Event Listeners
document.querySelectorAll(".nav-item").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".nav-item").forEach((b) => b.classList.remove("active"));
    document.querySelectorAll(".panel").forEach((p) => p.classList.remove("active"));
    btn.classList.add("active");
    const section = btn.dataset.section;
    $(`section-${section}`).classList.add("active");
    $("section-title").textContent = btn.textContent;
  });
});

$("toggle-dir-btn").addEventListener("click", () => {
  const html = document.documentElement;
  const isRtl = html.dir === "rtl";
  html.dir = isRtl ? "ltr" : "rtl";
  html.lang = isRtl ? "en" : "ar";
});

$("refresh-all-btn").addEventListener("click", refreshAllData);
$("user-search-input").addEventListener("input", renderUsers);
$("tx-currency-filter").addEventListener("change", renderCurrency);
$("audit-filter-input").addEventListener("input", renderAuditLogs);

$("supabase-config-form").addEventListener("submit", (e) => {
  e.preventDefault();
  initSupabaseClient($("cfg-url").value, $("cfg-key").value, false);
});

$("admin-login-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!supabase && !initSupabaseClient($("cfg-url").value, $("cfg-key").value, false)) return;

  $("login-submit-btn").disabled = true;
  try {
    const { error } = await supabase.auth.signInWithPassword({
      email: $("login-email").value.trim(),
      password: $("login-password").value
    });
    if (error) {
      showAuthMessage(error.message, "error");
      return;
    }
    await verifyAndEnterDashboard();
  } finally {
    $("login-submit-btn").disabled = false;
  }
});

$("signout-btn").addEventListener("click", async () => {
  if (supabase) await supabase.auth.signOut();
  currentAdminUser = null;
  $("admin-shell").classList.add("hidden");
  $("auth-gate").classList.remove("hidden");
});

// Users table delegation + wallet adjust form
$("users-table").addEventListener("click", async (e) => {
  const pick = e.target.closest("[data-pick-user]")?.dataset.pickUser;
  if (pick) {
    $("adj-user-id").value = pick;
    return;
  }
  const hist = e.target.closest("[data-history-user]")?.dataset.historyUser;
  if (hist) {
    renderTransactionsTable(
      $("selected-user-transactions"),
      cache.transactions.filter((t) => t.user_id === hist)
    );
    return;
  }
  const suspendBtn = e.target.closest("[data-toggle-suspend]");
  if (suspendBtn) {
    const uid = suspendBtn.dataset.toggleSuspend;
    const currentlySuspended = suspendBtn.dataset.suspended === "true";
    try {
      const { error } = await supabase.rpc("admin_set_user_suspension", {
        p_target_user_id: uid,
        p_suspended: !currentlySuspended,
        p_reason: currentlySuspended ? "Reactivated by Owner Admin" : "Suspended by Owner Admin"
      });
      if (error) throw error;
      showToast(currentlySuspended ? "تمت إعادة تفعيل الحساب" : "تم إيقاف الحساب بنجاح");
      await refreshAllData();
    } catch (err) {
      showToast(err.message, "error");
    }
  }
});

$("wallet-adjust-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  const payload = {
    userId: $("adj-user-id").value.trim(),
    currency: $("adj-currency").value,
    amount: Number($("adj-amount").value),
    reason: $("adj-reason").value.trim()
  };
  const check = validateWalletAdjustment(payload);
  if (!check.valid) return showToast(check.error, "error");
  try {
    const { error } = await supabase.rpc("admin_adjust_wallet", {
      p_target_user_id: payload.userId,
      p_currency: payload.currency,
      p_amount: check.amount,
      p_reason: payload.reason
    });
    if (error) throw error;
    showToast("تم تعديل الرصيد وتسجيله في سجل التدقيق");
    $("adj-amount").value = "";
    $("adj-reason").value = "";
    await refreshAllData();
  } catch (err) {
    showToast(err.message, "error");
  }
});

// Novels CRUD + Cover Upload
$("novel-reset-btn").addEventListener("click", () => {
  $("novel-form").reset();
  $("novel-id").value = "";
  $("novel-cover-path").value = "";
});

$("novel-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const id = $("novel-id").value.trim();
    let coverPath = $("novel-cover-path").value.trim() || null;
    const file = $("novel-cover-file").files?.[0];
    if (file) {
      const storagePath = `covers/${Date.now()}_${sanitizeStorageFileName(file.name)}`;
      const { error: upErr } = await supabase.storage.from("novel-covers").upload(storagePath, file, { upsert: true });
      if (upErr) throw upErr;
      coverPath = storagePath;
    }

    const row = {
      title: $("novel-title").value.trim(),
      title_ar: $("novel-title-ar").value.trim() || null,
      title_en: $("novel-title-en").value.trim() || null,
      title_fr: $("novel-title-fr").value.trim() || null,
      author: $("novel-author").value.trim(),
      genre: $("novel-genre").value.trim() || "General",
      novel_status: $("novel-status").value,
      publication_status: $("novel-pub-status").value,
      rating: Number($("novel-rating").value || 0),
      description: $("novel-desc").value.trim(),
      cover_image_path: coverPath,
      is_featured: $("novel-featured").checked,
      is_recommended: $("novel-recommended").checked
    };

    if (id) {
      const { error } = await supabase.from("novels").update(row).eq("id", id);
      if (error) throw error;
      await logAdminAction("NOVEL_UPDATED", "novels", id, { title: row.title, publication_status: row.publication_status });
    } else {
      const { data, error } = await supabase.from("novels").insert(row).select("id").single();
      if (error) throw error;
      await logAdminAction("NOVEL_CREATED", "novels", data?.id, { title: row.title });
    }

    $("novel-reset-btn").click();
    showToast("تم حفظ الرواية بنجاح");
    await refreshAllData();
  } catch (err) {
    showToast(err.message, "error");
  }
});

$("novels-table").addEventListener("click", async (e) => {
  const editId = e.target.closest("[data-edit-novel]")?.dataset.editNovel;
  if (editId) {
    const n = cache.novels.find((x) => x.id === editId);
    if (!n) return;
    $("novel-id").value = n.id;
    $("novel-title").value = n.title || "";
    $("novel-title-ar").value = n.title_ar || "";
    $("novel-title-en").value = n.title_en || "";
    $("novel-title-fr").value = n.title_fr || "";
    $("novel-author").value = n.author || "";
    $("novel-genre").value = n.genre || "General";
    $("novel-status").value = n.novel_status || "ONGOING";
    $("novel-pub-status").value = n.publication_status || "DRAFT";
    $("novel-rating").value = n.rating ?? 0;
    $("novel-desc").value = n.description || "";
    $("novel-cover-path").value = n.cover_image_path || "";
    $("novel-featured").checked = Boolean(n.is_featured);
    $("novel-recommended").checked = Boolean(n.is_recommended);
    return;
  }
  const delId = e.target.closest("[data-delete-novel]")?.dataset.deleteNovel;
  if (delId && confirm("تأكيد حذف الرواية وجميع فصولها؟")) {
    try {
      const { error } = await supabase.from("novels").delete().eq("id", delId);
      if (error) throw error;
      await logAdminAction("NOVEL_DELETED", "novels", delId);
      showToast("تم حذف الرواية");
      await refreshAllData();
    } catch (err) {
      showToast(err.message, "error");
    }
  }
});

// Chapters CRUD + PDF Upload to free/private bucket
$("chapter-reset-btn").addEventListener("click", () => {
  $("chapter-form").reset();
  $("chapter-id").value = "";
  $("chapter-pdf-path").value = "";
});

$("chapter-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const id = $("chapter-id").value.trim();
    const novelId = $("chapter-novel-id").value;
    if (!novelId) return showToast("اختر رواية أولاً", "error");

    const accessType = $("chapter-access").value;
    let pdfPath = $("chapter-pdf-path").value.trim() || null;
    const pdfFile = $("chapter-pdf-file").files?.[0];
    if (pdfFile) {
      const bucket = resolveChapterBucket(accessType);
      const storagePath = `${novelId}/${Date.now()}_${sanitizeStorageFileName(pdfFile.name)}`;
      const { error: upErr } = await supabase.storage.from(bucket).upload(storagePath, pdfFile, {
        contentType: "application/pdf",
        upsert: true
      });
      if (upErr) throw upErr;
      pdfPath = storagePath;
    }

    const row = {
      novel_id: novelId,
      chapter_number: Number($("chapter-number").value),
      chapter_title: $("chapter-title").value.trim(),
      chapter_title_ar: $("chapter-title-ar").value.trim() || null,
      chapter_title_en: $("chapter-title-en").value.trim() || null,
      chapter_title_fr: $("chapter-title-fr").value.trim() || null,
      access_type: accessType,
      diamond_price: accessType === "PAID" ? Number($("chapter-price").value || 0) : 0,
      page_count: Math.max(1, Number($("chapter-pages").value || 1)),
      publication_status: $("chapter-pub-status").value,
      pdf_storage_path: pdfPath
    };

    if (id) {
      const { error } = await supabase.from("chapters").update(row).eq("id", id);
      if (error) throw error;
      await logAdminAction("CHAPTER_UPDATED", "chapters", id, { access_type: accessType, diamond_price: row.diamond_price });
    } else {
      const { data, error } = await supabase.from("chapters").insert(row).select("id").single();
      if (error) throw error;
      await logAdminAction("CHAPTER_CREATED", "chapters", data?.id, { novel_id: novelId, access_type: accessType });
    }

    $("chapter-reset-btn").click();
    showToast("تم حفظ الفصل بنجاح");
    await refreshAllData();
  } catch (err) {
    showToast(err.message, "error");
  }
});

$("chapters-table").addEventListener("click", async (e) => {
  const editId = e.target.closest("[data-edit-chapter]")?.dataset.editChapter;
  if (editId) {
    const ch = cache.chapters.find((x) => x.id === editId);
    if (!ch) return;
    $("chapter-id").value = ch.id;
    $("chapter-novel-id").value = ch.novel_id;
    $("chapter-number").value = ch.chapter_number;
    $("chapter-title").value = ch.chapter_title || "";
    $("chapter-title-ar").value = ch.chapter_title_ar || "";
    $("chapter-title-en").value = ch.chapter_title_en || "";
    $("chapter-title-fr").value = ch.chapter_title_fr || "";
    $("chapter-access").value = ch.access_type;
    $("chapter-price").value = ch.diamond_price ?? 0;
    $("chapter-pages").value = ch.page_count ?? 1;
    $("chapter-pub-status").value = ch.publication_status;
    $("chapter-pdf-path").value = ch.pdf_storage_path || "";
    return;
  }
  const delId = e.target.closest("[data-delete-chapter]")?.dataset.deleteChapter;
  if (delId && confirm("تأكيد حذف هذا الفصل؟")) {
    try {
      const { error } = await supabase.from("chapters").delete().eq("id", delId);
      if (error) throw error;
      await logAdminAction("CHAPTER_DELETED", "chapters", delId);
      showToast("تم حذف الفصل");
      await refreshAllData();
    } catch (err) {
      showToast(err.message, "error");
    }
  }
});

// Diamond Packages CRUD
$("pkg-reset-btn").addEventListener("click", () => {
  $("diamond-pkg-form").reset();
  $("pkg-id").value = "";
});

$("diamond-pkg-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const id = $("pkg-id").value.trim();
    const row = {
      title_ar: $("pkg-title-ar").value.trim(),
      title_en: $("pkg-title-en").value.trim(),
      title_fr: $("pkg-title-fr").value.trim(),
      diamonds_amount: Number($("pkg-amount").value),
      bonus_diamonds: Number($("pkg-bonus").value || 0),
      price_display: $("pkg-price").value.trim(),
      store_sku: $("pkg-sku").value.trim() || null,
      is_active: $("pkg-active").checked
    };
    if (id) {
      const { error } = await supabase.from("diamond_packages").update(row).eq("id", id);
      if (error) throw error;
      await logAdminAction("DIAMOND_PACKAGE_UPDATED", "diamond_packages", id, row);
    } else {
      const { data, error } = await supabase.from("diamond_packages").insert(row).select("id").single();
      if (error) throw error;
      await logAdminAction("DIAMOND_PACKAGE_CREATED", "diamond_packages", data?.id, row);
    }
    $("pkg-reset-btn").click();
    showToast("تم حفظ باقة الألماس");
    await refreshAllData();
  } catch (err) {
    showToast(err.message, "error");
  }
});

$("packages-table").addEventListener("click", async (e) => {
  const editId = e.target.closest("[data-edit-pkg]")?.dataset.editPkg;
  if (editId) {
    const p = cache.packages.find((x) => x.id === editId);
    if (!p) return;
    $("pkg-id").value = p.id;
    $("pkg-title-ar").value = p.title_ar;
    $("pkg-title-en").value = p.title_en;
    $("pkg-title-fr").value = p.title_fr;
    $("pkg-amount").value = p.diamonds_amount;
    $("pkg-bonus").value = p.bonus_diamonds;
    $("pkg-price").value = p.price_display || "";
    $("pkg-sku").value = p.store_sku || "";
    $("pkg-active").checked = Boolean(p.is_active);
    return;
  }
  const delId = e.target.closest("[data-delete-pkg]")?.dataset.deletePkg;
  if (delId && confirm("حذف الباقة؟")) {
    try {
      const { error } = await supabase.from("diamond_packages").delete().eq("id", delId);
      if (error) throw error;
      await logAdminAction("DIAMOND_PACKAGE_DELETED", "diamond_packages", delId);
      await refreshAllData();
    } catch (err) {
      showToast(err.message, "error");
    }
  }
});

// Shop CRUD
$("shop-reset-btn").addEventListener("click", () => {
  $("shop-form").reset();
  $("shop-id").value = "";
});

$("shop-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const id = $("shop-id").value.trim();
    const row = {
      slug: $("shop-slug").value.trim(),
      name_ar: $("shop-name-ar").value.trim(),
      name_en: $("shop-name-en").value.trim(),
      name_fr: $("shop-name-fr").value.trim(),
      category_name: $("shop-cat").value.trim(),
      product_type: $("shop-type").value,
      coin_price: Number($("shop-price").value || 0),
      original_coin_price: $("shop-orig-price").value ? Number($("shop-orig-price").value) : null,
      duration_minutes_on_activate: $("shop-duration").value ? Number($("shop-duration").value) : null,
      limited_quantity_remaining: $("shop-qty").value !== "" ? Number($("shop-qty").value) : null,
      image_url: $("shop-img-url").value.trim() || null,
      description_ar: $("shop-desc-ar").value.trim(),
      description_en: $("shop-desc-en").value.trim(),
      description_fr: $("shop-desc-fr").value.trim(),
      is_bundle: $("shop-bundle").checked,
      is_free: $("shop-free").checked,
      is_active: $("shop-active").checked
    };
    if (id) {
      const { error } = await supabase.from("shop_products").update(row).eq("id", id);
      if (error) throw error;
      await logAdminAction("SHOP_PRODUCT_UPDATED", "shop_products", id, { slug: row.slug });
    } else {
      const { data, error } = await supabase.from("shop_products").insert(row).select("id").single();
      if (error) throw error;
      await logAdminAction("SHOP_PRODUCT_CREATED", "shop_products", data?.id, { slug: row.slug });
    }
    $("shop-reset-btn").click();
    showToast("تم حفظ المنتج");
    await refreshAllData();
  } catch (err) {
    showToast(err.message, "error");
  }
});

$("shop-table").addEventListener("click", async (e) => {
  const editId = e.target.closest("[data-edit-shop]")?.dataset.editShop;
  if (editId) {
    const p = cache.shop.find((x) => x.id === editId);
    if (!p) return;
    $("shop-id").value = p.id;
    $("shop-slug").value = p.slug;
    $("shop-name-ar").value = p.name_ar;
    $("shop-name-en").value = p.name_en;
    $("shop-name-fr").value = p.name_fr;
    $("shop-cat").value = p.category_name;
    $("shop-type").value = p.product_type;
    $("shop-price").value = p.coin_price;
    $("shop-orig-price").value = p.original_coin_price ?? "";
    $("shop-duration").value = p.duration_minutes_on_activate ?? "";
    $("shop-qty").value = p.limited_quantity_remaining ?? "";
    $("shop-img-url").value = p.image_url || "";
    $("shop-desc-ar").value = p.description_ar || "";
    $("shop-desc-en").value = p.description_en || "";
    $("shop-desc-fr").value = p.description_fr || "";
    $("shop-bundle").checked = Boolean(p.is_bundle);
    $("shop-free").checked = Boolean(p.is_free);
    $("shop-active").checked = Boolean(p.is_active);
    return;
  }
  const delId = e.target.closest("[data-delete-shop]")?.dataset.deleteShop;
  if (delId && confirm("حذف المنتج من المتجر؟")) {
    try {
      const { error } = await supabase.from("shop_products").delete().eq("id", delId);
      if (error) throw error;
      await logAdminAction("SHOP_PRODUCT_DELETED", "shop_products", delId);
      await refreshAllData();
    } catch (err) {
      showToast(err.message, "error");
    }
  }
});

// Rewards & Achievements
$("rewards-config-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    await Promise.all([
      upsertSetting("daily_login_rewards_enabled", { enabled: $("rw-daily-enabled").checked }),
      upsertSetting("daily_login_reward_coins", { amount: Number($("rw-daily-amount").value || 0) }),
      upsertSetting("reading_rewards_enabled", { enabled: $("rw-reading-enabled").checked }),
      upsertSetting("reading_reward_coins", { amount: Number($("rw-reading-amount").value || 0) }),
      upsertSetting("achievements_enabled", { enabled: $("rw-ach-enabled").checked }),
      upsertSetting("mini_games_enabled", { enabled: $("rw-mini-enabled").checked }),
      upsertSetting("mini_game_daily_cap_coins", { amount: Number($("rw-mini-cap").value || 0) })
    ]);
    await logAdminAction("REWARDS_CONFIG_UPDATED", "app_settings", "rewards");
    showToast("تم حفظ إعدادات المكافآت");
    await refreshAllData();
  } catch (err) {
    showToast(err.message, "error");
  }
});

$("ach-reset-btn").addEventListener("click", () => {
  $("achievement-form").reset();
  $("ach-id").value = "";
});

$("achievement-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const id = $("ach-id").value.trim();
    const row = {
      code: $("ach-code").value.trim(),
      title_ar: $("ach-title-ar").value.trim(),
      title_en: $("ach-title-en").value.trim(),
      title_fr: $("ach-title-fr").value.trim(),
      reward_coins: Number($("ach-coins").value || 0),
      target_value: Math.max(1, Number($("ach-target-val").value || 1)),
      is_active: $("ach-active").checked
    };
    if (id) {
      const { error } = await supabase.from("achievements").update(row).eq("id", id);
      if (error) throw error;
      await logAdminAction("ACHIEVEMENT_UPDATED", "achievements", id, row);
    } else {
      const { data, error } = await supabase.from("achievements").insert(row).select("id").single();
      if (error) throw error;
      await logAdminAction("ACHIEVEMENT_CREATED", "achievements", data?.id, row);
    }
    $("ach-reset-btn").click();
    showToast("تم حفظ الإنجاز");
    await refreshAllData();
  } catch (err) {
    showToast(err.message, "error");
  }
});

$("achievements-table").addEventListener("click", async (e) => {
  const editId = e.target.closest("[data-edit-ach]")?.dataset.editAch;
  if (editId) {
    const a = cache.achievements.find((x) => x.id === editId);
    if (!a) return;
    $("ach-id").value = a.id;
    $("ach-code").value = a.code;
    $("ach-title-ar").value = a.title_ar;
    $("ach-title-en").value = a.title_en;
    $("ach-title-fr").value = a.title_fr;
    $("ach-coins").value = a.reward_coins;
    $("ach-target-val").value = a.target_value;
    $("ach-active").checked = Boolean(a.is_active);
    return;
  }
  const delId = e.target.closest("[data-delete-ach]")?.dataset.deleteAch;
  if (delId && confirm("حذف الإنجاز؟")) {
    try {
      const { error } = await supabase.from("achievements").delete().eq("id", delId);
      if (error) throw error;
      await logAdminAction("ACHIEVEMENT_DELETED", "achievements", delId);
      await refreshAllData();
    } catch (err) {
      showToast(err.message, "error");
    }
  }
});

// Friends & Invitations Config
$("invite-config-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    await Promise.all([
      upsertSetting("whatsapp_invites_enabled", { enabled: $("inv-enabled").checked }),
      upsertSetting("invite_reward_coins", { amount: Number($("inv-reward-coins").value || 0) })
    ]);
    await logAdminAction("INVITE_CONFIG_UPDATED", "app_settings", "invites");
    showToast("تم حفظ إعدادات الدعوات");
    await refreshAllData();
  } catch (err) {
    showToast(err.message, "error");
  }
});

// App Settings toggle
$("save-shop-flag-btn").addEventListener("click", async () => {
  try {
    const enabled = $("setting-shop-enabled").checked;
    await upsertSetting("shop_enabled", { enabled });
    await logAdminAction("APP_SETTING_UPDATED", "app_settings", "shop_enabled", { enabled });
    showToast("تم حفظ إعدادات المتجر");
    await refreshAllData();
  } catch (err) {
    showToast(err.message, "error");
  }
});

// Boot
await loadInitialConfig();
await verifyAndEnterDashboard();
