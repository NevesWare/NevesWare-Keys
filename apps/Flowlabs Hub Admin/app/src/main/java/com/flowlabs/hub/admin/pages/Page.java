package com.flowlabs.hub.admin.pages;

import android.content.Intent;
import android.view.View;

import com.flowlabs.hub.admin.MainActivity;

/** Uma tela dentro do hub. O MainActivity cuida de barra superior, navegação e rolagem. */
public abstract class Page {
    protected MainActivity host;

    public void attach(MainActivity h) { host = h; }

    public abstract String title();

    /** Monta a view da página (chamado sempre que a página aparece). */
    public abstract View build();

    /** false para páginas que controlam a própria rolagem (chat, ticket). */
    public boolean scrollable() { return true; }

    /** Chamado quando a página sai da tela. Pare timers aqui. */
    public void onHide() {}

    public void onResult(int requestCode, int resultCode, Intent data) {}

    /** Aba da navegação principal. A página é criada por {@code Flavor.create(id)}. */
    public static class Tab {
        public final String id, label, icon;

        public Tab(String id, String label, String icon) {
            this.id = id; this.label = label; this.icon = icon;
        }
    }
}
