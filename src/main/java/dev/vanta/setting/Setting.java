package dev.vanta.setting;

import com.google.gson.JsonElement;

/** A saved, user-editable value belonging to a module. */
public abstract class Setting<T> {
    public final String name;
    protected T value;
    private final T defaultValue;

    protected Setting(String name, T defaultValue) {
        this.name = name;
        this.value = defaultValue;
        this.defaultValue = defaultValue;
    }

    public T get() { return value; }
    public void set(T newValue) { value = newValue; }
    public void reset() { value = defaultValue; }
    public abstract JsonElement save();
    public abstract void load(JsonElement json);
}
