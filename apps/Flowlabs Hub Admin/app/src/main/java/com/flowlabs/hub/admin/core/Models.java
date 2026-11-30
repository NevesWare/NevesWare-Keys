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

    public static final String[] ITEM_TYPES = {"script", "jogo", "apk", "arquivo", "zip", "projeto", "site", "imagem", "tabela", "outro"};
    public static final String[] ITEM_TYPE_LABELS = {"Scripts", "Jogos", "APKs", "Arquivos", "ZIP / Pastas", "Projetos", "Sites", "Imagens", "Tabelas", "Outros"};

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
            case "zip": return "folder";
            case "projeto": return "box";
            case "site": return "globe";
            case "imagem": return "image";
            case "tabela": return "grid";
            default: return "sparkle";
        }
    }

    /** Tipo de item sugerido pela extensão do arquivo enviado. */
    public static String typeForFile(String name) {
        String n = name == null ? "" : name.toLowerCase(java.util.Locale.ROOT);
        if (n.endsWith(".apk")) return "apk";
        if (n.endsWith(".zip") || n.endsWith(".rar") || n.endsWith(".7z")) return "zip";
        if (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".webp") || n.endsWith(".gif")) return "imagem";
        if (n.endsWith(".csv") || n.endsWith(".xlsx") || n.endsWith(".xls") || n.endsWith(".ods")) return "tabela";
        if (n.endsWith(".lua") || n.endsWith(".luau") || n.endsWith(".txt") || n.endsWith(".js") || n.endsWith(".java")) return "script";
        if (n.endsWith(".rbxl") || n.endsWith(".rbxm")) return "projeto";
        if (n.endsWith(".html")) return "site";
        return "arquivo";
    }

    public static String size(long bytes) {
        if (bytes <= 0) return "";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(java.util.Locale.ROOT, "%.1f KB", bytes / 1024.0);
        return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1024.0 / 1024.0);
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
        /** Moderação do chat: silenciado até (ms) e banido do chat. */
        public long chatMutedUntil;
        public boolean chatBanned;
        public int warnings;

        public boolean isStaff() { return ROLE_STAFF.equals(role) || ROLE_ADMIN.equals(role); }
        public boolean isAdmin() { return ROLE_ADMIN.equals(role); }
        public boolean muted() { return chatMutedUntil > System.currentTimeMillis(); }

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("nick", nick).put("email", email).put("role", role)
                    .put("avatarPath", avatarPath).put("bio", bio).put("passHash", passHash).put("salt", salt)
                    .put("balance", balance).put("banned", banned).put("createdAt", createdAt)
                    .put("vipUntil", vipUntil).put("lastDaily", lastDaily)
                    .put("chatMutedUntil", chatMutedUntil).put("chatBanned", chatBanned).put("warnings", warnings);
        }

        public static User fromJson(JSONObject o) {
            User u = new User();
            u.id = o.optString("id"); u.nick = o.optString("nick"); u.email = o.optString("email");
            u.role = o.optString("role", ROLE_USER); u.avatarPath = o.optString("avatarPath");
            u.bio = o.optString("bio"); u.passHash = o.optString("passHash"); u.salt = o.optString("salt");
            u.balance = o.optLong("balance"); u.banned = o.optBoolean("banned"); u.createdAt = o.optLong("createdAt");
            u.vipUntil = o.optLong("vipUntil"); u.lastDaily = o.optLong("lastDaily");
            u.chatMutedUntil = o.optLong("chatMutedUntil"); u.chatBanned = o.optBoolean("chatBanned"); u.warnings = o.optInt("warnings");
            return u;
        }
    }

    public static class StoreItem {
        public String id, type = "script", name = "", game = "", shortDesc = "", description = "";
        public String version = "1.0", content = "", downloadUrl = "";
        /** Arquivo enviado (nome, tamanho, tipo) e imagem de capa. */
        public String fileName = "", fileMime = "", coverUrl = "";
        public long fileSize;
        public long price;
        /** Preço "de" (riscado) para promoções. 0 = sem promoção. */
        public long oldPrice;
        /** Selo opcional no cartão (ex.: NOVO, PROMO, ATUALIZADO). */
        public String badge = "";
        public boolean active = true, featured;
        /** Limite de compras no total (0 = ilimitado) — estoque. */
        public int stock;
        public int sales;
        public long createdAt, updatedAt;

        public boolean soldOut() { return stock > 0 && sales >= stock; }

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("type", type).put("name", name).put("game", game)
                    .put("shortDesc", shortDesc).put("description", description).put("version", version)
                    .put("content", content).put("downloadUrl", downloadUrl).put("price", price)
                    .put("active", active).put("featured", featured).put("sales", sales)
                    .put("createdAt", createdAt).put("updatedAt", updatedAt)
                    .put("oldPrice", oldPrice).put("badge", badge)
                    .put("fileName", fileName).put("fileMime", fileMime).put("fileSize", fileSize).put("coverUrl", coverUrl)
                    .put("stock", stock);
        }

        public static StoreItem fromJson(JSONObject o) {
            StoreItem i = new StoreItem();
            i.id = o.optString("id"); i.type = o.optString("type", "script"); i.name = o.optString("name");
            i.game = o.optString("game"); i.shortDesc = o.optString("shortDesc"); i.description = o.optString("description");
            i.version = o.optString("version", "1.0"); i.content = o.optString("content"); i.downloadUrl = o.optString("downloadUrl");
            i.price = o.optLong("price"); i.active = o.optBoolean("active", true); i.featured = o.optBoolean("featured");
            i.sales = o.optInt("sales"); i.createdAt = o.optLong("createdAt"); i.updatedAt = o.optLong("updatedAt");
            i.oldPrice = o.optLong("oldPrice"); i.badge = o.optString("badge");
            i.fileName = o.optString("fileName"); i.fileMime = o.optString("fileMime"); i.fileSize = o.optLong("fileSize");
            i.coverUrl = o.optString("coverUrl"); i.stock = o.optInt("stock");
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
        public String authorId, authorNick, text, imageUrl = "";
        public boolean staff;
        public long at;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("authorId", authorId).put("authorNick", authorNick).put("text", text)
                    .put("staff", staff).put("at", at).put("imageUrl", imageUrl);
        }

        public static TicketMsg fromJson(JSONObject o) {
            TicketMsg m = new TicketMsg();
            m.authorId = o.optString("authorId"); m.authorNick = o.optString("authorNick"); m.text = o.optString("text");
            m.staff = o.optBoolean("staff"); m.at = o.optLong("at"); m.imageUrl = o.optString("imageUrl");
            return m;
        }
    }

    public static class Ticket {
        public static final String OPEN = "aberto", ANSWERED = "respondido", CLOSED = "fechado";
        public String id, userId, userNick, subject, status = OPEN;
        /** Pedido de saldo ligado a este atendimento (vazio = conversa comum). */
        public String orderId = "";
        public long createdAt, updatedAt;
        public List<TicketMsg> messages = new ArrayList<TicketMsg>();

        public JSONObject toJson() throws JSONException {
            JSONArray arr = new JSONArray();
            for (TicketMsg m : messages) arr.put(m.toJson());
            return new JSONObject().put("id", id).put("userId", userId).put("userNick", userNick)
                    .put("subject", subject).put("status", status).put("createdAt", createdAt)
                    .put("updatedAt", updatedAt).put("messages", arr).put("orderId", orderId);
        }

        public static Ticket fromJson(JSONObject o) {
            Ticket t = new Ticket();
            t.id = o.optString("id"); t.userId = o.optString("userId"); t.userNick = o.optString("userNick");
            t.subject = o.optString("subject"); t.status = o.optString("status", OPEN);
            t.createdAt = o.optLong("createdAt"); t.updatedAt = o.optLong("updatedAt"); t.orderId = o.optString("orderId");
            JSONArray arr = o.optJSONArray("messages");
            if (arr != null) for (int i = 0; i < arr.length(); i++) t.messages.add(TicketMsg.fromJson(arr.optJSONObject(i)));
            return t;
        }
    }

    public static class ChatMsg {
        public String id, userId, nick, role, text, imageUrl = "";
        public boolean pinned;
        public long at;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("userId", userId).put("nick", nick).put("role", role)
                    .put("text", text).put("at", at).put("imageUrl", imageUrl).put("pinned", pinned);
        }

        public static ChatMsg fromJson(JSONObject o) {
            ChatMsg m = new ChatMsg();
            m.id = o.optString("id"); m.userId = o.optString("userId"); m.nick = o.optString("nick");
            m.role = o.optString("role", ROLE_USER); m.text = o.optString("text"); m.at = o.optLong("at");
            m.imageUrl = o.optString("imageUrl"); m.pinned = o.optBoolean("pinned");
            return m;
        }
    }

    /** Denúncia de mensagem do chat, para a moderação. */
    public static class Report {
        public String id, msgId, msgText, msgUserId, msgNick, reporterId, reporterNick, reason;
        public boolean resolved;
        public long at;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("msgId", msgId).put("msgText", msgText).put("msgUserId", msgUserId)
                    .put("msgNick", msgNick).put("reporterId", reporterId).put("reporterNick", reporterNick)
                    .put("reason", reason).put("resolved", resolved).put("at", at);
        }

        public static Report fromJson(JSONObject o) {
            Report r = new Report();
            r.id = o.optString("id"); r.msgId = o.optString("msgId"); r.msgText = o.optString("msgText");
            r.msgUserId = o.optString("msgUserId"); r.msgNick = o.optString("msgNick"); r.reporterId = o.optString("reporterId");
            r.reporterNick = o.optString("reporterNick"); r.reason = o.optString("reason"); r.resolved = o.optBoolean("resolved");
            r.at = o.optLong("at");
            return r;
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

    /** Um uso de código: quem, de qual aparelho e quando. */
    public static class Redemption {
        public String userId, nick, deviceId;
        public long at;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("userId", userId).put("nick", nick).put("deviceId", deviceId).put("at", at);
        }

        public static Redemption fromJson(JSONObject o) {
            Redemption r = new Redemption();
            r.userId = o.optString("userId"); r.nick = o.optString("nick"); r.deviceId = o.optString("deviceId"); r.at = o.optLong("at");
            return r;
        }
    }

    /**
     * Código (key). Três tipos:
     *  - "saldo": dá Flow Coins e/ou dias de VIP;
     *  - "item": libera um item da loja direto na biblioteca;
     *  - "promo": desconto (% ou fixo) na hora da compra (de um item ou de toda a loja).
     * Limites: usos no total, usos por conta, aparelhos diferentes, validade, só para novas contas.
     */
    public static class Code {
        public static final String SALDO = "saldo", ITEM = "item", PROMO = "promo";
        public String code = "", note = "", kind = SALDO, itemId = "";
        /** Promocional: "itens", "packs" (loja de saldo) ou "tudo". */
        public String appliesTo = "itens";
        /** Se preenchido, só esta conta pode resgatar (ex.: código de um pedido pago). */
        public String ownerId = "";
        public long coins;
        public int vipDays;
        public int discountPct;
        public long discountFixed;
        public int maxUses = 1, uses, perAccount = 1, maxDevices;
        public long expiresAt; // 0 = não expira
        public long minAccountAgeDays;
        public boolean active = true, newAccountsOnly;
        public long createdAt;
        public List<Redemption> redemptions = new ArrayList<Redemption>();

        public boolean expired() { return expiresAt > 0 && System.currentTimeMillis() > expiresAt; }
        public boolean exhausted() { return maxUses > 0 && uses >= maxUses; }
        public boolean usable() { return active && !expired() && !exhausted(); }

        public int usesBy(String userId) {
            int n = 0;
            for (Redemption r : redemptions) if (r.userId.equals(userId)) n++;
            return n;
        }

        public int devices() {
            java.util.Set<String> s = new java.util.HashSet<String>();
            for (Redemption r : redemptions) if (r.deviceId != null && !r.deviceId.isEmpty()) s.add(r.deviceId);
            return s.size();
        }

        public boolean deviceKnown(String deviceId) {
            for (Redemption r : redemptions) if (deviceId != null && deviceId.equals(r.deviceId)) return true;
            return false;
        }

        public String summary() {
            if (ITEM.equals(kind)) return "Libera um item";
            if (PROMO.equals(kind)) {
                String where = "packs".equals(appliesTo) ? " em saldo" : "tudo".equals(appliesTo) ? " em tudo" : "";
                return (discountPct > 0 ? discountPct + "% de desconto" : discountFixed + " de desconto") + where;
            }
            StringBuilder sb = new StringBuilder();
            if (coins > 0) sb.append(coins).append(" FC");
            if (vipDays > 0) sb.append(sb.length() > 0 ? " + " : "").append(vipDays).append(" dias VIP");
            return sb.toString();
        }

        public JSONObject toJson() throws JSONException {
            JSONArray arr = new JSONArray();
            for (Redemption r : redemptions) arr.put(r.toJson());
            return new JSONObject().put("code", code).put("note", note).put("kind", kind).put("itemId", itemId).put("appliesTo", appliesTo).put("ownerId", ownerId)
                    .put("coins", coins).put("vipDays", vipDays).put("discountPct", discountPct).put("discountFixed", discountFixed)
                    .put("maxUses", maxUses).put("uses", uses).put("perAccount", perAccount).put("maxDevices", maxDevices)
                    .put("expiresAt", expiresAt).put("minAccountAgeDays", minAccountAgeDays).put("active", active)
                    .put("newAccountsOnly", newAccountsOnly).put("createdAt", createdAt).put("redemptions", arr);
        }

        public static Code fromJson(JSONObject o) {
            Code c = new Code();
            c.code = o.optString("code"); c.note = o.optString("note"); c.kind = o.optString("kind", SALDO); c.itemId = o.optString("itemId");
            c.appliesTo = o.optString("appliesTo", "itens"); c.ownerId = o.optString("ownerId");
            c.coins = o.optLong("coins"); c.vipDays = o.optInt("vipDays");
            c.discountPct = o.optInt("discountPct"); c.discountFixed = o.optLong("discountFixed");
            c.maxUses = o.optInt("maxUses", 1); c.uses = o.optInt("uses"); c.perAccount = o.optInt("perAccount", 1);
            c.maxDevices = o.optInt("maxDevices"); c.expiresAt = o.optLong("expiresAt");
            c.minAccountAgeDays = o.optLong("minAccountAgeDays"); c.active = o.optBoolean("active", true);
            c.newAccountsOnly = o.optBoolean("newAccountsOnly"); c.createdAt = o.optLong("createdAt");
            JSONArray arr = o.optJSONArray("redemptions");
            if (arr != null) for (int i = 0; i < arr.length(); i++) c.redemptions.add(Redemption.fromJson(arr.optJSONObject(i)));
            // compatibilidade com a versão antiga (lista "usedBy")
            JSONArray old = o.optJSONArray("usedBy");
            if (old != null && c.redemptions.isEmpty()) for (int i = 0; i < old.length(); i++) {
                Redemption r = new Redemption(); r.userId = old.optString(i); r.nick = ""; r.deviceId = ""; c.redemptions.add(r);
            }
            return c;
        }
    }

    /** Pack de Flow Coins à venda por dinheiro (pagamento manual via Pix). Valores em centavos. */
    public static class CoinPack {
        public static final String AVAILABLE = "disponivel", SOLD_OUT = "esgotado", SOON = "em_breve", HIDDEN = "indisponivel";
        public String id, name = "", description = "", badge = "", status = AVAILABLE;
        public long coins, bonusCoins, priceCents, oldPriceCents;
        /** Estoque (0 = ilimitado), vendidos, limite por conta (0 = ilimitado), ordem na vitrine. */
        public int stock, sold, perUser, sortOrder;
        public boolean featured;
        /** Fim da promoção (mostra contagem regressiva). 0 = sem prazo. */
        public long promoEndsAt;
        public long createdAt, updatedAt;

        public long totalCoins() { return coins + bonusCoins; }
        public boolean soldOut() { return SOLD_OUT.equals(status) || (stock > 0 && sold >= stock); }
        public boolean buyable() { return AVAILABLE.equals(status) && !soldOut(); }
        public boolean promoActive() { return oldPriceCents > priceCents && (promoEndsAt == 0 || promoEndsAt > System.currentTimeMillis()); }
        public String statusLabel() {
            if (soldOut()) return "Esgotado";
            if (SOON.equals(status)) return "Em breve";
            if (HIDDEN.equals(status)) return "Indisponível";
            return "Disponível";
        }

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("name", name).put("description", description).put("badge", badge)
                    .put("status", status).put("coins", coins).put("bonusCoins", bonusCoins).put("priceCents", priceCents)
                    .put("oldPriceCents", oldPriceCents).put("stock", stock).put("sold", sold).put("perUser", perUser)
                    .put("sortOrder", sortOrder).put("featured", featured).put("promoEndsAt", promoEndsAt)
                    .put("createdAt", createdAt).put("updatedAt", updatedAt);
        }

        public static CoinPack fromJson(JSONObject o) {
            CoinPack p = new CoinPack();
            p.id = o.optString("id"); p.name = o.optString("name"); p.description = o.optString("description");
            p.badge = o.optString("badge"); p.status = o.optString("status", AVAILABLE); p.coins = o.optLong("coins");
            p.bonusCoins = o.optLong("bonusCoins"); p.priceCents = o.optLong("priceCents"); p.oldPriceCents = o.optLong("oldPriceCents");
            p.stock = o.optInt("stock"); p.sold = o.optInt("sold"); p.perUser = o.optInt("perUser"); p.sortOrder = o.optInt("sortOrder");
            p.featured = o.optBoolean("featured"); p.promoEndsAt = o.optLong("promoEndsAt");
            p.createdAt = o.optLong("createdAt"); p.updatedAt = o.optLong("updatedAt");
            return p;
        }
    }

    /** Pedido de saldo: gera um atendimento no suporte; aprovado, libera um código de resgate. */
    public static class Order {
        public static final String WAITING = "aguardando_pagamento", PROOF = "comprovante_enviado", APPROVED = "aprovado",
                REJECTED = "recusado", CANCELED = "cancelado";
        public String id, userId, userNick, packId, packName, promoCode = "", status = WAITING, ticketId = "", redeemCode = "", note = "";
        public long coins, priceCents, discountCents, totalCents;
        public long createdAt, updatedAt;

        public boolean open() { return WAITING.equals(status) || PROOF.equals(status); }
        public String statusLabel() {
            if (PROOF.equals(status)) return "Comprovante enviado";
            if (APPROVED.equals(status)) return "Aprovado";
            if (REJECTED.equals(status)) return "Recusado";
            if (CANCELED.equals(status)) return "Cancelado";
            return "Aguardando pagamento";
        }

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("userId", userId).put("userNick", userNick).put("packId", packId)
                    .put("packName", packName).put("promoCode", promoCode).put("status", status).put("ticketId", ticketId)
                    .put("redeemCode", redeemCode).put("note", note).put("coins", coins).put("priceCents", priceCents)
                    .put("discountCents", discountCents).put("totalCents", totalCents).put("createdAt", createdAt).put("updatedAt", updatedAt);
        }

        public static Order fromJson(JSONObject o) {
            Order r = new Order();
            r.id = o.optString("id"); r.userId = o.optString("userId"); r.userNick = o.optString("userNick");
            r.packId = o.optString("packId"); r.packName = o.optString("packName"); r.promoCode = o.optString("promoCode");
            r.status = o.optString("status", WAITING); r.ticketId = o.optString("ticketId"); r.redeemCode = o.optString("redeemCode");
            r.note = o.optString("note"); r.coins = o.optLong("coins"); r.priceCents = o.optLong("priceCents");
            r.discountCents = o.optLong("discountCents"); r.totalCents = o.optLong("totalCents");
            r.createdAt = o.optLong("createdAt"); r.updatedAt = o.optLong("updatedAt");
            return r;
        }
    }

    /** Formata centavos como R$ 1.234,56. */
    public static String brl(long cents) {
        java.text.NumberFormat f = java.text.NumberFormat.getCurrencyInstance(new java.util.Locale("pt", "BR"));
        return f.format(cents / 100.0);
    }

    /** Resultado de aplicar um código promocional a um item. */
    public static class Quote {
        public long original, discount, total;
        public String code = "", label = "";
    }

    /** Configuração global controlada pelo app admin. */
    public static class AppConfig {
        public boolean maintenance;
        public String maintenanceMsg = "Estamos fazendo melhorias. Voltamos em breve!";
        public int latestVersionCode = 1;
        public String latestVersionName = "1.0";
        public String apkUrl = "", changelog = "";
        public long apkSize;
        public boolean forceUpdate;
        public String siteUrl = "", discordUrl = "";
        public boolean supportOnline = true, chatEnabled = true, registerEnabled = false;
        public long startCoins = 500;
        public long dailyReward = 50;
        /** Chat: segundos entre mensagens (0 = livre), palavras bloqueadas (separadas por vírgula), imagens liberadas. */
        public int slowModeSec;
        public String bannedWords = "";
        public boolean chatImages = true;
        /** Pagamento manual por Pix (loja de saldo). */
        public String pixKey = "", pixName = "", pixCity = "", pixKeyType = "aleatoria", pixInstructions = "";
        public boolean coinShopEnabled = true;

        public JSONObject toJson() throws JSONException {
            return new JSONObject().put("maintenance", maintenance).put("maintenanceMsg", maintenanceMsg)
                    .put("latestVersionCode", latestVersionCode).put("latestVersionName", latestVersionName)
                    .put("apkUrl", apkUrl).put("apkSize", apkSize).put("changelog", changelog).put("forceUpdate", forceUpdate)
                    .put("siteUrl", siteUrl).put("discordUrl", discordUrl).put("supportOnline", supportOnline)
                    .put("chatEnabled", chatEnabled).put("registerEnabled", registerEnabled).put("startCoins", startCoins)
                    .put("dailyReward", dailyReward).put("slowModeSec", slowModeSec).put("bannedWords", bannedWords)
                    .put("chatImages", chatImages).put("pixKey", pixKey).put("pixName", pixName).put("pixCity", pixCity)
                    .put("pixKeyType", pixKeyType).put("pixInstructions", pixInstructions).put("coinShopEnabled", coinShopEnabled);
        }

        public static AppConfig fromJson(JSONObject o) {
            AppConfig c = new AppConfig();
            if (o == null) return c;
            c.maintenance = o.optBoolean("maintenance"); c.maintenanceMsg = o.optString("maintenanceMsg", c.maintenanceMsg);
            c.latestVersionCode = o.optInt("latestVersionCode", 1); c.latestVersionName = o.optString("latestVersionName", "1.0");
            c.apkUrl = o.optString("apkUrl"); c.apkSize = o.optLong("apkSize"); c.changelog = o.optString("changelog");
            c.forceUpdate = o.optBoolean("forceUpdate");
            c.siteUrl = o.optString("siteUrl"); c.discordUrl = o.optString("discordUrl");
            c.supportOnline = o.optBoolean("supportOnline", true); c.chatEnabled = o.optBoolean("chatEnabled", true);
            c.registerEnabled = o.optBoolean("registerEnabled"); c.startCoins = o.optLong("startCoins", 500);
            c.dailyReward = o.optLong("dailyReward", 50); c.slowModeSec = o.optInt("slowModeSec");
            c.bannedWords = o.optString("bannedWords"); c.chatImages = o.optBoolean("chatImages", true);
            c.pixKey = o.optString("pixKey"); c.pixName = o.optString("pixName"); c.pixCity = o.optString("pixCity");
            c.pixKeyType = o.optString("pixKeyType", "aleatoria"); c.pixInstructions = o.optString("pixInstructions");
            c.coinShopEnabled = o.optBoolean("coinShopEnabled", true);
            return c;
        }
    }
}
