import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;

public class TestQR {

    static class Src extends LuminanceSource {
        private final byte[] lum; private final int w, h;
        Src(byte[] lum, int w, int h) { super(w, h); this.lum = lum; this.w = w; this.h = h; }
        public byte[] getMatrix() { return lum; }
        public byte[] getRow(int y, byte[] row) {
            if (row == null || row.length < w) row = new byte[w];
            System.arraycopy(lum, y * w, row, 0, w);
            return row;
        }
    }

    static BitMatrix encode(String data) throws Exception {
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 2);
        return new QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, 0, 0, hints);
    }

    static BufferedImage render(BitMatrix m, int scale) {
        int dim = m.getWidth() * scale;
        BufferedImage img = new BufferedImage(dim, dim, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < dim; y++)
            for (int x = 0; x < dim; x++)
                img.setRGB(x, y, m.get(x / scale, y / scale) ? 0xFF0A1224 : 0xFFFFFFFF);
        return img;
    }

    static String decode(BufferedImage img) throws Exception {
        int w = img.getWidth(), h = img.getHeight();
        byte[] lum = new byte[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
                lum[y * w + x] = (byte) ((r * 299 + g * 587 + b * 114) / 1000);
            }
        BinaryBitmap bb = new BinaryBitmap(new HybridBinarizer(new Src(lum, w, h)));
        return new QRCodeReader().decode(bb, new HashMap<>()).getText();
    }

    public static void main(String[] args) throws Exception {
        String vcard = "BEGIN:VCARD\nVERSION:3.0\nN:أحمد توفيق;;;;\nFN:أحمد توفيق\n"
                + "ORG:مكتب محاسبة\nTEL;TYPE=CELL:01012345678\nEMAIL;TYPE=INTERNET:a@tefa.com\n"
                + "ADR;TYPE=WORK:;;القاهرة، مصر;;;;\nNOTE:عميل مميز\nEND:VCARD";
        String wifi = "WIFI:T:WPA;S:TEFA_5G;P:Pass@1234;;";
        String text = "TEFA CODE — https://tefa.example.com — 01012345678";

        String[] cases = {text, vcard, wifi, "مرحبا بكم في TEFA CODE"};
        String[] names = {"text", "vcard", "wifi", "arabic"};

        int ok = 0;
        for (int i = 0; i < cases.length; i++) {
            BitMatrix m = encode(cases[i]);
            BufferedImage img = render(m, 12);
            String got = decode(img);
            boolean pass = got.equals(cases[i]);
            System.out.println((pass ? "PASS " : "FAIL ") + names[i]
                    + "  modules=" + m.getWidth() + "  chars=" + cases[i].length());
            if (!pass) System.out.println("  expected: " + cases[i] + "\n  got: " + got);
            if (pass) ok++;
            ImageIO.write(img, "png", new File("/tmp/qr_" + names[i] + ".png"));
        }
        System.out.println("RESULT " + ok + "/" + cases.length);
    }
}
