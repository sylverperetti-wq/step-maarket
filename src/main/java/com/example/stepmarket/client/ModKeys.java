package com.example.stepmarket.client;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;

public final class ModKeys {
    /** Both are normal key mappings, so they can be rebound under Options > Controls > Key Binds. */
    public static final KeyMapping OPEN_MARKET = new KeyMapping(
            "key.stepmarket.open_market",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            "key.categories.stepmarket");

    public static final KeyMapping OPEN_GRAPH = new KeyMapping(
            "key.stepmarket.open_graph",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "key.categories.stepmarket");

    private ModKeys() {}
}
