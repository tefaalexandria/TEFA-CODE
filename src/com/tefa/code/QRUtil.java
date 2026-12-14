package com.tefa.code;

import android.graphics.Bitmap;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.HashMap;
import java.util.Map;

/**
 * TEFA CODE - QR bitmap builder.
 */
public final class QRUtil {

    private QRUtil() {
    }

    /**
     * Renders {@code data} as a crisp QR bitmap.
     *
     * @param data       payload (UTF-8)
     * @param targetSize desired minimum width/height in px
     * @param fg         module colour (ARGB)
     * @param bg         background colour (ARGB)
     */
    public static Bitmap encode(String data, int targetSize, int fg, int bg) {
        try {
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 2);

            BitMatrix matrix = new QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, 0, 0, hints);
            int modules = matrix.getWidth();
            int scale = Math.max(1, targetSize / modules);
            int dim = modules * scale;

            int[] pixels = new int[dim * dim];
            for (int y = 0; y < dim; y++) {
                int row = y * dim;
                int my = y / scale;
                for (int x = 0; x < dim; x++) {
                    pixels[row + x] = matrix.get(x / scale, my) ? fg : bg;
                }
            }

            Bitmap bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888);
            bmp.setPixels(pixels, 0, dim, 0, 0, dim, dim);
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }
}
