package com.flowlabs.hub.admin.core;

import android.content.Context;

import com.flowlabs.hub.admin.core.Models.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Backend local (offline): salva tudo num JSON dentro do app.
 * Serve para desenvolver e testar antes de conectar no Supabase.
 * Atenção: cliente e admin têm bancos locais separados até a conexão com o Supabase.
 */
public class LocalBackend implements Backend {

    private final File file;
    private AppConfig config = new AppConfig();
    private final List<User> users = new ArrayList<User>();
    private final List<StoreItem> items = new ArrayList<StoreItem>();
    private final Map<String, Set<String>> purchases = new HashMap<String, Set<String>>();
    private final List<Txn> txns = new ArrayList<Txn>();
    private final List<Notice> notices = new ArrayList<Notice>();
    private final List<Ticket> tickets = new ArrayList<Ticket>();
    private final List<ChatMsg> chat = new ArrayList<ChatMsg>();
    private final List<Code> codes = new ArrayList<Code>();
    private final List<Report> reports = new ArrayList<Report>();
    private final List<CoinPack> packs = new ArrayList<CoinPack>();
    private final List<Order> orders = new ArrayList<Order>();
    private final Map<String, Long> lastChatAt = new HashMap<String, Long>();
    private final File uploads;

    public LocalBackend(Context c) {
        file = new File(c.getFilesDir(), "flowlabs_db.json");
        uploads = new File(c.getFilesDir(), "uploads");
        load();
        if (users.isEmpty()) { seed(); save(); }
        if (packs.isEmpty()) { seedPacks(); save(); }
    }

    // ------------------------------------------------------------------ persistência

    private synchronized void load() {
        if (!file.exists()) return;
        FileInputStream in = null;
        try {
            in = new FileInputStream(file);
            byte[] buf = new byte[(int) file.length()];
            int off = 0, r;
            while (off < buf.length && (r = in.read(buf, off, buf.length - off)) > 0) off += r;
            JSONObject o = new JSONObject(new String(buf, 0, off, "UTF-8"));
            config = AppConfig.fromJson(o.optJSONObject("config"));
            JSONArray a;
            if ((a = o.optJSONArray("users")) != null) for (int i = 0; i < a.length(); i++) users.add(User.fromJson(a.getJSONObject(i)));
            if ((a = o.optJSONArray("items")) != null) for (int i = 0; i < a.length(); i++) items.add(StoreItem.fromJson(a.getJSONObject(i)));
            if ((a = o.optJSONArray("txns")) != null) for (int i = 0; i < a.length(); i++) txns.add(Txn.fromJson(a.getJSONObject(i)));
            if ((a = o.optJSONArray("notices")) != null) for (int i = 0; i < a.length(); i++) notices.add(Notice.fromJson(a.getJSONObject(i)));
            if ((a = o.optJSONArray("tickets")) != null) for (int i = 0; i < a.length(); i++) tickets.add(Ticket.fromJson(a.getJSONObject(i)));
            if ((a = o.optJSONArray("chat")) != null) for (int i = 0; i < a.length(); i++) chat.add(ChatMsg.fromJson(a.getJSONObject(i)));
            if ((a = o.optJSONArray("codes")) != null) for (int i = 0; i < a.length(); i++) codes.add(Code.fromJson(a.getJSONObject(i)));
            if ((a = o.optJSONArray("reports")) != null) for (int i = 0; i < a.length(); i++) reports.add(Report.fromJson(a.getJSONObject(i)));
            if ((a = o.optJSONArray("packs")) != null) for (int i = 0; i < a.length(); i++) packs.add(CoinPack.fromJson(a.getJSONObject(i)));
            if ((a = o.optJSONArray("orders")) != null) for (int i = 0; i < a.length(); i++) orders.add(Order.fromJson(a.getJSONObject(i)));
            JSONObject p = o.optJSONObject("purchases");
            if (p != null) {
                Iterator<String> keys = p.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    JSONArray ids = p.getJSONArray(k);
                    Set<String> s = new HashSet<String>();
                    for (int i = 0; i < ids.length(); i++) s.add(ids.getString(i));
                    purchases.put(k, s);
                }
            }
        } catch (Exception e) {
            users.clear(); items.clear(); txns.clear(); notices.clear(); tickets.clear(); chat.clear(); purchases.clear(); codes.clear(); reports.clear(); packs.clear(); orders.clear();
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) {}
        }
    }

    private synchronized void save() {
        try {
            JSONObject o = new JSONObject();
            o.put("config", config.toJson());
            JSONArray a = new JSONArray(); for (User u : users) a.put(u.toJson()); o.put("users", a);
            a = new JSONArray(); for (StoreItem i : items) a.put(i.toJson()); o.put("items", a);
            a = new JSONArray(); for (Txn t : txns) a.put(t.toJson()); o.put("txns", a);
            a = new JSONArray(); for (Notice n : notices) a.put(n.toJson()); o.put("notices", a);
            a = new JSONArray(); for (Ticket t : tickets) a.put(t.toJson()); o.put("tickets", a);
            a = new JSONArray(); for (ChatMsg m : chat) a.put(m.toJson()); o.put("chat", a);
            a = new JSONArray(); for (Code c : codes) a.put(c.toJson()); o.put("codes", a);
            a = new JSONArray(); for (Report r : reports) a.put(r.toJson()); o.put("reports", a);
            a = new JSONArray(); for (CoinPack p : packs) a.put(p.toJson()); o.put("packs", a);
            a = new JSONArray(); for (Order r : orders) a.put(r.toJson()); o.put("orders", a);
            JSONObject p = new JSONObject();
            for (Map.Entry<String, Set<String>> e : purchases.entrySet()) p.put(e.getKey(), new JSONArray(e.getValue()));
            o.put("purchases", p);
            File tmp = new File(file.getPath() + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            try { out.write(o.toString().getBytes("UTF-8")); } finally { out.close(); }
            if (!tmp.renameTo(file)) throw new RuntimeException("rename");
        } catch (Exception e) {
            throw new RuntimeException("Falha ao salvar dados locais", e);
        }
    }

    // ------------------------------------------------------------------ utilitários

    static String newId(String prefix) { return prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12); }

    static String salt() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return hex(b);
    }

    static String hash(String salt, String pass) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest((salt + ":" + pass).getBytes("UTF-8")));
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private User findUser(String id) throws Exception {
        for (User u : users) if (u.id.equals(id)) return u;
        throw new Exception("Conta não encontrada");
    }

    private StoreItem findItem(String id) throws Exception {
        for (StoreItem i : items) if (i.id.equals(id)) return i;
        throw new Exception("Item não encontrado");
    }

    private Ticket findTicket(String id) throws Exception {
        for (Ticket t : tickets) if (t.id.equals(id)) return t;
        throw new Exception("Ticket não encontrado");
    }

    private static User copy(User u) { return User.fromJson(safeJson(u)); }

    /** VIP temporário venceu? volta para membro. */
    private boolean expireVip(User u) {
        if (Models.ROLE_VIP.equals(u.role) && u.vipUntil > 0 && u.vipUntil < System.currentTimeMillis()) {
            u.role = Models.ROLE_USER; u.vipUntil = 0;
            return true;
        }
        return false;
    }
    private static JSONObject safeJson(User u) { try { return u.toJson(); } catch (Exception e) { throw new RuntimeException(e); } }

    // ------------------------------------------------------------------ config

    @Override public synchronized AppConfig getConfig() throws Exception { return AppConfig.fromJson(config.toJson()); }

    @Override public synchronized void saveConfig(AppConfig c) throws Exception { config = AppConfig.fromJson(c.toJson()); save(); }

    // ------------------------------------------------------------------ arquivos

    /** Local: copia para a pasta do app e devolve file://. No Supabase vira upload para o Storage. */
    @Override public String uploadFile(String localPath, String fileName, String folder) throws Exception {
        File src = new File(localPath);
        if (!src.exists()) throw new Exception("Arquivo não encontrado");
        if (src.length() > 200L * 1024 * 1024) throw new Exception("Arquivo muito grande (máx. 200 MB)");
        File dir = new File(uploads, folder == null ? "geral" : folder);
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Sem espaço para salvar o arquivo");
        String safe = (fileName == null ? src.getName() : fileName).replaceAll("[^A-Za-z0-9._-]", "_");
        File dst = new File(dir, System.currentTimeMillis() + "_" + safe);
        FileInputStream in = new FileInputStream(src);
        FileOutputStream out = new FileOutputStream(dst);
        try {
            byte[] buf = new byte[64 * 1024];
            int r;
            while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        } finally { in.close(); out.close(); }
        return "file://" + dst.getAbsolutePath();
    }

    // ------------------------------------------------------------------ contas

    @Override public synchronized User login(String nickOrEmail, String password) throws Exception {
        String q = nickOrEmail.trim();
        if (q.isEmpty() || password.isEmpty()) throw new Exception("Preencha nick/e-mail e senha");
        for (User u : users) {
            if (u.nick.equalsIgnoreCase(q) || (u.email != null && u.email.equalsIgnoreCase(q))) {
                if (!hash(u.salt, password).equals(u.passHash)) throw new Exception("Senha incorreta");
                if (u.banned) throw new Exception("Esta conta está suspensa. Fale com o suporte.");
                if (expireVip(u)) save();
                return copy(u);
            }
        }
        throw new Exception("Conta não encontrada");
    }

    @Override public synchronized User register(String nick, String email, String password) throws Exception {
        if (!config.registerEnabled) throw new Exception("Criação de conta disponível em breve");
        nick = nick.trim(); email = email.trim();
        if (nick.length() < 3) throw new Exception("O nick precisa ter pelo menos 3 caracteres");
        if (password.length() < 6) throw new Exception("A senha precisa ter pelo menos 6 caracteres");
        for (User u : users) {
            if (u.nick.equalsIgnoreCase(nick)) throw new Exception("Nick já está em uso");
            if (!email.isEmpty() && email.equalsIgnoreCase(u.email)) throw new Exception("E-mail já cadastrado");
        }
        User u = new User();
        u.id = newId("u"); u.nick = nick; u.email = email; u.salt = salt(); u.passHash = hash(u.salt, password);
        u.balance = config.startCoins; u.createdAt = System.currentTimeMillis();
        users.add(u);
        addTxn(u.id, config.startCoins, "Bônus de boas-vindas");
        save();
        return copy(u);
    }

    @Override public synchronized User getUser(String id) throws Exception {
        User u = findUser(id);
        if (expireVip(u)) save();
        return copy(u);
    }

    @Override public synchronized List<User> listUsers() {
        List<User> out = new ArrayList<User>();
        boolean changed = false;
        for (User u : users) { changed |= expireVip(u); out.add(copy(u)); }
        if (changed) save();
        return out;
    }

    @Override public synchronized void updateUser(User nu) throws Exception {
        User u = findUser(nu.id);
        for (User o : users) if (o != u && o.nick.equalsIgnoreCase(nu.nick)) throw new Exception("Nick já está em uso");
        // Senha e saldo NÃO mudam por aqui (use setPassword / adjustBalance).
        // No Supabase, cargo e banimento só podem ser alterados pela equipe (RLS).
        u.nick = nu.nick; u.email = nu.email; u.role = nu.role; u.avatarPath = nu.avatarPath; u.bio = nu.bio;
        u.banned = nu.banned;
        // VIP: prazo só vale para cargo VIP (0 = permanente)
        u.vipUntil = Models.ROLE_VIP.equals(u.role) ? Math.max(0, nu.vipUntil) : 0;
        save();
    }

    @Override public synchronized void setPassword(String userId, String newPassword) throws Exception {
        if (newPassword.length() < 6) throw new Exception("A senha precisa ter pelo menos 6 caracteres");
        User u = findUser(userId);
        u.salt = salt(); u.passHash = hash(u.salt, newPassword);
        save();
    }

    @Override public synchronized boolean checkPassword(String userId, String password) throws Exception {
        User u = findUser(userId);
        return hash(u.salt, password).equals(u.passHash);
    }

    // ------------------------------------------------------------------ loja

    @Override public synchronized List<StoreItem> listItems(boolean includeInactive) throws Exception {
        List<StoreItem> out = new ArrayList<StoreItem>();
        for (StoreItem i : items) if (includeInactive || i.active) out.add(StoreItem.fromJson(i.toJson()));
        Collections.sort(out, new Comparator<StoreItem>() {
            @Override public int compare(StoreItem a, StoreItem b) { return Long.compare(b.updatedAt, a.updatedAt); }
        });
        return out;
    }

    @Override public synchronized StoreItem getItem(String id) throws Exception { return StoreItem.fromJson(findItem(id).toJson()); }

    @Override public synchronized void saveItem(StoreItem it) throws Exception {
        if (it.name == null || it.name.trim().isEmpty()) throw new Exception("Dê um nome ao item");
        if (it.price < 0) throw new Exception("Preço inválido");
        long now = System.currentTimeMillis();
        it.updatedAt = now;
        if (it.id == null || it.id.isEmpty()) {
            it.id = newId("it"); it.createdAt = now;
            items.add(StoreItem.fromJson(it.toJson()));
        } else {
            StoreItem cur = findItem(it.id);
            it.sales = cur.sales; it.createdAt = cur.createdAt;
            items.set(items.indexOf(cur), StoreItem.fromJson(it.toJson()));
        }
        save();
    }

    @Override public synchronized void deleteItem(String id) throws Exception { items.remove(findItem(id)); save(); }

    @Override public synchronized List<String> purchasedIds(String userId) {
        Set<String> s = purchases.get(userId);
        return s == null ? new ArrayList<String>() : new ArrayList<String>(s);
    }

    @Override public synchronized Quote quote(String userId, String itemId, String promoCode) throws Exception {
        StoreItem it = findItem(itemId);
        Quote q = new Quote();
        q.original = it.price;
        q.total = it.price;
        if (promoCode == null || promoCode.trim().isEmpty()) return q;
        Code c = findCode(promoCode);
        if (c == null || !Code.PROMO.equals(c.kind)) throw new Exception("Código promocional inválido");
        checkCodeLimits(c, findUser(userId), "");
        if ("packs".equals(c.appliesTo)) throw new Exception("Este código vale só na loja de saldo");
        if (!c.itemId.isEmpty() && !c.itemId.equals(itemId)) throw new Exception("Este código não vale para este item");
        long off = c.discountPct > 0 ? it.price * Math.min(100, c.discountPct) / 100 : c.discountFixed;
        q.discount = Math.max(0, Math.min(it.price, off));
        q.total = it.price - q.discount;
        q.code = c.code;
        q.label = c.discountPct > 0 ? c.discountPct + "% OFF" : "-" + c.discountFixed + " FC";
        return q;
    }

    @Override public synchronized void purchase(String userId, String itemId, String promoCode, String deviceId) throws Exception {
        User u = findUser(userId);
        StoreItem it = findItem(itemId);
        if (!it.active) throw new Exception("Este item não está disponível");
        if (it.soldOut()) throw new Exception("Esgotado");
        Set<String> owned = purchases.get(userId);
        if (owned == null) { owned = new HashSet<String>(); purchases.put(userId, owned); }
        if (owned.contains(itemId)) throw new Exception("Você já possui este item");
        Quote q = quote(userId, itemId, promoCode);
        if (u.balance < q.total) throw new Exception("Saldo insuficiente");
        u.balance -= q.total;
        owned.add(itemId);
        it.sales++;
        addTxn(userId, -q.total, "Compra: " + it.name + (q.code.isEmpty() ? "" : " (" + q.code + ")"));
        if (!q.code.isEmpty()) markUsed(findCode(q.code), u, deviceId);
        save();
    }

    @Override public synchronized void grantItem(String userId, String itemId, boolean give) throws Exception {
        findUser(userId);
        StoreItem it = findItem(itemId);
        Set<String> owned = purchases.get(userId);
        if (owned == null) { owned = new HashSet<String>(); purchases.put(userId, owned); }
        if (give) { if (owned.add(itemId)) addTxn(userId, 0, "Item liberado pela equipe: " + it.name); }
        else if (owned.remove(itemId)) addTxn(userId, 0, "Item removido pela equipe: " + it.name);
        save();
    }

    // ------------------------------------------------------------------ loja de saldo

    private CoinPack findPack(String id) throws Exception {
        for (CoinPack p : packs) if (p.id.equals(id)) return p;
        throw new Exception("Pack não encontrado");
    }

    private Order findOrder(String id) throws Exception {
        for (Order o : orders) if (o.id.equals(id)) return o;
        throw new Exception("Pedido não encontrado");
    }

    @Override public synchronized List<CoinPack> listPacks(boolean includeHidden) throws Exception {
        List<CoinPack> out = new ArrayList<CoinPack>();
        for (CoinPack p : packs) if (includeHidden || !CoinPack.HIDDEN.equals(p.status)) out.add(CoinPack.fromJson(p.toJson()));
        Collections.sort(out, new Comparator<CoinPack>() {
            @Override public int compare(CoinPack a, CoinPack b) {
                if (a.sortOrder != b.sortOrder) return a.sortOrder - b.sortOrder;
                return Long.compare(a.priceCents, b.priceCents);
            }
        });
        return out;
    }

    @Override public synchronized void savePack(CoinPack p) throws Exception {
        if (p.name == null || p.name.trim().isEmpty()) throw new Exception("Dê um nome ao pack");
        if (p.coins <= 0) throw new Exception("O pack precisa dar Flow Coins");
        if (p.priceCents <= 0) throw new Exception("Defina o preço em reais");
        if (p.oldPriceCents > 0 && p.oldPriceCents <= p.priceCents) throw new Exception("O preço \"de\" precisa ser maior que o preço atual");
        long now = System.currentTimeMillis();
        p.updatedAt = now;
        if (p.id == null || p.id.isEmpty()) {
            p.id = newId("pk"); p.createdAt = now;
            packs.add(CoinPack.fromJson(p.toJson()));
        } else {
            CoinPack cur = findPack(p.id);
            p.sold = cur.sold; p.createdAt = cur.createdAt;
            packs.set(packs.indexOf(cur), CoinPack.fromJson(p.toJson()));
        }
        save();
    }

    @Override public synchronized void deletePack(String id) throws Exception { packs.remove(findPack(id)); save(); }

    @Override public synchronized Quote quotePack(String userId, String packId, String promoCode) throws Exception {
        CoinPack p = findPack(packId);
        Quote q = new Quote();
        q.original = p.priceCents;
        q.total = p.priceCents;
        if (promoCode == null || promoCode.trim().isEmpty()) return q;
        Code c = findCode(promoCode);
        if (c == null || !Code.PROMO.equals(c.kind)) throw new Exception("Código promocional inválido");
        if ("itens".equals(c.appliesTo)) throw new Exception("Este código vale só para itens da loja");
        checkCodeLimits(c, findUser(userId), "");
        if (!c.itemId.isEmpty() && !c.itemId.equals(packId)) throw new Exception("Este código não vale para este pack");
        long off = c.discountPct > 0 ? p.priceCents * Math.min(100, c.discountPct) / 100 : c.discountFixed * 100;
        q.discount = Math.max(0, Math.min(p.priceCents - 1, off)); // Pix precisa de valor > 0
        q.total = p.priceCents - q.discount;
        q.code = c.code;
        q.label = c.discountPct > 0 ? c.discountPct + "% OFF" : "-" + Models.brl(c.discountFixed * 100);
        return q;
    }

    @Override public synchronized Order createOrder(User author, String packId, String promoCode) throws Exception {
        if (!config.coinShopEnabled) throw new Exception("A loja de saldo está fechada no momento");
        if (config.pixKey == null || config.pixKey.trim().isEmpty()) throw new Exception("Pagamento ainda não configurado pela equipe");
        User u = findUser(author.id);
        CoinPack p = findPack(packId);
        if (!p.buyable()) throw new Exception("Este pack está " + p.statusLabel().toLowerCase(java.util.Locale.ROOT));
        int mine = 0, open = 0;
        for (Order o : orders) if (o.userId.equals(u.id)) {
            if (o.packId.equals(packId) && (Order.APPROVED.equals(o.status) || o.open())) mine++;
            if (o.open()) open++;
        }
        if (p.perUser > 0 && mine >= p.perUser) throw new Exception("Limite de " + p.perUser + " por conta neste pack");
        if (open >= 3) throw new Exception("Você já tem pedidos aguardando. Finalize ou cancele antes de abrir outro.");
        Quote q = quotePack(u.id, packId, promoCode);
        long now = System.currentTimeMillis();
        Order o = new Order();
        o.id = newId("pd"); o.userId = u.id; o.userNick = u.nick; o.packId = p.id; o.packName = p.name;
        o.coins = p.totalCoins(); o.priceCents = q.original; o.discountCents = q.discount; o.totalCents = q.total;
        o.promoCode = q.code; o.createdAt = o.updatedAt = now;
        // atendimento estilo WhatsApp com o Pix
        Ticket t = new Ticket();
        t.id = newId("tk"); t.userId = u.id; t.userNick = u.nick; t.subject = "Pedido " + p.name; t.orderId = o.id;
        t.createdAt = t.updatedAt = now;
        TicketMsg m1 = new TicketMsg();
        m1.authorId = u.id; m1.authorNick = u.nick; m1.at = now;
        m1.text = "Quero comprar o pack " + p.name + " (" + o.coins + " FC) por " + Models.brl(o.totalCents)
                + (o.promoCode.isEmpty() ? "" : " com o código " + o.promoCode) + ".";
        t.messages.add(m1);
        TicketMsg m2 = new TicketMsg();
        m2.authorId = "system"; m2.authorNick = "FlowLabs"; m2.staff = true; m2.at = now + 1;
        m2.text = "Pedido #" + shortId(o.id) + " criado! Pague " + Models.brl(o.totalCents) + " via Pix usando o Pix Copia e Cola"
                + " ou a chave " + config.pixKey + (config.pixName.isEmpty() ? "" : " (" + config.pixName + ")")
                + ". Depois envie o comprovante aqui (foto) e a equipe libera seu código de resgate."
                + (config.pixInstructions.isEmpty() ? "" : "\n\n" + config.pixInstructions);
        t.messages.add(m2);
        t.status = Ticket.OPEN;
        tickets.add(t);
        o.ticketId = t.id;
        orders.add(o);
        save();
        return Order.fromJson(o.toJson());
    }

    static String shortId(String id) { return id.substring(Math.max(0, id.length() - 6)).toUpperCase(java.util.Locale.ROOT); }

    @Override public synchronized List<Order> orders(String userIdOrNull) throws Exception {
        List<Order> out = new ArrayList<Order>();
        for (Order o : orders) if (userIdOrNull == null || o.userId.equals(userIdOrNull)) out.add(Order.fromJson(o.toJson()));
        Collections.sort(out, new Comparator<Order>() {
            @Override public int compare(Order a, Order b) {
                if (a.open() != b.open()) return a.open() ? -1 : 1;
                return Long.compare(b.updatedAt, a.updatedAt);
            }
        });
        return out;
    }

    @Override public synchronized Order getOrder(String id) throws Exception { return Order.fromJson(findOrder(id).toJson()); }

    private void ticketMsg(String ticketId, User staff, String text) {
        for (Ticket t : tickets) if (t.id.equals(ticketId)) {
            TicketMsg m = new TicketMsg();
            m.authorId = staff.id; m.authorNick = staff.nick; m.staff = true; m.text = text; m.at = System.currentTimeMillis();
            t.messages.add(m);
            t.updatedAt = m.at;
            t.status = Ticket.ANSWERED;
        }
    }

    @Override public synchronized Order approveOrder(String orderId, User staff) throws Exception {
        Order o = findOrder(orderId);
        if (!o.open()) throw new Exception("Este pedido já foi " + o.statusLabel().toLowerCase(java.util.Locale.ROOT));
        // código de saldo de uso único, preso à conta do comprador
        Code c = new Code();
        String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom rnd = new SecureRandom();
        do {
            StringBuilder sb = new StringBuilder("PIX-");
            for (int i = 0; i < 8; i++) { if (i == 4) sb.append('-'); sb.append(abc.charAt(rnd.nextInt(abc.length()))); }
            c.code = sb.toString();
        } while (findCode(c.code) != null);
        c.kind = Code.SALDO; c.coins = o.coins; c.maxUses = 1; c.perAccount = 1; c.maxDevices = 0;
        c.note = "Pedido #" + shortId(o.id) + " de " + o.userNick; c.createdAt = System.currentTimeMillis();
        c.ownerId = o.userId;
        codes.add(Code.fromJson(c.toJson()));
        o.status = Order.APPROVED; o.redeemCode = c.code; o.updatedAt = System.currentTimeMillis();
        for (CoinPack p : packs) if (p.id.equals(o.packId)) p.sold++;
        if (!o.promoCode.isEmpty()) { Code pc = findCode(o.promoCode); if (pc != null) markUsed(pc, findUser(o.userId), ""); }
        ticketMsg(o.ticketId, staff, "Pagamento confirmado! ✅ Seu código de resgate: " + c.code
                + "\nToque em \"Resgatar\" no topo desta conversa ou use Início → Resgatar código.");
        save();
        return Order.fromJson(o.toJson());
    }

    @Override public synchronized void rejectOrder(String orderId, User staff, String reason) throws Exception {
        Order o = findOrder(orderId);
        if (!o.open()) throw new Exception("Este pedido já foi finalizado");
        o.status = Order.REJECTED; o.note = reason == null ? "" : reason.trim(); o.updatedAt = System.currentTimeMillis();
        ticketMsg(o.ticketId, staff, "Pedido recusado" + (o.note.isEmpty() ? "." : ": " + o.note) + " Se precisar, responda aqui.");
        save();
    }

    @Override public synchronized void cancelOrder(String orderId, String userId) throws Exception {
        Order o = findOrder(orderId);
        if (!o.userId.equals(userId)) throw new Exception("Pedido de outra conta");
        if (!o.open()) throw new Exception("Este pedido já foi finalizado");
        o.status = Order.CANCELED; o.updatedAt = System.currentTimeMillis();
        for (Ticket t : tickets) if (t.id.equals(o.ticketId)) t.status = Ticket.CLOSED;
        save();
    }

    private void seedPacks() {
        long now = System.currentTimeMillis();
        String[][] d = {
                {"Pack Inicial", "500", "0", "490", "0", "", "1"},
                {"Pack Popular", "1200", "200", "990", "1290", "MAIS VENDIDO", "2"},
                {"Pack Pro", "3000", "750", "2490", "0", "MELHOR CUSTO", "3"},
                {"Pack Lendário", "8000", "2500", "5990", "0", "", "4"},
        };
        for (String[] r : d) {
            CoinPack p = new CoinPack();
            p.id = newId("pk"); p.name = r[0]; p.coins = Long.parseLong(r[1]); p.bonusCoins = Long.parseLong(r[2]);
            p.priceCents = Long.parseLong(r[3]); p.oldPriceCents = Long.parseLong(r[4]); p.badge = r[5];
            p.sortOrder = Integer.parseInt(r[6]); p.featured = "2".equals(r[6]); p.createdAt = p.updatedAt = now;
            p.description = p.bonusCoins > 0 ? "Inclui +" + p.bonusCoins + " Flow Coins de bônus" : "Para começar na loja";
            packs.add(p);
        }
        Code promo = new Code();
        promo.code = "SALDO10"; promo.kind = Code.PROMO; promo.appliesTo = "packs"; promo.discountPct = 10;
        promo.maxUses = 0; promo.perAccount = 1; promo.note = "Exemplo: 10% em qualquer pack de saldo"; promo.createdAt = now;
        codes.add(promo);
    }

    // ------------------------------------------------------------------ carteira

    private void addTxn(String userId, long delta, String reason) {
        Txn t = new Txn();
        t.id = newId("tx"); t.userId = userId; t.delta = delta; t.reason = reason; t.at = System.currentTimeMillis();
        txns.add(t);
    }

    @Override public synchronized List<Txn> transactions(String userId) {
        List<Txn> out = new ArrayList<Txn>();
        for (int i = txns.size() - 1; i >= 0; i--) if (txns.get(i).userId.equals(userId)) out.add(txns.get(i));
        return out;
    }

    @Override public synchronized void adjustBalance(String userId, long delta, String reason) throws Exception {
        User u = findUser(userId);
        if (u.balance + delta < 0) throw new Exception("O saldo não pode ficar negativo");
        u.balance += delta;
        addTxn(userId, delta, reason);
        save();
    }

    // ------------------------------------------------------------------ avisos

    @Override public synchronized List<Notice> notices() {
        List<Notice> out = new ArrayList<Notice>(notices);
        Collections.sort(out, new Comparator<Notice>() {
            @Override public int compare(Notice a, Notice b) {
                return a.pinned != b.pinned ? (a.pinned ? -1 : 1) : Long.compare(b.createdAt, a.createdAt);
            }
        });
        return out;
    }

    @Override public synchronized void saveNotice(Notice n) throws Exception {
        if (n.title.trim().isEmpty()) throw new Exception("Dê um título ao aviso");
        if (n.id == null || n.id.isEmpty()) { n.id = newId("nt"); n.createdAt = System.currentTimeMillis(); notices.add(n); }
        else {
            for (int i = 0; i < notices.size(); i++) if (notices.get(i).id.equals(n.id)) { notices.set(i, n); break; }
        }
        save();
    }

    @Override public synchronized void deleteNotice(String id) {
        for (Iterator<Notice> it = notices.iterator(); it.hasNext(); ) if (it.next().id.equals(id)) it.remove();
        save();
    }

    // ------------------------------------------------------------------ suporte

    @Override public synchronized List<Ticket> tickets(String userIdOrNull) throws Exception {
        List<Ticket> out = new ArrayList<Ticket>();
        for (Ticket t : tickets) if (userIdOrNull == null || t.userId.equals(userIdOrNull)) out.add(Ticket.fromJson(t.toJson()));
        Collections.sort(out, new Comparator<Ticket>() {
            @Override public int compare(Ticket a, Ticket b) { return Long.compare(b.updatedAt, a.updatedAt); }
        });
        return out;
    }

    @Override public synchronized Ticket getTicket(String id) throws Exception { return Ticket.fromJson(findTicket(id).toJson()); }

    @Override public synchronized Ticket createTicket(User u, String subject, String message) throws Exception {
        if (subject.trim().isEmpty() || message.trim().isEmpty()) throw new Exception("Preencha assunto e mensagem");
        Ticket t = new Ticket();
        t.id = newId("tk"); t.userId = u.id; t.userNick = u.nick; t.subject = subject.trim();
        t.createdAt = t.updatedAt = System.currentTimeMillis();
        TicketMsg m = new TicketMsg();
        m.authorId = u.id; m.authorNick = u.nick; m.text = message.trim(); m.at = t.createdAt;
        t.messages.add(m);
        tickets.add(t);
        save();
        return Ticket.fromJson(t.toJson());
    }

    @Override public synchronized void replyTicket(String ticketId, User author, String text, String imageUrl, boolean staff) throws Exception {
        if (text.trim().isEmpty() && (imageUrl == null || imageUrl.isEmpty())) return;
        Ticket t = findTicket(ticketId);
        if (Ticket.CLOSED.equals(t.status) && !staff) throw new Exception("Este ticket está fechado");
        TicketMsg m = new TicketMsg();
        m.authorId = author.id; m.authorNick = author.nick; m.text = text.trim(); m.staff = staff; m.at = System.currentTimeMillis();
        m.imageUrl = imageUrl == null ? "" : imageUrl;
        t.messages.add(m);
        if (!staff && !m.imageUrl.isEmpty() && !t.orderId.isEmpty()) {
            for (Order o : orders) if (o.id.equals(t.orderId) && Order.WAITING.equals(o.status)) { o.status = Order.PROOF; o.updatedAt = m.at; }
        }
        t.updatedAt = m.at;
        t.status = staff ? Ticket.ANSWERED : Ticket.OPEN;
        save();
    }

    @Override public synchronized void setTicketStatus(String ticketId, String status) throws Exception {
        Ticket t = findTicket(ticketId);
        t.status = status; t.updatedAt = System.currentTimeMillis();
        save();
    }

    // ------------------------------------------------------------------ códigos e recompensa diária

    private Code findCode(String code) {
        for (Code c : codes) if (c.code.equalsIgnoreCase(code.trim())) return c;
        return null;
    }

    @Override public synchronized List<Code> listCodes() throws Exception {
        List<Code> out = new ArrayList<Code>();
        for (Code c : codes) out.add(Code.fromJson(c.toJson()));
        Collections.sort(out, new Comparator<Code>() {
            @Override public int compare(Code a, Code b) { return Long.compare(b.createdAt, a.createdAt); }
        });
        return out;
    }

    @Override public synchronized void saveCode(Code c) throws Exception {
        c.code = c.code.trim().toUpperCase(java.util.Locale.ROOT).replace(' ', '-');
        if (c.code.length() < 4) throw new Exception("O código precisa ter pelo menos 4 caracteres");
        if (c.coins < 0 || c.vipDays < 0 || c.discountPct < 0 || c.discountFixed < 0) throw new Exception("Valores inválidos");
        if (Code.SALDO.equals(c.kind) && c.coins == 0 && c.vipDays == 0) throw new Exception("O código precisa dar moedas ou dias de VIP");
        if (Code.ITEM.equals(c.kind)) { if (c.itemId.isEmpty()) throw new Exception("Escolha o item que o código libera"); findItem(c.itemId); }
        if (Code.PROMO.equals(c.kind) && c.discountPct == 0 && c.discountFixed == 0) throw new Exception("Defina o desconto (% ou FC)");
        if (c.discountPct > 100) throw new Exception("Desconto máximo de 100%");
        Code cur = findCode(c.code);
        if (cur == null) {
            c.createdAt = System.currentTimeMillis();
            codes.add(Code.fromJson(c.toJson()));
        } else {
            c.uses = cur.uses; c.redemptions = cur.redemptions; c.createdAt = cur.createdAt;
            codes.set(codes.indexOf(cur), Code.fromJson(c.toJson()));
        }
        save();
    }

    @Override public synchronized void deleteCode(String code) throws Exception {
        Code c = findCode(code);
        if (c == null) throw new Exception("Código não encontrado");
        codes.remove(c);
        save();
    }

    @Override public synchronized List<Code> generateCodes(Code template, int count, String prefix) throws Exception {
        if (count < 1 || count > 500) throw new Exception("Gere de 1 a 500 códigos por vez");
        String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom rnd = new SecureRandom();
        String pre = prefix == null || prefix.trim().isEmpty() ? "FL" : prefix.trim().toUpperCase(java.util.Locale.ROOT);
        List<Code> out = new ArrayList<Code>();
        for (int n = 0; n < count; n++) {
            String code;
            do {
                StringBuilder sb = new StringBuilder(pre).append('-');
                for (int i = 0; i < 8; i++) { if (i == 4) sb.append('-'); sb.append(abc.charAt(rnd.nextInt(abc.length()))); }
                code = sb.toString();
            } while (findCode(code) != null);
            Code c = Code.fromJson(template.toJson());
            c.code = code;
            c.uses = 0;
            c.redemptions = new ArrayList<Redemption>();
            saveCodeNoSave(c);
            out.add(c);
        }
        save();
        return out;
    }

    private void saveCodeNoSave(Code c) throws Exception {
        c.createdAt = System.currentTimeMillis();
        codes.add(Code.fromJson(c.toJson()));
    }

    /** Confere validade, limites totais, por conta, por aparelho e idade da conta. */
    private void checkCodeLimits(Code c, User u, String deviceId) throws Exception {
        if (!c.active) throw new Exception("Código desativado");
        if (c.expired()) throw new Exception("Este código expirou");
        if (c.perAccount > 0 && c.usesBy(u.id) >= c.perAccount)
            throw new Exception(c.perAccount == 1 ? "Você já usou este código" : "Você já usou este código " + c.perAccount + " vezes");
        if (c.exhausted()) throw new Exception("Este código já atingiu o limite de usos");
        if (c.maxDevices > 0 && deviceId != null && !deviceId.isEmpty() && !c.deviceKnown(deviceId) && c.devices() >= c.maxDevices)
            throw new Exception("Limite de aparelhos deste código atingido");
        long ageDays = (System.currentTimeMillis() - u.createdAt) / 86400000L;
        if (c.minAccountAgeDays > 0 && ageDays < c.minAccountAgeDays)
            throw new Exception("Sua conta precisa ter pelo menos " + c.minAccountAgeDays + " dias");
        if (c.newAccountsOnly && ageDays > 7) throw new Exception("Código só para contas novas (até 7 dias)");
    }

    private void markUsed(Code c, User u, String deviceId) {
        Redemption r = new Redemption();
        r.userId = u.id; r.nick = u.nick; r.deviceId = deviceId == null ? "" : deviceId; r.at = System.currentTimeMillis();
        c.redemptions.add(r);
        c.uses++;
    }

    @Override public synchronized String redeemCode(String userId, String deviceId, String code) throws Exception {
        if (code == null || code.trim().isEmpty()) throw new Exception("Digite um código");
        User u = findUser(userId);
        Code c = findCode(code);
        if (c == null) throw new Exception("Código inválido");
        if (Code.PROMO.equals(c.kind)) throw new Exception("Este é um código promocional: use na hora de comprar");
        if (c.ownerId != null && !c.ownerId.isEmpty() && !c.ownerId.equals(userId)) throw new Exception("Este código pertence a outra conta");
        checkCodeLimits(c, u, deviceId);
        String msg;
        if (Code.ITEM.equals(c.kind)) {
            StoreItem it = findItem(c.itemId);
            Set<String> owned = purchases.get(userId);
            if (owned == null) { owned = new HashSet<String>(); purchases.put(userId, owned); }
            if (owned.contains(it.id)) throw new Exception("Você já tem \"" + it.name + "\"");
            owned.add(it.id);
            addTxn(userId, 0, "Código " + c.code + ": " + it.name);
            msg = "\"" + it.name + "\" foi liberado na sua Biblioteca!";
        } else {
            StringBuilder sb = new StringBuilder("Você ganhou");
            if (c.coins > 0) {
                u.balance += c.coins;
                addTxn(userId, c.coins, "Código " + c.code);
                sb.append(" ").append(c.coins).append(" Flow Coins");
            }
            if (c.vipDays > 0) {
                long base = Math.max(System.currentTimeMillis(), u.vipUntil);
                if (Models.ROLE_USER.equals(u.role)) u.role = Models.ROLE_VIP;
                if (Models.ROLE_VIP.equals(u.role)) {
                    u.vipUntil = base + c.vipDays * 86400000L;
                    sb.append(c.coins > 0 ? " e " : " ").append(c.vipDays).append(c.vipDays == 1 ? " dia" : " dias").append(" de VIP");
                } else if (c.coins == 0) {
                    sb.append(" o código, mas sua conta já tem cargo acima de VIP");
                }
            }
            msg = sb.append("!").toString();
        }
        markUsed(c, u, deviceId);
        save();
        return msg;
    }

    @Override public synchronized long claimDaily(String userId) throws Exception {
        User u = findUser(userId);
        long now = System.currentTimeMillis();
        long next = u.lastDaily + DAILY_INTERVAL;
        if (now < next) {
            long h = (next - now) / 3600000L, m = ((next - now) / 60000L) % 60;
            throw new Exception("Próxima recompensa em " + h + "h " + m + "min");
        }
        long amount = Math.max(0, config.dailyReward);
        if (amount == 0) throw new Exception("Recompensa diária desativada");
        u.lastDaily = now;
        u.balance += amount;
        addTxn(userId, amount, "Recompensa diária");
        save();
        return amount;
    }

    /** Intervalo entre recompensas diárias (20 h, para não exigir o mesmo horário todo dia). */
    public static final long DAILY_INTERVAL = 20L * 3600000L;

    // ------------------------------------------------------------------ chat

    @Override public synchronized List<ChatMsg> chat(int limit) {
        int from = Math.max(0, chat.size() - limit);
        return new ArrayList<ChatMsg>(chat.subList(from, chat.size()));
    }

    @Override public synchronized void sendChat(User author, String text, String imageUrl) throws Exception {
        User u = findUser(author.id);
        boolean staff = u.isStaff();
        if (!config.chatEnabled && !staff) throw new Exception("O chat global está desativado no momento");
        if (u.chatBanned && !staff) throw new Exception("Você foi banido do chat");
        if (u.muted() && !staff) {
            long min = (u.chatMutedUntil - System.currentTimeMillis()) / 60000L + 1;
            throw new Exception("Você está silenciado por mais " + min + " min");
        }
        boolean hasImg = imageUrl != null && !imageUrl.isEmpty();
        if (hasImg && !config.chatImages && !staff) throw new Exception("Envio de imagens desativado no chat");
        text = text == null ? "" : text.trim();
        if (text.isEmpty() && !hasImg) return;
        if (text.length() > 500) throw new Exception("Mensagem muito longa (máx. 500)");
        long now = System.currentTimeMillis();
        Long last = lastChatAt.get(u.id);
        if (!staff && config.slowModeSec > 0 && last != null && now - last < config.slowModeSec * 1000L) {
            long wait = (config.slowModeSec * 1000L - (now - last)) / 1000L + 1;
            throw new Exception("Modo lento: aguarde " + wait + " s");
        }
        lastChatAt.put(u.id, now);
        ChatMsg m = new ChatMsg();
        m.id = newId("ch"); m.userId = u.id; m.nick = u.nick; m.role = u.role; m.text = filter(text); m.at = now;
        m.imageUrl = hasImg ? imageUrl : "";
        chat.add(m);
        while (chat.size() > 500) chat.remove(0);
        save();
    }

    /** Troca palavras bloqueadas por ***. */
    private String filter(String text) {
        if (config.bannedWords == null || config.bannedWords.trim().isEmpty()) return text;
        String out = text;
        for (String w : config.bannedWords.split(",")) {
            String word = w.trim();
            if (word.isEmpty()) continue;
            out = out.replaceAll("(?i)" + java.util.regex.Pattern.quote(word), repeat('*', word.length()));
        }
        return out;
    }

    private static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) sb.append(c);
        return sb.toString();
    }

    @Override public synchronized void deleteChat(String id) {
        for (Iterator<ChatMsg> it = chat.iterator(); it.hasNext(); ) if (it.next().id.equals(id)) it.remove();
        save();
    }

    @Override public synchronized void pinChat(String id, boolean pinned) {
        for (ChatMsg m : chat) m.pinned = pinned && m.id.equals(id);
        save();
    }

    @Override public synchronized void clearChat() {
        chat.clear();
        save();
    }

    @Override public synchronized void reportChat(User reporter, String msgId, String reason) throws Exception {
        ChatMsg target = null;
        for (ChatMsg m : chat) if (m.id.equals(msgId)) target = m;
        if (target == null) throw new Exception("Mensagem não encontrada");
        for (Report r : reports) if (!r.resolved && r.msgId.equals(msgId) && r.reporterId.equals(reporter.id))
            throw new Exception("Você já denunciou esta mensagem");
        Report r = new Report();
        r.id = newId("rp"); r.msgId = msgId; r.msgText = target.text.isEmpty() ? "[imagem]" : target.text;
        r.msgUserId = target.userId; r.msgNick = target.nick; r.reporterId = reporter.id; r.reporterNick = reporter.nick;
        r.reason = reason == null || reason.trim().isEmpty() ? "Sem motivo" : reason.trim(); r.at = System.currentTimeMillis();
        reports.add(r);
        save();
    }

    @Override public synchronized List<Report> reports() throws Exception {
        List<Report> out = new ArrayList<Report>();
        for (int i = reports.size() - 1; i >= 0; i--) out.add(Report.fromJson(reports.get(i).toJson()));
        return out;
    }

    @Override public synchronized void resolveReport(String reportId, boolean deleteMessage) throws Exception {
        for (Report r : reports) if (r.id.equals(reportId)) {
            r.resolved = true;
            if (deleteMessage) {
                for (Iterator<ChatMsg> it = chat.iterator(); it.hasNext(); ) if (it.next().id.equals(r.msgId)) it.remove();
                for (Report o : reports) if (o.msgId.equals(r.msgId)) o.resolved = true;
            }
        }
        save();
    }

    @Override public synchronized void muteUser(String userId, int minutes) throws Exception {
        User u = findUser(userId);
        u.chatMutedUntil = minutes <= 0 ? 0 : System.currentTimeMillis() + minutes * 60000L;
        save();
    }

    @Override public synchronized void setChatBan(String userId, boolean banned) throws Exception {
        findUser(userId).chatBanned = banned;
        save();
    }

    @Override public synchronized void warnUser(String userId) throws Exception {
        findUser(userId).warnings++;
        save();
    }

    // ------------------------------------------------------------------ dados iniciais

    private void seed() {
        long now = System.currentTimeMillis();

        // Conta de desenvolvimento pedida para os testes. Remova/troque antes de publicar.
        User neves = new User();
        neves.id = "u_neves"; neves.nick = "Neves"; neves.email = "neves@flowlabs.app";
        neves.role = ROLE_ADMIN_SEED;
        // Só o hash fica no código (a senha em texto não é versionada).
        neves.salt = "57efb4e3cd74f183e9f972fb270aa124";
        neves.passHash = "3bd2ef83bd4548c33018b4ee24d85cbff8635d713dca13963327658aafffa8c2";
        neves.balance = config.startCoins; neves.createdAt = now; neves.bio = "Fundador da Flowlabs";
        users.add(neves);
        addTxn(neves.id, config.startCoins, "Bônus de boas-vindas");

        items.add(item("it_admin_kit", "script", "Admin Kit Pro", "Roblox Studio", 150, true,
                "Comandos de admin para o dono do jogo: :kick, :tp, :speed.",
                "Instalador para colar na Command Bar do Roblox Studio (View → Command Bar).\n\n"
                        + "Cria o script FlowlabsAdmin em ServerScriptService. Só o criador do jogo "
                        + "(game.CreatorId) consegue usar os comandos no chat.",
                ADMIN_KIT, now));
        items.add(item("it_economy", "script", "Economia & Loja", "Roblox Studio", 200, true,
                "Moedas, loja e DataStore prontos para o seu jogo.",
                "Sistema de economia com leaderstats, salvamento em DataStore e loja simples. "
                        + "Cole na Command Bar para instalar.",
                ECONOMY_KIT, now - 1000));
        items.add(item("it_base_kit", "projeto", "Base Defense Kit", "Roblox Studio", 350, false,
                "Template de jogo de bases: geração de renda, trancas e defesa.",
                "Projeto base (.rbxl) com sistema de bases por jogador, itens que geram renda e trancas temporárias.",
                "", now - 2000));
        items.add(item("it_ui_pack", "arquivo", "Glass UI Pack", "Design", 80, false,
                "Pacote de interfaces no estilo vidro para seus jogos.", "Botões, painéis e ícones em PNG/SVG.", "", now - 3000));
        items.add(item("it_obby", "jogo", "Obby Starter", "Roblox Studio", 250, false,
                "Jogo de obby completo para personalizar e publicar.", "Checkpoints, estágios, skip stage e loja de efeitos.", "", now - 4000));
        items.add(item("it_site", "site", "Landing Page Flow", "Web", 120, false,
                "Site de divulgação para o seu jogo ou servidor.", "HTML/CSS responsivo com seção de Discord e atualizações.", "", now - 5000));
        items.add(item("it_tools_apk", "apk", "Flowlabs Tools", "Android", 0, false,
                "App de utilidades da Flowlabs (gratuito).", "Link de download configurado pelo admin.", "", now - 6000));

        items.get(0).badge = "MAIS VENDIDO";
        items.get(1).oldPrice = 260; items.get(1).badge = "PROMO";
        items.get(2).badge = "NOVO";

        Notice n = new Notice();
        n.id = "nt_welcome"; n.title = "Bem-vindo à Flowlabs Hub!"; n.kind = "info"; n.pinned = true; n.createdAt = now;
        n.body = "Você ganhou " + config.startCoins + " Flow Coins para começar. Explore a loja!";
        notices.add(n);
        Notice p = new Notice();
        p.id = "nt_store"; p.title = "Loja aberta"; p.kind = "promo"; p.createdAt = now - 1000;
        p.body = "Scripts para Roblox Studio, projetos, sites e muito mais.";
        notices.add(p);

        Code welcome = new Code();
        welcome.code = "FLOWLABS"; welcome.coins = 100; welcome.maxUses = 0; welcome.note = "Código de lançamento";
        welcome.createdAt = now;
        codes.add(welcome);
        Code itemCode = new Code();
        itemCode.code = "UIPACK-GRATIS"; itemCode.kind = Code.ITEM; itemCode.itemId = "it_ui_pack"; itemCode.maxUses = 100;
        itemCode.perAccount = 1; itemCode.maxDevices = 100; itemCode.note = "Exemplo: libera o Glass UI Pack"; itemCode.createdAt = now;
        codes.add(itemCode);
        Code promo = new Code();
        promo.code = "PROMO20"; promo.kind = Code.PROMO; promo.discountPct = 20; promo.maxUses = 0; promo.perAccount = 1;
        promo.note = "Exemplo: 20% em qualquer item"; promo.createdAt = now;
        codes.add(promo);

        ChatMsg m = new ChatMsg();
        m.id = "ch_welcome"; m.userId = "system"; m.nick = "Flowlabs"; m.role = Models.ROLE_ADMIN; m.at = now;
        m.text = "Bem-vindos ao chat global! Respeito acima de tudo.";
        chat.add(m);
    }

    private static final String ROLE_ADMIN_SEED = Models.ROLE_ADMIN;

    private static StoreItem item(String id, String type, String name, String game, long price, boolean featured,
                                  String shortDesc, String desc, String content, long at) {
        StoreItem i = new StoreItem();
        i.id = id; i.type = type; i.name = name; i.game = game; i.price = price; i.featured = featured;
        i.shortDesc = shortDesc; i.description = desc; i.content = content; i.createdAt = i.updatedAt = at;
        return i;
    }

    private static final String ADMIN_KIT =
            "-- Flowlabs Admin Kit (instalador)\n"
            + "-- Cole na Command Bar do Roblox Studio e aperte Enter.\n"
            + "local SSS = game:GetService(\"ServerScriptService\")\n"
            + "local old = SSS:FindFirstChild(\"FlowlabsAdmin\")\n"
            + "if old then old:Destroy() end\n"
            + "local s = Instance.new(\"Script\")\n"
            + "s.Name = \"FlowlabsAdmin\"\n"
            + "s.Source = [[\n"
            + "local Players = game:GetService(\"Players\")\n"
            + "local ADMINS = { [game.CreatorId] = true }\n"
            + "\n"
            + "local function find(name)\n"
            + "\tname = name:lower()\n"
            + "\tfor _, p in ipairs(Players:GetPlayers()) do\n"
            + "\t\tif p.Name:lower():sub(1, #name) == name then return p end\n"
            + "\tend\n"
            + "end\n"
            + "\n"
            + "Players.PlayerAdded:Connect(function(plr)\n"
            + "\tplr.Chatted:Connect(function(msg)\n"
            + "\t\tif not ADMINS[plr.UserId] then return end\n"
            + "\t\tlocal args = msg:split(\" \")\n"
            + "\t\tlocal cmd = (args[1] or \"\"):lower()\n"
            + "\t\tlocal target = args[2] and find(args[2])\n"
            + "\t\tif cmd == \":kick\" and target then\n"
            + "\t\t\ttarget:Kick(\"Removido pelo admin\")\n"
            + "\t\telseif cmd == \":tp\" and target and plr.Character and target.Character then\n"
            + "\t\t\tplr.Character:PivotTo(target.Character:GetPivot())\n"
            + "\t\telseif cmd == \":speed\" and target and target.Character then\n"
            + "\t\t\tlocal h = target.Character:FindFirstChildOfClass(\"Humanoid\")\n"
            + "\t\t\tif h then h.WalkSpeed = tonumber(args[3]) or 16 end\n"
            + "\t\tend\n"
            + "\tend)\n"
            + "end)\n"
            + "]]\n"
            + "s.Parent = SSS\n"
            + "print(\"Flowlabs Admin Kit instalado!\")\n";

    private static final String ECONOMY_KIT =
            "-- Flowlabs Economia (instalador)\n"
            + "-- Cole na Command Bar do Roblox Studio e aperte Enter.\n"
            + "local SSS = game:GetService(\"ServerScriptService\")\n"
            + "local old = SSS:FindFirstChild(\"FlowlabsEconomy\")\n"
            + "if old then old:Destroy() end\n"
            + "local s = Instance.new(\"Script\")\n"
            + "s.Name = \"FlowlabsEconomy\"\n"
            + "s.Source = [[\n"
            + "local Players = game:GetService(\"Players\")\n"
            + "local DSS = game:GetService(\"DataStoreService\")\n"
            + "local store = DSS:GetDataStore(\"FlowlabsCoins_v1\")\n"
            + "\n"
            + "Players.PlayerAdded:Connect(function(plr)\n"
            + "\tlocal ls = Instance.new(\"Folder\")\n"
            + "\tls.Name = \"leaderstats\"\n"
            + "\tls.Parent = plr\n"
            + "\tlocal coins = Instance.new(\"IntValue\")\n"
            + "\tcoins.Name = \"Coins\"\n"
            + "\tcoins.Parent = ls\n"
            + "\tlocal ok, v = pcall(function() return store:GetAsync(plr.UserId) end)\n"
            + "\tcoins.Value = (ok and v) or 0\n"
            + "end)\n"
            + "\n"
            + "Players.PlayerRemoving:Connect(function(plr)\n"
            + "\tlocal ls = plr:FindFirstChild(\"leaderstats\")\n"
            + "\tif ls and ls:FindFirstChild(\"Coins\") then\n"
            + "\t\tpcall(function() store:SetAsync(plr.UserId, ls.Coins.Value) end)\n"
            + "\tend\n"
            + "end)\n"
            + "]]\n"
            + "s.Parent = SSS\n"
            + "print(\"Flowlabs Economia instalada! Ative Studio Access to API Services para testar DataStore.\")\n";
}
