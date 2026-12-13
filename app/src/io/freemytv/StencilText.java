package io.freemytv;

import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;

final class StencilText {
    private static final float CUT = 0.06f;
    private static final float GAP = 0.5f;
    private static final float STROKE = 0.17f;
    private static final Path[] PATHS = new Path[256];
    private static final float[] WIDTHS = new float[256];

    static {
        add('A', 0.94f, "M 0.07 1 L 0.47 0.06 L 0.87 1", "-0.05 0.66 0.45 0.66");
        add('B', 0.82f, "M 0 0.085 L 0.5 0.085 C 0.65 0.085 0.72 0.16 0.72 0.28 C 0.72 0.41 0.65 0.49 0.5 0.49 L 0.28 0.49 M 0.5 0.49 C 0.67 0.49 0.735 0.57 0.735 0.7 C 0.735 0.84 0.67 0.915 0.5 0.915 L 0.085 0.915 L 0.085 0.27", "");
        add('C', 0.9f, "M 0.86 0.21 C 0.76 0.12 0.64 0.085 0.5 0.085 C 0.25 0.085 0.085 0.26 0.085 0.5 C 0.085 0.74 0.25 0.915 0.5 0.915 C 0.64 0.915 0.76 0.88 0.86 0.79", "-0.05 0.82 0.36 0.6");
        add('D', 0.92f, "M 0 0.085 L 0.42 0.085 C 0.67 0.085 0.835 0.25 0.835 0.5 C 0.835 0.75 0.67 0.915 0.42 0.915 L 0.085 0.915 L 0.085 0.27", "");
        add('E', 0.74f, "M 0 0.085 L 0.74 0.085 M 0 0.5 L 0.6 0.5 M 0 0.915 L 0.74 0.915", "");
        add('F', 0.74f, "M 0 0.085 L 0.74 0.085 M 0.085 1 L 0.085 0.5 L 0.6 0.5", "");
        add('G', 0.95f, "M 0.86 0.21 C 0.76 0.12 0.64 0.085 0.5 0.085 C 0.25 0.085 0.085 0.26 0.085 0.5 C 0.085 0.74 0.25 0.915 0.5 0.915 C 0.72 0.915 0.865 0.8 0.865 0.54 L 0.52 0.54", "-0.05 0.82 0.36 0.6");
        add('I', STROKE, "M 0.085 0 L 0.085 1", "-0.1 0.36 0.27 0.2");
        add('M', 1.06f, "M 0.085 1 L 0.085 0.33 M 0.04 0 L 0.53 0.7 L 1.02 0 M 0.975 0.33 L 0.975 1", "");
        add('N', 0.86f, "M 0.085 1 L 0.085 0.33 M 0.07 0 L 0.775 0.94 M 0.775 0 L 0.775 0.7", "");
        add('O', 1.0f, "M 0.5 0.085 C 0.75 0.085 0.915 0.25 0.915 0.5 C 0.915 0.75 0.75 0.915 0.5 0.915 C 0.25 0.915 0.085 0.75 0.085 0.5 C 0.085 0.25 0.25 0.085 0.5 0.085 Z", "0.0 1.0 0.4 0.6 ; 0.6 0.4 1.0 0.0");
        add('Q', 1.0f, "M 0.5 0.085 C 0.75 0.085 0.915 0.25 0.915 0.5 C 0.915 0.75 0.75 0.915 0.5 0.915 C 0.25 0.915 0.085 0.75 0.085 0.5 C 0.085 0.25 0.25 0.085 0.5 0.085 Z M 0.6 0.6 L 1 1", "0.0 1.0 0.4 0.6");
        add('R', 0.86f, "M 0 0.085 L 0.5 0.085 C 0.69 0.085 0.775 0.18 0.775 0.32 C 0.775 0.46 0.69 0.55 0.5 0.55 L 0.3 0.55 M 0.46 0.55 L 0.8 1 M 0.085 1 L 0.085 0.27", "");
        add('S', 0.8f, "M 0.78 0.085 L 0.3 0.085 C 0.15 0.085 0.085 0.15 0.085 0.29 C 0.085 0.43 0.15 0.5 0.3 0.5 L 0.5 0.5 C 0.65 0.5 0.715 0.57 0.715 0.71 C 0.715 0.85 0.65 0.915 0.5 0.915 L 0.02 0.915", "0.48 0.36 0.32 0.64");
        add('T', 0.84f, "M 0 0.085 L 0.84 0.085 M 0.42 0.27 L 0.42 1", "");
        add('U', 0.86f, "M 0.085 0 L 0.085 0.52 C 0.085 0.78 0.22 0.915 0.43 0.915 C 0.64 0.915 0.775 0.78 0.775 0.52 L 0.775 0", "0.62 0.36 1.0 0.2");
        add('X', 0.9f, "M 0.08 0 L 0.82 1 M 0.82 0 L 0.56 0.35 M 0.34 0.65 L 0.08 1", "");
        add((char) 193, 0.94f, "M 0.07 1 L 0.47 0.06 L 0.87 1 M 0.42 -0.1 L 0.6 -0.28", "-0.05 0.66 0.45 0.66");
        add((char) 199, 0.9f, "M 0.86 0.21 C 0.76 0.12 0.64 0.085 0.5 0.085 C 0.25 0.085 0.085 0.26 0.085 0.5 C 0.085 0.74 0.25 0.915 0.5 0.915 C 0.64 0.915 0.76 0.88 0.86 0.79 M 0.54 1.06 L 0.42 1.25", "-0.05 0.82 0.36 0.6");
    }

    private StencilText() {
    }

    static boolean has(String str) {
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) >= 256 || PATHS[str.charAt(i)] == null) {
                return false;
            }
        }
        return !str.isEmpty();
    }

    static Path path(String str, float f) {
        float f2 = -0.5f;
        for (int i = 0; i < str.length(); i++) {
            f2 += WIDTHS[str.charAt(i)] + GAP;
        }
        Path path = new Path();
        float f3 = (-f2) / 2.0f;
        for (int i2 = 0; i2 < str.length(); i2++) {
            path.addPath(PATHS[str.charAt(i2)], f3, -1.0f);
            f3 += WIDTHS[str.charAt(i2)] + GAP;
        }
        Matrix matrix = new Matrix();
        matrix.setScale(f, f);
        path.transform(matrix);
        return path;
    }

    private static void add(char c, float f, String str, String str2) {
        Path pathOutline = outline(str, STROKE);
        if (!str2.isEmpty()) {
            for (String str3 : str2.split(";")) {
                String[] strArrSplit = str3.trim().split(" ");
                pathOutline.op(outline("M " + strArrSplit[0] + " " + strArrSplit[1] + " L " + strArrSplit[2] + " " + strArrSplit[3], CUT), Path.Op.DIFFERENCE);
            }
        }
        Matrix matrix = new Matrix();
        matrix.setScale(0.01f, 0.01f);
        pathOutline.transform(matrix);
        PATHS[c] = pathOutline;
        WIDTHS[c] = f;
    }

    private static Path outline(String str, float f) {
        Path path = new Path();
        Path path2 = new Path();
        String[] strArrSplit = str.split(" ");
        int i = 0;
        while (i < strArrSplit.length) {
            switch (strArrSplit[i++]) {
                case "C":
                    path.cubicTo(at(strArrSplit[i]), at(strArrSplit[i + 1]), at(strArrSplit[i + 2]), at(strArrSplit[i + 3]), at(strArrSplit[i + 4]), at(strArrSplit[i + 5]));
                    i += 6;
                    break;
                case "L":
                    path.lineTo(at(strArrSplit[i]), at(strArrSplit[i + 1]));
                    i += 2;
                    break;
                case "M":
                    path.moveTo(at(strArrSplit[i]), at(strArrSplit[i + 1]));
                    i += 2;
                    break;
                default:
                    path.close();
            }
        }
        Paint paint = new Paint();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(f * 100.0f);
        paint.setStrokeMiter(3.0f);
        paint.getFillPath(path, path2);
        path2.op(path2, Path.Op.UNION);
        return path2;
    }

    private static float at(String str) {
        return Float.parseFloat(str) * 100.0f;
    }
}
