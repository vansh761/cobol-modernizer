import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;

public class PackedCalc_loop_a1 {
    private static final BigDecimal MAX = new BigDecimal("99999.99");
    private static final DecimalFormat OUT_FORMAT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator('.');
        symbols.setGroupingSeparator(',');
        OUT_FORMAT = new DecimalFormat("---,---9.99", symbols);
        OUT_FORMAT.setRoundingMode(RoundingMode.UNNECESSARY);
    }

    private static boolean overflow(BigDecimal value) {
        return value.abs().compareTo(MAX) > 0;
    }

    private static String formatOut(BigDecimal value) {
        // value is already scaled to 2 decimal places
        return OUT_FORMAT.format(value);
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

        BigDecimal wsA = new BigDecimal(t1);
        BigDecimal wsB = new BigDecimal(t2);

        // SUM
        BigDecimal wsRes = wsA.add(wsB);
        if (overflow(wsRes)) {
            System.out.println("SUM=OVERFLOW");
        } else {
            wsRes = wsRes.setScale(2, RoundingMode.UNNECESSARY);
            System.out.println("SUM=" + formatOut(wsRes));
        }

        // DIFF
        wsRes = wsA.subtract(wsB);
        if (overflow(wsRes)) {
            System.out.println("DIFF=OVERFLOW");
        } else {
            wsRes = wsRes.setScale(2, RoundingMode.UNNECESSARY);
            System.out.println("DIFF=" + formatOut(wsRes));
        }

        // PROD
        try {
            wsRes = wsA.multiply(wsB).setScale(2, RoundingMode.HALF_UP);
            if (overflow(wsRes)) {
                System.out.println("PROD=OVERFLOW");
            } else {
                System.out.println("PROD=" + formatOut(wsRes));
            }
        } catch (ArithmeticException e) {
            System.out.println("PROD=OVERFLOW");
        }

        // QUOT
        try {
            wsRes = wsA.divide(wsB, 10, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
            if (overflow(wsRes)) {
                System.out.println("QUOT=OVERFLOW");
            } else {
                System.out.println("QUOT=" + formatOut(wsRes));
            }
        } catch (ArithmeticException e) {
            System.out.println("QUOT=OVERFLOW");
        }
    }
}
