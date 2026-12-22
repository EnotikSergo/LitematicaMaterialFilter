package com.enotiksergo.litematicafilter.config;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class HudConfig {
    public static int getMaxLines() {
        try {
            Class<?> clazz = Class.forName("fi.dy.masa.litematica.config.Configs$InfoOverlays");
            Field field = clazz.getField("MATERIAL_LIST_HUD_MAX_LINES");
            field.setAccessible(true);
            Object config = field.get(null);
            Method method = config.getClass().getMethod("getIntegerValue");

            return ((Number) method.invoke(config)).intValue();
        } catch (Exception e) {
            return 10;
        }
    }

    public static boolean isSchematicRenderingEnabled() {
        return getVisualsBoolean("ENABLE_RENDERING") && getVisualsBoolean("ENABLE_SCHEMATIC_RENDERING");
    }

    private static boolean getVisualsBoolean(String name) {
        try {
            Class<?> clazz = Class.forName("fi.dy.masa.litematica.config.Configs$Visuals");
            Object config = clazz.getField(name).get(null);
            Method method = config.getClass().getMethod("getBooleanValue");
            return (Boolean) method.invoke(config);
        } catch (Exception e) {
            return true;
        }
    }

    public static float getScale() {
        try {
            Class<?> clazz = Class.forName("fi.dy.masa.litematica.config.Configs$InfoOverlays");
            Field field = clazz.getField("MATERIAL_LIST_HUD_SCALE");
            field.setAccessible(true);
            Object config = field.get(null);

            Method method = config.getClass().getMethod("getDoubleValue");

            return ((Number) method.invoke(config)).floatValue();
        } catch (Exception e) {
            return 1.0f;
        }
    }
}
