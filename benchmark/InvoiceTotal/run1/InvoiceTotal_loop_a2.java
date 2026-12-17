import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.StringTokenizer;

public class InvoiceTotal_loop_a2 {
    private static final int PICTURE_LENGTH = 14; // length of "$$$,$$$,$$9.99"

    private static String formatMoney(BigDecimal amount) {
        DecimalFormat df = new DecimalFormat("$###,###,##0.00",
                DecimalFormatSymbols.getInstance(java.util.Locale.US));
        df.setGroupingUsed(true);
        df.setRoundingMode(RoundingMode.DOWN); // amount already rounded/truncated
        String formatted = df.format(amount);
        // left‑pad with spaces to picture length
        if (formatted.length() < PICTURE_LENGTH) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < PICTURE_LENGTH - formatted.length(); i++) {
                sb.append(' ');
            }
            sb.append(formatted);
            return sb.toString();
        }
        return formatted;
    }

    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String line = br.readLine();
        if (line == null) {
            return;
        }
        StringTokenizer st = new StringTokenizer(line);
        String t1 = st.hasMoreTokens() ? st.nextToken() : "0";
        String t2 = st.hasMoreTokens() ? st.nextToken() : "0";
        String t3 = st.hasMoreTokens() ? st.nextToken() : "0";
        String t4 = st.hasMoreTokens() ? st.nextToken() : "0";

        int qty = new BigDecimal(t1).intValueExact();
        BigDecimal price = new BigDecimal(t2);
        BigDecimal discPct = new BigDecimal(t3);
        BigDecimal taxPct = new BigDecimal(t4);

        if (qty >= 100) {
            discPct = discPct.add(BigDecimal.valueOf(5));
        }

        // SUBTOTAL = qty * price, then truncate to 2 decimal places (no rounding)
        BigDecimal subtotal = BigDecimal.valueOf(qty).multiply(price)
                .setScale(2, RoundingMode.DOWN);

        // DISCOUNT = subtotal * discPct / 100, rounded to 2 decimal places
        BigDecimal discount = subtotal.multiply(discPct)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        // TAXABLE = subtotal - discount (exact to 2 decimals)
        BigDecimal taxable = subtotal.subtract(discount)
                .setScale(2, RoundingMode.DOWN);

        // TAX = taxable * taxPct / 100, rounded to 2 decimal places
        BigDecimal tax = taxable.multiply(taxPct)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        // TOTAL = taxable + tax, then truncate to 2 decimal places (no rounding)
        BigDecimal total = taxable.add(tax)
                .setScale(2, RoundingMode.DOWN);

        System.out.println("SUBTOTAL=" + formatMoney(subtotal));
        System.out.println("DISCOUNT=" + formatMoney(discount));
        System.out.println("TAX=" + formatMoney(tax));
        System.out.println("TOTAL=" + formatMoney(total));
    }
}
