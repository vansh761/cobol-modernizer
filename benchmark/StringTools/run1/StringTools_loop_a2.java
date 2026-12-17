public class StringTools_loop_a2 {
    public static void main(String[] args) throws Exception {
        java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(System.in));
        String inputLine = reader.readLine();
        if (inputLine == null) {
            inputLine = "";
        }
        // Simulate COBOL PIC X(40) truncation
        String wsLine = inputLine.length() > 40 ? inputLine.substring(0, 40) : inputLine;
        // TRIM leading and trailing spaces
        String wsText = wsLine.trim();
        int wsLen = wsText.length(); // PIC 99
        // Upper case (move to WS-UPPER which is X(40) padded with spaces)
        String wsUpper = wsText.toUpperCase();
        // Reverse (move to WS-REV which is X(40) padded with spaces)
        String wsRev = new StringBuilder(wsText).reverse().toString();
        // Count vowels in WS-UPPER (only within used length)
        int wsVowels = 0;
        for (int i = 0; i < wsUpper.length(); i++) {
            char c = wsUpper.charAt(i);
            if (c == 'A' || c == 'E' || c == 'I' || c == 'O' || c == 'U') {
                wsVowels++;
            }
        }
        // Dashed version: replace spaces with hyphens within the used length
        StringBuilder wsDashedBuilder = new StringBuilder(wsText);
        for (int i = 0; i < wsDashedBuilder.length(); i++) {
            if (wsDashedBuilder.charAt(i) == ' ') {
                wsDashedBuilder.setCharAt(i, '-');
            }
        }
        String wsDashed = wsDashedBuilder.toString();
        // DISPLAY outputs with exact formatting
        System.out.println("UPPER=" + wsUpper.trim());
        System.out.println("REVERSED=" + wsRev.trim());
        System.out.println("LENGTH=" + String.format("%02d", wsLen));
        System.out.println("VOWELS=" + String.format("%02d", wsVowels));
        System.out.println("DASHED=" + wsDashed.trim());
    }
}
