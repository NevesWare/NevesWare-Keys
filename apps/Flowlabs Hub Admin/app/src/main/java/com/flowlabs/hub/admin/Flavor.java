package com.flowlabs.hub.admin;

import com.flowlabs.hub.admin.pages.ChatPage;
import com.flowlabs.hub.admin.pages.Page.Tab;
import com.flowlabs.hub.admin.pages.SettingsPage;
import com.flowlabs.hub.admin.panel.AdminStorePage;
import com.flowlabs.hub.admin.panel.AdminTicketsPage;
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
                new Tab("dash", "Painel", "chart", DashboardPage::new),
                new Tab("store", "Loja", "store", AdminStorePage::new),
                new Tab("users", "Contas", "users", UsersPage::new),
                new Tab("notices", "Avisos", "megaphone", NoticesPage::new),
                new Tab("support", "Tickets", "support", AdminTicketsPage::new),
                new Tab("chat", "Chat", "chat", ChatPage::new),
                new Tab("system", "Sistema", "power", SystemPage::new),
                new Tab("settings", "Ajustes", "settings", SettingsPage::new)
        );
    }
}
