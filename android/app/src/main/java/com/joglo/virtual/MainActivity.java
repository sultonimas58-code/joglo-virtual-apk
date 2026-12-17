package com.joglo.virtual;

import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Menu;
import android.view.MenuItem;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import android.widget.EditText;
import android.content.SharedPreferences;
import android.net.Uri;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    private static final int FILE_CHOOSER = 1001;
    private ValueCallback<Uri[]> filePathCallback;
    private static final String SITE = "https://joglo-virtual-vercel.netlify.app";
    private static final String PREF = "joglo";

    private String siteUrl() {
        SharedPreferences sp = getSharedPreferences(PREF, MODE_PRIVATE);
        String u = sp.getString("server_url", SITE).trim();
        if (u.endsWith("/")) u = u.substring(0, u.length() - 1);
        return u;
    }
    private boolean isInternal(String u) {
        String host = Uri.parse(siteUrl()).getHost();
        return (host != null && u.startsWith("https://" + host)) || u.startsWith("https://localhost") || u.startsWith("about:") || u.startsWith("blob:") || u.startsWith("data:");
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WebView web = getBridge().getWebView();
        String saved = siteUrl();
        if (!saved.equals(SITE)) web.loadUrl(saved);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        // Tautan hasil (video/gambar) -> unduh lewat DownloadManager, lengkap dengan cookie sesi
        DownloadListener dl = (url, userAgent, contentDisposition, mimeType, contentLength) -> download(url, userAgent, contentDisposition, mimeType);
        web.setDownloadListener(dl);

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = cb;
                try {
                    Intent i = params.createIntent();
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    startActivityForResult(i, FILE_CHOOSER);
                    return true;
                } catch (Exception e) {
                    filePathCallback = null;
                    return false;
                }
            }

            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> request.grant(request.getResources()));
            }

            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, android.os.Message resultMsg) {
                WebView tmp = new WebView(MainActivity.this);
                tmp.setWebViewClient(new WebViewClient() {
                    @Override
                    public boolean shouldOverrideUrlLoading(WebView v, android.webkit.WebResourceRequest r) {
                        handleExternal(r.getUrl().toString(), null);
                        v.destroy();
                        return true;
                    }
                });
                WebView.WebViewTransport t = (WebView.WebViewTransport) resultMsg.obj;
                t.setWebView(tmp);
                resultMsg.sendToTarget();
                return true;
            }
        });

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, android.webkit.WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (isInternal(u)) return false;
                handleExternal(u, null);
                return true;
            }
        });
    }

    private void handleExternal(String url, String ua) {
        String low = url.toLowerCase();
        if (low.contains("/api/stream/")) { download(url, ua, "", "video/mp4"); return; }
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) { }
    }

    private void download(String url, String userAgent, String contentDisposition, String mimeType) {
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            String cookie = CookieManager.getInstance().getCookie(url);
            if (cookie != null) req.addRequestHeader("Cookie", cookie);
            String name = android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType);
            if (mimeType != null && !mimeType.isEmpty()) req.setMimeType(mimeType);
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "JOGLO/" + name);
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            dm.enqueue(req);
            Toast.makeText(this, "Mengunduh ke folder Download/JOGLO", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal mengunduh: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == FILE_CHOOSER) {
            if (filePathCallback != null) {
                filePathCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                filePathCallback = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        WebView web = getBridge() != null ? getBridge().getWebView() : null;
        if (web != null && web.canGoBack()) { web.goBack(); return; }
        super.onBackPressed();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Tentang JOGLO");
        menu.add(0, 2, 1, "Buka di browser");
        menu.add(0, 3, 2, "Ganti alamat server");
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) {
            new AlertDialog.Builder(this)
                .setTitle("Tentang JOGLO Virtual")
                .setMessage("JOGLO Virtual\nVersi 1.0\n\nWeb token AI jual-beli: daftar email, token via WhatsApp admin, akun AI milik Anda sendiri (Muse / Manus), generate gambar & video.\n\nVideo tidak disimpan di server web; hanya tautan asli dari server AI Anda.\n\nKredit:\n• Dibuat oleh BD Studios\n• Web: Next.js\n• Framework APK: Capacitor\n• Server AI: Meta Muse, Manus\n• WA admin: 089607895115")
                .setPositiveButton("Tutup", null)
                .show();
            return true;
        }
        if (item.getItemId() == 2) {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(siteUrl()))); } catch (Exception ignored) { }
            return true;
        }
        if (item.getItemId() == 3) {
            final EditText et = new EditText(this);
            et.setText(siteUrl());
            et.setHint("https://alamat-web-anda.netlify.app");
            et.setPadding(48, 32, 48, 32);
            new AlertDialog.Builder(this)
                .setTitle("Alamat server")
                .setMessage("Alamat web JOGLO (harus https dan bisa diakses publik)")
                .setView(et)
                .setPositiveButton("Simpan", (d, w) -> {
                    String v = et.getText().toString().trim();
                    if (!v.startsWith("https://")) { Toast.makeText(this, "Harus diawali https://", Toast.LENGTH_LONG).show(); return; }
                    getSharedPreferences(PREF, MODE_PRIVATE).edit().putString("server_url", v).apply();
                    getBridge().getWebView().loadUrl(v);
                })
                .setNegativeButton("Batal", null)
                .setNeutralButton("Reset", (d, w) -> {
                    getSharedPreferences(PREF, MODE_PRIVATE).edit().remove("server_url").apply();
                    getBridge().getWebView().loadUrl(SITE);
                })
                .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
