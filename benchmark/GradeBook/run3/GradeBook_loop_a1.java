import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class GradeBook_loop_a1 {
    public static void main(String[] args) throws Exception {
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        String wsLine = br.readLine();
        if (wsLine == null) {
            wsLine = "";
        }

        // UNSTRING WS-LINE DELIMITED BY ALL SPACE INTO WS-T1 WS-T2 WS-T3
        String[] tokens = wsLine.trim().split("\\s+");
        String wsT1 = tokens.length > 0 ? tokens[0] : "";
        String wsT2 = tokens.length > 1 ? tokens[1] : "";
        String wsT3 = tokens.length > 2 ? tokens[2] : "";

        // MOVE FUNCTION NUMVAL(WS-T1) TO WS-S1 etc.
        int wsS1 = wsT1.isEmpty() ? 0 : Integer.parseInt(wsT1);
        int wsS2 = wsT2.isEmpty() ? 0 : Integer.parseInt(wsT2);
        int wsS3 = wsT3.isEmpty() ? 0 : Integer.parseInt(wsT3);

        // COMPUTE WS-SUM = WS-S1 + WS-S2 + WS-S3
        int wsSum = wsS1 + wsS2 + wsS3;

        // COMPUTE WS-AVG ROUNDED = WS-SUM / 3
        BigDecimal wsAvg = new BigDecimal(wsSum)
                .divide(new BigDecimal(3), 2, RoundingMode.HALF_UP); // PIC 9(3)V99, rounded

        // EVALUATE TRUE for grade
        char wsGrade;
        if (wsAvg.compareTo(new BigDecimal("90")) >= 0) {
            wsGrade = 'A';
        } else if (wsAvg.compareTo(new BigDecimal("80")) >= 0) {
            wsGrade = 'B';
        } else if (wsAvg.compareTo(new BigDecimal("70")) >= 0) {
            wsGrade = 'C';
        } else if (wsAvg.compareTo(new BigDecimal("60")) >= 0) {
            wsGrade = 'D';
        } else {
            wsGrade = 'F';
        }

        // Determine RESULT
        String wsResult;
        if (wsS1 < 40 || wsS2 < 40 || wsS3 < 40) {
            wsResult = "FAIL";
        } else {
            if (wsAvg.compareTo(new BigDecimal("60")) >= 0) {
                wsResult = "PASS";
            } else {
                wsResult = "FAIL";
            }
        }

        // MOVE WS-AVG TO WS-AVG-DISP (PIC ZZ9.99)
        int intPart = wsAvg.intValue(); // integer part
        int decimalPart = wsAvg.subtract(new BigDecimal(intPart))
                .movePointRight(2)
                .intValue();
        String wsAvgDisp = String.format("%3d.%02d", intPart, decimalPart); // leading spaces for Z

        // DISPLAY statements
        String totalStr = String.format("%04d", wsSum); // PIC 9(4) with leading zeros
        System.out.println("TOTAL=" + totalStr);
        System.out.println("AVERAGE=" + wsAvgDisp);
        System.out.println("GRADE=" + wsGrade);
        System.out.println("RESULT=" + wsResult);
    }
}
