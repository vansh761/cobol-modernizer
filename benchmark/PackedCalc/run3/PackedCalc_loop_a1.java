import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;

public class PackedCalc_loop_a1 {
    private static final BigDecimal MAX_VALUE = new BigDecimal("99999.99");
    private static final DecimalFormat DISPLAY_FORMAT;

    static {
        DISPLAY_FORMAT = new DecimalFormat("###,##0.00");
        DISPLAY_FORMAT.setRoundingMode(RoundingMode.HALF_UP);
        DISPLAY_FORMAT.setGroupingUsed(true);
    }

    private static String formatOutput(BigDecimal value) {
        String formatted = DISPLAY_FORMAT.format(value);
        // Pad to total width of 10 characters (as per picture "---,---9.99")
        if (formatted.length() < 10) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 10 - formatted.length(); i++) {
                sb.append(' ');
            }
            sb.append(formatted);
            formatted = sb.toString();
        }
        return formatted;
    }

    private static boolean isOverflow(BigDecimal value) {
        return value.abs().compareTo(MAX_VALUE) > 0;
    }

    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String line = br.readLine();
        if (line == null) {
            return;
        }

        // Unstring by spaces
        String[] parts = line.trim().split("\\s+");
        String wsT1 = parts.length > 0 ? parts[0] : "";
        String wsT2 = parts.length > 1 ? parts[1] : "";

        // Compute WS-A and WS-B
        BigDecimal wsA = new BigDecimal(wsT1);
        BigDecimal wsB = new BigDecimal(wsT2);

        // SUM
        try {
            BigDecimal sum = wsA.add(wsB).setScale(2, RoundingMode.DOWN);
            if (isOverflow(sum)) {
                System.out.println("SUM=OVERFLOW");
            } else {
                System.out.println("SUM=" + formatOutput(sum));
            }
        } catch (Exception e) {
            System.out.println("SUM=OVERFLOW");
        }

        // DIFF
        try {
            BigDecimal diff = wsA.subtract(wsB).setScale(2, RoundingMode.DOWN);
            if (isOverflow(diff)) {
                System.out.println("DIFF=OVERFLOW");
            } else {
                System.out.println("DIFF=" + formatOutput(diff));
            }
        } catch (Exception e) {
            System.out.println("DIFF=OVERFLOW");
        }

        // PROD (rounded)
        try {
            BigDecimal prod = wsA.multiply(wsB).setScale(2, RoundingMode.HALF_UP);
            if (isOverflow(prod)) {
                System.out.println("PROD=OVERFLOW");
            } else {
                System.out.println("PROD=" + formatOutput(prod));
            }
        } catch (Exception e) {
            System.out.println("PROD=OVERFLOW");
        }

        // QUOT (rounded)
        try {
            if (wsB.compareTo(BigDecimal.ZERO) == 0) {
                throw new ArithmeticException("Division by zero");
            }
            BigDecimal quot = wsA.divide(wsB, 2, RoundingMode.HALF_UP);
            if (isOverflow(quot)) {
                System.out.println("QUOT=OVERFLOW");
            } else {
                System.out.println("QUOT=" + formatOutput(quot));
            }
        } catch (Exception e) {
            System.out.println("QUOT=OVERFLOW");
        }
    }
}
