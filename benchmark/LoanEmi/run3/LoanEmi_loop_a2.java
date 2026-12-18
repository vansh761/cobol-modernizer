import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;

public class LoanEmi_loop_a2 {
    private static final MathContext MC = new MathContext(40, RoundingMode.HALF_UP);
    private static final DecimalFormat MONEY_FORMAT;
    static {
        MONEY_FORMAT = new DecimalFormat("###,###,##0.00");
        MONEY_FORMAT.setRoundingMode(RoundingMode.HALF_UP);
    }

    private static String formatMoney(BigDecimal value) {
        String formatted = MONEY_FORMAT.format(value);
        // Picture ZZZ,ZZZ,ZZ9.99 is 14 characters wide
        return String.format("%14s", formatted);
    }

    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String wsLine = br.readLine();
        if (wsLine == null) {
            return;
        }

        // Unstring by spaces into three tokens
        String[] parts = wsLine.trim().split("\\s+");
        String wsT1 = parts.length > 0 ? parts[0] : "";
        String wsT2 = parts.length > 1 ? parts[1] : "";
        String wsT3 = parts.length > 2 ? parts[2] : "";

        // Move NUMVAL equivalents with appropriate scale and truncation
        BigDecimal wsPrincipal = new BigDecimal(wsT1).setScale(2, RoundingMode.DOWN);
        BigDecimal wsRate = new BigDecimal(wsT2).setScale(2, RoundingMode.DOWN);
        int wsMonths = Integer.parseInt(wsT3);

        BigDecimal wsEmi;
        if (wsRate.compareTo(BigDecimal.ZERO) == 0) {
            // ROUNDED to 2 decimal places
            wsEmi = wsPrincipal.divide(BigDecimal.valueOf(wsMonths), 2, RoundingMode.HALF_UP);
        } else {
            // WS-R = WS-RATE / 1200  (scale 8, truncation)
            BigDecimal wsR = wsRate.divide(new BigDecimal("1200"), 8, RoundingMode.DOWN);

            // WS-FACTOR = (1 + WS-R) ** WS-MONTHS  (scale 8, truncation)
            BigDecimal base = BigDecimal.ONE.add(wsR);
            BigDecimal wsFactor = base.pow(wsMonths, MC).setScale(8, RoundingMode.DOWN);

            // WS-EMI = WS-PRINCIPAL * WS-R * WS-FACTOR / (WS-FACTOR - 1)  (scale 2, rounded)
            BigDecimal numerator = wsPrincipal.multiply(wsR).multiply(wsFactor);
            BigDecimal denominator = wsFactor.subtract(BigDecimal.ONE);
            wsEmi = numerator.divide(denominator, 2, RoundingMode.HALF_UP);
        }

        // WS-TOTAL = WS-EMI * WS-MONTHS (scale 2, truncation)
        BigDecimal wsTotal = wsEmi.multiply(BigDecimal.valueOf(wsMonths)).setScale(2, RoundingMode.DOWN);

        // WS-INTEREST = WS-TOTAL - WS-PRINCIPAL (scale 2, truncation)
        BigDecimal wsInterest = wsTotal.subtract(wsPrincipal).setScale(2, RoundingMode.DOWN);

        System.out.println("EMI=" + formatMoney(wsEmi));
        System.out.println("TOTAL=" + formatMoney(wsTotal));
        System.out.println("INTEREST=" + formatMoney(wsInterest));
    }
}
