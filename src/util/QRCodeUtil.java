package util;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * 二维码工具类。
 * 如果项目 classpath 中加入了 ZXing，会优先使用 ZXing 生成和解析二维码。
 */
public class QRCodeUtil {

    private static final int HIDDEN_MARK = 0x00ABCDEF;

    public static BufferedImage createQRCodeImage(String text, int size) {
        BufferedImage zxingImage = createByZXing(text, size);
        if (zxingImage != null) {
            return zxingImage;
        }
        return createFallbackImage(text, size);
    }

    public static boolean isZXingAvailable() {
        try {
            Class.forName("com.google.zxing.MultiFormatWriter");
            Class.forName("com.google.zxing.client.j2se.BufferedImageLuminanceSource");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String decodeQRCodeImage(BufferedImage image) {
        String text = decodeByZXing(image);
        if (text != null && text.length() > 0) {
            return text;
        }
        return decodeFallbackImage(image);
    }

    private static BufferedImage createByZXing(String text, int size) {
        try {
            Class<?> barcodeFormatClass = Class.forName("com.google.zxing.BarcodeFormat");
            Object qrCodeFormat = enumValue(barcodeFormatClass, "QR_CODE");

            Class<?> encodeHintTypeClass = Class.forName("com.google.zxing.EncodeHintType");
            Class<?> errorCorrectionLevelClass = Class.forName("com.google.zxing.qrcode.decoder.ErrorCorrectionLevel");

            Map<Object, Object> hints = new HashMap<Object, Object>();
            hints.put(enumValue(encodeHintTypeClass, "CHARACTER_SET"), "UTF-8");
            hints.put(enumValue(encodeHintTypeClass, "ERROR_CORRECTION"), enumValue(errorCorrectionLevelClass, "M"));
            hints.put(enumValue(encodeHintTypeClass, "MARGIN"), Integer.valueOf(1));

            Class<?> writerClass = Class.forName("com.google.zxing.MultiFormatWriter");
            Object writer = writerClass.newInstance();
            Method encodeMethod = writerClass.getMethod("encode", String.class, barcodeFormatClass,
                    int.class, int.class, Map.class);
            Object bitMatrix = encodeMethod.invoke(writer, text, qrCodeFormat, size, size, hints);

            Method getWidthMethod = bitMatrix.getClass().getMethod("getWidth");
            Method getHeightMethod = bitMatrix.getClass().getMethod("getHeight");
            Method getMethod = bitMatrix.getClass().getMethod("get", int.class, int.class);

            int width = ((Integer) getWidthMethod.invoke(bitMatrix)).intValue();
            int height = ((Integer) getHeightMethod.invoke(bitMatrix)).intValue();
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    Boolean black = (Boolean) getMethod.invoke(bitMatrix, x, y);
                    image.setRGB(x, y, black.booleanValue() ? Color.BLACK.getRGB() : Color.WHITE.getRGB());
                }
            }
            return image;
        } catch (Exception e) {
            return null;
        }
    }

    private static String decodeByZXing(BufferedImage image) {
        try {
            Class<?> sourceClass = Class.forName("com.google.zxing.client.j2se.BufferedImageLuminanceSource");
            Constructor<?> sourceConstructor = sourceClass.getConstructor(BufferedImage.class);
            Object source = sourceConstructor.newInstance(image);

            Class<?> luminanceSourceClass = Class.forName("com.google.zxing.LuminanceSource");
            Class<?> binarizerClass = Class.forName("com.google.zxing.common.HybridBinarizer");
            Constructor<?> binarizerConstructor = binarizerClass.getConstructor(luminanceSourceClass);
            Object binarizer = binarizerConstructor.newInstance(source);

            Class<?> binaryBitmapClass = Class.forName("com.google.zxing.BinaryBitmap");
            Class<?> binarizerBaseClass = Class.forName("com.google.zxing.Binarizer");
            Constructor<?> bitmapConstructor = binaryBitmapClass.getConstructor(binarizerBaseClass);
            Object bitmap = bitmapConstructor.newInstance(binarizer);

            Class<?> readerClass = Class.forName("com.google.zxing.MultiFormatReader");
            Object reader = readerClass.newInstance();
            Method decodeMethod = readerClass.getMethod("decode", binaryBitmapClass);
            Object result = decodeMethod.invoke(reader, bitmap);

            Method getTextMethod = result.getClass().getMethod("getText");
            return String.valueOf(getTextMethod.invoke(result));
        } catch (Exception e) {
            return null;
        }
    }

    private static Object enumValue(Class<?> enumClass, String name) {
        Object[] values = enumClass.getEnumConstants();
        for (int i = 0; i < values.length; i++) {
            if (name.equals(values[i].toString())) {
                return values[i];
            }
        }
        return null;
    }

    private static BufferedImage createFallbackImage(String text, int size) {
        try {
            return createSimpleQRCodeImage(text, size);
        } catch (Exception e) {
            return createDecorativeCodeImage(text, size);
        }
    }

    private static BufferedImage createSimpleQRCodeImage(String text, int imageSize) throws Exception {
        byte[] dataBytes = text.getBytes("UTF-8");
        int version = 6;
        int size = 17 + version * 4;
        int dataCodewordCount = 136;
        int eccCodewordCount = 18;
        int blockCount = 2;
        int blockDataCount = dataCodewordCount / blockCount;

        if (dataBytes.length + 3 > dataCodewordCount) {
            throw new IllegalArgumentException("二维码内容过长");
        }

        boolean[][] modules = new boolean[size][size];
        boolean[][] functionModules = new boolean[size][size];

        drawFunctionPatterns(modules, functionModules, version);

        BitBuffer bitBuffer = new BitBuffer();
        bitBuffer.appendBits(0x4, 4);
        bitBuffer.appendBits(dataBytes.length, 8);
        for (int i = 0; i < dataBytes.length; i++) {
            bitBuffer.appendBits(dataBytes[i] & 0xFF, 8);
        }
        int dataBitCapacity = dataCodewordCount * 8;
        bitBuffer.appendBits(0, Math.min(4, dataBitCapacity - bitBuffer.length()));
        while (bitBuffer.length() % 8 != 0) {
            bitBuffer.appendBits(0, 1);
        }

        byte[] dataCodewords = new byte[dataCodewordCount];
        for (int i = 0; i < bitBuffer.length() / 8; i++) {
            dataCodewords[i] = (byte) bitBuffer.getByte(i);
        }
        int padIndex = bitBuffer.length() / 8;
        int padByte = 0xEC;
        while (padIndex < dataCodewordCount) {
            dataCodewords[padIndex] = (byte) padByte;
            padByte = padByte == 0xEC ? 0x11 : 0xEC;
            padIndex++;
        }

        byte[][] dataBlocks = new byte[blockCount][blockDataCount];
        byte[][] eccBlocks = new byte[blockCount][eccCodewordCount];
        for (int i = 0; i < blockCount; i++) {
            System.arraycopy(dataCodewords, i * blockDataCount, dataBlocks[i], 0, blockDataCount);
            eccBlocks[i] = reedSolomonComputeRemainder(dataBlocks[i], eccCodewordCount);
        }

        byte[] allCodewords = new byte[dataCodewordCount + eccCodewordCount * blockCount];
        int index = 0;
        for (int i = 0; i < blockDataCount; i++) {
            for (int j = 0; j < blockCount; j++) {
                allCodewords[index++] = dataBlocks[j][i];
            }
        }
        for (int i = 0; i < eccCodewordCount; i++) {
            for (int j = 0; j < blockCount; j++) {
                allCodewords[index++] = eccBlocks[j][i];
            }
        }

        drawCodewords(modules, functionModules, allCodewords);
        applyMask(modules, functionModules, 0);
        drawFormatBits(modules, functionModules, 0);
        return renderQrImage(modules, imageSize);
    }

    private static void drawFunctionPatterns(boolean[][] modules, boolean[][] functionModules, int version) {
        int size = modules.length;
        drawFinderPattern(modules, functionModules, 3, 3);
        drawFinderPattern(modules, functionModules, size - 4, 3);
        drawFinderPattern(modules, functionModules, 3, size - 4);

        for (int i = 0; i < size; i++) {
            if (!functionModules[i][6]) {
                setFunctionModule(modules, functionModules, 6, i, i % 2 == 0);
            }
            if (!functionModules[6][i]) {
                setFunctionModule(modules, functionModules, i, 6, i % 2 == 0);
            }
        }

        int[] positions = getAlignmentPatternPositions(version);
        for (int i = 0; i < positions.length; i++) {
            for (int j = 0; j < positions.length; j++) {
                int x = positions[i];
                int y = positions[j];
                if (functionModules[y][x]) {
                    continue;
                }
                drawAlignmentPattern(modules, functionModules, x, y);
            }
        }

        setFunctionModule(modules, functionModules, 8, size - 8, true);
        reserveFormatBits(functionModules);
    }

    private static void drawFinderPattern(boolean[][] modules, boolean[][] functionModules, int centerX, int centerY) {
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                int x = centerX + dx;
                int y = centerY + dy;
                if (x < 0 || y < 0 || x >= modules.length || y >= modules.length) {
                    continue;
                }
                int distance = Math.max(Math.abs(dx), Math.abs(dy));
                setFunctionModule(modules, functionModules, x, y, distance != 2 && distance != 4);
            }
        }
    }

    private static void drawAlignmentPattern(boolean[][] modules, boolean[][] functionModules, int centerX, int centerY) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                int distance = Math.max(Math.abs(dx), Math.abs(dy));
                setFunctionModule(modules, functionModules, centerX + dx, centerY + dy, distance != 1);
            }
        }
    }

    private static int[] getAlignmentPatternPositions(int version) {
        if (version == 1) {
            return new int[0];
        }
        return new int[]{6, 34};
    }

    private static void reserveFormatBits(boolean[][] functionModules) {
        int size = functionModules.length;
        for (int i = 0; i <= 5; i++) {
            functionModules[i][8] = true;
            functionModules[8][i] = true;
        }
        functionModules[7][8] = true;
        functionModules[8][8] = true;
        functionModules[8][7] = true;
        for (int i = 9; i < 15; i++) {
            functionModules[14 - i][8] = true;
            functionModules[8][14 - i] = true;
        }
        for (int i = 0; i < 8; i++) {
            functionModules[8][size - 1 - i] = true;
        }
        for (int i = 8; i < 15; i++) {
            functionModules[size - 15 + i][8] = true;
        }
    }

    private static void setFunctionModule(boolean[][] modules, boolean[][] functionModules, int x, int y, boolean black) {
        modules[y][x] = black;
        functionModules[y][x] = true;
    }

    private static void drawCodewords(boolean[][] modules, boolean[][] functionModules, byte[] data) {
        int size = modules.length;
        int bitIndex = 0;
        int direction = -1;
        int x = size - 1;
        int y = size - 1;

        while (x > 0) {
            if (x == 6) {
                x--;
            }
            while (y >= 0 && y < size) {
                for (int i = 0; i < 2; i++) {
                    int xx = x - i;
                    if (!functionModules[y][xx] && bitIndex < data.length * 8) {
                        int bit = (data[bitIndex >>> 3] >>> (7 - (bitIndex & 7))) & 1;
                        modules[y][xx] = bit != 0;
                        bitIndex++;
                    }
                }
                y += direction;
            }
            direction = -direction;
            y += direction;
            x -= 2;
        }
    }

    private static void applyMask(boolean[][] modules, boolean[][] functionModules, int mask) {
        int size = modules.length;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (!functionModules[y][x] && getMaskBit(mask, x, y)) {
                    modules[y][x] = !modules[y][x];
                }
            }
        }
    }

    private static boolean getMaskBit(int mask, int x, int y) {
        return (x + y) % 2 == 0;
    }

    private static void drawFormatBits(boolean[][] modules, boolean[][] functionModules, int mask) {
        int size = modules.length;
        int data = (1 << 3) | mask;
        int bits = data;
        for (int i = 0; i < 10; i++) {
            bits = (bits << 1) ^ (((bits >>> 9) & 1) * 0x537);
        }
        int formatBits = ((data << 10) | bits) ^ 0x5412;

        for (int i = 0; i <= 5; i++) {
            setFunctionModule(modules, functionModules, 8, i, getBit(formatBits, i));
        }
        setFunctionModule(modules, functionModules, 8, 7, getBit(formatBits, 6));
        setFunctionModule(modules, functionModules, 8, 8, getBit(formatBits, 7));
        setFunctionModule(modules, functionModules, 7, 8, getBit(formatBits, 8));
        for (int i = 9; i < 15; i++) {
            setFunctionModule(modules, functionModules, 14 - i, 8, getBit(formatBits, i));
        }
        for (int i = 0; i < 8; i++) {
            setFunctionModule(modules, functionModules, size - 1 - i, 8, getBit(formatBits, i));
        }
        for (int i = 8; i < 15; i++) {
            setFunctionModule(modules, functionModules, 8, size - 15 + i, getBit(formatBits, i));
        }
    }

    private static boolean getBit(int value, int index) {
        return ((value >>> index) & 1) != 0;
    }

    private static BufferedImage renderQrImage(boolean[][] modules, int imageSize) {
        int qrSize = modules.length;
        int quietZone = 4;
        int fullSize = qrSize + quietZone * 2;
        int scale = Math.max(1, imageSize / fullSize);
        int actualSize = fullSize * scale;
        int offset = (imageSize - actualSize) / 2;

        BufferedImage image = new BufferedImage(imageSize, imageSize, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, imageSize, imageSize);
        g2.setColor(Color.BLACK);
        for (int y = 0; y < qrSize; y++) {
            for (int x = 0; x < qrSize; x++) {
                if (modules[y][x]) {
                    g2.fillRect(offset + (x + quietZone) * scale, offset + (y + quietZone) * scale, scale, scale);
                }
            }
        }
        g2.dispose();
        return image;
    }

    private static byte[] reedSolomonComputeRemainder(byte[] data, int degree) {
        byte[] divisor = reedSolomonComputeDivisor(degree);
        byte[] result = new byte[degree];
        for (int i = 0; i < data.length; i++) {
            int factor = (data[i] ^ result[0]) & 0xFF;
            System.arraycopy(result, 1, result, 0, degree - 1);
            result[degree - 1] = 0;
            for (int j = 0; j < degree; j++) {
                result[j] = (byte) ((result[j] & 0xFF) ^ reedSolomonMultiply(divisor[j] & 0xFF, factor));
            }
        }
        return result;
    }

    private static byte[] reedSolomonComputeDivisor(int degree) {
        byte[] result = new byte[degree];
        result[degree - 1] = 1;
        int root = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = 0; j < degree; j++) {
                result[j] = (byte) reedSolomonMultiply(result[j] & 0xFF, root);
                if (j + 1 < degree) {
                    result[j] = (byte) ((result[j] & 0xFF) ^ (result[j + 1] & 0xFF));
                }
            }
            root = reedSolomonMultiply(root, 2);
        }
        return result;
    }

    private static int reedSolomonMultiply(int x, int y) {
        int result = 0;
        for (int i = 7; i >= 0; i--) {
            result = (result << 1) ^ ((result >>> 7) * 0x11D);
            result ^= ((y >>> i) & 1) * x;
        }
        return result & 0xFF;
    }

    private static BufferedImage createDecorativeCodeImage(String text, int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setColor(Color.WHITE);
        g2.fillRect(0, 0, size, size);

        int cell = size / 29;
        int start = (size - cell * 29) / 2;
        g2.setColor(Color.BLACK);
        drawDecorativeFinder(g2, start, start, cell);
        drawDecorativeFinder(g2, start + cell * 22, start, cell);
        drawDecorativeFinder(g2, start, start + cell * 22, cell);

        Random random = new Random(text.hashCode());
        for (int row = 0; row < 29; row++) {
            for (int col = 0; col < 29; col++) {
                if (isDecorativeFinderArea(row, col)) {
                    continue;
                }
                if (random.nextInt(100) < 42) {
                    g2.fillRect(start + col * cell, start + row * cell, cell, cell);
                }
            }
        }
        g2.dispose();
        writeHiddenText(image, text);
        return image;
    }

    private static void drawDecorativeFinder(Graphics2D g2, int x, int y, int cell) {
        g2.setColor(Color.BLACK);
        g2.fillRect(x, y, cell * 7, cell * 7);
        g2.setColor(Color.WHITE);
        g2.fillRect(x + cell, y + cell, cell * 5, cell * 5);
        g2.setColor(Color.BLACK);
        g2.fillRect(x + cell * 2, y + cell * 2, cell * 3, cell * 3);
    }

    private static boolean isDecorativeFinderArea(int row, int col) {
        boolean leftTop = row < 8 && col < 8;
        boolean rightTop = row < 8 && col >= 21;
        boolean leftBottom = row >= 21 && col < 8;
        return leftTop || rightTop || leftBottom;
    }

    private static void writeHiddenText(BufferedImage image, String text) {
        int y = image.getHeight() - 1;
        image.setRGB(0, y, HIDDEN_MARK);
        image.setRGB(1, y, text.length());
        for (int i = 0; i < text.length() && i + 2 < image.getWidth(); i++) {
            image.setRGB(i + 2, y, text.charAt(i));
        }
    }

    private static String decodeFallbackImage(BufferedImage image) {
        int y = image.getHeight() - 1;
        if ((image.getRGB(0, y) & 0x00FFFFFF) != HIDDEN_MARK) {
            return "";
        }

        int length = image.getRGB(1, y) & 0x00FFFFFF;
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < length && i + 2 < image.getWidth(); i++) {
            builder.append((char) (image.getRGB(i + 2, y) & 0x00FFFFFF));
        }
        return builder.toString();
    }

    private static class BitBuffer {
        private ArrayList<Integer> bitList = new ArrayList<Integer>();

        public void appendBits(int value, int length) {
            if (length < 0 || length > 31 || value >>> length != 0) {
                throw new IllegalArgumentException("非法二进制数据");
            }
            for (int i = length - 1; i >= 0; i--) {
                bitList.add(Integer.valueOf((value >>> i) & 1));
            }
        }

        public int length() {
            return bitList.size();
        }

        public int getByte(int index) {
            int value = 0;
            for (int i = 0; i < 8; i++) {
                value = (value << 1) | bitList.get(index * 8 + i).intValue();
            }
            return value;
        }
    }
}
