public class StringTools_loop_a1 {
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
        // Upper case
        String wsUpper = wsText.toUpperCase();
        // Reverse
        String wsRev = new StringBuilder(wsText).reverse().toString();
        // Count vowels in upper case string
        int wsVowels = 0;
        for (int i = 0; i < wsUpper.length(); i++) {
            char c = wsUpper.charAt(i);
            if (c == 'A' || c == 'E' || c == 'I' || c == 'O' || c == 'U') {
                wsVowels++;
            }
        }
        // Dashed version: replace spaces with hyphens within the used length
        String wsDashed = wsText.replace(' ', '-');
        // DISPLAY outputs
        System.out.println("UPPER=" + wsUpper.trim());
        System.out.println("REVERSED=" + wsRev.trim());
        System.out.println("LENGTH=" + wsLen);
        System.out.println("VOWELS=" + wsVowels);
        System.out.println("DASHED=" + wsDashed.trim());
    }
}
