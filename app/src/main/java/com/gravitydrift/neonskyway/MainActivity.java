package com.gravitydrift.neonskyway;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.OutputStream;

/**
 * Gravity Drift: a full-screen, landscape WebView that shows the game page bundled inside the app
 * (assets/index.html). The app requests no permissions and the page never uses the network.
 */
public class MainActivity extends Activity {

    private static final String GAME_URL = "file:///android_asset/index.html";
    private static final int MAX_PHOTO_CHARS = 8 * 1024 * 1024;     // refuse anything larger than a finish photo could be

    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(0xFF0B0620);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);                       // the game itself
        s.setDomStorageEnabled(true);                       // saved points, cars, upgrades, settings
        s.setMediaPlaybackRequiresUserGesture(false);       // music and sound
        s.setTextZoom(100);                                 // ignore the phone's font-size setting so the HUD keeps its layout
        s.setSupportZoom(false);
        // lock the page in: it may only read itself
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);

        web.setWebViewClient(new WebViewClient() {
            // never navigate anywhere except the bundled game page
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return request == null || request.getUrl() == null || !request.getUrl().toString().startsWith("file:///android_asset/");
            }

            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return url == null || !url.startsWith("file:///android_asset/");
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");

        setContentView(web);
        web.loadUrl(GAME_URL);
        hideSystemBars();
    }

    /** Immersive full screen: status and navigation bars stay hidden and come back only with a swipe. */
    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (web != null) web.onPause();        // the page sees itself hidden, pauses the race and silences the sound
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) web.onResume();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.removeJavascriptInterface("Android");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    /** Back button: the game decides (close a dialog, pause, step back a screen); it leaves the app only from the main menu. */
    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (web != null) web.evaluateJavascript("window.__back&&window.__back()", null);
    }

    /** The only two things the page can ask the app to do. */
    private final class Bridge {

        @JavascriptInterface
        public void exit() {
            runOnUiThread(() -> moveTaskToBack(true));
        }

        /** Saves the finish-line photo (base64 JPEG) to Pictures/GravityDrift. Returns false if it could not be saved. */
        @JavascriptInterface
        public boolean savePhoto(String base64Jpeg) {
            if (base64Jpeg == null || base64Jpeg.length() > MAX_PHOTO_CHARS) return false;
            if (Build.VERSION.SDK_INT < 29) return false;       // older Android would need a storage permission; the app asks for none
            try {
                byte[] data = Base64.decode(base64Jpeg, Base64.DEFAULT);
                if (data.length < 3 || (data[0] & 0xFF) != 0xFF || (data[1] & 0xFF) != 0xD8) return false;      // must really be a JPEG
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.DISPLAY_NAME, "gravity-drift-" + System.currentTimeMillis() + ".jpg");
                v.put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg");
                v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/GravityDrift");
                ContentResolver r = getContentResolver();
                Uri uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (uri == null) return false;
                try (OutputStream out = r.openOutputStream(uri)) {
                    if (out == null) return false;
                    out.write(data);
                }
                return true;
            } catch (Throwable t) {
                return false;
            }
        }
    }
}
