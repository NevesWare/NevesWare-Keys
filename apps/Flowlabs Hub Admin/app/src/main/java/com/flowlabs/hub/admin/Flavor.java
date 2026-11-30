package com.flowlabs.hub.admin;

import com.flowlabs.hub.admin.pages.ChatPage;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.pages.Page.Tab;
import com.flowlabs.hub.admin.pages.SettingsPage;
import com.flowlabs.hub.admin.panel.AdminStorePage;
import com.flowlabs.hub.admin.panel.AdminTicketsPage;
import com.flowlabs.hub.admin.panel.CodesPage;
import com.flowlabs.hub.admin.panel.DashboardPage;
import com.flowlabs.hub.admin.panel.NoticesPage;
import com.flowlabs.hub.admin.panel.SystemPage;
import com.flowlabs.hub.admin.panel.UsersPage;

import java.util.Arrays;
import java.util.List;

/** Diferenças entre o app do CLIENTE e o app ADMIN. Este é o ADMIN. */
public final class Flavor {
    private Flavor() {}

    public static final boolean ADMIN = true;
    public static final String APP_NAME = "Flowlabs Admin";

    public static List<Tab> tabs() {
        return Arrays.asList(
                new Tab("dash", "Painel", "chart"),
                new Tab("store", "Loja", "store"),
                new Tab("users", "Contas", "users"),
                new Tab("codes", "Códigos", "key"),
                new Tab("notices", "Avisos", "megaphone"),
                new Tab("support", "Tickets", "support"),
                new Tab("chat", "Chat", "chat"),
                new Tab("system", "Sistema", "power"),
                new Tab("settings", "Ajustes", "settings")
        );
    }

    /** Tela de moderação do chat. */
    public static Page moderationPage() { return new com.flowlabs.hub.admin.panel.ModerationPage(); }

    public static Page create(String tabId) {
        if ("store".equals(tabId)) return new AdminStorePage();
        if ("users".equals(tabId)) return new UsersPage();
        if ("codes".equals(tabId)) return new CodesPage();
        if ("notices".equals(tabId)) return new NoticesPage();
        if ("support".equals(tabId)) return new AdminTicketsPage();
        if ("chat".equals(tabId)) return new ChatPage();
        if ("system".equals(tabId)) return new SystemPage();
        if ("settings".equals(tabId)) return new SettingsPage();
        return new DashboardPage();
    }
}
