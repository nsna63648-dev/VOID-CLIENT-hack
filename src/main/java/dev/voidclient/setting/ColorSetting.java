package dev.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** RGB color (0xRRGGBB). The GUI edits it with a hue slider. */
public final class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, int rgb) { super(name, rgb & 0xFFFFFF); }

    @Override public void set(Integer v) { super.set(v & 0xFFFFFF); }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }
    @Override public void fromJson(JsonElement e) { this.value = e.getAsInt() & 0xFFFFFF; }
}
