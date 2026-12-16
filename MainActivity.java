package ar.oficina.centrotv;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Pantalla principal: muestra cada sitio a pantalla completa, de a uno, y los va rotando.
 * Cada sitio tiene su propio navegador interno (WebView) que queda abierto, así las
 * sesiones iniciadas (usuario y contraseña) se mantienen.
 *
 * Control remoto:
 *   ATRÁS o MENÚ          -> menú (siguiente, anterior, pausa, configurar, salir)
 *   CANAL +/- o >>| / |<< -> siguiente / anterior
 *   PLAY/PAUSA            -> pausar o seguir la rotación
 */
public class MainActivity extends Activity {

    private static final String DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36";

    private final Handler h = new Handler(Looper.getMainLooper());
    private final List<Store.Site> sites = new ArrayList<>();
    private final List<WebView> views = new ArrayList<>();
    private final List<Boolean> loaded = new ArrayList<>();

    private FrameLayout stage;
    private TextView label;
    private int idx = 0;
    private boolean paused = false;
    private long holdUntil = 0;
    private int pauseMin = 5;
    private int builtVersion = -1;

    private final Runnable advance = new Runnable() {
        @Override
        public void run() {
            if (paused || sites.size() < 2) return;
            long now = System.currentTimeMillis();
            if (now < holdUntil) {
                h.postDelayed(this, holdUntil - now);
                return;
            }
            show(idx + 1);
        }
    };

    private final Runnable hideLabel = new Runnable() {
        @Override
        public void run() {
            label.animate().alpha(0f).setDuration(600).start();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        stage = new FrameLayout(this);
        root.addView(stage, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        label = new TextView(this);
        label.setTextColor(Color.WHITE);
        label.setTextSize(18);
        label.setFocusable(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xDD06222E);
        bg.setCornerRadius(dp(10));
        label.setBackground(bg);
        label.setPadding(dp(16), dp(8), dp(16), dp(8));
        label.setAlpha(0f);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START);
        lp.setMargins(dp(20), dp(20), 0, 0);
        root.addView(label, lp);

        setContentView(root);
        CookieManager.getInstance().setAcceptCookie(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        immersive();
        if (Store.version(this) != builtVersion) {
            build();
        } else {
            WebView w = current();
            if (w != null) w.onResume();
            schedule();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        h.removeCallbacks(advance);
        CookieManager.getInstance().flush();
        WebView w = current();
        if (w != null) w.onPause();
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacksAndMessages(null);
        for (WebView w : views) w.destroy();
        views.clear();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) immersive();
    }

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    /** Arma (o rearma) un navegador interno por cada sitio configurado. */
    private void build() {
        builtVersion = Store.version(this);
        pauseMin = Store.pauseMin(this);
        h.removeCallbacks(advance);
        for (WebView w : views) {
            stage.removeView(w);
            w.destroy();
        }
        views.clear();
        loaded.clear();
        sites.clear();
        sites.addAll(Store.sites(this));

        for (int i = 0; i < sites.size(); i++) {
            WebView w = makeView();
            w.setVisibility(View.GONE);
            stage.addView(w, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            views.add(w);
            loaded.add(false);
        }

        if (sites.isEmpty()) {
            label.setText("No hay sitios cargados. Apretá ATRÁS y elegí \"Configurar sitios\".");
            label.animate().cancel();
            label.setAlpha(1f);
            return;
        }
        if (idx >= sites.size()) idx = 0;
        show(idx);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private WebView makeView() {
        final WebView w = new WebView(this);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        if (Store.desktop(this)) s.setUserAgentString(DESKTOP_UA);
        int zoom = Store.zoom(this);
        if (zoom > 0) w.setInitialScale(zoom);

        CookieManager.getInstance().setAcceptThirdPartyCookies(w, true);
        w.setBackgroundColor(Color.WHITE);
        w.setFocusable(true);
        w.setFocusableInTouchMode(true);

        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String scheme = request.getUrl().getScheme();
                // Las direcciones web se abren acá mismo; otros esquemas (mailto, intent...) se ignoran
                return !("http".equals(scheme) || "https".equals(scheme));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                CookieManager.getInstance().flush();
            }

            @Override
            public void onReceivedError(final WebView view, WebResourceRequest request, WebResourceError error) {
                // Sin internet o sitio caído: se reintenta en 1 minuto
                if (request.isForMainFrame()) {
                    h.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            view.reload();
                        }
                    }, 60000);
                }
            }

            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                // Si el motor web se cae (poca memoria), se rearma todo; las sesiones siguen guardadas
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        builtVersion = -1;
                        build();
                    }
                });
                return true;
            }
        });
        w.setWebChromeClient(new WebChromeClient());
        return w;
    }

    private WebView current() {
        if (views.isEmpty() || idx >= views.size()) return null;
        return views.get(idx);
    }

    private void show(int i) {
        int n = sites.size();
        if (n == 0) return;
        idx = ((i % n) + n) % n;

        for (int k = 0; k < n; k++) {
            WebView w = views.get(k);
            if (k == idx) {
                w.setVisibility(View.VISIBLE);
                w.onResume();
            } else if (w.getVisibility() == View.VISIBLE) {
                w.setVisibility(View.GONE);
                w.onPause();
            }
        }

        WebView w = views.get(idx);
        if (!loaded.get(idx)) {
            w.loadUrl(sites.get(idx).url);
            loaded.set(idx, true);
        } else if (Store.reload(this)) {
            w.reload();
        }
        w.requestFocus();

        Store.Site s = sites.get(idx);
        flash(s.name + "    " + (idx + 1) + " / " + n);
        schedule();
    }

    private void schedule() {
        h.removeCallbacks(advance);
        if (paused || sites.size() < 2 || idx >= sites.size()) return;
        h.postDelayed(advance, sites.get(idx).seconds * 1000L);
    }

    private void flash(String text) {
        label.setText(text);
        label.animate().cancel();
        label.setAlpha(1f);
        h.removeCallbacks(hideLabel);
        h.postDelayed(hideLabel, 6000);
    }

    private void togglePause() {
        paused = !paused;
        flash(paused ? "Rotación pausada" : "Rotación reanudada");
        schedule();
    }

    /** Al usar una página (mouse, teclado, control) se frena la rotación un rato. */
    private void touched() {
        if (pauseMin <= 0 || paused || sites.size() < 2) return;
        long now = System.currentTimeMillis();
        boolean already = now < holdUntil;
        holdUntil = now + pauseMin * 60000L;
        if (!already) flash("Rotación en pausa mientras usás la pantalla (" + pauseMin + " min)");
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        touched();
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        touched();
        return super.dispatchGenericMotionEvent(ev);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        boolean up = e.getAction() == KeyEvent.ACTION_UP;

        if (k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_MENU) {
            if (up) showMenu();
            return true;
        }
        if (k == KeyEvent.KEYCODE_CHANNEL_UP || k == KeyEvent.KEYCODE_MEDIA_NEXT
                || k == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) {
            if (up) { holdUntil = 0; show(idx + 1); }
            return true;
        }
        if (k == KeyEvent.KEYCODE_CHANNEL_DOWN || k == KeyEvent.KEYCODE_MEDIA_PREVIOUS
                || k == KeyEvent.KEYCODE_MEDIA_REWIND) {
            if (up) { holdUntil = 0; show(idx - 1); }
            return true;
        }
        if (k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || k == KeyEvent.KEYCODE_MEDIA_PLAY
                || k == KeyEvent.KEYCODE_MEDIA_PAUSE) {
            if (up) togglePause();
            return true;
        }
        touched();
        return super.dispatchKeyEvent(e);
    }

    private void showMenu() {
        final String[] items = {
                "Siguiente sitio",
                "Sitio anterior",
                paused ? "Reanudar rotación" : "Pausar rotación",
                "Recargar esta página",
                "Volver atrás en esta página",
                "Volver a la dirección inicial de este sitio",
                "Configurar sitios",
                "Salir de la app"
        };
        String title = current() != null && idx < sites.size() ? sites.get(idx).name : "Centro TV";
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(title)
                .setItems(items, (dialog, which) -> {
                    WebView w = current();
                    switch (which) {
                        case 0: holdUntil = 0; show(idx + 1); break;
                        case 1: holdUntil = 0; show(idx - 1); break;
                        case 2: togglePause(); break;
                        case 3: if (w != null) w.reload(); break;
                        case 4: if (w != null && w.canGoBack()) w.goBack(); break;
                        case 5: if (w != null) w.loadUrl(sites.get(idx).url); break;
                        case 6: startActivity(new Intent(this, SettingsActivity.class)); break;
                        case 7: finish(); break;
                    }
                })
                .show();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
