package de.robv.android.xposed;

/** Compile-only stub for Xposed/LSPosed runtime API. Never packaged into classes.dex. */
public final class XposedHelpers {
    public static Class<?> findClass(String className, ClassLoader classLoader) { return null; }
    public static Class<?> findClassIfExists(String className, ClassLoader classLoader) { return null; }
    public static XC_MethodHook.Unhook findAndHookMethod(String className, ClassLoader classLoader, String methodName, Object... parameterTypesAndCallback) { return null; }
    public static XC_MethodHook.Unhook findAndHookMethod(Class<?> clazz, String methodName, Object... parameterTypesAndCallback) { return null; }
    public static Object newInstance(Class<?> clazz, Object... args) { return null; }
    public static Object getObjectField(Object obj, String fieldName) { return null; }
    public static void setObjectField(Object obj, String fieldName, Object value) {}
    public static int getIntField(Object obj, String fieldName) { return 0; }
    public static void setIntField(Object obj, String fieldName, int value) {}
    public static long getLongField(Object obj, String fieldName) { return 0L; }
    public static void setLongField(Object obj, String fieldName, long value) {}
    public static Object callMethod(Object obj, String methodName, Object... args) { return null; }
}
