package it.verbale.sopralluogo;

import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

/** Da Android 15 le app vanno a schermo intero: evita che barre di sistema e tastiera coprano i contenuti. */
final class Insets {
    private Insets() {
    }

    static void applySystemBarsPadding(View v) {
        if (Build.VERSION.SDK_INT < 30) return;
        final int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        v.setOnApplyWindowInsetsListener((view, insets) -> {
            android.graphics.Insets s = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            view.setPadding(l + s.left, t + s.top, r + s.right, b + s.bottom);
            return WindowInsets.CONSUMED;
        });
        v.requestApplyInsets();
    }
}
