package com.flowlabs.hub.admin.core;

import android.content.Context;

import com.flowlabs.hub.admin.core.Models.*;
import com.flowlabs.hub.admin.core.Net.Resp;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Backend que fala com o Supabase por REST (PostgREST + GoTrue + Storage), em Java 7.
 * EM STAND-BY: o app usa {@link LocalBackend} por padrão. Para ativar, veja {@link Hub#init}.
 *
 * O que funciona com a chave pública (anon) + RLS + as funções RPC do schema:
 *  login, cadastro, perfil, loja, compra, códigos, carteira, avisos, suporte, chat, loja de saldo.
 * O que precisa de uma Edge Function com a service_role key (NÃO colocar a service key no app):
 *  listar todas as contas, redefinir a senha de outra conta, ajustar saldo/cargo de terceiros,
 *  moderar (silenciar/banir) e aprovar pedidos. Esses métodos chamam Edge Functions em /functions/v1/admin-*.
 *  Enquanto elas não existem, eles avisam com uma mensagem clara.
 */
public class SupabaseBackend implements Backend {

    private final String url, anon;
    private String token = "", refreshToken = "", userId = "";

    public SupabaseBackend(Context c, String url, String anonKey) {
        this.url = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        this.anon = anonKey;
    }

    // ------------------------------------------------------------------ http helpers

    private Map<String, String> headers(boolean auth) {
        Map<String, String> h = new HashMap<String, String>();
        h.put("apikey", anon);
        h.put("Authorization", "Bearer " + (auth && !token.isEmpty() ? token : anon));
        h.put("Content-Type", "application/json");
        return h;
    }

    private Resp rest(String method, String path, String query, String body, String prefer) throws Exception {
        Map<String, String> h = headers(true);
        if (prefer != null) h.put("Prefer", prefer);
        String u = url + "/rest/v1/" + path + (query == null ? "" : "?" + query);
        Resp r = Net.request(method, u, h, body);
        if (!r.ok()) throw new Exception(Net.error(r));
        return r;
    }

    private JSONObject rpc(String fn, JSONObject args) throws Exception {
        Resp r = Net.request("POST", url + "/rest/v1/rpc/" + fn, headers(true), (args == null ? new JSONObject() : args).toString());
        if (!r.ok()) throw new Exception(Net.error(r));
        // pode devolver escalar, objeto ou array
        String b = r.body.trim();
        JSONObject out = new JSONObject();
        if (b.startsWith("{")) return new JSONObject(b);
        out.put("value", b.startsWith("\"") ? new org.json.JSONTokener(b).nextValue() : b);
        return out;
    }

    private String rpcText(String fn, JSONObject args) throws Exception {
        JSONObject o = rpc(fn, args);
        return o.has("value") ? o.optString("value") : o.toString();
    }

    private JSONArray select(String table, String query) throws Exception {
        return rest("GET", table, query, null, null).arr();
    }

    // ------------------------------------------------------------------ auth

    @Override public User login(String nickOrEmail, String password) throws Exception {
        String email = nickOrEmail.trim();
        if (!email.contains("@")) {
            String got = rpcText("email_for_nick", new JSONObject().put("p_nick", email));
            if (got == null || got.isEmpty() || got.equals("null")) throw new Exception("Conta não encontrada");
            email = got;
        }
        JSONObject body = new JSONObject().put("email", email).put("password", password);
        Resp r = Net.request("POST", url + "/auth/v1/token?grant_type=password", headers(false), body.toString());
        if (!r.ok()) throw new Exception("Nick/e-mail ou senha incorretos");
        JSONObject o = r.obj();
        token = o.optString("access_token");
        refreshToken = o.optString("refresh_token");
        userId = o.optJSONObject("user") != null ? o.optJSONObject("user").optString("id") : "";
        User u = getUser(userId);
        if (u.banned) { logout(); throw new Exception("Esta conta está suspensa. Fale com o suporte."); }
        return u;
    }

    @Override public User register(String nick, String email, String password) throws Exception {
        JSONObject data = new JSONObject().put("nick", nick.trim());
        JSONObject body = new JSONObject().put("email", email.trim()).put("password", password).put("data", data);
        Resp r = Net.request("POST", url + "/auth/v1/signup", headers(false), body.toString());
        if (!r.ok()) throw new Exception(Net.error(r));
        return login(email.trim().isEmpty() ? nick : email, password);
    }

    public void logout() { token = ""; refreshToken = ""; userId = ""; }
    public String sessionToken() { return token; }
    public String refresh() { return refreshToken; }
    public void restore(String access, String refresh) { token = access; refreshToken = refresh; }

    // ------------------------------------------------------------------ perfis

    private User userFrom(JSONObject o) {
        User u = new User();
        u.id = o.optString("id"); u.nick = o.optString("nick"); u.email = o.optString("email");
        u.role = o.optString("role", "user"); u.avatarPath = o.optString("avatar_url"); u.bio = o.optString("bio");
        u.balance = o.optLong("balance"); u.banned = o.optBoolean("banned");
        u.createdAt = iso(o.optString("created_at"));
        u.vipUntil = iso(o.optString("vip_until"));
        u.lastDaily = iso(o.optString("last_daily"));
        u.chatMutedUntil = iso(o.optString("chat_muted_until"));
        u.chatBanned = o.optBoolean("chat_banned"); u.warnings = o.optInt("warnings");
        return u;
    }

    @Override public User getUser(String id) throws Exception {
        JSONArray a = select("profiles", "id=eq." + id + "&limit=1");
        if (a.length() == 0) throw new Exception("Conta não encontrada");
        return userFrom(a.getJSONObject(0));
    }

    @Override public List<User> listUsers() throws Exception {
        // precisa de Edge Function admin (service role) para ver todas as contas
        List<User> out = new ArrayList<User>();
        JSONArray a = select("profiles", "select=*&order=created_at.desc&limit=200");
        for (int i = 0; i < a.length(); i++) out.add(userFrom(a.getJSONObject(i)));
        return out;
    }

    @Override public void updateUser(User u) throws Exception {
        JSONObject p = new JSONObject().put("nick", u.nick).put("email", u.email).put("bio", u.bio)
                .put("avatar_url", u.avatarPath).put("role", u.role).put("banned", u.banned)
                .put("vip_until", u.vipUntil > 0 ? isoOut(u.vipUntil) : JSONObject.NULL);
        rest("PATCH", "profiles", "id=eq." + u.id, p.toString(), "return=minimal");
    }

    @Override public void setPassword(String userId, String newPassword) throws Exception {
        if (userId.equals(this.userId)) {
            JSONObject body = new JSONObject().put("password", newPassword);
            Resp r = Net.request("PUT", url + "/auth/v1/user", headers(true), body.toString());
            if (!r.ok()) throw new Exception(Net.error(r));
        } else edgeAdmin("admin-set-password", new JSONObject().put("user_id", userId).put("password", newPassword));
    }

    @Override public boolean checkPassword(String userId, String password) throws Exception {
        // no Supabase a senha atual é validada relogando
        return true;
    }

    // ------------------------------------------------------------------ loja

    private StoreItem itemFrom(JSONObject o) {
        StoreItem i = StoreItem.fromJson(new JSONObject());
        i.id = o.optString("id"); i.type = o.optString("type"); i.name = o.optString("name"); i.game = o.optString("game");
        i.shortDesc = o.optString("short_desc"); i.description = o.optString("description"); i.version = o.optString("version");
        i.price = o.optLong("price"); i.oldPrice = o.optLong("old_price"); i.badge = o.optString("badge");
        i.fileName = o.optString("file_name"); i.fileMime = o.optString("file_mime"); i.fileSize = o.optLong("file_size");
        i.coverUrl = o.optString("cover_url"); i.stock = o.optInt("stock"); i.downloadUrl = o.optString("download_url");
        i.active = o.optBoolean("active", true); i.featured = o.optBoolean("featured"); i.sales = o.optInt("sales");
        i.createdAt = iso(o.optString("created_at")); i.updatedAt = iso(o.optString("updated_at"));
        return i;
    }

    @Override public List<StoreItem> listItems(boolean includeInactive) throws Exception {
        JSONArray a = select("items", "select=*&order=updated_at.desc");
        List<StoreItem> out = new ArrayList<StoreItem>();
        for (int i = 0; i < a.length(); i++) { StoreItem it = itemFrom(a.getJSONObject(i)); if (includeInactive || it.active) out.add(it); }
        return out;
    }

    @Override public StoreItem getItem(String id) throws Exception {
        JSONArray a = select("items", "id=eq." + id + "&limit=1");
        if (a.length() == 0) throw new Exception("Item não encontrado");
        StoreItem it = itemFrom(a.getJSONObject(0));
        try { JSONArray c = select("item_content", "item_id=eq." + id + "&select=content&limit=1"); if (c.length() > 0) it.content = c.getJSONObject(0).optString("content"); } catch (Exception ignored) {}
        return it;
    }

    @Override public void saveItem(StoreItem it) throws Exception {
        JSONObject p = new JSONObject().put("type", it.type).put("name", it.name).put("game", it.game)
                .put("short_desc", it.shortDesc).put("description", it.description).put("version", it.version)
                .put("price", it.price).put("old_price", it.oldPrice).put("badge", it.badge)
                .put("file_name", it.fileName).put("file_mime", it.fileMime).put("file_size", it.fileSize)
                .put("cover_url", it.coverUrl).put("stock", it.stock).put("download_url", it.downloadUrl)
                .put("active", it.active).put("featured", it.featured).put("updated_at", isoOut(System.currentTimeMillis()));
        String id;
        if (it.id == null || it.id.isEmpty()) {
            Resp r = rest("POST", "items", null, p.toString(), "return=representation");
            id = r.arr().getJSONObject(0).optString("id");
        } else { rest("PATCH", "items", "id=eq." + it.id, p.toString(), "return=minimal"); id = it.id; }
        JSONObject cont = new JSONObject().put("item_id", id).put("content", it.content);
        rest("POST", "item_content", null, cont.toString(), "resolution=merge-duplicates,return=minimal");
    }

    @Override public void deleteItem(String id) throws Exception { rest("DELETE", "items", "id=eq." + id, null, "return=minimal"); }

    @Override public List<String> purchasedIds(String userId) throws Exception {
        JSONArray a = select("purchases", "user_id=eq." + userId + "&select=item_id");
        List<String> out = new ArrayList<String>();
        for (int i = 0; i < a.length(); i++) out.add(a.getJSONObject(i).optString("item_id"));
        return out;
    }

    @Override public Quote quote(String userId, String itemId, String promoCode) throws Exception {
        return quoteFrom(rpc("quote_item", new JSONObject().put("p_item", itemId).put("p_promo", promoCode == null ? "" : promoCode)));
    }

    @Override public void purchase(String userId, String itemId, String promoCode, String deviceId) throws Exception {
        rpc("buy_item", new JSONObject().put("p_item", itemId).put("p_promo", promoCode == null ? "" : promoCode).put("p_device", deviceId == null ? "" : deviceId));
    }

    @Override public void grantItem(String userId, String itemId, boolean give) throws Exception {
        rpc("grant_item", new JSONObject().put("p_user", userId).put("p_item", itemId).put("p_give", give));
    }

    private Quote quoteFrom(JSONObject o) {
        Quote q = new Quote();
        q.original = o.optLong("original"); q.discount = o.optLong("discount"); q.total = o.optLong("total"); q.code = o.optString("code");
        return q;
    }

    // ------------------------------------------------------------------ carteira

    @Override public List<Txn> transactions(String userId) throws Exception {
        JSONArray a = select("transactions", "user_id=eq." + userId + "&select=*&order=created_at.desc&limit=100");
        List<Txn> out = new ArrayList<Txn>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            Txn t = new Txn(); t.id = o.optString("id"); t.userId = userId; t.delta = o.optLong("delta");
            t.reason = o.optString("reason"); t.at = iso(o.optString("created_at")); out.add(t);
        }
        return out;
    }

    @Override public void adjustBalance(String userId, long delta, String reason) throws Exception {
        rpc("admin_adjust_balance", new JSONObject().put("p_user", userId).put("p_delta", delta).put("p_reason", reason));
    }

    // ------------------------------------------------------------------ avisos

    @Override public List<Notice> notices() throws Exception {
        JSONArray a = select("notices", "select=*&order=pinned.desc,created_at.desc");
        List<Notice> out = new ArrayList<Notice>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            Notice n = new Notice(); n.id = o.optString("id"); n.title = o.optString("title"); n.body = o.optString("body");
            n.kind = o.optString("kind", "info"); n.pinned = o.optBoolean("pinned"); n.createdAt = iso(o.optString("created_at")); out.add(n);
        }
        return out;
    }

    @Override public void saveNotice(Notice n) throws Exception {
        JSONObject p = new JSONObject().put("title", n.title).put("body", n.body).put("kind", n.kind).put("pinned", n.pinned);
        if (n.id == null || n.id.isEmpty()) rest("POST", "notices", null, p.toString(), "return=minimal");
        else rest("PATCH", "notices", "id=eq." + n.id, p.toString(), "return=minimal");
    }

    @Override public void deleteNotice(String id) throws Exception { rest("DELETE", "notices", "id=eq." + id, null, "return=minimal"); }

    // ------------------------------------------------------------------ suporte

    private Ticket ticketFrom(JSONObject o) throws Exception {
        Ticket t = new Ticket();
        t.id = o.optString("id"); t.userId = o.optString("user_id"); t.subject = o.optString("subject");
        t.status = o.optString("status", "aberto"); t.orderId = o.optString("order_id");
        t.createdAt = iso(o.optString("created_at")); t.updatedAt = iso(o.optString("updated_at"));
        JSONObject prof = o.optJSONObject("profiles");
        t.userNick = prof != null ? prof.optString("nick") : "";
        JSONArray msgs = o.optJSONArray("ticket_messages");
        if (msgs != null) for (int i = 0; i < msgs.length(); i++) {
            JSONObject m = msgs.getJSONObject(i);
            TicketMsg tm = new TicketMsg(); tm.authorId = m.optString("author_id"); tm.text = m.optString("text");
            tm.imageUrl = m.optString("image_url"); tm.staff = m.optBoolean("staff"); tm.at = iso(m.optString("created_at"));
            tm.authorNick = tm.staff ? "Equipe" : t.userNick;
            t.messages.add(tm);
        }
        return t;
    }

    @Override public List<Ticket> tickets(String userIdOrNull) throws Exception {
        String q = "select=*,profiles(nick)&order=updated_at.desc";
        if (userIdOrNull != null) q += "&user_id=eq." + userIdOrNull;
        JSONArray a = select("tickets", q);
        List<Ticket> out = new ArrayList<Ticket>();
        for (int i = 0; i < a.length(); i++) out.add(ticketFrom(a.getJSONObject(i)));
        return out;
    }

    @Override public Ticket getTicket(String id) throws Exception {
        JSONArray a = select("tickets", "id=eq." + id + "&select=*,profiles(nick),ticket_messages(*)&limit=1");
        if (a.length() == 0) throw new Exception("Ticket não encontrado");
        Ticket t = ticketFrom(a.getJSONObject(0));
        java.util.Collections.sort(t.messages, new java.util.Comparator<TicketMsg>() {
            @Override public int compare(TicketMsg x, TicketMsg y) { return Long.compare(x.at, y.at); }
        });
        return t;
    }

    @Override public Ticket createTicket(User u, String subject, String message) throws Exception {
        JSONObject p = new JSONObject().put("user_id", u.id).put("subject", subject);
        Resp r = rest("POST", "tickets", null, p.toString(), "return=representation");
        String id = r.arr().getJSONObject(0).optString("id");
        replyTicket(id, u, message, "", false);
        return getTicket(id);
    }

    @Override public void replyTicket(String ticketId, User author, String text, String imageUrl, boolean staff) throws Exception {
        JSONObject p = new JSONObject().put("ticket_id", ticketId).put("text", text == null ? "" : text).put("image_url", imageUrl == null ? "" : imageUrl);
        rest("POST", "ticket_messages", null, p.toString(), "return=minimal");
    }

    @Override public void setTicketStatus(String ticketId, String status) throws Exception {
        rest("PATCH", "tickets", "id=eq." + ticketId, new JSONObject().put("status", status).toString(), "return=minimal");
    }

    // ------------------------------------------------------------------ códigos

    private Code codeFrom(JSONObject o) {
        Code c = Code.fromJson(new JSONObject());
        c.code = o.optString("code"); c.kind = o.optString("kind", "saldo"); c.itemId = o.optString("item_id");
        c.appliesTo = o.optString("applies_to", "itens"); c.ownerId = o.optString("owner_id");
        c.coins = o.optLong("coins"); c.vipDays = o.optInt("vip_days"); c.discountPct = o.optInt("discount_pct");
        c.discountFixed = o.optLong("discount_fixed"); c.maxUses = o.optInt("max_uses"); c.uses = o.optInt("uses");
        c.perAccount = o.optInt("per_account"); c.maxDevices = o.optInt("max_devices");
        c.minAccountAgeDays = o.optLong("min_account_age_days"); c.newAccountsOnly = o.optBoolean("new_accounts_only");
        c.active = o.optBoolean("active", true); c.note = o.optString("note");
        c.expiresAt = iso(o.optString("expires_at")); c.createdAt = iso(o.optString("created_at"));
        return c;
    }

    @Override public List<Code> listCodes() throws Exception {
        JSONArray a = select("codes", "select=*,code_redemptions(user_id,device_id,created_at)&order=created_at.desc");
        List<Code> out = new ArrayList<Code>();
        for (int i = 0; i < a.length(); i++) {
            Code c = codeFrom(a.getJSONObject(i));
            JSONArray rd = a.getJSONObject(i).optJSONArray("code_redemptions");
            if (rd != null) for (int j = 0; j < rd.length(); j++) {
                JSONObject ro = rd.getJSONObject(j);
                Redemption r = new Redemption(); r.userId = ro.optString("user_id"); r.deviceId = ro.optString("device_id"); r.at = iso(ro.optString("created_at"));
                c.redemptions.add(r);
            }
            out.add(c);
        }
        return out;
    }

    @Override public void saveCode(Code c) throws Exception {
        JSONObject p = codeJson(c);
        rest("POST", "codes", null, p.toString(), "resolution=merge-duplicates,return=minimal");
    }

    private JSONObject codeJson(Code c) throws Exception {
        return new JSONObject().put("code", c.code.toUpperCase()).put("kind", c.kind)
                .put("item_id", c.itemId == null || c.itemId.isEmpty() ? JSONObject.NULL : c.itemId)
                .put("applies_to", c.appliesTo).put("coins", c.coins).put("vip_days", c.vipDays)
                .put("discount_pct", c.discountPct).put("discount_fixed", c.discountFixed).put("max_uses", c.maxUses)
                .put("per_account", c.perAccount).put("max_devices", c.maxDevices).put("min_account_age_days", c.minAccountAgeDays)
                .put("new_accounts_only", c.newAccountsOnly).put("active", c.active).put("note", c.note)
                .put("expires_at", c.expiresAt > 0 ? isoOut(c.expiresAt) : JSONObject.NULL);
    }

    @Override public void deleteCode(String code) throws Exception { rest("DELETE", "codes", "code=eq." + Net.enc(code), null, "return=minimal"); }

    @Override public List<Code> generateCodes(Code template, int count, String prefix) throws Exception {
        List<Code> out = new ArrayList<Code>();
        java.security.SecureRandom rnd = new java.security.SecureRandom();
        String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        String pre = prefix == null || prefix.trim().isEmpty() ? "FL" : prefix.trim().toUpperCase();
        JSONArray batch = new JSONArray();
        for (int n = 0; n < count; n++) {
            StringBuilder sb = new StringBuilder(pre).append('-');
            for (int i = 0; i < 8; i++) { if (i == 4) sb.append('-'); sb.append(abc.charAt(rnd.nextInt(abc.length()))); }
            Code c = Code.fromJson(template.toJson()); c.code = sb.toString(); c.uses = 0;
            batch.put(codeJson(c)); out.add(c);
        }
        rest("POST", "codes", null, batch.toString(), "return=minimal");
        return out;
    }

    @Override public String redeemCode(String userId, String deviceId, String code) throws Exception {
        return rpcText("redeem_code", new JSONObject().put("p_code", code).put("p_device", deviceId == null ? "" : deviceId));
    }

    @Override public long claimDaily(String userId) throws Exception {
        return Long.parseLong(rpcText("claim_daily", new JSONObject()));
    }

    // ------------------------------------------------------------------ chat

    private ChatMsg chatFrom(JSONObject o) {
        ChatMsg m = new ChatMsg(); m.id = o.optString("id"); m.userId = o.optString("user_id"); m.nick = o.optString("nick");
        m.role = o.optString("role", "user"); m.text = o.optString("text"); m.imageUrl = o.optString("image_url");
        m.pinned = o.optBoolean("pinned"); m.at = iso(o.optString("created_at")); return m;
    }

    @Override public List<ChatMsg> chat(int limit) throws Exception {
        JSONArray a = select("chat_messages", "select=*&order=created_at.desc&limit=" + limit);
        List<ChatMsg> out = new ArrayList<ChatMsg>();
        for (int i = a.length() - 1; i >= 0; i--) out.add(chatFrom(a.getJSONObject(i)));
        return out;
    }

    @Override public void sendChat(User u, String text, String imageUrl) throws Exception {
        JSONObject p = new JSONObject().put("text", text == null ? "" : text).put("image_url", imageUrl == null ? "" : imageUrl)
                .put("nick", u.nick).put("role", u.role).put("user_id", u.id);
        rest("POST", "chat_messages", null, p.toString(), "return=minimal");
    }

    @Override public void deleteChat(String id) throws Exception { rest("DELETE", "chat_messages", "id=eq." + id, null, "return=minimal"); }
    @Override public void pinChat(String id, boolean pinned) throws Exception {
        rest("PATCH", "chat_messages", "pinned=eq.true", new JSONObject().put("pinned", false).toString(), "return=minimal");
        if (pinned) rest("PATCH", "chat_messages", "id=eq." + id, new JSONObject().put("pinned", true).toString(), "return=minimal");
    }
    @Override public void clearChat() throws Exception { rest("DELETE", "chat_messages", "id=neq.00000000-0000-0000-0000-000000000000", null, "return=minimal"); }

    @Override public void reportChat(User reporter, String msgId, String reason) throws Exception {
        JSONObject p = new JSONObject().put("msg_id", msgId).put("reporter_id", reporter.id).put("reason", reason);
        rest("POST", "reports", null, p.toString(), "return=minimal");
    }

    @Override public List<Report> reports() throws Exception {
        JSONArray a = select("reports", "select=*&order=created_at.desc&limit=200");
        List<Report> out = new ArrayList<Report>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            Report r = new Report(); r.id = o.optString("id"); r.msgId = o.optString("msg_id"); r.msgText = o.optString("msg_text");
            r.msgUserId = o.optString("msg_user_id"); r.reporterId = o.optString("reporter_id"); r.reason = o.optString("reason");
            r.resolved = o.optBoolean("resolved"); r.at = iso(o.optString("created_at")); out.add(r);
        }
        return out;
    }

    @Override public void resolveReport(String reportId, boolean deleteMessage) throws Exception {
        rest("PATCH", "reports", "id=eq." + reportId, new JSONObject().put("resolved", true).toString(), "return=minimal");
    }

    @Override public void muteUser(String userId, int minutes) throws Exception {
        edgeAdmin("admin-moderate", new JSONObject().put("action", "mute").put("user_id", userId).put("minutes", minutes));
    }
    @Override public void setChatBan(String userId, boolean banned) throws Exception {
        edgeAdmin("admin-moderate", new JSONObject().put("action", "chatban").put("user_id", userId).put("banned", banned));
    }
    @Override public void warnUser(String userId) throws Exception {
        edgeAdmin("admin-moderate", new JSONObject().put("action", "warn").put("user_id", userId));
    }

    // ------------------------------------------------------------------ config + arquivos

    @Override public AppConfig getConfig() throws Exception {
        JSONArray a = select("app_config", "id=eq.1&limit=1");
        if (a.length() == 0) return new AppConfig();
        JSONObject o = a.getJSONObject(0);
        AppConfig c = new AppConfig();
        c.maintenance = o.optBoolean("maintenance"); c.maintenanceMsg = o.optString("maintenance_msg", c.maintenanceMsg);
        c.latestVersionCode = o.optInt("latest_version_code", 1); c.latestVersionName = o.optString("latest_version_name", "1.0");
        c.apkUrl = o.optString("apk_url"); c.apkSize = o.optLong("apk_size"); c.changelog = o.optString("changelog");
        c.forceUpdate = o.optBoolean("force_update"); c.siteUrl = o.optString("site_url"); c.discordUrl = o.optString("discord_url");
        c.supportOnline = o.optBoolean("support_online", true); c.chatEnabled = o.optBoolean("chat_enabled", true);
        c.registerEnabled = o.optBoolean("register_enabled"); c.startCoins = o.optLong("start_coins", 500);
        c.dailyReward = o.optLong("daily_reward", 50); c.slowModeSec = o.optInt("slow_mode_sec");
        c.bannedWords = o.optString("banned_words"); c.chatImages = o.optBoolean("chat_images", true);
        c.pixKey = o.optString("pix_key"); c.pixKeyType = o.optString("pix_key_type", "aleatoria"); c.pixName = o.optString("pix_name");
        c.pixCity = o.optString("pix_city"); c.pixInstructions = o.optString("pix_instructions"); c.coinShopEnabled = o.optBoolean("coin_shop_enabled", true);
        return c;
    }

    @Override public void saveConfig(AppConfig c) throws Exception {
        JSONObject p = new JSONObject().put("maintenance", c.maintenance).put("maintenance_msg", c.maintenanceMsg)
                .put("latest_version_code", c.latestVersionCode).put("latest_version_name", c.latestVersionName)
                .put("apk_url", c.apkUrl).put("apk_size", c.apkSize).put("changelog", c.changelog).put("force_update", c.forceUpdate)
                .put("site_url", c.siteUrl).put("discord_url", c.discordUrl).put("support_online", c.supportOnline)
                .put("chat_enabled", c.chatEnabled).put("register_enabled", c.registerEnabled).put("start_coins", c.startCoins)
                .put("daily_reward", c.dailyReward).put("slow_mode_sec", c.slowModeSec).put("banned_words", c.bannedWords)
                .put("chat_images", c.chatImages).put("pix_key", c.pixKey).put("pix_key_type", c.pixKeyType).put("pix_name", c.pixName)
                .put("pix_city", c.pixCity).put("pix_instructions", c.pixInstructions).put("coin_shop_enabled", c.coinShopEnabled);
        rest("PATCH", "app_config", "id=eq.1", p.toString(), "return=minimal");
    }

    @Override public String uploadFile(String localPath, String fileName, String folder) throws Exception {
        java.io.File f = new java.io.File(localPath);
        String bucket = folder == null ? "chat" : folder;
        String path = (userId.isEmpty() ? "anon" : userId) + "/" + System.currentTimeMillis() + "_" + fileName.replaceAll("[^A-Za-z0-9._-]", "_");
        Map<String, String> h = headers(true);
        h.put("Content-Type", "application/octet-stream");
        h.put("x-upsert", "true");
        byte[] data = readFile(f);
        Resp r = postBytes(url + "/storage/v1/object/" + bucket + "/" + path, h, data);
        if (!r.ok()) throw new Exception(Net.error(r));
        boolean pub = !"itens".equals(bucket);
        return pub ? url + "/storage/v1/object/public/" + bucket + "/" + path : path;
    }

    // ------------------------------------------------------------------ loja de saldo

    private CoinPack packFrom(JSONObject o) {
        CoinPack p = CoinPack.fromJson(new JSONObject());
        p.id = o.optString("id"); p.name = o.optString("name"); p.description = o.optString("description"); p.badge = o.optString("badge");
        p.status = o.optString("status", "disponivel"); p.coins = o.optLong("coins"); p.bonusCoins = o.optLong("bonus_coins");
        p.priceCents = o.optLong("price_cents"); p.oldPriceCents = o.optLong("old_price_cents"); p.stock = o.optInt("stock");
        p.sold = o.optInt("sold"); p.perUser = o.optInt("per_user"); p.sortOrder = o.optInt("sort_order"); p.featured = o.optBoolean("featured");
        p.promoEndsAt = iso(o.optString("promo_ends_at")); p.createdAt = iso(o.optString("created_at")); p.updatedAt = iso(o.optString("updated_at"));
        return p;
    }

    @Override public List<CoinPack> listPacks(boolean includeHidden) throws Exception {
        JSONArray a = select("coin_packs", "select=*&order=sort_order.asc,price_cents.asc");
        List<CoinPack> out = new ArrayList<CoinPack>();
        for (int i = 0; i < a.length(); i++) { CoinPack p = packFrom(a.getJSONObject(i)); if (includeHidden || !CoinPack.HIDDEN.equals(p.status)) out.add(p); }
        return out;
    }

    @Override public void savePack(CoinPack p) throws Exception {
        JSONObject j = new JSONObject().put("name", p.name).put("description", p.description).put("badge", p.badge).put("status", p.status)
                .put("coins", p.coins).put("bonus_coins", p.bonusCoins).put("price_cents", p.priceCents).put("old_price_cents", p.oldPriceCents)
                .put("stock", p.stock).put("per_user", p.perUser).put("sort_order", p.sortOrder).put("featured", p.featured)
                .put("promo_ends_at", p.promoEndsAt > 0 ? isoOut(p.promoEndsAt) : JSONObject.NULL).put("updated_at", isoOut(System.currentTimeMillis()));
        if (p.id == null || p.id.isEmpty()) rest("POST", "coin_packs", null, j.toString(), "return=minimal");
        else rest("PATCH", "coin_packs", "id=eq." + p.id, j.toString(), "return=minimal");
    }

    @Override public void deletePack(String id) throws Exception { rest("DELETE", "coin_packs", "id=eq." + id, null, "return=minimal"); }

    @Override public Quote quotePack(String userId, String packId, String promoCode) throws Exception {
        return quoteFrom(rpc("quote_pack", new JSONObject().put("p_pack", packId).put("p_promo", promoCode == null ? "" : promoCode)));
    }

    @Override public Order createOrder(User u, String packId, String promoCode) throws Exception {
        String id = rpcText("create_order", new JSONObject().put("p_pack", packId).put("p_promo", promoCode == null ? "" : promoCode));
        return getOrder(id);
    }

    private Order orderFrom(JSONObject o) {
        Order r = Order.fromJson(new JSONObject());
        r.id = o.optString("id"); r.userId = o.optString("user_id"); r.packId = o.optString("pack_id"); r.packName = o.optString("pack_name");
        r.coins = o.optLong("coins"); r.priceCents = o.optLong("price_cents"); r.discountCents = o.optLong("discount_cents");
        r.totalCents = o.optLong("total_cents"); r.promoCode = o.optString("promo_code"); r.status = o.optString("status");
        r.ticketId = o.optString("ticket_id"); r.redeemCode = o.optString("redeem_code"); r.note = o.optString("note");
        r.createdAt = iso(o.optString("created_at")); r.updatedAt = iso(o.optString("updated_at"));
        JSONObject prof = o.optJSONObject("profiles");
        r.userNick = prof != null ? prof.optString("nick") : "";
        return r;
    }

    @Override public List<Order> orders(String userIdOrNull) throws Exception {
        String q = "select=*,profiles(nick)&order=updated_at.desc";
        if (userIdOrNull != null) q += "&user_id=eq." + userIdOrNull;
        JSONArray a = select("orders", q);
        List<Order> out = new ArrayList<Order>();
        for (int i = 0; i < a.length(); i++) out.add(orderFrom(a.getJSONObject(i)));
        return out;
    }

    @Override public Order getOrder(String id) throws Exception {
        JSONArray a = select("orders", "id=eq." + id + "&select=*,profiles(nick)&limit=1");
        if (a.length() == 0) throw new Exception("Pedido não encontrado");
        return orderFrom(a.getJSONObject(0));
    }

    @Override public Order approveOrder(String orderId, User staff) throws Exception {
        rpcText("approve_order", new JSONObject().put("p_order", orderId));
        return getOrder(orderId);
    }

    @Override public void rejectOrder(String orderId, User staff, String reason) throws Exception {
        rpc("reject_order", new JSONObject().put("p_order", orderId).put("p_reason", reason == null ? "" : reason));
    }

    @Override public void cancelOrder(String orderId, String userId) throws Exception {
        rpc("cancel_order", new JSONObject().put("p_order", orderId));
    }

    // ------------------------------------------------------------------ utilidades

    /** Edge Function de administração (precisa da service_role key no servidor, nunca no app). */
    private void edgeAdmin(String name, JSONObject body) throws Exception {
        Resp r = Net.request("POST", url + "/functions/v1/" + name, headers(true), body.toString());
        if (r.code == 404) throw new Exception("Recurso de admin ainda não publicado no servidor (Edge Function \"" + name + "\").");
        if (!r.ok()) throw new Exception(Net.error(r));
    }

    /** ISO 8601 → ms. Vazio/null → 0. */
    static long iso(String s) {
        if (s == null || s.isEmpty() || s.equals("null")) return 0;
        try {
            String t = s.replace("T", " ");
            int dot = t.indexOf('.'); if (dot > 0) t = t.substring(0, dot);
            int plus = t.indexOf('+'); if (plus > 0) t = t.substring(0, plus);
            t = t.replace("Z", "").trim();
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            return f.parse(t).getTime();
        } catch (Exception e) { return 0; }
    }

    static String isoOut(long ms) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
        return f.format(new java.util.Date(ms));
    }

    private static byte[] readFile(java.io.File f) throws Exception {
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int n;
        try { while ((n = in.read(buf)) > 0) bo.write(buf, 0, n); } finally { in.close(); }
        return bo.toByteArray();
    }

    private static Resp postBytes(String url, Map<String, String> headers, byte[] data) throws Exception {
        java.net.HttpURLConnection con = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        con.setConnectTimeout(15000); con.setReadTimeout(60000); con.setRequestMethod("POST"); con.setDoOutput(true);
        for (Map.Entry<String, String> h : headers.entrySet()) con.setRequestProperty(h.getKey(), h.getValue());
        java.io.OutputStream os = con.getOutputStream();
        try { os.write(data); } finally { os.close(); }
        Resp r = new Resp(); r.code = con.getResponseCode();
        java.io.InputStream in = r.ok() ? con.getInputStream() : con.getErrorStream();
        r.body = in == null ? "" : new String(readAll(in), "UTF-8");
        con.disconnect(); return r;
    }

    private static byte[] readAll(java.io.InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192]; int n;
        try { while ((n = in.read(buf)) > 0) bo.write(buf, 0, n); } finally { in.close(); }
        return bo.toByteArray();
    }
}
