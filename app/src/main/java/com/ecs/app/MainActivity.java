package com.ecs.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.webkit.JavascriptInterface;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQ_FILE = 1;
    private static final String PREFS = "ecs";
    private static final String KEY_URL = "url";
    private static final String URL_PREFIX = "https://script.google.com/";

    private WebView web;
    private ValueCallback<Uri[]> fileCb;
    private boolean dialogOpen = false;
    private long lastBack = 0;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0A0B10"));
        setContentView(web, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setupWebView();
        setupPush();
        String u = savedUrl();
        if (u.isEmpty()) askUrl(false); else web.loadUrl(u);
    }

    // ===== الإشعارات =====
    static void createChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel("faults") == null) {
                NotificationChannel ch = new NotificationChannel("faults",
                        c.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription(c.getString(R.string.channel_desc));
                ch.enableVibration(true);
                nm.createNotificationChannel(ch);
            }
        }
    }

    private void setupPush() {
        createChannel(this);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
        }
        try {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().getToken()
                    .addOnSuccessListener(tok -> getSharedPreferences(PREFS, MODE_PRIVATE)
                            .edit().putString("push_token", tok).apply());
        } catch (Exception ignored) {
            // google-services.json مش موجود: التطبيق يشتغل عادي من غير إشعارات
        }
        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public String getToken() {
                return getSharedPreferences(PREFS, MODE_PRIVATE).getString("push_token", "");
            }
        }, "ECSApp");
    }

    private String savedUrl() {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        return p.getString(KEY_URL, getString(R.string.default_url)).trim();
    }

    private void setupWebView() {
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setAllowFileAccess(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setTextZoom(100);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return route(r.getUrl());
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) showError();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    startActivityForResult(p.createIntent(), REQ_FILE);
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }

            // window.open(...) من جوّه النظام (زي فتح الشيت): نفتحه برّه في المتصفح أو تطبيق الشيتات
            @Override
            public boolean onCreateWindow(WebView v, boolean dialog, boolean userGesture, Message msg) {
                final WebView tmp = new WebView(MainActivity.this);
                final boolean[] done = {false};
                tmp.setWebViewClient(new WebViewClient() {
                    private void go(Uri u) {
                        if (done[0]) return;
                        String sc = u.getScheme();
                        if (sc == null || sc.equals("about")) return;
                        done[0] = true;
                        openExternal(u);
                        ui.post(new Runnable() {
                            @Override public void run() { tmp.destroy(); }
                        });
                    }

                    @Override
                    public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) {
                        go(r.getUrl());
                        return true;
                    }

                    @Override
                    public void onPageStarted(WebView w, String url, android.graphics.Bitmap f) {
                        if (url != null) go(Uri.parse(url));
                    }
                });
                WebView.WebViewTransport t = (WebView.WebViewTransport) msg.obj;
                t.setWebView(tmp);
                msg.sendToTarget();
                return true;
            }
        });
    }

    private boolean route(Uri u) {
        String sc = u.getScheme();
        if (sc == null) return false;
        if (sc.equals("about") || sc.equals("javascript") || sc.equals("data") || sc.equals("blob")) return false;
        if (sc.equals("https") || sc.equals("http")) {
            String h = u.getHost();
            if (h != null && (h.equals("script.google.com")
                    || h.equals("accounts.google.com")
                    || h.endsWith(".googleusercontent.com"))) {
                return false;
            }
        }
        openExternal(u);
        return true;
    }

    private void openExternal(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (ActivityNotFoundException ignored) {
        }
    }

    private void showError() {
        ui.post(new Runnable() {
            @Override
            public void run() {
                if (dialogOpen || isFinishing()) return;
                dialogOpen = true;
                web.loadUrl("about:blank");
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle(R.string.offline_title)
                        .setMessage(R.string.offline_msg)
                        .setCancelable(false)
                        .setPositiveButton(R.string.retry, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                dialogOpen = false;
                                String u = savedUrl();
                                if (u.isEmpty()) askUrl(false); else web.loadUrl(u);
                            }
                        })
                        .setNegativeButton(R.string.change_link, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                dialogOpen = false;
                                askUrl(true);
                            }
                        })
                        .show();
            }
        });
    }

    private void askUrl(final boolean cancelable) {
        dialogOpen = true;
        final EditText et = new EditText(this);
        et.setHint("https://script.google.com/macros/s/.../exec");
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        et.setTextDirection(View.TEXT_DIRECTION_LTR);
        et.setText(savedUrl());
        AlertDialog.Builder bd = new AlertDialog.Builder(this)
                .setTitle(R.string.link_title)
                .setMessage(R.string.link_msg)
                .setView(et)
                .setCancelable(false)
                .setPositiveButton(R.string.save, null);
        if (cancelable) {
            bd.setNegativeButton(R.string.cancel, new android.content.DialogInterface.OnClickListener() {
                @Override public void onClick(android.content.DialogInterface d, int w) {
                    dialogOpen = false;
                    showError();
                }
            });
        }
        final AlertDialog dlg = bd.create();
        dlg.show();
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String u = et.getText().toString().trim();
                if (!u.startsWith(URL_PREFIX)) {
                    et.setError(getString(R.string.bad_link));
                    return;
                }
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_URL, u).apply();
                dialogOpen = false;
                dlg.dismiss();
                web.loadUrl(u);
            }
        });
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_FILE && fileCb != null) {
            fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            fileCb = null;
            return;
        }
        super.onActivityResult(req, res, data);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) {
            web.goBack();
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBack < 2000) {
            super.onBackPressed();
        } else {
            lastBack = now;
            Toast.makeText(this, R.string.press_again, Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onPause() { super.onPause(); web.onPause(); CookieManager.getInstance().flush(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
}
