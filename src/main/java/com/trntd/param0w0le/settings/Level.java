package com.trntd.param0w0le.settings;

import com.trntd.param0w0le.model.ApiEntry;
import com.trntd.param0w0le.model.ScanKind;
import com.trntd.param0w0le.settings.catalog.SettingsCatalog;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Mot tang cai dat ma nguoi dung dang sua: dung chung, mac dinh cua mot scan, hay rieng cua vai API.
 * Man hinh cai dat chi biet tang nay, nen ba noi dung chung mot bo dong.
 */
public interface Level extends Options {

    /** Cac API dang sua co gia tri khac nhau. value() khi do la cua API dau tien. */
    default boolean mixed(String key) { return false; }

    /** Khac voi gia tri ma tang nay ke thua. */
    boolean isChanged(String key);

    /** Gia tri se dung neu bo gia tri o tang nay. */
    Object inherited(String key);

    void set(String key, Object input);

    void reset(String key);

    /** Tang dung chung cho moi scan, ben duoi no chi con mac dinh cua extension. */
    default boolean base() { return false; }

    /** Vi sao gia tri dang luu khong co tac dung, rong neu on. */
    default String problem(String key) { return ""; }

    static Level shared(SettingsStore store, ScanKind kind) { return shared(store, kind, key -> { }); }

    /** kind = null: gia tri dung chung cho moi scan. before chay truoc moi lan doi, de nho lai ma hoan tac. */
    static Level shared(SettingsStore store, ScanKind kind, Consumer<String> before) {
        return new Level() {
            @Override
            public boolean base() { return kind == null; }

            @Override
            public String problem(String key) { return store.hotkeys().problem(key); }

            @Override
            public Object value(String key) { return store.value(kind, key); }

            @Override
            public boolean isChanged(String key) { return store.isChanged(kind, key); }

            @Override
            public Object inherited(String key) { return kind == null ? SettingsCatalog.get(key).value() : store.value(key); }

            @Override
            public void set(String key, Object input) {
                before.accept(key);
                store.set(kind, key, input);
            }

            @Override
            public void reset(String key) {
                before.accept(key);
                store.reset(kind, key);
            }
        };
    }

    /** Chi cho cac API nay, tren mot scan. before chay truoc moi lan doi, de nho lai ma hoan tac. */
    static Level of(SettingsStore store, Collection<ApiEntry> on, ScanKind kind, Consumer<String> before) {
        List<ApiEntry> apis = List.copyOf(on);
        return new Level() {
            @Override
            public Object value(String key) { return store.value(apis.get(0), kind, key); }

            @Override
            public boolean mixed(String key) { return apis.stream().anyMatch(a -> !Objects.equals(store.value(a, kind, key), value(key))); }

            @Override
            public boolean isChanged(String key) { return apis.stream().anyMatch(a -> a.own().get(kind, key) != null); }

            @Override
            public Object inherited(String key) { return store.value(kind, key); }

            @Override
            public void set(String key, Object input) {
                before.accept(key);
                store.set(apis, kind, key, input);
            }

            @Override
            public void reset(String key) {
                before.accept(key);
                store.reset(apis, kind, key);
            }
        };
    }
}
