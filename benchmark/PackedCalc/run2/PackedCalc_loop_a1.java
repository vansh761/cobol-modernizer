import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

public class PackedCalc_loop_a1 {
    private static final BigDecimal MAX = new BigDecimal("99999.99");
    private static final BigDecimal MIN = new BigDecimal("-99999.99");

    private static boolean overflow(BigDecimal val) {
        return val.compareTo(MAX) > 0 || val.compareTo(MIN) < 0;
    }

    private static String formatOutput(BigDecimal val) {
        // Ensure exactly two decimal places without rounding (already rounded where needed)
        val = val.setScale(2, RoundingMode.UNNECESSARY);
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator('.');
        symbols.setGroupingSeparator(',');
        DecimalFormat df = new DecimalFormat("###,##0.00", symbols);
        df.setRoundingMode(RoundingMode.UNNECESSARY);
        String formatted = df.format(val);
        // Pad on the left with hyphens to reach width 10
        while (formatted.length() < 10) {
            formatted = "-" + formatted;
        }
        return formatted;
    }

    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String line = br.readLine();
        if (line == null) {
            return;
        }
        String[] parts = line.trim().split("\\s+");
        String t1 = parts.length > 0 ? parts[0] : "";
        String t2 = parts.length > 1 ? parts[1] : "";

        BigDecimal a = new BigDecimal(t1);
        BigDecimal b = new BigDecimal(t2);

        // SUM
        try {
            BigDecimal sum = a.add(b);
            if (overflow(sum)) {
                System.out.println("SUM=OVERFLOW");
            } else {
                System.out.println("SUM=" + formatOutput(sum));
            }
        } catch (Exception e) {
            System.out.println("SUM=OVERFLOW");
        }

        // DIFF
        try {
            BigDecimal diff = a.subtract(b);
            if (overflow(diff)) {
                System.out.println("DIFF=OVERFLOW");
            } else {
                System.out.println("DIFF=" + formatOutput(diff));
            }
        } catch (Exception e) {
            System.out.println("DIFF=OVERFLOW");
        }

        // PROD (rounded)
        try {
            BigDecimal prod = a.multiply(b).setScale(2, RoundingMode.HALF_UP);
            if (overflow(prod)) {
                System.out.println("PROD=OVERFLOW");
            } else {
                System.out.println("PROD=" + formatOutput(prod));
            }
        } catch (Exception e) {
            System.out.println("PROD=OVERFLOW");
        }

        // QUOT (rounded)
        try {
            BigDecimal quot = a.divide(b, 2, RoundingMode.HALF_UP);
            if (overflow(quot)) {
                System.out.println("QUOT=OVERFLOW");
            } else {
                System.out.println("QUOT=" + formatOutput(quot));
            }
        } catch (Exception e) {
            System.out.println("QUOT=OVERFLOW");
        }
    }
}
