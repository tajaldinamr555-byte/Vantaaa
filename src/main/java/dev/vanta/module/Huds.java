package dev.vanta.module;

import dev.vanta.core.Category;
import dev.vanta.hud.TextHud;
import java.util.List;
import java.util.function.Supplier;

/** Shorthand for text panels whose content is a single function. */
final class Huds {
    private Huds() {}

    static TextHud text(String name, String description, Category category, float x, float y,
                        Supplier<List<String>> source) {
        return new TextHud(name, description, category, x, y) {
            @Override protected List<String> lines() { return source.get(); }
        };
    }
}
