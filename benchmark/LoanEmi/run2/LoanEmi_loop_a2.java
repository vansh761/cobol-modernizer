import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class LoanEmi_loop_a2 {
    // Width of the edited picture ZZZ,ZZZ,ZZ9.99 (including commas, decimal point)
    private static final int MONEY_TOTAL_WIDTH = 14;

    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String wsLine = br.readLine();
        if (wsLine == null) {
            return;
        }

        // Unstring by spaces (delimited by all spaces)
        String[] parts = wsLine.trim().split("\\s+");
        String wsT1 = parts.length > 0 ? parts[0] : "";
        String wsT2 = parts.length > 1 ? parts[1] : "";
        String wsT3 = parts.length > 2 ? parts[2] : "";

        // MOVE FUNCTION NUMVAL(...) to numeric fields with truncation where required
        BigDecimal wsPrincipal = truncate(new BigDecimal(wsT1), 2); // PIC 9(8)V99
        BigDecimal wsRate = truncate(new BigDecimal(wsT2), 2);      // PIC 99V99
        int wsMonths = Integer.parseInt(wsT3);                     // PIC 9(3)

        BigDecimal wsEmi;
        if (wsRate.compareTo(BigDecimal.ZERO) == 0) {
            // WS-EMI ROUNDED = WS-PRINCIPAL / WS-MONTHS
            wsEmi = wsPrincipal.divide(BigDecimal.valueOf(wsMonths), 2, RoundingMode.HALF_UP);
        } else {
            // WS-R = WS-RATE / 1200  (PIC 9V9(8) -> 1 integer digit, 8 decimals, truncate)
            BigDecimal wsR = truncate(wsRate.divide(BigDecimal.valueOf(1200), 20, RoundingMode.HALF_EVEN), 8);

            // WS-FACTOR = (1 + WS-R) ** WS-MONTHS  (PIC 9(4)V9(8), truncate)
            BigDecimal base = BigDecimal.ONE.add(wsR);
            BigDecimal wsFactor = truncate(base.pow(wsMonths, new MathContext(30, RoundingMode.HALF_EVEN)), 8);

            // WS-EMI ROUNDED = WS-PRINCIPAL * WS-R * WS-FACTOR / (WS-FACTOR - 1)
            BigDecimal numerator = wsPrincipal.multiply(wsR).multiply(wsFactor);
            BigDecimal denominator = wsFactor.subtract(BigDecimal.ONE);
            wsEmi = numerator.divide(denominator, 2, RoundingMode.HALF_UP);
        }

        // WS-TOTAL = WS-EMI * WS-MONTHS  (PIC 9(9)V99, truncate)
        BigDecimal wsTotal = truncate(wsEmi.multiply(BigDecimal.valueOf(wsMonths)), 2);

        // WS-INTEREST = WS-TOTAL - WS-PRINCIPAL (PIC 9(9)V99, truncate)
        BigDecimal wsInterest = truncate(wsTotal.subtract(wsPrincipal), 2);

        // DISPLAY results using edited picture ZZZ,ZZZ,ZZ9.99
        System.out.println("EMI=" + formatMoney(wsEmi));
        System.out.println("TOTAL=" + formatMoney(wsTotal));
        System.out.println("INTEREST=" + formatMoney(wsInterest));
    }

    private static BigDecimal truncate(BigDecimal value, int scale) {
        return value.setScale(scale, RoundingMode.DOWN);
    }

    private static String formatMoney(BigDecimal amount) {
        // Ensure exactly two decimal places
        DecimalFormat df = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        df.setGroupingUsed(true);
        df.setRoundingMode(RoundingMode.DOWN);
        String formatted = df.format(amount);
        // Pad with leading spaces to match picture width
        if (formatted.length() < MONEY_TOTAL_WIDTH) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < MONEY_TOTAL_WIDTH - formatted.length(); i++) {
                sb.append(' ');
            }
            sb.append(formatted);
            formatted = sb.toString();
        }
        return formatted;
    }
}
