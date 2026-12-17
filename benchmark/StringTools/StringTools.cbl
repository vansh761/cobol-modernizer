      * STRINGTOOLS: intrinsic functions (UPPER-CASE, REVERSE, TRIM,
      * LENGTH), INSPECT TALLYING and INSPECT REPLACING restricted to
      * the used part of a fixed-length field (reference modification).
      * Input: one line of text (up to 40 characters).
       IDENTIFICATION DIVISION.
       PROGRAM-ID. STRINGTOOLS.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-LINE        PIC X(40).
       01 WS-TEXT        PIC X(40).
       01 WS-UPPER       PIC X(40).
       01 WS-REV         PIC X(40).
       01 WS-DASHED      PIC X(40).
       01 WS-LEN         PIC 99.
       01 WS-VOWELS      PIC 99.
       PROCEDURE DIVISION.
       MAIN-LOGIC.
           ACCEPT WS-LINE FROM CONSOLE
           MOVE FUNCTION TRIM(WS-LINE) TO WS-TEXT
           MOVE FUNCTION LENGTH(FUNCTION TRIM(WS-LINE)) TO WS-LEN
           MOVE FUNCTION UPPER-CASE(WS-TEXT) TO WS-UPPER
           MOVE FUNCTION REVERSE(FUNCTION TRIM(WS-LINE)) TO WS-REV
           MOVE 0 TO WS-VOWELS
           INSPECT WS-UPPER TALLYING WS-VOWELS
               FOR ALL "A" ALL "E" ALL "I" ALL "O" ALL "U"
           MOVE WS-TEXT TO WS-DASHED
           INSPECT WS-DASHED(1:WS-LEN) REPLACING ALL " " BY "-"
           DISPLAY "UPPER=" FUNCTION TRIM(WS-UPPER)
           DISPLAY "REVERSED=" FUNCTION TRIM(WS-REV)
           DISPLAY "LENGTH=" WS-LEN
           DISPLAY "VOWELS=" WS-VOWELS
           DISPLAY "DASHED=" FUNCTION TRIM(WS-DASHED)
           STOP RUN.
