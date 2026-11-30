package com.flowlabs.hub.admin.core;

import com.flowlabs.hub.admin.core.Models.*;

import java.util.List;

/**
 * Contrato do backend. Hoje a implementação é {@link LocalBackend} (dados salvos no aparelho).
 * Para conectar no Supabase, crie um SupabaseBackend que implemente esta interface
 * (veja supabase/schema.sql e o README) e troque em {@link Hub#init}.
 *
 * Todos os métodos podem ser lentos (rede): chame sempre via {@link Async}.
 */
public interface Backend {

    // ---- Config global ----
    AppConfig getConfig() throws Exception;
    void saveConfig(AppConfig c) throws Exception;

    // ---- Arquivos (APK de atualização, arquivos de itens, capas, imagens do chat/suporte) ----
    /** Envia um arquivo local para o servidor e devolve o link público. folder: "apk", "itens", "capas", "chat", "suporte". */
    String uploadFile(String localPath, String fileName, String folder) throws Exception;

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
    /** Calcula o preço com um código promocional (code pode ser vazio). */
    Quote quote(String userId, String itemId, String promoCode) throws Exception;
    void purchase(String userId, String itemId, String promoCode, String deviceId) throws Exception;
    /** Equipe: dá ou tira um item de uma conta. */
    void grantItem(String userId, String itemId, boolean give) throws Exception;

    // ---- Loja de saldo (packs vendidos por Pix, pagamento manual pelo suporte) ----
    List<CoinPack> listPacks(boolean includeHidden) throws Exception;
    void savePack(CoinPack p) throws Exception;
    void deletePack(String id) throws Exception;
    /** Preço do pack em centavos, com código promocional opcional. */
    Quote quotePack(String userId, String packId, String promoCode) throws Exception;
    /** Cria o pedido e abre o atendimento no suporte com o Pix para pagar. */
    Order createOrder(User u, String packId, String promoCode) throws Exception;
    List<Order> orders(String userIdOrNull) throws Exception;
    Order getOrder(String id) throws Exception;
    /** Equipe aprova: gera um código de resgate de uso único e envia no atendimento. */
    Order approveOrder(String orderId, User staff) throws Exception;
    void rejectOrder(String orderId, User staff, String reason) throws Exception;
    void cancelOrder(String orderId, String userId) throws Exception;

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
    void replyTicket(String ticketId, User author, String text, String imageUrl, boolean staff) throws Exception;
    void setTicketStatus(String ticketId, String status) throws Exception;

    // ---- Códigos (saldo, item e promocional) e recompensa diária ----
    List<Code> listCodes() throws Exception;
    void saveCode(Code c) throws Exception;
    void deleteCode(String code) throws Exception;
    /** Cria vários códigos aleatórios iguais ao modelo (ex.: 50 keys de um item). */
    List<Code> generateCodes(Code template, int count, String prefix) throws Exception;
    /** Resgata um código de saldo ou de item e devolve uma mensagem do que foi ganho. */
    String redeemCode(String userId, String deviceId, String code) throws Exception;
    /** Dá a recompensa diária; devolve quantas moedas ganhou. */
    long claimDaily(String userId) throws Exception;

    // ---- Chat global + moderação ----
    List<ChatMsg> chat(int limit) throws Exception;
    void sendChat(User u, String text, String imageUrl) throws Exception;
    void deleteChat(String id) throws Exception;
    void pinChat(String id, boolean pinned) throws Exception;
    void clearChat() throws Exception;
    void reportChat(User reporter, String msgId, String reason) throws Exception;
    List<Report> reports() throws Exception;
    void resolveReport(String reportId, boolean deleteMessage) throws Exception;
    /** minutes = 0 tira o silêncio. */
    void muteUser(String userId, int minutes) throws Exception;
    void setChatBan(String userId, boolean banned) throws Exception;
    void warnUser(String userId) throws Exception;
}
