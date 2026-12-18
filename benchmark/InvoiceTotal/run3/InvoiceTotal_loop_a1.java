import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public class InvoiceTotal_loop_a1 {
    private static final int MONEY_WIDTH = 14; // width of picture $$$,$$$,$$9.99

    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String wsLine = br.readLine();
        if (wsLine == null) {
            return;
        }

        // Unstring by spaces into four fields
        String[] parts = wsLine.trim().split("\\s+");
        String wsT1 = parts.length > 0 ? parts[0] : "0";
        String wsT2 = parts.length > 1 ? parts[1] : "0";
        String wsT3 = parts.length > 2 ? parts[2] : "0";
        String wsT4 = parts.length > 3 ? parts[3] : "0";

        // Move numeric values
        int wsQty = Integer.parseInt(wsT1);
        BigDecimal wsPrice = new BigDecimal(wsT2);
        BigDecimal wsDiscPct = new BigDecimal(wsT3);
        BigDecimal wsTaxPct = new BigDecimal(wsT4);

        // IF WS-QTY >= 100 ADD 5 TO WS-DISC-PCT
        if (wsQty >= 100) {
            wsDiscPct = wsDiscPct.add(BigDecimal.valueOf(5));
        }

        // COMPUTE WS-SUBTOTAL = WS-QTY * WS-PRICE (truncated to 2 decimals)
        BigDecimal wsSubtotal = BigDecimal.valueOf(wsQty).multiply(wsPrice)
                .setScale(2, RoundingMode.DOWN);

        // COMPUTE WS-DISCOUNT ROUNDED = WS-SUBTOTAL * WS-DISC-PCT / 100
        BigDecimal wsDiscount = wsSubtotal.multiply(wsDiscPct)
                .divide(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        // COMPUTE WS-TAXABLE = WS-SUBTOTAL - WS-DISCOUNT
        BigDecimal wsTaxable = wsSubtotal.subtract(wsDiscount);

        // COMPUTE WS-TAX ROUNDED = WS-TAXABLE * WS-TAX-PCT / 100
        BigDecimal wsTax = wsTaxable.multiply(wsTaxPct)
                .divide(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        // COMPUTE WS-TOTAL = WS-TAXABLE + WS-TAX (truncated to 2 decimals)
        BigDecimal wsTotal = wsTaxable.add(wsTax)
                .setScale(2, RoundingMode.DOWN);

        // DISPLAY results with edited money picture
        System.out.println("SUBTOTAL=" + formatMoney(wsSubtotal));
        System.out.println("DISCOUNT=" + formatMoney(wsDiscount));
        System.out.println("TAX=" + formatMoney(wsTax));
        System.out.println("TOTAL=" + formatMoney(wsTotal));
    }

    private static String formatMoney(BigDecimal amount) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.US);
        nf.setGroupingUsed(true);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        String formatted = nf.format(amount);
        // Pad left to match picture width
        if (formatted.length() < MONEY_WIDTH) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < MONEY_WIDTH - formatted.length(); i++) {
                sb.append(' ');
            }
            sb.append(formatted);
            formatted = sb.toString();
        }
        return formatted;
    }
}
