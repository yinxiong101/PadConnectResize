package io.github.padconnect.resize;

import android.app.Activity;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class HookEntry implements IXposedHookLoadPackage {

    private static final String TAG = "PadConnectResize";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!"com.oplus.padconnect".equals(lpparam.packageName)) {
            return;
        }

        XposedBridge.log(TAG + " : module loaded in com.oplus.padconnect");

        // Hook 目标 Activity
        try {
            Class<?> clazz = XposedHelpers.findClass(
                    "com.oplus.padconnect.ui.DeviceCardPanelActivity",
                    lpparam.classLoader);

            XposedHelpers.findAndHookMethod(clazz, "onCreate", Bundle.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Activity activity = (Activity) param.thisObject;
                    XposedBridge.log(TAG + " : DeviceCardPanelActivity onCreate");

                    try {
                        Window window = activity.getWindow();
                        if (window != null) {
                            WindowManager.LayoutParams lp = window.getAttributes();
                            XposedBridge.log(TAG + " : before attrs flags=" + lp.flags
                                    + " width=" + lp.width + " height=" + lp.height);

                            // 实验：尝试去掉可能限制的 flag，并允许任意大小
                            lp.flags &= ~WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
                            // 不强制改宽高，先观察日志
                            window.setAttributes(lp);

                            XposedBridge.log(TAG + " : after setAttributes");
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + " : window hook error: " + t);
                    }
                }
            });

            XposedBridge.log(TAG + " : hooked DeviceCardPanelActivity.onCreate");
        } catch (Throwable t) {
            XposedBridge.log(TAG + " : find/hook Activity failed: " + t);
        }

        // 额外打印一些常见窗口相关调用，方便以后分析
        try {
            XposedHelpers.findAndHookMethod(
                    WindowManager.LayoutParams.class,
                    "copyFrom",
                    WindowManager.LayoutParams.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            WindowManager.LayoutParams src =
                                    (WindowManager.LayoutParams) param.args[0];
                            if (src != null) {
                                XposedBridge.log(TAG + " : LayoutParams.copyFrom w="
                                        + src.width + " h=" + src.height
                                        + " flags=" + src.flags);
                            }
                        }
                    });
        } catch (Throwable ignored) {
        }
    }
}
