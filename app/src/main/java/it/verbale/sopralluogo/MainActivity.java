package it.verbale.sopralluogo;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private static final int REQ_FIRMA_TECNICO = 1;
    private static final int REQ_FIRMA_OCCUPANTE = 2;
    private static final int BLUE = Color.rgb(31, 56, 100);
    private static final String DITTA_DEFAULT = "EDISON NEXT";

    private final Map<String, EditText> fields = new LinkedHashMap<>();
    private RadioGroup esito;
    private RadioButton rbConforme, rbNonConforme;
    private ImageView imgTecnico, imgOccupante;
    private TextView hintTecnico, hintOccupante;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("bozza", MODE_PRIVATE);
        View ui = buildUi();
        setContentView(ui);
        Insets.applySystemBarsPadding(ui);
        loadDraft();
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveDraft();
    }

    // ---------------------------------------------------------------- UI

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(12), dp(16), dp(32));
        scroll.addView(root);

        TextView t = new TextView(this);
        t.setText("VERBALE DI SOPRALLUOGO");
        t.setTextSize(20);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(BLUE);
        t.setGravity(Gravity.CENTER);
        root.addView(t);
        TextView st = new TextView(this);
        st.setText("Verifica della temperatura ambiente a seguito di segnalazione di disconfort termico");
        st.setTypeface(Typeface.defaultFromStyle(Typeface.BOLD_ITALIC));
        st.setGravity(Gravity.CENTER);
        st.setPadding(0, dp(4), 0, dp(8));
        root.addView(st);

        LinearLayout r = row(root);
        field(r, "numero", "Verbale n.", InputType.TYPE_CLASS_TEXT);
        EditText data = field(r, "data", "Data sopralluogo", InputType.TYPE_NULL);
        data.setFocusable(false);
        data.setOnClickListener(v -> pickDate(data));

        section(root, "1. Ubicazione dell'ambiente");
        r = row(root);
        field(r, "padiglione", "Padiglione", InputType.TYPE_CLASS_TEXT);
        field(r, "piano", "Piano", InputType.TYPE_CLASS_TEXT);
        field(root, "reparto", "Reparto / Servizio", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field(root, "locale", "Locale (n° e/o destinazione)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);

        section(root, "2. Personale presente");
        field(root, "manutentore", "Manutentore", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        field(root, "ditta", "Ditta", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);

        section(root, "3. Strumento di misura");
        r = row(root);
        field(r, "strumentoTipo", "Tipo / modello", InputType.TYPE_CLASS_TEXT);
        field(r, "strumentoMatricola", "Matricola", InputType.TYPE_CLASS_TEXT);

        section(root, "4. Misura rilevata");
        r = row(root);
        int dec = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED;
        field(r, "temperatura", "Temperatura aria interna (°C)", dec);
        field(r, "riferimento", "Valore di riferimento (°C)", dec);
        EditText punto = field(root, "puntoMisura", "Punto di misura (posizione e altezza)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        punto.setMinLines(2);

        label(root, "Esito");
        esito = new RadioGroup(this);
        rbConforme = new RadioButton(this);
        rbConforme.setId(View.generateViewId());
        rbConforme.setText("Temperatura conforme al valore di riferimento");
        rbNonConforme = new RadioButton(this);
        rbNonConforme.setId(View.generateViewId());
        rbNonConforme.setText("Temperatura non conforme");
        esito.addView(rbConforme);
        esito.addView(rbNonConforme);
        root.addView(esito);

        section(root, "5. Firme");
        label(root, "Il tecnico manutentore");
        field(root, "nomeTecnico", "Nome e cognome", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        FrameLayout boxT = signatureBox(root, REQ_FIRMA_TECNICO, "Il tecnico manutentore");
        imgTecnico = (ImageView) boxT.getChildAt(0);
        hintTecnico = (TextView) boxT.getChildAt(1);

        label(root, "L'occupante / referente dell'ambiente");
        field(root, "nomeOccupante", "Nome e cognome", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        FrameLayout boxO = signatureBox(root, REQ_FIRMA_OCCUPANTE, "L'occupante / referente dell'ambiente");
        imgOccupante = (ImageView) boxO.getChildAt(0);
        hintOccupante = (TextView) boxO.getChildAt(1);

        TextView nota = new TextView(this);
        nota.setText("La firma dell'occupante attesta la presenza al rilievo e la presa visione del valore misurato; "
                + "eventuali osservazioni vanno riportate in seguito.");
        nota.setTextSize(12);
        nota.setTypeface(Typeface.defaultFromStyle(Typeface.ITALIC));
        nota.setPadding(0, dp(6), 0, 0);
        root.addView(nota);

        section(root, "Osservazioni (facoltative)");
        EditText oss = field(root, "osservazioni", "Osservazioni",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        oss.setMinLines(3);

        Button wa = new Button(this);
        wa.setText("Genera PDF e invia su WhatsApp");
        wa.setTextColor(Color.WHITE);
        wa.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(37, 160, 80)));
        wa.setOnClickListener(v -> checkAndRun(() -> share(true)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(20);
        root.addView(wa, lp);

        LinearLayout r2 = row(root);
        Button prev = new Button(this);
        prev.setText("Anteprima PDF");
        prev.setOnClickListener(v -> checkAndRun(this::preview));
        Button other = new Button(this);
        other.setText("Condividi…");
        other.setOnClickListener(v -> checkAndRun(() -> share(false)));
        r2.addView(prev, new LinearLayout.LayoutParams(0, -2, 1f));
        r2.addView(other, new LinearLayout.LayoutParams(0, -2, 1f));

        return scroll;
    }

    private void section(LinearLayout parent, String title) {
        TextView tv = new TextView(this);
        tv.setText(title);
        tv.setTextSize(16);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(BLUE);
        tv.setPadding(0, dp(18), 0, dp(2));
        parent.addView(tv);
        View line = new View(this);
        line.setBackgroundColor(BLUE);
        parent.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
    }

    private void label(LinearLayout parent, String s) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, dp(12), 0, 0);
        parent.addView(tv);
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        parent.addView(r, new LinearLayout.LayoutParams(-1, -2));
        return r;
    }

    private EditText field(LinearLayout parent, String key, String label, int inputType) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(6), dp(4), 0);
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(12);
        tv.setTextColor(Color.rgb(80, 80, 80));
        box.addView(tv);
        EditText et = new EditText(this);
        et.setId(View.generateViewId());
        et.setInputType(inputType);
        et.setSaveEnabled(false); // lo stato è gestito dalla bozza salvata
        box.addView(et);
        boolean horizontal = parent.getOrientation() == LinearLayout.HORIZONTAL;
        parent.addView(box, horizontal ? new LinearLayout.LayoutParams(0, -2, 1f)
                : new LinearLayout.LayoutParams(-1, -2));
        fields.put(key, et);
        return et;
    }

    private FrameLayout signatureBox(LinearLayout parent, int req, String title) {
        FrameLayout f = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setStroke(dp(1.5f), Color.rgb(120, 130, 150), dp(6), dp(4));
        bg.setCornerRadius(dp(6));
        f.setBackground(bg);
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setPadding(dp(8), dp(8), dp(8), dp(8));
        f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        TextView hint = new TextView(this);
        hint.setText("✍  Tocca qui per firmare");
        hint.setTextColor(Color.rgb(120, 130, 150));
        hint.setGravity(Gravity.CENTER);
        f.addView(hint, new FrameLayout.LayoutParams(-1, -1));
        f.setOnClickListener(v -> {
            Intent i = new Intent(this, SignatureActivity.class);
            i.putExtra(SignatureActivity.EXTRA_TITLE, title);
            i.putExtra(SignatureActivity.EXTRA_OUTPUT, signatureFile(req).getAbsolutePath());
            startActivityForResult(i, req);
        });
        f.setOnLongClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setMessage("Cancellare questa firma?")
                    .setPositiveButton("Cancella", (d, w) -> {
                        signatureFile(req).delete();
                        refreshSignatures();
                    })
                    .setNegativeButton("No", null)
                    .show();
            return true;
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(130));
        lp.topMargin = dp(6);
        parent.addView(f, lp);
        return f;
    }

    private File signatureFile(int req) {
        return new File(getFilesDir(), req == REQ_FIRMA_TECNICO ? "firma_tecnico.png" : "firma_occupante.png");
    }

    private void refreshSignatures() {
        showSignature(signatureFile(REQ_FIRMA_TECNICO), imgTecnico, hintTecnico);
        showSignature(signatureFile(REQ_FIRMA_OCCUPANTE), imgOccupante, hintOccupante);
    }

    private void showSignature(File f, ImageView iv, TextView hint) {
        if (f.exists()) {
            Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
            iv.setImageBitmap(b);
            hint.setVisibility(b != null ? View.GONE : View.VISIBLE);
        } else {
            iv.setImageDrawable(null);
            hint.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        refreshSignatures();
    }

    private void pickDate(EditText target) {
        Calendar cal = Calendar.getInstance();
        try {
            Date d = new SimpleDateFormat("dd/MM/yyyy", Locale.ITALY).parse(target.getText().toString());
            if (d != null) cal.setTime(d);
        } catch (Exception ignored) {
        }
        new DatePickerDialog(this, (view, y, m, day) ->
                target.setText(String.format(Locale.ITALY, "%02d/%02d/%04d", day, m + 1, y)),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    // ---------------------------------------------------------------- menu

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Nuovo verbale").setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) {
            new AlertDialog.Builder(this)
                    .setTitle("Nuovo verbale")
                    .setMessage("Svuotare il modulo? Strumento, manutentore e ditta vengono mantenuti.")
                    .setPositiveButton("Svuota", (d, w) -> newVerbale())
                    .setNegativeButton("Annulla", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void newVerbale() {
        String num = text("numero");
        String keepTipo = text("strumentoTipo"), keepMatr = text("strumentoMatricola");
        String keepMan = text("manutentore"), keepDitta = text("ditta"), keepNomeT = text("nomeTecnico");
        for (EditText et : fields.values()) et.setText("");
        esito.clearCheck();
        signatureFile(REQ_FIRMA_TECNICO).delete();
        signatureFile(REQ_FIRMA_OCCUPANTE).delete();
        try {
            fields.get("numero").setText(String.valueOf(Integer.parseInt(num.trim()) + 1));
        } catch (NumberFormatException ignored) {
        }
        fields.get("strumentoTipo").setText(keepTipo);
        fields.get("strumentoMatricola").setText(keepMatr);
        fields.get("manutentore").setText(keepMan);
        fields.get("ditta").setText(keepDitta.isEmpty() ? DITTA_DEFAULT : keepDitta);
        fields.get("nomeTecnico").setText(keepNomeT);
        fields.get("data").setText(today());
        refreshSignatures();
        saveDraft();
    }

    // ---------------------------------------------------------------- bozza

    private String text(String key) {
        return fields.get(key).getText().toString();
    }

    private static String today() {
        return new SimpleDateFormat("dd/MM/yyyy", Locale.ITALY).format(new Date());
    }

    private void saveDraft() {
        SharedPreferences.Editor e = prefs.edit();
        for (Map.Entry<String, EditText> en : fields.entrySet()) {
            e.putString(en.getKey(), en.getValue().getText().toString());
        }
        e.putInt("esito", rbConforme.isChecked() ? 1 : rbNonConforme.isChecked() ? 2 : 0);
        e.putBoolean("init", true);
        e.apply();
    }

    private void loadDraft() {
        if (!prefs.getBoolean("init", false)) {
            fields.get("ditta").setText(DITTA_DEFAULT);
            fields.get("data").setText(today());
        } else {
            for (Map.Entry<String, EditText> en : fields.entrySet()) {
                en.getValue().setText(prefs.getString(en.getKey(), ""));
            }
            int es = prefs.getInt("esito", 0);
            if (es == 1) rbConforme.setChecked(true);
            else if (es == 2) rbNonConforme.setChecked(true);
        }
        refreshSignatures();
    }

    private Verbale collect() {
        Verbale v = new Verbale();
        v.numero = text("numero");
        v.data = text("data");
        v.padiglione = text("padiglione");
        v.piano = text("piano");
        v.reparto = text("reparto");
        v.locale = text("locale");
        v.manutentore = text("manutentore");
        v.ditta = text("ditta");
        v.strumentoTipo = text("strumentoTipo");
        v.strumentoMatricola = text("strumentoMatricola");
        v.temperatura = text("temperatura");
        v.riferimento = text("riferimento");
        v.puntoMisura = text("puntoMisura");
        v.conforme = rbConforme.isChecked() ? Boolean.TRUE : rbNonConforme.isChecked() ? Boolean.FALSE : null;
        v.nomeTecnico = text("nomeTecnico");
        v.nomeOccupante = text("nomeOccupante");
        v.osservazioni = text("osservazioni");
        File ft = signatureFile(REQ_FIRMA_TECNICO), fo = signatureFile(REQ_FIRMA_OCCUPANTE);
        v.firmaTecnico = ft.exists() ? ft.getAbsolutePath() : null;
        v.firmaOccupante = fo.exists() ? fo.getAbsolutePath() : null;
        return v;
    }

    // ---------------------------------------------------------------- PDF e condivisione

    private void checkAndRun(Runnable action) {
        saveDraft();
        Verbale v = collect();
        List<String> missing = new ArrayList<>();
        if (v.numero.trim().isEmpty()) missing.add("Verbale n.");
        if (v.data.trim().isEmpty()) missing.add("Data sopralluogo");
        if (v.temperatura.trim().isEmpty()) missing.add("Temperatura aria interna");
        if (v.conforme == null) missing.add("Esito");
        if (v.firmaTecnico == null) missing.add("Firma del tecnico");
        if (v.firmaOccupante == null) missing.add("Firma dell'occupante");
        if (missing.isEmpty()) {
            action.run();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Campi non compilati")
                .setMessage("Mancano: " + String.join(", ", missing) + ".\n\nProcedere comunque?")
                .setPositiveButton("Procedi", (d, w) -> action.run())
                .setNegativeButton("Torna al modulo", null)
                .show();
    }

    private File buildPdf() {
        Verbale v = collect();
        String n = v.numero.trim().isEmpty() ? "" : "_n" + v.numero.trim();
        String d = v.data.trim().replace('/', '-');
        String name = ("Verbale_sopralluogo" + n + (d.isEmpty() ? "" : "_" + d))
                .replaceAll("[^A-Za-z0-9_.-]", "_") + ".pdf";
        File dir = PdfProvider.dir(this);
        File[] old = dir.listFiles();
        if (old != null) for (File f : old) f.delete();
        File out = new File(dir, name);
        try {
            new PdfBuilder().write(v, out);
            return out;
        } catch (Exception e) {
            Toast.makeText(this, "Errore nella creazione del PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
            return null;
        }
    }

    private void preview() {
        File pdf = buildPdf();
        if (pdf == null) return;
        Uri uri = PdfProvider.uriFor(pdf);
        Intent view = new Intent(Intent.ACTION_VIEW);
        view.setDataAndType(uri, "application/pdf");
        view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(Intent.createChooser(view, "Apri il PDF con"));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Nessuna app per visualizzare PDF", Toast.LENGTH_LONG).show();
        }
    }

    private void share(boolean whatsapp) {
        File pdf = buildPdf();
        if (pdf == null) return;
        Uri uri = PdfProvider.uriFor(pdf);
        Verbale v = collect();
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("application/pdf");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_SUBJECT, "Verbale di sopralluogo" + (v.numero.isEmpty() ? "" : " n. " + v.numero));
        send.putExtra(Intent.EXTRA_TEXT, "Verbale di sopralluogo"
                + (v.numero.isEmpty() ? "" : " n. " + v.numero)
                + (v.data.isEmpty() ? "" : " del " + v.data));
        send.setClipData(ClipData.newRawUri("", uri));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        if (whatsapp) {
            for (String pkg : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
                Intent wa = new Intent(send).setPackage(pkg);
                if (wa.resolveActivity(getPackageManager()) != null) {
                    try {
                        startActivity(wa);
                        return;
                    } catch (ActivityNotFoundException ignored) {
                    }
                }
            }
            Toast.makeText(this, "WhatsApp non trovato: scegli un'altra app", Toast.LENGTH_LONG).show();
        }
        startActivity(Intent.createChooser(send, "Condividi il verbale"));
    }
}
