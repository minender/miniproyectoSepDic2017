/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.calclogic.lambdacalculo;

/**
 * Utility class for translating standard arithmetic expressions (numbers and binary addition)
 * to/from CalcLogic's internal applicative lambda-term representation.
 */
public class ArithmeticUtilities {

    /**
     * Converts a non-negative decimal string (e.g. "341") into CalcLogic's
     * multi-digit combinator term representation using juxtaposition c_{54}
     * and digit constants c_{42} to c_{51}.
     *
     * In CalcLogic:
     * - Single digit d in [0, 9] is represented as Const(42 + d, "c_{" + (42 + d) + "}")
     * - Multi-digit string d0 d1 ... dk is represented as a left-associated tree:
     *   (c_{54} (... (c_{54} d0 d1) ...) dk)
     *
     * @param numStr String representing a non-negative integer.
     * @return Term representing the number in CalcLogic syntax.
     * @throws IllegalArgumentException if the input is null, empty or not a valid non-negative integer.
     */
    public static Term numberToTerm(String numStr) {
        if (numStr == null) {
            throw new IllegalArgumentException("Number string cannot be null");
        }
        String clean = numStr.trim();
        if (clean.isEmpty() || !clean.matches("\\d+")) {
            throw new IllegalArgumentException("Invalid number: '" + numStr + "'. Must be a non-negative integer.");
        }

        // Optional: strip leading zeros unless it's just "0"
        if (clean.length() > 1) {
            clean = clean.replaceFirst("^0+", "");
            if (clean.isEmpty()) {
                clean = "0";
            }
        }

        int len = clean.length();
        int d0 = clean.charAt(0) - '0';
        Term current = new Const(42 + d0, "c_{" + (42 + d0) + "}");

        for (int i = 1; i < len; i++) {
            int di = clean.charAt(i) - '0';
            Const nextDigit = new Const(42 + di, "c_{" + (42 + di) + "}");
            Const c54 = new Const(54, "c_{54}");
            current = new App(new App(c54, current), nextDigit);
        }

        return current;
    }

    /**
     * Converts a CalcLogic term representing a decimal number back to a String.
     *
     * @param term The Term representing a number.
     * @return The string representation of the number (e.g. "341").
     */
    public static String termToNumber(Term term) {
        if (term == null) {
            return "";
        }
        if (term instanceof Const) {
            int id = ((Const) term).getId();
            if (id >= 42 && id <= 51) {
                return String.valueOf(id - 42);
            }
            return term.toString();
        }
        if (term instanceof App) {
            Term right = ((App) term).q;
            Term left = ((App) term).p;
            if (left instanceof App) {
                Term prefix = ((App) left).q;
                return termToNumber(prefix) + termToNumber(right);
            }
            return termToNumber(left) + termToNumber(right);
        }
        return term.toString();
    }

    /**
     * Builds an addition applicative term: ((c_{55} left) right).
     *
     * In CalcLogic:
     * c_{55} is the binary addition operator '+'.
     *
     * @param left First summand.
     * @param right Second summand.
     * @return App(App(c_{55}, left), right).
     */
    public static Term buildAddition(Term left, Term right) {
        Const plus = new Const(55, "c_{55}");
        return new App(new App(plus, left), right);
    }

    /**
     * Builds an addition applicative term from two number strings.
     *
     * @param num1 First summand as string (e.g. "341").
     * @param num2 Second summand as string (e.g. "72").
     * @return App(App(c_{55}, numberToTerm(num1)), numberToTerm(num2)).
     */
    public static Term buildAddition(String num1, String num2) {
        return buildAddition(numberToTerm(num1), numberToTerm(num2));
    }

    /**
     * Counts the number of decimal digits in a number term.
     *
     * @param term Term representing a number.
     * @return Number of digits (>= 1).
     */
    public static int countDigits(Term term) {
        if (term == null) {
            return 0;
        }
        int count = 1;
        Term aux = term;
        while (aux instanceof App) {
            aux = ((App) ((App) aux).p).q;
            count++;
        }
        return count;
    }
}
