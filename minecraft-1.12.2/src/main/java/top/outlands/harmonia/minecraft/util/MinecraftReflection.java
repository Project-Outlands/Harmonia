package top.outlands.harmonia.minecraft.util;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * Resolves Minecraft members that have different names in development (MCP) and production (SRG).
 */
public final class MinecraftReflection {
    private MinecraftReflection() {
    }

    public static <T> T invokeStatic(
            Class<?> type,
            String srgName,
            String mcpName,
            Class<?>[] parameterTypes,
            Object... arguments
    ) {
        return invoke(null, findMethod(type, srgName, mcpName, parameterTypes), arguments);
    }

    public static <T> T invoke(
            Object target,
            Class<?> type,
            String srgName,
            String mcpName,
            Class<?>[] parameterTypes,
            Object... arguments
    ) {
        return invoke(target, findMethod(type, srgName, mcpName, parameterTypes), arguments);
    }

    private static Method findMethod(Class<?> type, String srgName, String mcpName, Class<?>[] parameterTypes) {
        try {
            return type.getMethod(srgName, parameterTypes);
        } catch (NoSuchMethodException srgMissing) {
            try {
                return type.getMethod(mcpName, parameterTypes);
            } catch (NoSuchMethodException mcpMissing) {
                mcpMissing.addSuppressed(srgMissing);
                throw new IllegalStateException(
                        "Minecraft member not found: " + type.getName() + "." + srgName
                                + " / " + mcpName + Arrays.toString(parameterTypes),
                        mcpMissing
                );
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T invoke(Object target, Method method, Object... arguments) {
        try {
            return (T) method.invoke(target, arguments);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot access Minecraft member " + method, e);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("Minecraft member failed: " + method, cause);
        }
    }
}
