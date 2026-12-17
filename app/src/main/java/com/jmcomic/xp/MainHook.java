package com.jmcomic.xp;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.view.KeyEvent;
import android.webkit.WebView;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {

    private static final Set<String> TARGET_PACKAGES = new HashSet<>(Arrays.asList(
            "com.a7m3p9xv.t6qk2z8.app",
            "com.JMComic3.app"));
    private static final String TAG = "JMComicXP: ";
    private static final Map<String, Boolean> LOGGED = new HashMap<>();
    private static volatile Context appContext;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!TARGET_PACKAGES.contains(lpparam.packageName)) return;

        XC_MethodHook hook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                if (param.getThrowable() != null) return;
                Object result = param.getResult();
                if (!(result instanceof InputStream)) return;

                String path = null;
                if (param.args != null && param.args.length > 0 && param.args[0] instanceof String) {
                    path = (String) param.args[0];
                }
                if (path == null) return;
                boolean html = path.equals("index.html") || path.endsWith("/index.html");
                boolean js = path.endsWith(".js") && path.contains("static/js/");
                if (!html && !js) return;

                InputStream in = (InputStream) result;
                byte[] orig;
                try {
                    orig = readAll(in);
                } finally {
                    try { in.close(); } catch (IOException ignored) {}
                }
                byte[] patched = Patcher.patch(path, orig);
                if (patched != null) {
                    param.setResult(new ByteArrayInputStream(patched));
                    logOnce("patched " + path + " (" + orig.length + " -> " + patched.length + ")");
                } else {
                    param.setResult(new ByteArrayInputStream(orig));
                }
            }
        };

        try {
            XposedHelpers.findAndHookMethod(AssetManager.class, "open", String.class, hook);
            XposedHelpers.findAndHookMethod(AssetManager.class, "open", String.class, int.class, hook);
            XposedBridge.log(TAG + "AssetManager hooks installed for " + lpparam.packageName);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "failed to install hooks: " + t);
        }

        // 热更新（OTA）把 JS 放到 app 私有目录并由本地服务器加载，AssetManager hook 拦不到。
        // 在 Application attach 时直接修补 files/update_*/build 下的文件，并读取已保存的 serverBasePath。
        try {
            XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        Context ctx = (Context) param.args[0];
                        appContext = ctx;
                        patchHotUpdate(ctx);
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "hot-update patch failed: " + t);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + "failed to hook Application.attach: " + t);
        }

        // 启动早期和 WebView 加载前也补一次，防止 OTA 文件在 Application.attach 时尚未就绪
        try {
            XposedHelpers.findAndHookMethod(Application.class, "onCreate", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    try {
                        Context ctx = (Context) param.thisObject;
                        appContext = ctx;
                        patchHotUpdate(ctx);
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "Application.onCreate patch failed: " + t);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + "failed to hook Application.onCreate: " + t);
        }

        try {
            XC_MethodHook webViewHook = new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    try {
                        WebView wv = (WebView) param.thisObject;
                        Context ctx = wv.getContext();
                        if (ctx != null) {
                            Context app = ctx.getApplicationContext();
                            appContext = app != null ? app : ctx;
                            patchHotUpdate(appContext);
                        }
                    } catch (Throwable t) {
                        XposedBridge.log(TAG + "WebView.loadUrl patch failed: " + t);
                    }
                }
            };
            XposedHelpers.findAndHookMethod(WebView.class, "loadUrl", String.class, webViewHook);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "failed to hook WebView.loadUrl: " + t);
        }

        // 屏蔽音量键翻页：拦截 MainActivity.onKeyDown 的音量键，交回系统处理
        try {
            String mainActivity = "com.JMComic3.app".equals(lpparam.packageName)
                    ? "com.example.app.MainActivity"
                    : "com.a7m3p9xv.t6qk2z8.app.MainActivity";
            XposedHelpers.findAndHookMethod(mainActivity, lpparam.classLoader,
                    "onKeyDown", int.class, KeyEvent.class, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            int keyCode = (Integer) param.args[0];
                            if (keyCode == KeyEvent.KEYCODE_VOLUME_UP
                                    || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                                param.setResult(false);
                            }
                        }
                    });
            XposedBridge.log(TAG + "volume key hook installed for " + lpparam.packageName);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "failed to hook volume keys: " + t);
        }

        try {
            Class<?> webViewPlugin = XposedHelpers.findClass("com.getcapacitor.plugin.WebView", lpparam.classLoader);
            for (Method m : webViewPlugin.getDeclaredMethods()) {
                if (!"setServerBasePath".equals(m.getName())) continue;
                XposedBridge.hookMethod(m, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        try {
                            Context ctx = appContext;
                            if (ctx != null) patchHotUpdate(ctx);
                        } catch (Throwable t) {
                            XposedBridge.log(TAG + "setServerBasePath patch failed: " + t);
                        }
                    }
                });
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hot-update path hook skipped: " + t);
        }
    }

    private static void patchHotUpdate(Context context) {
        try {
            SharedPreferences sp = context.getSharedPreferences("CapWebViewSettings", Context.MODE_PRIVATE);
            String base = sp.getString("serverBasePath", null);
            if (base != null && base.startsWith("file://")) base = base.substring(7);
            if (base != null && !base.isEmpty()) patchDir(new File(base));
        } catch (Throwable t) {
            XposedBridge.log(TAG + "read serverBasePath failed: " + t);
        }
        try {
            File[] roots = new File[]{context.getFilesDir(), context.getCacheDir()};
            for (File root : roots) {
                if (root == null) continue;
                File[] children = root.listFiles();
                if (children != null) {
                    for (File d : children) {
                        if (d.isDirectory() && d.getName().startsWith("update_")) {
                            patchDir(new File(d, "build"));
                        }
                    }
                }
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + "scan update dirs failed: " + t);
        }
    }

    private static void patchDir(File base) {
        if (base == null || !base.isDirectory()) return;
        walk(base, base);
    }

    private static void walk(File dir, File base) {
        File[] list = dir.listFiles();
        if (list == null) return;
        for (File f : list) {
            if (f.isDirectory()) {
                walk(f, base);
                continue;
            }
            String abs = f.getAbsolutePath();
            String basePath = base.getAbsolutePath();
            if (!abs.startsWith(basePath)) continue;
            String rel = abs.substring(basePath.length());
            while (rel.startsWith("/") || rel.startsWith("\\")) rel = rel.substring(1);
            boolean html = rel.equals("index.html") || rel.endsWith("/index.html");
            boolean js = rel.endsWith(".js") && rel.contains("static/js/");
            if (!html && !js) continue;
            try {
                byte[] orig = readFile(f);
                byte[] patched = Patcher.patch(rel, orig);
                if (patched != null) {
                    writeFile(f, patched);
                    logOnce("patched OTA " + rel + " (" + orig.length + " -> " + patched.length + ")");
                }
            } catch (Throwable t) {
                XposedBridge.log(TAG + "patch " + rel + " failed: " + t);
            }
        }
    }

    private static byte[] readFile(File f) throws IOException {
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
            return bos.toByteArray();
        }
    }

    private static void writeFile(File f, byte[] data) throws IOException {
        File tmp = new File(f.getParentFile(), f.getName() + ".jmtmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(data);
        }
        if (!tmp.renameTo(f)) {
            try (FileOutputStream out = new FileOutputStream(f)) {
                out.write(data);
            }
            tmp.delete();
        }
    }

    private static void logOnce(String msg) {
        synchronized (LOGGED) {
            if (LOGGED.containsKey(msg)) return;
            LOGGED.put(msg, Boolean.TRUE);
        }
        XposedBridge.log(TAG + msg);
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }
}
