package dev.voidclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class ModeSetting extends Setting<String> {
    private final String[] modes;

    public ModeSetting(String name, String def, String... modes) {
        super(name, def);
        this.modes = modes;
    }

    public String[] getModes() { return modes; }
    public boolean is(String mode) { return value.equals(mode); }

    public void cycle(int direction) {
        int idx = 0;
        for (int i = 0; i < modes.length; i++) if (modes[i].equals(value)) idx = i;
        idx = Math.floorMod(idx + direction, modes.length);
        set(modes[idx]);
    }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }

    @Override
    public void fromJson(JsonElement e) {
        String s = e.getAsString();
        for (String m : modes) if (m.equals(s)) { this.value = s; return; }
    }
}
