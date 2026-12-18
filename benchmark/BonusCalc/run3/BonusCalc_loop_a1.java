import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class BonusCalc_loop_a1 {
    private static final int DISPLAY_INTEGER_WIDTH = 7; // total integer positions in picture ZZZZZZ9

    public static void main(String[] args) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String inputLine = reader.readLine();
        if (inputLine == null) {
            return;
        }

        // Unstring by space: first token is salary display, second token is years
        String[] parts = inputLine.trim().split("\\s+", 2);
        String salaryDisplayInput = parts.length > 0 ? parts[0] : "";
        String yearsToken = parts.length > 1 ? parts[1] : "0";

        // Convert salary display to numeric value (NUMVAL equivalent)
        BigDecimal wsSalary = new BigDecimal(salaryDisplayInput.trim()).setScale(2, RoundingMode.UNNECESSARY);
        int wsYears = Integer.parseInt(yearsToken.trim());

        // Determine bonus rate
        BigDecimal wsBonusRate;
        if (wsYears < 2) {
            wsBonusRate = new BigDecimal("0.020");
        } else if (wsYears < 5) {
            wsBonusRate = new BigDecimal("0.050");
        } else if (wsYears < 10) {
            wsBonusRate = new BigDecimal("0.100");
        } else {
            if (wsSalary.compareTo(new BigDecimal("1000000")) > 0) {
                wsBonusRate = new BigDecimal("0.120");
            } else {
                wsBonusRate = new BigDecimal("0.150");
            }
        }

        // Compute bonus amount rounded to 2 decimal places
        BigDecimal wsBonusAmount = wsSalary.multiply(wsBonusRate)
                .setScale(2, RoundingMode.HALF_UP);

        // Compute total pay rounded to 2 decimal places
        BigDecimal wsTotalPay = wsSalary.add(wsBonusAmount)
                .setScale(2, RoundingMode.HALF_UP);

        // Prepare display strings using edited picture ZZZZZZ9.99
        String wsSalaryDisplay = formatDisplay(wsSalary);
        String wsBonusDisplay = formatDisplay(wsBonusAmount);
        String wsTotalDisplay = formatDisplay(wsTotalPay);

        // Output
        System.out.println("SALARY=" + wsSalaryDisplay);
        System.out.println("BONUS=" + wsBonusDisplay);
        System.out.println("TOTAL=" + wsTotalDisplay);
    }

    private static String formatDisplay(BigDecimal value) {
        // Ensure exactly two decimal places
        BigDecimal scaled = value.setScale(2, RoundingMode.UNNECESSARY);
        String plain = scaled.toPlainString(); // e.g., "12345.67"
        int dotIndex = plain.indexOf('.');
        String intPart = dotIndex >= 0 ? plain.substring(0, dotIndex) : plain;
        String fracPart = dotIndex >= 0 ? plain.substring(dotIndex + 1) : "00";

        // Pad integer part with spaces to width 7 (leading blanks for zeros)
        String paddedInt = leftPadSpaces(intPart, DISPLAY_INTEGER_WIDTH);

        return paddedInt + "." + fracPart;
    }

    private static String leftPadSpaces(String s, int width) {
        if (s.length() >= width) {
            return s;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = s.length(); i < width; i++) {
            sb.append(' ');
        }
        sb.append(s);
        return sb.toString();
    }
}
