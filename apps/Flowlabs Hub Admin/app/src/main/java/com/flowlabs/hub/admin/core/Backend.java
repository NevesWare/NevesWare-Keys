package com.flowlabs.hub.admin.core;

import com.flowlabs.hub.admin.core.Models.*;

import java.util.List;

/**
 * Contrato do backend. Hoje a implementação é {@link LocalBackend} (dados salvos no aparelho).
 * Para conectar no Supabase, crie um SupabaseBackend que implemente esta interface
 * (veja supabase/schema.sql e supabase/README.md) e troque em {@link Hub#init}.
 *
 * Todos os métodos podem ser lentos (rede): chame sempre via {@link Async}.
 */
public interface Backend {

    // ---- Config global ----
    AppConfig getConfig() throws Exception;
    void saveConfig(AppConfig c) throws Exception;

    // ---- Contas ----
    User login(String nickOrEmail, String password) throws Exception;
    User register(String nick, String email, String password) throws Exception;
    User getUser(String id) throws Exception;
    List<User> listUsers() throws Exception;
    void updateUser(User u) throws Exception;
    void setPassword(String userId, String newPassword) throws Exception;
    boolean checkPassword(String userId, String password) throws Exception;

    // ---- Loja ----
    List<StoreItem> listItems(boolean includeInactive) throws Exception;
    StoreItem getItem(String id) throws Exception;
    void saveItem(StoreItem item) throws Exception;
    void deleteItem(String id) throws Exception;
    List<String> purchasedIds(String userId) throws Exception;
    void purchase(String userId, String itemId) throws Exception;

    // ---- Carteira ----
    List<Txn> transactions(String userId) throws Exception;
    void adjustBalance(String userId, long delta, String reason) throws Exception;

    // ---- Avisos ----
    List<Notice> notices() throws Exception;
    void saveNotice(Notice n) throws Exception;
    void deleteNotice(String id) throws Exception;

    // ---- Suporte ----
    List<Ticket> tickets(String userIdOrNull) throws Exception;
    Ticket getTicket(String id) throws Exception;
    Ticket createTicket(User u, String subject, String message) throws Exception;
    void replyTicket(String ticketId, User author, String text, boolean staff) throws Exception;
    void setTicketStatus(String ticketId, String status) throws Exception;

    // ---- Códigos de resgate (keys) e recompensa diária ----
    List<Code> listCodes() throws Exception;
    void saveCode(Code c) throws Exception;
    void deleteCode(String code) throws Exception;
    /** Resgata um código e devolve uma mensagem do que foi ganho. */
    String redeemCode(String userId, String code) throws Exception;
    /** Dá a recompensa diária; devolve quantas moedas ganhou. */
    long claimDaily(String userId) throws Exception;

    // ---- Chat global ----
    List<ChatMsg> chat(int limit) throws Exception;
    void sendChat(User u, String text) throws Exception;
    void deleteChat(String id) throws Exception;
}
