package dev.vanta.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** An opaque ARGB colour. */
public final class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, int def) { super(name, 0xFF000000 | def); }
    @Override public void set(Integer v) { value = 0xFF000000 | v; }
    @Override public JsonElement save() { return new JsonPrimitive(value); }
    @Override public void load(JsonElement json) { set(json.getAsInt()); }
}
