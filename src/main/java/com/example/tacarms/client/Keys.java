package com.example.tacarms.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Все клавиши меняются в: Настройки - Управление - Назначение клавиш. */
public final class Keys {
    private static final String CATEGORY = "key.categories.tacarms";

    public static final KeyMapping FIRE = key("fire", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_LEFT);
    public static final KeyMapping AIM = key("aim", InputConstants.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_RIGHT);
    public static final KeyMapping RELOAD = key("reload", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R);
    public static final KeyMapping INSPECT = key("inspect", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V);
    public static final KeyMapping AIM_MODE = key("aimmode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B);

    private static KeyMapping key(String name, InputConstants.Type type, int code) {
        return new KeyMapping("key.tacarms." + name, KeyConflictContext.IN_GAME, type, code, CATEGORY);
    }

    static void register(RegisterKeyMappingsEvent event) {
        event.register(FIRE);
        event.register(AIM);
        event.register(RELOAD);
        event.register(INSPECT);
        event.register(AIM_MODE);
    }
}
