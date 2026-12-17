import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Locale;

public class PackedCalc_loop_a3 {
    private static final BigDecimal MAX = new BigDecimal("99999.99");
    private static final int OUT_WIDTH = 10; // length of picture "---,---9.99"

    private static boolean overflow(BigDecimal v) {
        return v.abs().compareTo(MAX) > 0;
    }

    private static String leftPad(String s, int totalWidth) {
        int pads = totalWidth - s.length();
        if (pads <= 0) {
            return s;
        }
        StringBuilder sb = new StringBuilder(totalWidth);
        for (int i = 0; i < pads; i++) {
            sb.append(' ');
        }
        sb.append(s);
        return sb.toString();
    }

    private static String formatOut(BigDecimal v) {
        boolean negative = v.signum() <
