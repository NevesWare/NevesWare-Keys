package com.flowlabs.hub.admin.core;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Modelos de dados. Os campos batem com as tabelas do supabase/schema.sql. */
public final class Models {
    private Models() {}

    public static final String ROLE_USER = "user";
    public static final String ROLE_VIP = "vip";
    public static final String ROLE_STAFF = "staff";
    public static final String ROLE_ADMIN = "admin";

    public static final String[] ITEM_TYPES = {"script", "jogo", "apk", "arquivo", "projeto", "site"};
    public static final String[] ITEM_TYPE_LABELS = {"Scripts", "Jogos", "APKs", "Arquivos", "Projetos", "Sites"};

    public static String typeLabel(String type) {
        for (int i = 0; i < ITEM_TYPES.length; i++) if (ITEM_TYPES[i].equals(type)) return ITEM_TYPE_LABELS[i];
        return type;
    }

    public static String typeIcon(String type) {
        switch (type == null ? "" : type) {
            case "script": return "code";
            case "jogo": return "game";
            case "apk": return "phone";
            case "arquivo": return "file";
            case "projeto": return "box";
            case "site": return "globe";
            default: return "sparkle";
        }
    }

    public static class User {
        public String id, nick, email, role = ROLE_USER, avatarPath = "", bio = "";
        public String passHash = "", salt = "";
        public long balance;
        public boolean banned;
        public long createdAt;
        /** VIP temporário (por código de resgate). 0 = sem prazo. */
        public long vipUntil;
        /** Última recompensa diária resgatada. */
        public long lastDaily;

        public boolean isStaff() { return ROLE_STAFF.equals(role) || ROLE_ADMIN.equals(role); }
        public boolean isAdmin() { return ROLE_ADMIN.equals(role); }

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("nick", nick).put("email", email).put("role", role)
                    .put("avatarPath", avatarPath).put("bio", bio).put("passHash", passHash).put("salt", salt)
                    .put("balance", balance).put("banned", banned).put("createdAt", createdAt)
                    .put("vipUntil", vipUntil).put("lastDaily", lastDaily);
        }

        public static User fromJson(JSONObject o) {
            User u = new User();
            u.id = o.optString("id"); u.nick = o.optString("nick"); u.email = o.optString("email");
            u.role = o.optString("role", ROLE_USER); u.avatarPath = o.optString("avatarPath");
            u.bio = o.optString("bio"); u.passHash = o.optString("passHash"); u.salt = o.optString("salt");
            u.balance = o.optLong("balance"); u.banned = o.optBoolean("banned"); u.createdAt = o.optLong("createdAt");
            u.vipUntil = o.optLong("vipUntil"); u.lastDaily = o.optLong("lastDaily");
            return u;
        }
    }

    public static class StoreItem {
        public String id, type = "script", name = "", game = "", shortDesc = "", description = "";
        public String version = "1.0", content = "", downloadUrl = "";
        public long price;
        /** Preço "de" (riscado) para promoções. 0 = sem promoção. */
        public long oldPrice;
        /** Selo opcional no cartão (ex.: NOVO, PROMO, ATUALIZADO). */
        public String badge = "";
        public boolean active = true, featured;
        public int sales;
        public long createdAt, updatedAt;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("type", type).put("name", name).put("game", game)
                    .put("shortDesc", shortDesc).put("description", description).put("version", version)
                    .put("content", content).put("downloadUrl", downloadUrl).put("price", price)
                    .put("active", active).put("featured", featured).put("sales", sales)
                    .put("createdAt", createdAt).put("updatedAt", updatedAt)
                    .put("oldPrice", oldPrice).put("badge", badge);
        }

        public static StoreItem fromJson(JSONObject o) {
            StoreItem i = new StoreItem();
            i.id = o.optString("id"); i.type = o.optString("type", "script"); i.name = o.optString("name");
            i.game = o.optString("game"); i.shortDesc = o.optString("shortDesc"); i.description = o.optString("description");
            i.version = o.optString("version", "1.0"); i.content = o.optString("content"); i.downloadUrl = o.optString("downloadUrl");
            i.price = o.optLong("price"); i.active = o.optBoolean("active", true); i.featured = o.optBoolean("featured");
            i.sales = o.optInt("sales"); i.createdAt = o.optLong("createdAt"); i.updatedAt = o.optLong("updatedAt");
            i.oldPrice = o.optLong("oldPrice"); i.badge = o.optString("badge");
            return i;
        }
    }

    public static class Notice {
        public String id, title = "", body = "", kind = "info"; // info | aviso | promo
        public boolean pinned;
        public long createdAt;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("title", title).put("body", body).put("kind", kind)
                    .put("pinned", pinned).put("createdAt", createdAt);
        }

        public static Notice fromJson(JSONObject o) {
            Notice n = new Notice();
            n.id = o.optString("id"); n.title = o.optString("title"); n.body = o.optString("body");
            n.kind = o.optString("kind", "info"); n.pinned = o.optBoolean("pinned"); n.createdAt = o.optLong("createdAt");
            return n;
        }
    }

    public static class TicketMsg {
        public String authorId, authorNick, text;
        public boolean staff;
        public long at;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("authorId", authorId).put("authorNick", authorNick).put("text", text)
                    .put("staff", staff).put("at", at);
        }

        public static TicketMsg fromJson(JSONObject o) {
            TicketMsg m = new TicketMsg();
            m.authorId = o.optString("authorId"); m.authorNick = o.optString("authorNick"); m.text = o.optString("text");
            m.staff = o.optBoolean("staff"); m.at = o.optLong("at");
            return m;
        }
    }

    public static class Ticket {
        public static final String OPEN = "aberto", ANSWERED = "respondido", CLOSED = "fechado";
        public String id, userId, userNick, subject, status = OPEN;
        public long createdAt, updatedAt;
        public List<TicketMsg> messages = new ArrayList<TicketMsg>();

        public JSONObject toJson() throws JSONException {
            JSONArray arr = new JSONArray();
            for (TicketMsg m : messages) arr.put(m.toJson());
            return new JSONObject().put("id", id).put("userId", userId).put("userNick", userNick)
                    .put("subject", subject).put("status", status).put("createdAt", createdAt)
                    .put("updatedAt", updatedAt).put("messages", arr);
        }

        public static Ticket fromJson(JSONObject o) {
            Ticket t = new Ticket();
            t.id = o.optString("id"); t.userId = o.optString("userId"); t.userNick = o.optString("userNick");
            t.subject = o.optString("subject"); t.status = o.optString("status", OPEN);
            t.createdAt = o.optLong("createdAt"); t.updatedAt = o.optLong("updatedAt");
            JSONArray arr = o.optJSONArray("messages");
            if (arr != null) for (int i = 0; i < arr.length(); i++) t.messages.add(TicketMsg.fromJson(arr.optJSONObject(i)));
            return t;
        }
    }

    public static class ChatMsg {
        public String id, userId, nick, role, text;
        public long at;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("userId", userId).put("nick", nick).put("role", role)
                    .put("text", text).put("at", at);
        }

        public static ChatMsg fromJson(JSONObject o) {
            ChatMsg m = new ChatMsg();
            m.id = o.optString("id"); m.userId = o.optString("userId"); m.nick = o.optString("nick");
            m.role = o.optString("role", ROLE_USER); m.text = o.optString("text"); m.at = o.optLong("at");
            return m;
        }
    }

    public static class Txn {
        public String id, userId, reason;
        public long delta, at;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("userId", userId).put("reason", reason)
                    .put("delta", delta).put("at", at);
        }

        public static Txn fromJson(JSONObject o) {
            Txn t = new Txn();
            t.id = o.optString("id"); t.userId = o.optString("userId"); t.reason = o.optString("reason");
            t.delta = o.optLong("delta"); t.at = o.optLong("at");
            return t;
        }
    }

    /** Código de resgate (key): dá Flow Coins e/ou dias de VIP. */
    public static class Code {
        public String code = "", note = "";
        public long coins;
        public int vipDays;
        public int maxUses = 1, uses;
        public long expiresAt; // 0 = não expira
        public boolean active = true;
        public long createdAt;
        public List<String> usedBy = new ArrayList<String>();

        public boolean expired() { return expiresAt > 0 && System.currentTimeMillis() > expiresAt; }
        public boolean exhausted() { return maxUses > 0 && uses >= maxUses; }

        public JSONObject toJson() throws JSONException {
            JSONArray arr = new JSONArray();
            for (String u : usedBy) arr.put(u);
            return new JSONObject().put("code", code).put("note", note).put("coins", coins).put("vipDays", vipDays)
                    .put("maxUses", maxUses).put("uses", uses).put("expiresAt", expiresAt).put("active", active)
                    .put("createdAt", createdAt).put("usedBy", arr);
        }

        public static Code fromJson(JSONObject o) {
            Code c = new Code();
            c.code = o.optString("code"); c.note = o.optString("note"); c.coins = o.optLong("coins");
            c.vipDays = o.optInt("vipDays"); c.maxUses = o.optInt("maxUses", 1); c.uses = o.optInt("uses");
            c.expiresAt = o.optLong("expiresAt"); c.active = o.optBoolean("active", true); c.createdAt = o.optLong("createdAt");
            JSONArray arr = o.optJSONArray("usedBy");
            if (arr != null) for (int i = 0; i < arr.length(); i++) c.usedBy.add(arr.optString(i));
            return c;
        }
    }

    /** Configuração global controlada pelo app admin. */
    public static class AppConfig {
        public boolean maintenance;
        public String maintenanceMsg = "Estamos fazendo melhorias. Voltamos em breve!";
        public int latestVersionCode = 1;
        public String latestVersionName = "1.0";
        public String apkUrl = "", changelog = "";
        public boolean forceUpdate;
        public String siteUrl = "", discordUrl = "";
        public boolean supportOnline = true, chatEnabled = true, registerEnabled = false;
        public long startCoins = 500;
        public long dailyReward = 50;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("maintenance", maintenance).put("maintenanceMsg", maintenanceMsg)
                    .put("latestVersionCode", latestVersionCode).put("latestVersionName", latestVersionName)
                    .put("apkUrl", apkUrl).put("changelog", changelog).put("forceUpdate", forceUpdate)
                    .put("siteUrl", siteUrl).put("discordUrl", discordUrl).put("supportOnline", supportOnline)
                    .put("chatEnabled", chatEnabled).put("registerEnabled", registerEnabled).put("startCoins", startCoins).put("dailyReward", dailyReward);
        }

        public static AppConfig fromJson(JSONObject o) {
            AppConfig c = new AppConfig();
            if (o == null) return c;
            c.maintenance = o.optBoolean("maintenance"); c.maintenanceMsg = o.optString("maintenanceMsg", c.maintenanceMsg);
            c.latestVersionCode = o.optInt("latestVersionCode", 1); c.latestVersionName = o.optString("latestVersionName", "1.0");
            c.apkUrl = o.optString("apkUrl"); c.changelog = o.optString("changelog"); c.forceUpdate = o.optBoolean("forceUpdate");
            c.siteUrl = o.optString("siteUrl"); c.discordUrl = o.optString("discordUrl");
            c.supportOnline = o.optBoolean("supportOnline", true); c.chatEnabled = o.optBoolean("chatEnabled", true);
            c.registerEnabled = o.optBoolean("registerEnabled"); c.startCoins = o.optLong("startCoins", 500);
            c.dailyReward = o.optLong("dailyReward", 50);
            return c;
        }
    }
}
