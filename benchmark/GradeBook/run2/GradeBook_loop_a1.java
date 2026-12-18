import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class GradeBook_loop_a1 {
    public static void main(String[] args) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String wsLine = reader.readLine();
        if (wsLine == null) {
            wsLine = "";
        }

        // Unstring by spaces into three tokens
        String[] parts = wsLine.trim().split("\\s+");
        String wsT1 = parts.length > 0 ? parts[0] : "";
        String wsT2 = parts.length > 1 ? parts[1] : "";
        String wsT3 = parts.length > 2 ? parts[2] : "";

        // Convert to numeric values
        int wsS1 = wsT1.isEmpty() ? 0 : Integer.parseInt(wsT1);
        int wsS2 = wsT2.isEmpty() ? 0 : Integer.parseInt(wsT2);
        int wsS3 = wsT3.isEmpty() ? 0 : Integer.parseInt(wsT3);

        // Compute sum
        int wsSum = wsS1 + wsS2 + wsS3;

        // Compute average rounded to two decimal places
        BigDecimal sumBD = new BigDecimal(wsSum);
        BigDecimal wsAvg = sumBD.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);

        // Determine grade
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

        // Determine result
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

        // Move WS-AVG to WS-AVG-DISP (PIC ZZ9.99)
        int intPart = wsAvg.setScale(0, RoundingMode.DOWN).intValue();
        int fraction = wsAvg.subtract(new BigDecimal(intPart))
                .multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
        String wsAvgDisp = String.format("%3d.%02d", intPart, fraction);

        // DISPLAY statements
        String wsSumStr = String.format("%04d", wsSum);
        System.out.println("TOTAL=" + wsSumStr);
        System.out.println("AVERAGE=" + wsAvgDisp);
        System.out.println("GRADE=" + wsGrade);
        System.out.println("RESULT=" + wsResult);
    }
}
