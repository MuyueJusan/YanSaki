package top.yansaki.shed.cardm3;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.Inflater;

/**
 * Pure Java PNG character-card codec:
 *  - Reads tEXt / zTXt / iTXt chunks (priority: ccv3 > chara > ccv2) and decodes base64 UTF-8 JSON.
 *  - Strips old chara/ccv3/ccv2 chunks and injects a fresh CRC32 tEXt chunk before IEND.
 *  - Converts arbitrary image bytes to PNG or draws an M3 Expressive 400x600 placeholder card.
 */
public final class PngCardCodec {

    private static final byte[] PNG_SIG = new byte[] {
        (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    };

    private PngCardCodec() { }

    public static boolean isPng(byte[] data) {
        if (data == null || data.length < 8) return false;
        for (int i = 0; i < 8; i++) {
            if (data[i] != PNG_SIG[i]) return false;
        }
        return true;
    }

    public static String extractCardJson(byte[] png) throws IOException {
        if (!isPng(png)) throw new IOException("非有效的 PNG 文件");
        Map<String, String> found = new HashMap<String, String>();
        int off = 8;
        while (off + 12 <= png.length) {
            int len = readIntBE(png, off);
            if (len < 0 || off + 12 + len > png.length) break;
            String type = new String(png, off + 4, 4, StandardCharsets.ISO_8859_1);
            int dStart = off + 8;
            int dEnd = dStart + len;
            if ("tEXt".equals(type) || "zTXt".equals(type) || "iTXt".equals(type)) {
                int nul = indexOfZero(png, dStart, dEnd);
                if (nul > dStart) {
                    String kw = new String(png, dStart, nul - dStart, StandardCharsets.ISO_8859_1);
                    if ("ccv3".equals(kw) || "chara".equals(kw) || "ccv2".equals(kw)) {
                        String val = decodeTextChunk(type, png, nul + 1, dEnd);
                        if (val != null && !val.isEmpty()) {
                            found.put(kw, val);
                        }
                    }
                }
            }
            if ("IEND".equals(type)) break;
            off = dEnd + 4;
        }
        String rawB64 = found.get("ccv3");
        if (rawB64 == null) rawB64 = found.get("chara");
        if (rawB64 == null) rawB64 = found.get("ccv2");
        if (rawB64 == null || rawB64.trim().isEmpty()) {
            throw new IOException("该 PNG 文件不含 chara 或 ccv3 数据块");
        }
        byte[] decoded = Base64.decode(rawB64.replaceAll("\\s+", ""), Base64.DEFAULT);
        return new String(decoded, StandardCharsets.UTF_8);
    }

    private static String decodeTextChunk(String type, byte[] data, int start, int end) throws IOException {
        if (start >= end) return "";
        if ("tEXt".equals(type)) {
            return new String(data, start, end - start, StandardCharsets.ISO_8859_1);
        }
        if ("zTXt".equals(type)) {
            if (start + 1 >= end) return "";
            // compression method byte at start (must be 0)
            byte[] inflated = inflateBytes(data, start + 1, end - (start + 1));
            return new String(inflated, StandardCharsets.ISO_8859_1);
        }
        if ("iTXt".equals(type)) {
            if (start + 2 >= end) return "";
            int compFlag = data[start] & 0xFF;
            int p = start + 2; // skip compFlag + compMethod
            int langEnd = indexOfZero(data, p, end);
            if (langEnd < 0) return "";
            int transEnd = indexOfZero(data, langEnd + 1, end);
            if (transEnd < 0) return "";
            int textStart = transEnd + 1;
            if (textStart >= end) return "";
            if (compFlag == 1) {
                byte[] inflated = inflateBytes(data, textStart, end - textStart);
                return new String(inflated, StandardCharsets.UTF_8);
            }
            return new String(data, textStart, end - textStart, StandardCharsets.UTF_8);
        }
        return "";
    }

    private static byte[] inflateBytes(byte[] src, int off, int len) throws IOException {
        Inflater inf = new Inflater();
        try {
            inf.setInput(src, off, len);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            while (!inf.finished()) {
                int n = inf.inflate(buf);
                if (n <= 0) {
                    if (inf.needsInput() || inf.needsDictionary()) break;
                } else {
                    bos.write(buf, 0, n);
                }
            }
            return bos.toByteArray();
        } catch (Exception e) {
            throw new IOException("PNG 压缩文本解压失败: " + e.getMessage());
        } finally {
            inf.end();
        }
    }

    public static byte[] injectCardChunk(byte[] png, String keyword, String jsonText) throws IOException {
        if (!isPng(png)) throw new IOException("底图非有效的 PNG 文件");
        ByteArrayOutputStream out = new ByteArrayOutputStream(png.length + jsonText.length() * 2);
        out.write(PNG_SIG);

        byte[] newChunk = buildTextChunk(keyword, jsonText);
        int off = 8;
        boolean inserted = false;
        while (off + 12 <= png.length) {
            int len = readIntBE(png, off);
            if (len < 0 || off + 12 + len > png.length) break;
            String type = new String(png, off + 4, 4, StandardCharsets.ISO_8859_1);
            int dStart = off + 8;
            int dEnd = dStart + len;
            int wholeLen = 12 + len;

            if ("IEND".equals(type)) {
                if (!inserted) {
                    out.write(newChunk);
                    inserted = true;
                }
                out.write(png, off, wholeLen);
                break;
            }
            boolean drop = false;
            if ("tEXt".equals(type) || "zTXt".equals(type) || "iTXt".equals(type)) {
                int nul = indexOfZero(png, dStart, dEnd);
                if (nul > dStart) {
                    String kw = new String(png, dStart, nul - dStart, StandardCharsets.ISO_8859_1);
                    if ("chara".equals(kw) || "ccv3".equals(kw) || "ccv2".equals(kw)) {
                        drop = true;
                    }
                }
            }
            if (!drop) {
                out.write(png, off, wholeLen);
            }
            off = dEnd + 4;
        }
        if (!inserted) {
            out.write(newChunk);
        }
        return out.toByteArray();
    }

    private static byte[] buildTextChunk(String keyword, String jsonText) throws IOException {
        byte[] kw = keyword.getBytes(StandardCharsets.ISO_8859_1);
        byte[] b64 = Base64.encodeToString(jsonText.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP)
                .getBytes(StandardCharsets.ISO_8859_1);
        int dataLen = kw.length + 1 + b64.length;
        byte[] chunk = new byte[12 + dataLen];
        writeIntBE(chunk, 0, dataLen);
        chunk[4] = 't';
        chunk[5] = 'E';
        chunk[6] = 'X';
        chunk[7] = 't';
        System.arraycopy(kw, 0, chunk, 8, kw.length);
        chunk[8 + kw.length] = 0;
        System.arraycopy(b64, 0, chunk, 9 + kw.length, b64.length);

        CRC32 crc = new CRC32();
        crc.update(chunk, 4, 4 + dataLen);
        writeIntBE(chunk, 8 + dataLen, (int) crc.getValue());
        return chunk;
    }

    public static byte[] ensurePngBytes(byte[] avatarBytes, String cardName, String specLabel) throws IOException {
        if (avatarBytes != null && avatarBytes.length > 0) {
            if (isPng(avatarBytes)) return avatarBytes;
            Bitmap bmp = BitmapFactory.decodeByteArray(avatarBytes, 0, avatarBytes.length);
            if (bmp != null) {
                try {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
                    return bos.toByteArray();
                } finally {
                    bmp.recycle();
                }
            }
        }
        return generatePlaceholderPng(cardName, specLabel);
    }

    public static byte[] generatePlaceholderPng(String cardName, String specLabel) {
        int w = 400;
        int h = 600;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0, 0, w, h,
                new int[] { Color.parseColor("#006874"), Color.parseColor("#5B53A8"), Color.parseColor("#B9446E") },
                null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, bg);

        Paint card = new Paint(Paint.ANTI_ALIAS_FLAG);
        card.setColor(Color.argb(46, 255, 255, 255));
        c.drawRoundRect(new RectF(28, 36, w - 28, h - 36), 44, 44, card);

        Paint badgeBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        badgeBg.setColor(Color.parseColor("#9EEFFD"));
        c.drawRoundRect(new RectF(56, 68, 176, 114), 24, 24, badgeBg);

        Paint badgeTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
        badgeTxt.setColor(Color.parseColor("#001F24"));
        badgeTxt.setTextSize(22f);
        badgeTxt.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        c.drawText(specLabel == null || specLabel.isEmpty() ? "V2 CARD" : specLabel.toUpperCase(),
                76, 99, badgeTxt);

        String title = (cardName == null || cardName.trim().isEmpty()) ? "未命名角色" : cardName.trim();
        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(42f);
        titlePaint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        if (title.length() > 10) title = title.substring(0, 10) + "…";
        c.drawText(title, 56, h / 2f + 10, titlePaint);

        Paint foot = new Paint(Paint.ANTI_ALIAS_FLAG);
        foot.setColor(Color.argb(215, 255, 255, 255));
        foot.setTextSize(20f);
        c.drawText("YanSaki Character Studio", 56, h - 78, foot);

        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
            return bos.toByteArray();
        } finally {
            bmp.recycle();
        }
    }

    private static int indexOfZero(byte[] a, int start, int end) {
        for (int i = start; i < end; i++) {
            if (a[i] == 0) return i;
        }
        return -1;
    }

    private static int readIntBE(byte[] a, int off) {
        return ((a[off] & 0xFF) << 24)
                | ((a[off + 1] & 0xFF) << 16)
                | ((a[off + 2] & 0xFF) << 8)
                | (a[off + 3] & 0xFF);
    }

    private static void writeIntBE(byte[] a, int off, int v) {
        a[off] = (byte) ((v >>> 24) & 0xFF);
        a[off + 1] = (byte) ((v >>> 16) & 0xFF);
        a[off + 2] = (byte) ((v >>> 8) & 0xFF);
        a[off + 3] = (byte) (v & 0xFF);
    }
}
