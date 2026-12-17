import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class PackedCalc_loop_a4 {
    private static final BigDecimal MAX = new BigDecimal("99999.99");
    private static final BigDecimal MIN = new BigDecimal("-99999.99");
    private static final int OUT_WIDTH = 10; // length of picture "---,---9.99"

    private static boolean overflow(BigDecimal v) {
        return v.compareTo(MAX) > 0 || v.compareTo(MIN) < 0;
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
        // Ensure exactly two decimal places, rounding not needed here because v is already rounded/truncated
        String str = v.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
        return leftPad(str, OUT_WIDTH);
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

        // Compute A and B
        BigDecimal wsA = new BigDecimal(wsT1);
        BigDecimal wsB = new BigDecimal(wsT2);

        // SUM
        BigDecimal wsRes = wsA.add(wsB);
        if (overflow(wsRes)) {
            System.out.println("SUM=OVERFLOW");
        } else {
            wsRes = wsRes.setScale(2, RoundingMode.DOWN);
            System.out.println("SUM=" + formatOut(wsRes));
        }

        // DIFF
        wsRes = wsA.subtract(wsB);
        if (overflow(wsRes)) {
            System.out.println("DIFF=OVERFLOW");
        } else {
            wsRes = wsRes.setScale(2, RoundingMode.DOWN);
            System.out.println("DIFF=" + formatOut(wsRes));
        }

        // PROD (rounded)
        wsRes = wsA.multiply(wsB);
        wsRes = wsRes.setScale(2, RoundingMode.HALF_UP);
        if (overflow(wsRes)) {
            System.out.println("PROD=OVERFLOW");
        } else {
            System.out.println("PROD=" + formatOut(wsRes));
        }

        // QUOT (rounded)
        try {
            wsRes = wsA.divide(wsB, 2, RoundingMode.HALF_UP);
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
