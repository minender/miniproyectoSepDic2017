package other;

import com.calclogic.lambdacalculo.App;
import com.calclogic.lambdacalculo.ArithmeticUtilities;
import com.calclogic.lambdacalculo.Const;
import com.calclogic.lambdacalculo.Term;
import junit.framework.TestCase;

public class ArithmeticUtilitiesTest extends TestCase {

    public void testSingleDigit() {
        Term t0 = ArithmeticUtilities.numberToTerm("0");
        assertTrue(t0 instanceof Const);
        assertEquals(42, ((Const) t0).getId());
        assertEquals("0", ArithmeticUtilities.termToNumber(t0));
        assertEquals(1, ArithmeticUtilities.countDigits(t0));

        Term t2 = ArithmeticUtilities.numberToTerm("2");
        assertTrue(t2 instanceof Const);
        assertEquals(44, ((Const) t2).getId());
        assertEquals("2", ArithmeticUtilities.termToNumber(t2));
        assertEquals(1, ArithmeticUtilities.countDigits(t2));

        Term t9 = ArithmeticUtilities.numberToTerm("9");
        assertTrue(t9 instanceof Const);
        assertEquals(51, ((Const) t9).getId());
        assertEquals("9", ArithmeticUtilities.termToNumber(t9));
        assertEquals(1, ArithmeticUtilities.countDigits(t9));
    }

    public void testTwoDigits() {
        Term t72 = ArithmeticUtilities.numberToTerm("72");
        assertTrue(t72 instanceof App);
        assertEquals("72", ArithmeticUtilities.termToNumber(t72));
        assertEquals(2, ArithmeticUtilities.countDigits(t72));

        // In 72: ((c_{54} c_{49}) c_{44})
        Term right = ((App) t72).q;
        assertTrue(right instanceof Const);
        assertEquals(44, ((Const) right).getId()); // '2'
        Term left = ((App) t72).p;
        assertTrue(left instanceof App);
        assertEquals(54, ((Const) ((App) left).p).getId()); // c_{54}
        assertEquals(49, ((Const) ((App) left).q).getId()); // '7'
    }

    public void testThreeDigits() {
        Term t341 = ArithmeticUtilities.numberToTerm("341");
        assertTrue(t341 instanceof App);
        assertEquals("341", ArithmeticUtilities.termToNumber(t341));
        assertEquals(3, ArithmeticUtilities.countDigits(t341));

        // Rightmost digit is '1' (c_{43})
        Term d1 = ((App) t341).q;
        assertTrue(d1 instanceof Const);
        assertEquals(43, ((Const) d1).getId());
    }

    public void testBuildAddition() {
        Term add = ArithmeticUtilities.buildAddition("341", "72");
        assertTrue(add instanceof App);
        // ((c_{55} 341) 72)
        Term right = ((App) add).q; // 72
        Term left = ((App) add).p;  // (c_{55} 341)
        assertEquals("72", ArithmeticUtilities.termToNumber(right));
        assertTrue(left instanceof App);
        assertEquals(55, ((Const) ((App) left).p).getId()); // c_{55}
        assertEquals("341", ArithmeticUtilities.termToNumber(((App) left).q));
    }

    public void testInvalidInput() {
        try {
            ArithmeticUtilities.numberToTerm("abc");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            // expected
        }

        try {
            ArithmeticUtilities.numberToTerm("");
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            // expected
        }
    }
}
