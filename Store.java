package ar.oficina.centrotv;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import java.util.ArrayList;
import java.util.List;

/** Guarda la configuración de la app (lista de sitios y opciones). */
public final class Store {
    private Store() {}

    /** Sitios de fábrica. Formato: Nombre | dirección | minutos */
    public static final String DEFAULT_SITES =
            "Juramento - Rotación de lotes | https://juramento-rotacion-lotes-2026.bindergabriel.chatgpt.site/ | 10\n" +
            "Clima - Windy | https://embed.windy.com/embed2.html?lat=-26.8&lon=-65.2&zoom=6&overlay=rain | 10\n" +
            "Windguru | https://old.windguru.cz/es/index.php?sc=964313&sty=m_spot | 10\n" +
            "AgriExplorer - Móviles | https://x.agriexplorer.net/index.php/mobiles?current_partial=card | 10\n" +
            "DeepAgro - Métricas | https://kore.deepagro.pro/#metricas | 10\n";

    public static final class Site {
        public final String name;
        public final String url;
        public final int seconds;

        Site(String name, String url, int seconds) {
            this.name = name;
            this.url = url;
            this.seconds = seconds;
        }
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("centro", Context.MODE_PRIVATE);
    }

    public static String sitesText(Context c) { return p(c).getString("sites", DEFAULT_SITES); }
    public static List<Site> sites(Context c) { return parse(sitesText(c)); }
    public static boolean desktop(Context c) { return p(c).getBoolean("desktop", true); }
    public static boolean reload(Context c) { return p(c).getBoolean("reload", true); }
    public static boolean autostart(Context c) { return p(c).getBoolean("autostart", true); }
    public static int pauseMin(Context c) { return p(c).getInt("pauseMin", 5); }
    public static int zoom(Context c) { return p(c).getInt("zoom", 0); }
    public static int version(Context c) { return p(c).getInt("version", 0); }

    public static void save(Context c, String sites, boolean desktop, boolean reload,
                            boolean autostart, int pauseMin, int zoom) {
        p(c).edit()
                .putString("sites", sites)
                .putBoolean("desktop", desktop)
                .putBoolean("reload", reload)
                .putBoolean("autostart", autostart)
                .putInt("pauseMin", pauseMin)
                .putInt("zoom", zoom)
                .putInt("version", version(c) + 1)
                .commit();
    }

    public static List<Site> parse(String text) {
        List<Site> out = new ArrayList<>();
        if (text == null) return out;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] parts = line.split("\\|");
            String name = "";
            String url;
            String minutes = "10";
            if (parts.length == 1) {
                url = parts[0].trim();
            } else {
                name = parts[0].trim();
                url = parts[1].trim();
                if (parts.length >= 3) minutes = parts[2].trim();
            }
            if (url.isEmpty()) continue;
            if (!url.startsWith("http://") && !url.startsWith("https://")) url = "https://" + url;
            if (name.isEmpty()) {
                String host = Uri.parse(url).getHost();
                name = host != null ? host : url;
            }
            double m = 10;
            try { m = Double.parseDouble(minutes.replace(',', '.')); } catch (Exception ignored) {}
            int seconds = (int) Math.max(10, Math.round(m * 60));
            out.add(new Site(name, url, seconds));
        }
        return out;
    }
}
