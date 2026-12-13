package io.freemytv;

import android.graphics.Paint;
import android.graphics.Path;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** The words of the big centered clock, shared by the home screen and the video screensaver. */
final class ClockLines {
    private ClockLines() {}

    private static boolean portuguese(Locale locale) {
        return locale.getLanguage().equals("pt");
    }

    /** The weekday in capitals; in Portuguese without its "-feira". */
    static String day(long now) {
        Locale locale = Ui.locale();
        String day = new SimpleDateFormat("EEEE", locale).format(new Date(now));
        if (portuguese(locale) && day.indexOf('-') > 0) day = day.substring(0, day.indexOf('-'));
        return day.toUpperCase(locale);
    }

    static String date(long now) {
        Locale locale = Ui.locale();
        return new SimpleDateFormat(portuguese(locale) ? "d 'de' MMMM, yyyy" : "d MMMM, yyyy", locale).format(new Date(now)).toUpperCase(locale);
    }

    static String time(long now) {
        return "- " + Ui.clock(now) + " -";
    }

    /** The weekday's stencil letters, `cap` tall and centered on 0; in the clock's font where the stencil lacks one. */
    static Path dayPath(String day, float cap, Paint clock) {
        if (StencilText.has(day)) return StencilText.path(day, cap);
        Paint p = new Paint(clock);
        p.setTextSize(cap * 1.35f);
        p.setTextAlign(Paint.Align.LEFT);
        Path path = new Path();
        p.getTextPath(day, 0, day.length(), -p.measureText(day) / 2, 0, path);
        return path;
    }
}
