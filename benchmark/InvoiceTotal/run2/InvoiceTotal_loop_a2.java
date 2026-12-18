public class InvoiceTotal_loop_a2 {
    public static void main(String[] args) throws Exception {
        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(System.in));
        String line = br.readLine();
        if (line == null) {
            return;
        }
        java.util.StringTokenizer st = new java.util.StringTokenizer(line);
        String t1 = st.hasMoreTokens() ? st.nextToken() : "0";
        String t2 = st.hasMoreTokens() ? st.nextToken() : "0";
        String t3 = st.hasMoreTokens() ? st.nextToken() : "0";
        String t4 = st.hasMoreTokens() ? st.nextToken() : "0";

        java.math.BigDecimal qty = new java.math.BigDecimal(t1);
        java.math.BigDecimal price = new java.math.BigDecimal(t2);
        java.math.BigDecimal discPct = new java.math.BigDecimal(t3);
        java.math.BigDecimal taxPct = new java.math.BigDecimal(t4);

        if (qty.compareTo(new java.math.BigDecimal("100")) >= 0) {
            discPct = discPct.add(new java.math.BigDecimal("5"));
        }

        java.math.BigDecimal subtotal = qty.multiply(price);
        subtotal = subtotal.setScale(2, java.math.RoundingMode.HALF_UP);

        java.math.BigDecimal discount = subtotal.multiply(discPct)
                .divide(new java.math.BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);

        java.math.BigDecimal taxable = subtotal.subtract(discount);
        taxable = taxable.setScale(2, java.math.RoundingMode.HALF_UP);

        java.math.BigDecimal tax = taxable.multiply(taxPct)
                .divide(new java.math.BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);

        java.math.BigDecimal total = taxable.add(tax);
        total = total.setScale(2, java.math.RoundingMode.HALF_UP);

        System.out.println("SUBTOTAL=" + formatMoney(subtotal));
        System.out.println("DISCOUNT=" + formatMoney(discount));
        System.out.println("TAX=" + formatMoney(tax));
        System.out.println("TOTAL=" + formatMoney(total));
    }

    private static String formatMoney(java.math.BigDecimal amount) {
        java.text.DecimalFormat df = new java.text.DecimalFormat("$###,###,##0.00");
        df.setRoundingMode(java.math.RoundingMode.HALF_UP);
        String formatted = df.format(amount);
        int fieldWidth = 14; // width defined by PIC $$$,$$$,$$9.99
        if (formatted.length() < fieldWidth) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < fieldWidth - formatted.length(); i++) {
                sb.append(' ');
            }
            sb.append(formatted);
            return sb.toString();
        } else {
            return formatted;
        }
    }
}
