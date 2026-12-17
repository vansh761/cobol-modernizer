public class GradeBook_loop_a2 {
    public static void main(String[] args) throws Exception {
        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(System.in));
        String line = br.readLine();
        if (line == null) {
            return;
        }
        String[] tokens = line.trim().split("\\s+");
        String wsT1 = tokens.length > 0 ? tokens[0] : "";
        String wsT2 = tokens.length > 1 ? tokens[1] : "";
        String wsT3 = tokens.length > 2 ? tokens[2] : "";
        int wsS1 = Integer.parseInt(wsT1);
        int wsS2 = Integer.parseInt(wsT2);
        int wsS3 = Integer.parseInt(wsT3);
        int wsSum = wsS1 + wsS2 + wsS3;
        java.math.BigDecimal wsAvg = new java.math.BigDecimal(wsSum)
                .divide(new java.math.BigDecimal(3), 2, java.math.RoundingMode.HALF_UP);
        char wsGrade;
        if (wsAvg.compareTo(new java.math.BigDecimal("90")) >= 0) {
            wsGrade = 'A';
        } else if (wsAvg.compareTo(new java.math.BigDecimal("80")) >= 0) {
            wsGrade = 'B';
        } else if (wsAvg.compareTo(new java.math.BigDecimal("70")) >= 0) {
            wsGrade = 'C';
        } else if (wsAvg.compareTo(new java.math.BigDecimal("60")) >= 0) {
            wsGrade = 'D';
        } else {
            wsGrade = 'F';
        }
        String wsResult;
        if (wsS1 < 40 || wsS2 < 40 || wsS3 < 40) {
            wsResult = "FAIL";
        } else {
            if (wsAvg.compareTo(new java.math.BigDecimal("60")) >= 0) {
                wsResult = "PASS";
            } else {
                wsResult = "FAIL";
            }
        }
        String wsAvgDisp = formatZZ9_99(wsAvg);
        System.out.println("TOTAL=" + String.format("%04d", wsSum));
        System.out.println("AVERAGE=" + wsAvgDisp);
        System.out.println("GRADE=" + wsGrade);
        System.out.println("RESULT=" + wsResult);
    }

    private static String formatZZ9_99(java.math.BigDecimal value) {
        java.math.BigDecimal scaled = value.setScale(2, java.math.RoundingMode.HALF_UP);
        int intPart = scaled.intValue();
        int fraction = scaled.subtract(new java.math.BigDecimal(intPart))
                .movePointRight(2).intValue();
        String intStr = String.format("%03d", intPart);
        StringBuilder intBuilder = new StringBuilder();
        boolean nonZeroSeen = false;
        for (int i = 0; i < intStr.length(); i++) {
            char c = intStr.charAt(i);
            if (!nonZeroSeen && c == '0') {
                intBuilder.append(' ');
            } else {
                nonZeroSeen = true;
                intBuilder.append(c);
            }
        }
        String fracStr = String.format("%02d", fraction);
        return intBuilder.toString() + "." + fracStr;
    }
}
