package it.verbale.sopralluogo;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Disegna il verbale su una pagina A4, ricalcando il modulo Word v03. */
public class PdfBuilder {

    private static final int PAGE_W = 595, PAGE_H = 842; // A4 in punti
    private static final float L = 54f, R = 541f, W = R - L;
    private static final int BLUE = Color.rgb(31, 56, 100);
    private static final int GREY_FILL = Color.rgb(232, 234, 240);
    private static final int BORDER = Color.rgb(90, 90, 90);
    private static final int TEXT = Color.rgb(20, 20, 20);

    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint();
    private Canvas c;

    public PdfBuilder() {
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(0.6f);
        border.setColor(BORDER);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(GREY_FILL);
    }

    private static TextPaint tp(float size, int style, int color) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create(Typeface.SANS_SERIF, style));
        p.setTextSize(size);
        p.setColor(color);
        return p;
    }

    public void write(Verbale v, File out) throws IOException {
        PdfDocument doc = new PdfDocument();
        PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create());
        c = page.getCanvas();
        float y = 46f;

        // Intestazione
        y = text("VERBALE DI SOPRALLUOGO", L, y, W, tp(16f, Typeface.BOLD, BLUE), Layout.Alignment.ALIGN_CENTER);
        y = text("Verifica della temperatura ambiente a seguito di segnalazione di disconfort termico",
                L, y + 1, W, tp(8.5f, Typeface.BOLD_ITALIC, TEXT), Layout.Alignment.ALIGN_CENTER);
        y += 8;

        float[] four = {L, L + 100, L + 245, L + 328, R};
        y = row4(y, four, "Verbale n.", v.numero, "Data sopralluogo", v.data, false);

        y = section("1. Ubicazione dell'ambiente", y + 10);
        y = row4(y, four, "Padiglione", v.padiglione, "Piano", v.piano, false);
        y = row4(y, four, "Reparto / Servizio", v.reparto, "Locale (n° e/o destinazione)", v.locale, false);

        y = section("2. Personale presente", y + 10);
        y = row4(y, four, "Manutentore", v.manutentore, "Ditta", v.ditta, true);

        y = section("3. Strumento di misura", y + 10);
        y = row4(y, four, "Tipo / modello", v.strumentoTipo, "Matricola", v.strumentoMatricola, false);

        // 4. Misura rilevata
        y = section("4. Misura rilevata", y + 10);
        float[] m = {L, L + 123, L + 246, R};
        float hh = 18f;
        TextPaint head = tp(7.5f, Typeface.BOLD, TEXT);
        String[] heads = {"Temperatura aria interna", "Valore di riferimento", "Punto di misura (posizione e altezza)"};
        for (int i = 0; i < 3; i++) {
            RectF r = new RectF(m[i], y, m[i + 1], y + hh);
            c.drawRect(r, fill);
            c.drawRect(r, border);
            cell(heads[i], r, head, Layout.Alignment.ALIGN_CENTER, true);
        }
        y += hh;
        float bh = 92f;
        TextPaint big = tp(15f, Typeface.BOLD, TEXT);
        TextPaint norm = tp(8.5f, Typeface.NORMAL, TEXT);
        String[] vals = {valoreGradi(v.temperatura), valoreGradi(v.riferimento)};
        for (int i = 0; i < 2; i++) {
            RectF r = new RectF(m[i], y, m[i + 1], y + bh);
            c.drawRect(r, border);
            cell(vals[i], r, big, Layout.Alignment.ALIGN_CENTER, true);
        }
        RectF pm = new RectF(m[2], y, m[3], y + bh);
        c.drawRect(pm, border);
        cellTop(v.puntoMisura, pm, norm);
        y += bh + 12;

        // Esito
        TextPaint esitoB = tp(8.5f, Typeface.BOLD, TEXT);
        TextPaint esitoN = tp(8.5f, Typeface.NORMAL, TEXT);
        float base = y + 9;
        c.drawText("Esito:", L, base, esitoB);
        float x = L + esitoB.measureText("Esito: ") + 2;
        x = checkbox(x, base, Boolean.TRUE.equals(v.conforme), "temperatura conforme al valore di riferimento", esitoN);
        checkbox(x + 18, base, Boolean.FALSE.equals(v.conforme), "temperatura non conforme", esitoN);
        y = base + 10;

        // 5. Firme
        y = section("5. Firme", y + 8);
        float mid = L + W / 2f;
        RectF h1 = new RectF(L, y, mid, y + hh), h2 = new RectF(mid, y, R, y + hh);
        for (RectF r : new RectF[]{h1, h2}) {
            c.drawRect(r, fill);
            c.drawRect(r, border);
        }
        TextPaint headF = tp(8.5f, Typeface.BOLD, TEXT);
        cell("Il tecnico manutentore", h1, headF, Layout.Alignment.ALIGN_CENTER, true);
        cell("L'occupante / referente dell'ambiente", h2, headF, Layout.Alignment.ALIGN_CENTER, true);
        y += hh;
        float fh = 118f;
        firma(new RectF(L, y, mid, y + fh), v.nomeTecnico, v.firmaTecnico);
        firma(new RectF(mid, y, R, y + fh), v.nomeOccupante, v.firmaOccupante);
        y += fh + 4;

        y = text("La firma dell'occupante attesta la presenza al rilievo e la presa visione del valore misurato; "
                        + "Eventuali osservazioni vanno riportate in seguito.",
                L, y, W, tp(6.5f, Typeface.ITALIC, Color.rgb(90, 90, 90)), Layout.Alignment.ALIGN_NORMAL);

        // Osservazioni (facoltative)
        if (!TextUtils.isEmpty(v.osservazioni.trim())) {
            y = section("Osservazioni", y + 10);
            TextPaint op = tp(8.5f, Typeface.NORMAL, TEXT);
            StaticLayout sl = layout(v.osservazioni.trim(), op, (int) (W - 10), Layout.Alignment.ALIGN_NORMAL);
            float maxH = 790f - y;
            float boxH = Math.min(Math.max(sl.getHeight() + 10, 40f), maxH);
            RectF r = new RectF(L, y, R, y + boxH);
            c.drawRect(r, border);
            c.save();
            c.clipRect(r);
            c.translate(L + 5, y + 5);
            sl.draw(c);
            c.restore();
        }

        // Piè di pagina
        TextPaint foot = tp(7f, Typeface.NORMAL, Color.rgb(140, 140, 140));
        String ft = "Verbale di sopralluogo – verifica temperatura ambiente     Pag. 1 di 1";
        c.drawText(ft, R - foot.measureText(ft), 812f, foot);

        doc.finishPage(page);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            doc.writeTo(fos);
        } finally {
            doc.close();
        }
    }

    private static String valoreGradi(String s) {
        s = s == null ? "" : s.trim();
        return s.isEmpty() ? "________ °C" : s.replace('.', ',') + " °C";
    }

    private static StaticLayout layout(String s, TextPaint p, int width, Layout.Alignment a) {
        return StaticLayout.Builder.obtain(s, 0, s.length(), p, Math.max(1, width))
                .setAlignment(a).setIncludePad(false).build();
    }

    /** Testo libero a capo; restituisce la y sotto il testo. */
    private float text(String s, float x, float y, float w, TextPaint p, Layout.Alignment a) {
        StaticLayout sl = layout(s, p, (int) w, a);
        c.save();
        c.translate(x, y);
        sl.draw(c);
        c.restore();
        return y + sl.getHeight();
    }

    private float section(String title, float y) {
        y = text(title, L, y, W, tp(10f, Typeface.BOLD, BLUE), Layout.Alignment.ALIGN_NORMAL);
        Paint line = new Paint();
        line.setColor(BLUE);
        line.setStrokeWidth(0.8f);
        c.drawLine(L, y + 2, R, y + 2, line);
        return y + 6;
    }

    private void cell(String s, RectF r, TextPaint p, Layout.Alignment a, boolean vCenter) {
        if (s == null) s = "";
        StaticLayout sl = layout(s, p, (int) (r.width() - 8), a);
        float ty = vCenter ? r.top + (r.height() - sl.getHeight()) / 2f : r.top + 4;
        c.save();
        c.clipRect(r);
        c.translate(r.left + 4, ty);
        sl.draw(c);
        c.restore();
    }

    private void cellTop(String s, RectF r, TextPaint p) {
        cell(s, r, p, Layout.Alignment.ALIGN_NORMAL, false);
    }

    /** Riga a 4 colonne: etichetta grigia | valore | etichetta grigia | valore. */
    private float row4(float y, float[] x, String l1, String v1, String l2, String v2, boolean boldV2) {
        TextPaint lab = tp(7.5f, Typeface.BOLD, TEXT);
        TextPaint val = tp(8.5f, Typeface.NORMAL, TEXT);
        TextPaint valB = tp(8.5f, Typeface.BOLD, TEXT);
        float h = 20f;
        String[] all = {l1, v1, l2, v2};
        for (int i = 0; i < 4; i++) {
            TextPaint p = (i % 2 == 0) ? lab : (i == 3 && boldV2 ? valB : val);
            StaticLayout sl = layout(all[i] == null ? "" : all[i], p, (int) (x[i + 1] - x[i] - 8), Layout.Alignment.ALIGN_NORMAL);
            h = Math.max(h, sl.getHeight() + 8);
        }
        for (int i = 0; i < 4; i++) {
            RectF r = new RectF(x[i], y, x[i + 1], y + h);
            if (i % 2 == 0) c.drawRect(r, fill);
            c.drawRect(r, border);
            TextPaint p = (i % 2 == 0) ? lab : (i == 3 && boldV2 ? valB : val);
            cell(all[i], r, p, Layout.Alignment.ALIGN_NORMAL, true);
        }
        return y + h;
    }

    private float checkbox(float x, float base, boolean checked, String label, TextPaint p) {
        float s = 8f;
        RectF box = new RectF(x, base - s, x + s, base);
        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
        bp.setStyle(Paint.Style.STROKE);
        bp.setStrokeWidth(0.8f);
        bp.setColor(TEXT);
        c.drawRect(box, bp);
        if (checked) {
            bp.setStrokeWidth(1.2f);
            c.drawLine(box.left + 1.5f, box.top + 1.5f, box.right - 1.5f, box.bottom - 1.5f, bp);
            c.drawLine(box.right - 1.5f, box.top + 1.5f, box.left + 1.5f, box.bottom - 1.5f, bp);
        }
        x += s + 4;
        c.drawText(label, x, base, p);
        return x + p.measureText(label);
    }

    private void firma(RectF r, String nome, String firmaPath) {
        c.drawRect(r, border);
        TextPaint p = tp(8.5f, Typeface.NORMAL, TEXT);
        TextPaint pb = tp(8.5f, Typeface.BOLD, TEXT);
        float x = r.left + 6;
        float y1 = r.top + 30;
        c.drawText("Nome e cognome:", x, y1, p);
        float nx = x + p.measureText("Nome e cognome: ");
        String n = nome == null ? "" : nome;
        CharSequence nn = TextUtils.ellipsize(n, pb, r.right - 6 - nx, TextUtils.TruncateAt.END);
        c.drawText(nn, 0, nn.length(), nx, y1, pb);

        float y2 = r.top + 88;
        c.drawText("Firma:", x, y2, p);
        if (firmaPath != null && new File(firmaPath).exists()) {
            Bitmap b = BitmapFactory.decodeFile(firmaPath);
            if (b != null) {
                RectF area = new RectF(x + p.measureText("Firma: ") + 4, r.top + 44, r.right - 8, r.bottom - 8);
                float scale = Math.min(area.width() / b.getWidth(), area.height() / b.getHeight());
                float bw = b.getWidth() * scale, bh = b.getHeight() * scale;
                RectF dst = new RectF(area.left, area.bottom - bh - (area.height() - bh) / 2f,
                        area.left + bw, area.bottom - (area.height() - bh) / 2f);
                Paint ip = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                c.drawBitmap(b, null, dst, ip);
            }
        }
    }
}
