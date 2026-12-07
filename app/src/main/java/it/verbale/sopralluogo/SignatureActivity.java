package it.verbale.sopralluogo;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;

/** Schermata intera (orizzontale) per la firma grafica a dito. */
public class SignatureActivity extends Activity {

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_OUTPUT = "output";

    private SignatureView pad;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int p = (int) (8 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(230, 234, 242));
        root.setPadding(p, p, p, p);

        TextView title = new TextView(this);
        title.setText(getIntent().getStringExtra(EXTRA_TITLE) + " – firmare nel riquadro bianco");
        title.setTextSize(17);
        title.setTextColor(Color.rgb(31, 56, 100));
        title.setPadding(p, 0, p, p);
        root.addView(title);

        pad = new SignatureView(this);
        root.addView(pad, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.END);
        bar.setPadding(0, p, 0, 0);

        Button cancel = new Button(this);
        cancel.setText("Annulla");
        cancel.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
        Button clear = new Button(this);
        clear.setText("Cancella");
        clear.setOnClickListener(v -> pad.clear());
        Button ok = new Button(this);
        ok.setText("Conferma firma");
        ok.setOnClickListener(v -> save());

        bar.addView(cancel);
        bar.addView(clear);
        bar.addView(ok);
        root.addView(bar);

        setContentView(root);
        Insets.applySystemBarsPadding(root);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            getWindow().getDecorView().post(() -> {
                android.view.WindowInsetsController c = getWindow().getInsetsController();
                if (c != null) {
                    int light = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    c.setSystemBarsAppearance(light, light);
                }
            });
        }
    }

    private void save() {
        if (pad.isEmpty()) {
            Toast.makeText(this, "Nessuna firma tracciata", Toast.LENGTH_SHORT).show();
            return;
        }
        String out = getIntent().getStringExtra(EXTRA_OUTPUT);
        try (FileOutputStream fos = new FileOutputStream(new File(out))) {
            pad.getSignatureBitmap().compress(Bitmap.CompressFormat.PNG, 100, fos);
        } catch (Exception e) {
            Toast.makeText(this, "Errore salvataggio firma: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        setResult(RESULT_OK, new Intent().putExtra(EXTRA_OUTPUT, out));
        finish();
    }
}
