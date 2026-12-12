package dev.vanta.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;

public final class ModeSetting extends Setting<String> {
    public final List<String> options;

    public ModeSetting(String name, String... options) {
        super(name, options[0]);
        this.options = List.of(options);
    }

    public boolean is(String option) { return value.equals(option); }
    @Override public JsonElement save() { return new JsonPrimitive(value); }

    @Override
    public void load(JsonElement json) {
        String s = json.getAsString();
        if (options.contains(s)) value = s;
    }
}
