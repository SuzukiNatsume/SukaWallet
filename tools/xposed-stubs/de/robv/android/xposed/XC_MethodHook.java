package de.robv.android.xposed;

import java.lang.reflect.Member;

/** Compile-only stub for Xposed/LSPosed runtime API. Never packaged into classes.dex. */
public abstract class XC_MethodHook {
    public static final class MethodHookParam {
        public Member method;
        public Object thisObject;
        public Object[] args;
        public Object getResult() { return null; }
        public void setResult(Object result) {}
        public Throwable getThrowable() { return null; }
        public boolean hasThrowable() { return false; }
    }
    public class Unhook {
        public void unhook() {}
    }
    protected void beforeHookedMethod(MethodHookParam param) throws Throwable {}
    protected void afterHookedMethod(MethodHookParam param) throws Throwable {}
}
