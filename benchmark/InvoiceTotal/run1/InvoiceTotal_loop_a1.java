public class InvoiceTotal_loop_a1 {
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

        int qty = new java.math.BigDecimal(t1).intValueExact();
        java.math.BigDecimal price = new java.math.BigDecimal(t2);
        java.math.BigDecimal discPct = new java.math.BigDecimal(t3);
        java.math.BigDecimal taxPct = new java.math.BigDecimal(t4);

        if (qty >= 100) {
            discPct = discPct.add(java.math.BigDecimal.valueOf(5));
        }

        java.math.BigDecimal bdQty = java.math.BigDecimal.valueOf(qty);
        java.math.BigDecimal subtotal = bdQty.multiply(price)
                .setScale(2, java.math.RoundingMode.HALF_UP);

        java.math.BigDecimal discount = subtotal.multiply(discPct)
                .divide(java.math.BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);

        java.math.BigDecimal taxable = subtotal.subtract(discount)
                .setScale(2, java.math.RoundingMode.HALF_UP);

        java.math.BigDecimal tax = taxable.multiply(taxPct)
                .divide(java.math.BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);

        java.math.BigDecimal total = taxable.add(tax)
                .setScale(2, java.math.RoundingMode.HALF_UP);

        java.text.DecimalFormat df = new java.text.DecimalFormat("$$$,$$$,$$0.00",
                java.text.DecimalFormatSymbols.getInstance(java.util.Locale.US));
        df.setGroupingUsed(true);

        System.out.println("SUBTOTAL=" + df.format(subtotal));
        System.out.println("DISCOUNT=" + df.format(discount));
        System.out.println("TAX=" + df.format(tax));
        System.out.println("TOTAL=" + df.format(total));
    }
}
