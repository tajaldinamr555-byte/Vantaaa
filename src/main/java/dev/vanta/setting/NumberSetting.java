package dev.vanta.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class NumberSetting extends Setting<Double> {
    public final double min, max, step;

    public NumberSetting(String name, double def, double min, double max, double step) {
        super(name, def);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    @Override
    public void set(Double v) {
        if (!Double.isFinite(v)) return;
        double snapped = Math.round((v - min) / step) * step + min;
        value = Math.max(min, Math.min(max, snapped));
    }

    public int asInt() { return (int) Math.round(value); }
    public float asFloat() { return value.floatValue(); }
    @Override public JsonElement save() { return new JsonPrimitive(value); }
    @Override public void load(JsonElement json) { set(json.getAsDouble()); }
}
