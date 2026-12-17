      * DAYOFYEAR: day number within the year using a month-length
      * table (REDEFINES + OCCURS), leap-year rule via DIVIDE ...
      * REMAINDER, and date validation. Input: "year month day".
       IDENTIFICATION DIVISION.
       PROGRAM-ID. DAYOFYEAR.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-LINE          PIC X(40).
       01 WS-T1            PIC X(10).
       01 WS-T2            PIC X(10).
       01 WS-T3            PIC X(10).
       01 WS-YEAR          PIC 9(4).
       01 WS-MONTH         PIC 9(2).
       01 WS-DAY           PIC 9(2).
       01 WS-MONTH-VALUES  PIC X(24) VALUE "312831303130313130313031".
       01 WS-MONTH-TABLE REDEFINES WS-MONTH-VALUES.
          05 WS-MONTH-DAYS PIC 99 OCCURS 12 TIMES.
       01 WS-Q             PIC 9(4).
       01 WS-R4            PIC 9(3).
       01 WS-R100          PIC 9(3).
       01 WS-R400          PIC 9(3).
       01 WS-LEAP          PIC X VALUE "N".
       01 WS-LIMIT         PIC 99.
       01 WS-DOY           PIC 999.
       01 WS-LEFT          PIC 999.
       01 WS-I             PIC 99.
       PROCEDURE DIVISION.
       MAIN-LOGIC.
           ACCEPT WS-LINE FROM CONSOLE
           UNSTRING WS-LINE DELIMITED BY ALL SPACE
               INTO WS-T1 WS-T2 WS-T3
           MOVE FUNCTION NUMVAL(WS-T1) TO WS-YEAR
           MOVE FUNCTION NUMVAL(WS-T2) TO WS-MONTH
           MOVE FUNCTION NUMVAL(WS-T3) TO WS-DAY
           DIVIDE WS-YEAR BY 4 GIVING WS-Q REMAINDER WS-R4
           DIVIDE WS-YEAR BY 100 GIVING WS-Q REMAINDER WS-R100
           DIVIDE WS-YEAR BY 400 GIVING WS-Q REMAINDER WS-R400
           IF WS-R400 = 0
               MOVE "Y" TO WS-LEAP
           ELSE
               IF WS-R100 NOT = 0 AND WS-R4 = 0
                   MOVE "Y" TO WS-LEAP
               END-IF
           END-IF
           IF WS-MONTH < 1 OR WS-MONTH > 12
               DISPLAY "INVALID DATE"
               STOP RUN
           END-IF
           MOVE WS-MONTH-DAYS(WS-MONTH) TO WS-LIMIT
           IF WS-MONTH = 2 AND WS-LEAP = "Y"
               ADD 1 TO WS-LIMIT
           END-IF
           IF WS-DAY < 1 OR WS-DAY > WS-LIMIT
               DISPLAY "INVALID DATE"
               STOP RUN
           END-IF
           MOVE WS-DAY TO WS-DOY
           PERFORM VARYING WS-I FROM 1 BY 1 UNTIL WS-I >= WS-MONTH
               ADD WS-MONTH-DAYS(WS-I) TO WS-DOY
               IF WS-I = 2 AND WS-LEAP = "Y"
                   ADD 1 TO WS-DOY
               END-IF
           END-PERFORM
           IF WS-LEAP = "Y"
               COMPUTE WS-LEFT = 366 - WS-DOY
           ELSE
               COMPUTE WS-LEFT = 365 - WS-DOY
           END-IF
           DISPLAY "LEAP=" WS-LEAP
           DISPLAY "DAY-OF-YEAR=" WS-DOY
           DISPLAY "DAYS-LEFT=" WS-LEFT
           STOP RUN.
