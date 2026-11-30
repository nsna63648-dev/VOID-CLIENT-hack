package dev.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** GLFW key code, -1 = unbound. */
public final class KeybindSetting extends Setting<Integer> {
    public KeybindSetting(String name, int key) { super(name, key); }

    public boolean isBound() { return value >= 0; }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }
    @Override public void fromJson(JsonElement e) { this.value = e.getAsInt(); }
}
