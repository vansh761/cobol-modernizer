import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.Scanner;

public class LoanEmi_loop_a1 {

    private static final int MONEY_PICTURE_WIDTH = 14; // ZZZ,ZZZ,ZZ9.99 length

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        String line = scanner.hasNextLine() ? scanner.nextLine() : "";
        scanner.close();

        String[] parts = line.trim().split("\\s+");
        String wsT1 = parts.length > 0 ? parts[0] : "0";
        String wsT2 = parts.length > 1 ? parts[1] : "0";
        String wsT3 = parts.length > 2 ? parts[2] : "0";

        // WS-PRINCIPAL PIC 9(8)V99  -> scale 2, truncate extra decimals
        BigDecimal wsPrincipal = truncate(new BigDecimal(wsT1), 2);
        // WS-RATE PIC 99V99 -> scale 2, truncate extra decimals
        BigDecimal wsRate = truncate(new BigDecimal(wsT2), 2);
        // WS-MONTHS PIC 9(3) -> integer
        int wsMonths = Integer.parseInt(wsT3);

        BigDecimal wsEmi;
        if (wsRate.compareTo(BigDecimal.ZERO) == 0) {
            // WS-EMI ROUNDED = WS-PRINCIPAL / WS-MONTHS
            wsEmi = wsPrincipal.divide(BigDecimal.valueOf(wsMonths), 2, RoundingMode.HALF_UP);
        } else {
            // WS-R = WS-RATE / 1200  (scale 8, truncate)
            BigDecimal wsR = truncate(wsRate.divide(BigDecimal.valueOf(1200), 20, RoundingMode.HALF_UP), 8);
            // WS-FACTOR = (1 + WS-R) ** WS-MONTHS (scale 8, truncate)
            BigDecimal base = BigDecimal.ONE.add(wsR);
            BigDecimal wsFactor = truncate(pow(base, wsMonths, 20), 8);
            // WS-EMI ROUNDED = WS-PRINCIPAL * WS-R * WS-FACTOR / (WS-FACTOR - 1)
            BigDecimal numerator = wsPrincipal.multiply(wsR).multiply(wsFactor);
            BigDecimal denominator = wsFactor.subtract(BigDecimal.ONE);
            wsEmi = numerator.divide(denominator, 2, RoundingMode.HALF_UP);
        }

        // WS-TOTAL = WS-EMI * WS-MONTHS (scale 2, truncate)
        BigDecimal wsTotal = truncate(wsEmi.multiply(BigDecimal.valueOf(wsMonths)), 2);
        // WS-INTEREST = WS-TOTAL - WS-PRINCIPAL (scale 2, truncate)
        BigDecimal wsInterest = truncate(wsTotal.subtract(wsPrincipal), 2);

        // Display results using edited picture ZZZ,ZZZ,ZZ9.99
        System.out.println("EMI=" + " " + formatMoney(wsEmi));
        System.out.println("TOTAL=" + " " + formatMoney(wsTotal));
        System.out.println("INTEREST=" + " " + formatMoney(wsInterest));
    }

    // Truncate (round toward zero) to given scale
    private static BigDecimal truncate(BigDecimal value, int scale) {
        return value.setScale(scale, RoundingMode.DOWN);
    }

    // Power with sufficient precision, result not rounded here
    private static BigDecimal pow(BigDecimal base, int exponent, int precision) {
        MathContext mc = new MathContext(precision, RoundingMode.HALF_UP);
        BigDecimal result = BigDecimal.ONE;
        for (int i = 0; i < exponent; i++) {
            result = result.multiply(base, mc);
        }
        return result;
    }

    // Format according to picture ZZZ,ZZZ,ZZ9.99 (14 characters, leading spaces)
    private static String formatMoney(BigDecimal amount) {
        DecimalFormat df = new DecimalFormat("###,###,##0.00");
        df.setRoundingMode(RoundingMode.DOWN);
        String formatted = df.format(amount);
        if (formatted.length() < MONEY_PICTURE_WIDTH) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < MONEY_PICTURE_WIDTH - formatted.length(); i++) {
                sb.append(' ');
            }
            sb.append(formatted);
            formatted = sb.toString();
        }
        return formatted;
    }
}
