package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.example.engine.CalculatorEngine;
import com.example.engine.CalculatorException;

import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests verifying all required basic, scientific, percentage,
 * and error-handling calculation cases.
 */
public class CalculatorEngineTest {

    private CalculatorEngine engine;

    @Before
    public void setUp() {
        engine = new CalculatorEngine();
    }

    @Test
    public void testRequiredBasicAndAdvancedCalculations() throws CalculatorException {
        assertEquals("40", engine.evaluate("25 + 15", true));
        assertEquals("30", engine.evaluate("50 − 20", true));
        assertEquals("60", engine.evaluate("12 × 5", true));
        assertEquals("25", engine.evaluate("100 ÷ 4", true));
        assertEquals("20", engine.evaluate("200 × 10%", true));
        assertEquals("8", engine.evaluate("√64", true));
    }

    @Test
    public void testDecimalsAndPrecision() throws CalculatorException {
        assertEquals("0.3", engine.evaluate("0.1 + 0.2", true));
        assertEquals("50", engine.evaluate("12.5 × 4", true));
    }

    @Test
    public void testParenthesesAndPowers() throws CalculatorException {
        assertEquals("25", engine.evaluate("(2 + 3) × (4 + 1)", true));
        assertEquals("14", engine.evaluate("2(3 + 4)", true));
        assertEquals("25", engine.evaluate("5²", true));
        assertEquals("32", engine.evaluate("2^5", true));
        assertEquals("0.25", engine.evaluate("1÷(4)", true));
    }

    @Test
    public void testTrigonometryAndLogarithm() throws CalculatorException {
        assertEquals("0.5", engine.evaluate("sin(30)", true));
        assertEquals("0.5", engine.evaluate("cos(60)", true));
        assertEquals("1", engine.evaluate("tan(45)", true));
        assertEquals("2", engine.evaluate("log(100)", true));
        assertEquals("0", engine.evaluate("sin(0)", false));
    }

    @Test
    public void testToggleSign() throws CalculatorException {
        String negated = engine.toggleSign("25");
        assertEquals("(-25)", negated);
        assertEquals("25", engine.toggleSign(negated));
        assertEquals("15", engine.evaluate(negated + " + 40", true));
    }

    @Test
    public void testDivisionByZeroThrowsDivideByZero() {
        try {
            engine.evaluate("100 ÷ 0", true);
            fail("Expected CalculatorException for division by zero");
        } catch (CalculatorException e) {
            assertEquals(CalculatorException.ErrorType.DIVIDE_BY_ZERO, e.getErrorType());
        }
    }

    @Test
    public void testDomainErrors() {
        try {
            engine.evaluate("√(-9)", true);
            fail("Expected domain error for negative sqrt");
        } catch (CalculatorException e) {
            assertEquals(CalculatorException.ErrorType.DOMAIN_ERROR, e.getErrorType());
        }

        try {
            engine.evaluate("log(0)", true);
            fail("Expected domain error for log(0)");
        } catch (CalculatorException e) {
            assertEquals(CalculatorException.ErrorType.DOMAIN_ERROR, e.getErrorType());
        }

        try {
            engine.evaluate("tan(90)", true);
            fail("Expected domain error for tan(90) in degrees");
        } catch (CalculatorException e) {
            assertEquals(CalculatorException.ErrorType.DOMAIN_ERROR, e.getErrorType());
        }
    }

    @Test
    public void testInvalidInputsThrowSyntaxError() {
        String[] invalidExpressions = {"", "25 +", "()", "12..5", "× 4", "5 + )"};
        for (String expr : invalidExpressions) {
            try {
                engine.evaluate(expr, true);
                fail("Expected syntax error for: " + expr);
            } catch (CalculatorException e) {
                assertEquals(CalculatorException.ErrorType.SYNTAX_ERROR, e.getErrorType());
            }
        }
    }
}
