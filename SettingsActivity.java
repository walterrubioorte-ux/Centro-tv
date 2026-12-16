package ar.oficina.centrotv;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Pantalla para cargar los sitios y las opciones. Conviene usarla con un teclado USB. */
public class SettingsActivity extends Activity {

    private EditText sites;
    private EditText pause;
    private EditText zoom;
    private CheckBox desktop;
    private CheckBox reload;
    private CheckBox autostart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView sv = new ScrollView(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(40), dp(28), dp(40), dp(40));
        sv.addView(l);

        TextView title = new TextView(this);
        title.setText("Configurar sitios");
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        l.addView(title);

        TextView help = new TextView(this);
        help.setText("Un sitio por renglón, con este formato:\n" +
                "Nombre | dirección | minutos\n" +
                "Ejemplo:  Clima | https://www.windy.com | 10\n" +
                "Para escribir cómodo, conectá un teclado o mouse USB al TV.");
        help.setTextSize(16);
        help.setPadding(0, dp(8), 0, dp(12));
        l.addView(help);

        sites = new EditText(this);
        sites.setText(Store.sitesText(this));
        sites.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        sites.setSingleLine(false);
        sites.setHorizontallyScrolling(false);
        sites.setMinLines(7);
        sites.setGravity(Gravity.TOP | Gravity.START);
        sites.setTypeface(Typeface.MONOSPACE);
        sites.setTextSize(15);
        l.addView(sites);

        desktop = check(l, "Mostrar los sitios en versión de escritorio (recomendado en TV)", Store.desktop(this));
        reload = check(l, "Recargar cada sitio cuando le toca (datos siempre al día)", Store.reload(this));
        autostart = check(l, "Abrir la app sola al encender el TV", Store.autostart(this));

        pause = number(l, "Minutos de pausa cuando usás una página (0 = sin pausa)", Store.pauseMin(this));
        zoom = number(l, "Zoom de las páginas en % (0 = automático; probá 100, 125 o 150)", Store.zoom(this));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(20), 0, 0);
        l.addView(row);

        Button save = button(row, "Guardar");
        save.setOnClickListener(v -> save());
        Button defaults = button(row, "Restaurar sitios de fábrica");
        defaults.setOnClickListener(v -> sites.setText(Store.DEFAULT_SITES));
        Button cancel = button(row, "Cancelar");
        cancel.setOnClickListener(v -> finish());

        Button perm = new Button(this);
        perm.setText("Permitir que se abra sola al encender (si no lo hace)");
        perm.setOnClickListener(v -> askOverlay());
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pl.topMargin = dp(12);
        l.addView(perm, pl);

        setContentView(sv);
        save.requestFocus();
    }

    private void save() {
        String text = sites.getText().toString();
        if (Store.parse(text).isEmpty()) {
            Toast.makeText(this, "Cargá al menos un sitio", Toast.LENGTH_LONG).show();
            return;
        }
        Store.save(this, text, desktop.isChecked(), reload.isChecked(), autostart.isChecked(),
                toInt(pause, 5), toInt(zoom, 0));
        Toast.makeText(this, "Guardado", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void askOverlay() {
        if (Build.VERSION.SDK_INT < 23) {
            Toast.makeText(this, "En este TV no hace falta", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception e) {
            Toast.makeText(this,
                    "Este TV no tiene esa pantalla. Buscá en Ajustes → Apps → Acceso especial → Mostrar sobre otras apps",
                    Toast.LENGTH_LONG).show();
        }
    }

    private CheckBox check(LinearLayout l, String text, boolean value) {
        CheckBox c = new CheckBox(this);
        c.setText(text);
        c.setTextSize(16);
        c.setChecked(value);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        l.addView(c, lp);
        return c;
    }

    private EditText number(LinearLayout l, String text, int value) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(16);
        t.setPadding(0, dp(14), 0, 0);
        l.addView(t);
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setText(String.valueOf(value));
        e.setEms(6);
        l.addView(e, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return e;
    }

    private Button button(LinearLayout row, String text) {
        Button b = new Button(this);
        b.setText(text);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(12);
        row.addView(b, lp);
        return b;
    }

    private int toInt(EditText e, int def) {
        try {
            return Math.max(0, Integer.parseInt(e.getText().toString().trim()));
        } catch (Exception ex) {
            return def;
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
