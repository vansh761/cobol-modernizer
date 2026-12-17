      * GRADEBOOK: three scores -> total, rounded average, letter
      * grade (EVALUATE), pass/fail rule. DISPLAY of an unedited
      * numeric field keeps its leading zeros. Input: "s1 s2 s3",
      * each 0-100.
       IDENTIFICATION DIVISION.
       PROGRAM-ID. GRADEBOOK.
       DATA DIVISION.
       WORKING-STORAGE SECTION.
       01 WS-LINE        PIC X(40).
       01 WS-T1          PIC X(10).
       01 WS-T2          PIC X(10).
       01 WS-T3          PIC X(10).
       01 WS-S1          PIC 9(3).
       01 WS-S2          PIC 9(3).
       01 WS-S3          PIC 9(3).
       01 WS-SUM         PIC 9(4).
       01 WS-AVG         PIC 9(3)V99.
       01 WS-AVG-DISP    PIC ZZ9.99.
       01 WS-GRADE       PIC X.
       01 WS-RESULT      PIC X(4).
       PROCEDURE DIVISION.
       MAIN-LOGIC.
           ACCEPT WS-LINE FROM CONSOLE
           UNSTRING WS-LINE DELIMITED BY ALL SPACE
               INTO WS-T1 WS-T2 WS-T3
           MOVE FUNCTION NUMVAL(WS-T1) TO WS-S1
           MOVE FUNCTION NUMVAL(WS-T2) TO WS-S2
           MOVE FUNCTION NUMVAL(WS-T3) TO WS-S3
           COMPUTE WS-SUM = WS-S1 + WS-S2 + WS-S3
           COMPUTE WS-AVG ROUNDED = WS-SUM / 3
           EVALUATE TRUE
               WHEN WS-AVG >= 90
                   MOVE "A" TO WS-GRADE
               WHEN WS-AVG >= 80
                   MOVE "B" TO WS-GRADE
               WHEN WS-AVG >= 70
                   MOVE "C" TO WS-GRADE
               WHEN WS-AVG >= 60
                   MOVE "D" TO WS-GRADE
               WHEN OTHER
                   MOVE "F" TO WS-GRADE
           END-EVALUATE
           IF WS-S1 < 40 OR WS-S2 < 40 OR WS-S3 < 40
               MOVE "FAIL" TO WS-RESULT
           ELSE
               IF WS-AVG >= 60
                   MOVE "PASS" TO WS-RESULT
               ELSE
                   MOVE "FAIL" TO WS-RESULT
               END-IF
           END-IF
           MOVE WS-AVG TO WS-AVG-DISP
           DISPLAY "TOTAL=" WS-SUM
           DISPLAY "AVERAGE=" WS-AVG-DISP
           DISPLAY "GRADE=" WS-GRADE
           DISPLAY "RESULT=" WS-RESULT
           STOP RUN.
