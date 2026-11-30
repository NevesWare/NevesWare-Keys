package com.flowlabs.me;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Iterator;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Contas locais (ficam só neste celular).
 * Senhas nunca são salvas em texto: usamos PBKDF2 com "sal" aleatório.
 * Login com Google entra numa próxima versão.
 */
public class Accounts {

    public static final int MAX_FAILS = 5;
    public static final long LOCK_MS = 30000;

    private static Accounts instance;
    private final SharedPreferences sp;
    private final Context ctx;

    private Accounts(Context c) {
        ctx = c.getApplicationContext();
        sp = ctx.getSharedPreferences("flow_accounts", Context.MODE_PRIVATE);
        seed();
    }

    public static synchronized Accounts get(Context c) {
        if (instance == null) instance = new Accounts(c);
        return instance;
    }

    /** Conta padrão do criador. */
    private void seed() {
        if (sp.getBoolean("seeded", false)) return;
        register("Neves", "", "Gabrielnv");
        sp.edit().putBoolean("seeded", true).apply();
    }

    private JSONObject all() {
        try {
            return new JSONObject(sp.getString("users", "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private void saveAll(JSONObject o) {
        sp.edit().putString("users", o.toString()).apply();
    }

    private static String key(String nick) {
        return nick == null ? "" : nick.trim().toLowerCase();
    }

    public boolean exists(String nick) {
        return all().has(key(nick));
    }

    /** @return null se deu certo, ou a mensagem de erro. */
    public String register(String nick, String email, String password) {
        String n = nick == null ? "" : nick.trim();
        if (n.length() < 3) return "O nick precisa ter pelo menos 3 letras.";
        if (!n.matches("[A-Za-z0-9_.]+")) return "Use só letras, números, ponto e _ no nick.";
        if (password == null || password.length() < 6) return "A senha precisa ter pelo menos 6 caracteres.";
        if (email != null && email.trim().length() > 0 && !email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return "Esse e-mail não parece válido.";
        }
        JSONObject users = all();
        if (users.has(key(n))) return "Esse nick já está em uso.";
        try {
            JSONObject u = new JSONObject();
            String salt = newSalt();
            u.put("nick", n);
            u.put("email", email == null ? "" : email.trim());
            u.put("salt", salt);
            u.put("hash", hash(password, salt));
            u.put("created", System.currentTimeMillis());
            users.put(key(n), u);
            saveAll(users);
        } catch (JSONException e) {
            return "Erro ao salvar a conta.";
        }
        return null;
    }

    /** @return null se entrou, ou a mensagem de erro. */
    public String login(String nick, String password, boolean keep) {
        long now = System.currentTimeMillis();
        long until = sp.getLong("lock_until", 0);
        if (now < until) {
            return "Muitas tentativas. Espere " + ((until - now) / 1000 + 1) + " segundos.";
        }
        JSONObject u = all().optJSONObject(key(nick));
        if (u == null || !hash(password, u.optString("salt")).equals(u.optString("hash"))) {
            int fails = sp.getInt("fails", 0) + 1;
            SharedPreferences.Editor e = sp.edit().putInt("fails", fails);
            if (fails >= MAX_FAILS) {
                e.putLong("lock_until", now + LOCK_MS).putInt("fails", 0);
            }
            e.apply();
            int left = MAX_FAILS - fails;
            if (fails >= MAX_FAILS) return "Muitas tentativas. Aguarde 30 segundos.";
            return "Usuário ou senha incorretos. " + left + (left == 1 ? " tentativa restante." : " tentativas restantes.");
        }
        sp.edit().putInt("fails", 0).putString("session", u.optString("nick"))
                .putBoolean("keep", keep).putLong("login_at", now).apply();
        return null;
    }

    public void logout() {
        sp.edit().remove("session").apply();
    }

    public boolean keepLogged() {
        return sp.getBoolean("keep", true);
    }

    /** Usuário logado, ou null. */
    public String current() {
        return sp.getString("session", null);
    }

    public JSONObject user() {
        String c = current();
        return c == null ? null : all().optJSONObject(key(c));
    }

    public String email() {
        JSONObject u = user();
        return u == null ? "" : u.optString("email");
    }

    public long createdAt() {
        JSONObject u = user();
        return u == null ? System.currentTimeMillis() : u.optLong("created", System.currentTimeMillis());
    }

    public String updateProfile(String newNick, String email) {
        String old = current();
        if (old == null) return "Ninguém logado.";
        String n = newNick == null ? "" : newNick.trim();
        if (n.length() < 3 || !n.matches("[A-Za-z0-9_.]+")) return "Nick inválido (mínimo 3, letras, números, . e _).";
        if (email != null && email.trim().length() > 0 && !email.trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return "Esse e-mail não parece válido.";
        }
        JSONObject users = all();
        if (!key(n).equals(key(old)) && users.has(key(n))) return "Esse nick já está em uso.";
        try {
            JSONObject u = users.getJSONObject(key(old));
            users.remove(key(old));
            u.put("nick", n);
            u.put("email", email == null ? "" : email.trim());
            users.put(key(n), u);
            saveAll(users);
            File oldPhoto = photoFile(old);
            if (oldPhoto.exists() && !key(n).equals(key(old))) oldPhoto.renameTo(photoFile(n));
            sp.edit().putString("session", n).apply();
        } catch (JSONException e) {
            return "Erro ao salvar.";
        }
        return null;
    }

    public String changePassword(String oldPass, String newPass) {
        JSONObject users = all();
        JSONObject u = users.optJSONObject(key(current()));
        if (u == null) return "Ninguém logado.";
        if (!hash(oldPass, u.optString("salt")).equals(u.optString("hash"))) return "A senha atual está errada.";
        if (newPass == null || newPass.length() < 6) return "A nova senha precisa ter pelo menos 6 caracteres.";
        try {
            String salt = newSalt();
            u.put("salt", salt);
            u.put("hash", hash(newPass, salt));
            users.put(key(current()), u);
            saveAll(users);
        } catch (JSONException e) {
            return "Erro ao salvar.";
        }
        return null;
    }

    public String deleteAccount(String password) {
        JSONObject users = all();
        String c = current();
        JSONObject u = users.optJSONObject(key(c));
        if (u == null) return "Ninguém logado.";
        if (!hash(password, u.optString("salt")).equals(u.optString("hash"))) return "Senha incorreta.";
        users.remove(key(c));
        saveAll(users);
        photoFile(c).delete();
        logout();
        return null;
    }

    public int count() {
        int n = 0;
        Iterator<String> it = all().keys();
        while (it.hasNext()) { it.next(); n++; }
        return n;
    }

    public File photoFile(String nick) {
        return new File(ctx.getFilesDir(), "avatar_" + key(nick) + ".png");
    }

    public File photo() {
        String c = current();
        return c == null ? null : photoFile(c);
    }

    // ---------- PIN do app ----------
    public void setPin(String pin) {
        String salt = newSalt();
        sp.edit().putString("pin_salt", salt).putString("pin_hash", hash(pin, salt)).apply();
    }

    public boolean hasPin() {
        return sp.getString("pin_hash", null) != null;
    }

    public boolean checkPin(String pin) {
        String h = sp.getString("pin_hash", null);
        return h != null && h.equals(hash(pin, sp.getString("pin_salt", "")));
    }

    public void clearPin() {
        sp.edit().remove("pin_hash").remove("pin_salt").apply();
    }

    // ---------- cripto ----------
    private static String newSalt() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return Base64.encodeToString(b, Base64.NO_WRAP);
    }

    static String hash(String password, String salt) {
        if (password == null) password = "";
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), Base64.decode(salt, Base64.NO_WRAP), 12000, 256);
            byte[] out = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (Exception e) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                md.update(salt.getBytes("UTF-8"));
                return Base64.encodeToString(md.digest(password.getBytes("UTF-8")), Base64.NO_WRAP);
            } catch (Exception e2) {
                return "";
            }
        }
    }
}
