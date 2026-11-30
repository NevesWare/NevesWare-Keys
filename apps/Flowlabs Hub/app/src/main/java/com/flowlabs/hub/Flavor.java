package com.flowlabs.hub;

import com.flowlabs.hub.pages.ChatPage;
import com.flowlabs.hub.pages.HomePage;
import com.flowlabs.hub.pages.LibraryPage;
import com.flowlabs.hub.pages.Page;
import com.flowlabs.hub.pages.Page.Tab;
import com.flowlabs.hub.pages.SettingsPage;
import com.flowlabs.hub.pages.StorePage;
import com.flowlabs.hub.pages.SupportPage;

import java.util.Arrays;
import java.util.List;

/** Diferenças entre o app do CLIENTE e o app ADMIN. Este é o do cliente. */
public final class Flavor {
    private Flavor() {}

    public static final boolean ADMIN = false;
    public static final String APP_NAME = "Flowlabs Hub";

    public static List<Tab> tabs() {
        return Arrays.asList(
                new Tab("home", "Início", "home"),
                new Tab("store", "Loja", "store"),
                new Tab("library", "Biblioteca", "library"),
                new Tab("chat", "Chat", "chat"),
                new Tab("support", "Suporte", "support"),
                new Tab("settings", "Ajustes", "settings")
        );
    }

    /** Tela de moderação do chat (só no admin). */
    public static Page moderationPage() { return null; }

    public static Page create(String tabId) {
        if ("store".equals(tabId)) return new StorePage();
        if ("library".equals(tabId)) return new LibraryPage();
        if ("chat".equals(tabId)) return new ChatPage();
        if ("support".equals(tabId)) return new SupportPage();
        if ("settings".equals(tabId)) return new SettingsPage();
        return new HomePage();
    }
}
