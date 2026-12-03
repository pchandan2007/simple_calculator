package com.example.engine;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Modular recursive-descent mathematical expression evaluator supporting
 * basic arithmetic, percentages, parentheses, powers, roots, reciprocals,
 * logarithms, and trigonometric functions (in degrees or radians).
 */
public class CalculatorEngine {

    private static final double EPSILON = 1e-12;
    private static final int DISPLAY_PRECISION = 12;

    /**
     * Evaluates the given mathematical expression string and returns a cleanly formatted result.
     *
     * @param rawExpression The expression to evaluate (e.g., "25 + 15", "200 × 10%", "√64").
     * @param degreeMode    True if sin/cos/tan interpret inputs in degrees, false for radians.
     * @return Formatted numeric string.
     * @throws CalculatorException On division by zero, domain errors, or invalid syntax.
     */
    public String evaluate(String rawExpression, boolean degreeMode) throws CalculatorException {
        double value = evaluateToDouble(rawExpression, degreeMode);
        return formatResult(value);
    }

    /**
     * Evaluates an expression and returns the numeric double value.
     */
    public double evaluateToDouble(String rawExpression, boolean degreeMode) throws CalculatorException {
        if (rawExpression == null || rawExpression.trim().isEmpty()) {
            throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
        }

        String normalized = normalizeExpression(rawExpression);
        List<Token> tokens = tokenize(normalized);
        if (tokens.isEmpty()) {
            throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
        }

        Parser parser = new Parser(tokens, degreeMode);
        double result = parser.parseExpression();
        if (!parser.isAtEnd()) {
            throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
        }
        if (Double.isNaN(result) || Double.isInfinite(result)) {
            throw new CalculatorException(CalculatorException.ErrorType.DOMAIN_ERROR, "Math domain error");
        }
        return cleanNearZero(result);
    }

    // -------------------------------------------------------------------------
    // Dedicated Modular Mathematical Operations
    // -------------------------------------------------------------------------

    public double add(double a, double b) {
        return a + b;
    }

    public double subtract(double a, double b) {
        return a - b;
    }

    public double multiply(double a, double b) {
        return a * b;
    }

    public double divide(double a, double b) throws CalculatorException {
        if (Math.abs(b) == 0.0) {
            throw new CalculatorException(CalculatorException.ErrorType.DIVIDE_BY_ZERO, "Cannot divide by 0");
        }
        return a / b;
    }

    public double percentage(double value) {
        return value / 100.0;
    }

    public double squareRoot(double value) throws CalculatorException {
        if (value < 0.0) {
            throw new CalculatorException(CalculatorException.ErrorType.DOMAIN_ERROR, "Math domain error");
        }
        return Math.sqrt(value);
    }

    public double square(double value) {
        return value * value;
    }

    public double power(double base, double exponent) throws CalculatorException {
        if (base == 0.0 && exponent < 0.0) {
            throw new CalculatorException(CalculatorException.ErrorType.DIVIDE_BY_ZERO, "Cannot divide by 0");
        }
        double result = Math.pow(base, exponent);
        if (Double.isNaN(result) || Double.isInfinite(result)) {
            throw new CalculatorException(CalculatorException.ErrorType.DOMAIN_ERROR, "Math domain error");
        }
        return result;
    }

    public double reciprocal(double value) throws CalculatorException {
        return divide(1.0, value);
    }

    public double sine(double value, boolean degreeMode) {
        double radians = degreeMode ? Math.toRadians(value) : value;
        return cleanNearZero(Math.sin(radians));
    }

    public double cosine(double value, boolean degreeMode) {
        double radians = degreeMode ? Math.toRadians(value) : value;
        return cleanNearZero(Math.cos(radians));
    }

    public double tangent(double value, boolean degreeMode) throws CalculatorException {
        double radians = degreeMode ? Math.toRadians(value) : value;
        if (Math.abs(Math.cos(radians)) < EPSILON) {
            throw new CalculatorException(CalculatorException.ErrorType.DOMAIN_ERROR, "Math domain error");
        }
        return cleanNearZero(Math.tan(radians));
    }

    public double logarithm(double value) throws CalculatorException {
        if (value <= 0.0) {
            throw new CalculatorException(CalculatorException.ErrorType.DOMAIN_ERROR, "Math domain error");
        }
        return cleanNearZero(Math.log10(value));
    }

    // -------------------------------------------------------------------------
    // Expression Formatting & Editing Helpers
    // -------------------------------------------------------------------------

    /**
     * Formats a floating-point result cleanly for display, removing artifacts like
     * 0.30000000000000004 and unnecessary ".0" suffixes.
     */
    public String formatResult(double value) {
        if (Math.abs(value) < EPSILON) {
            return "0";
        }
        BigDecimal rounded = BigDecimal.valueOf(value)
                .round(new MathContext(DISPLAY_PRECISION, RoundingMode.HALF_UP))
                .stripTrailingZeros();

        // Use scientific notation only for very large or very tiny numbers
        double abs = Math.abs(rounded.doubleValue());
        if ((abs >= 1e12 || (abs > 0 && abs < 1e-8))) {
            return String.format(Locale.US, "%.6E", rounded.doubleValue())
                    .replaceAll("0+E", "E")
                    .replaceAll("\\.E", "E");
        }
        return rounded.toPlainString();
    }

    /**
     * Toggles the sign (+/-) of the trailing number in an expression,
     * or wraps/unwraps it safely in parentheses.
     */
    public String toggleSign(String expression) {
        if (expression == null || expression.isEmpty()) {
            return "(-";
        }
        // If expression ends with "(-", remove it
        if (expression.endsWith("(-")) {
            return expression.substring(0, expression.length() - 2);
        }

        // If expression ends with a wrapped negative number like "(-25)", unwrap it to "25"
        if (expression.endsWith(")")) {
            int openIdx = expression.lastIndexOf("(-");
            if (openIdx >= 0) {
                String inner = expression.substring(openIdx + 2, expression.length() - 1);
                if (!inner.isEmpty() && isPlainNumber(inner)) {
                    return expression.substring(0, openIdx) + inner;
                }
            }
        }

        // Find the start of the trailing numeric literal
        int len = expression.length();
        int idx = len - 1;
        if (!Character.isDigit(expression.charAt(idx)) && expression.charAt(idx) != '.') {
            if (expression.charAt(idx) == '-' || expression.charAt(idx) == '−') {
                return expression.substring(0, idx);
            }
            return expression + "(-";
        }

        while (idx >= 0 && (Character.isDigit(expression.charAt(idx)) || expression.charAt(idx) == '.')) {
            idx--;
        }
        int numStart = idx + 1;
        String number = expression.substring(numStart);
        String prefix = expression.substring(0, numStart);

        // If preceded by "(-", unwrap to positive
        if (prefix.endsWith("(-")) {
            return prefix.substring(0, prefix.length() - 2) + number;
        }
        // If expression is solely "-number" or "−number", unwrap to positive
        if (prefix.equals("-") || prefix.equals("−")) {
            return number;
        }
        return prefix + "(-" + number + ")";
    }

    private boolean isPlainNumber(String text) {
        int dots = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '.') {
                dots++;
                if (dots > 1) return false;
            } else if (!Character.isDigit(c)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks if an expression has balanced parentheses or auto-closes missing right parens
     * when evaluating on '='.
     */
    private String normalizeExpression(String raw) throws CalculatorException {
        String s = raw.trim()
                .replace('×', '*')
                .replace('÷', '/')
                .replace('−', '-')
                .replace("²", "^2")
                .replace(" ", "");

        int openCount = 0;
        int closeCount = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(') openCount++;
            else if (c == ')') closeCount++;
            if (closeCount > openCount) {
                throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
            }
        }
        StringBuilder sb = new StringBuilder(s);
        while (openCount > closeCount) {
            sb.append(')');
            closeCount++;
        }
        return sb.toString();
    }

    private double cleanNearZero(double value) {
        return Math.abs(value) < EPSILON ? 0.0 : value;
    }

    // -------------------------------------------------------------------------
    // Tokenizer & Recursive Descent Parser
    // -------------------------------------------------------------------------

    private enum TokenType {
        NUMBER, OPERATOR, FUNCTION, LPAREN, RPAREN, PERCENT, SQRT
    }

    private static class Token {
        final TokenType type;
        final String text;

        Token(TokenType type, String text) {
            this.type = type;
            this.text = text;
        }
    }

    private List<Token> tokenize(String expr) throws CalculatorException {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        int n = expr.length();

        while (i < n) {
            char c = expr.charAt(i);

            if (Character.isDigit(c) || c == '.') {
                int start = i;
                int dotCount = 0;
                while (i < n && (Character.isDigit(expr.charAt(i)) || expr.charAt(i) == '.')) {
                    if (expr.charAt(i) == '.') {
                        dotCount++;
                        if (dotCount > 1) {
                            throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
                        }
                    }
                    i++;
                }
                String numStr = expr.substring(start, i);
                if (numStr.equals(".")) {
                    throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
                }
                // Handle scientific E notation if present in reused results (e.g., 1.5E10 or 1.5E-4)
                if (i < n && (expr.charAt(i) == 'E' || expr.charAt(i) == 'e')) {
                    int expStart = i;
                    i++;
                    if (i < n && (expr.charAt(i) == '+' || expr.charAt(i) == '-')) {
                        i++;
                    }
                    int digitsStart = i;
                    while (i < n && Character.isDigit(expr.charAt(i))) {
                        i++;
                    }
                    if (i == digitsStart) {
                        throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
                    }
                    numStr = expr.substring(start, i);
                }
                tokens.add(new Token(TokenType.NUMBER, numStr));
            } else if (c == '+' || c == '-' || c == '*' || c == '/' || c == '^') {
                tokens.add(new Token(TokenType.OPERATOR, String.valueOf(c)));
                i++;
            } else if (c == '(') {
                tokens.add(new Token(TokenType.LPAREN, "("));
                i++;
            } else if (c == ')') {
                tokens.add(new Token(TokenType.RPAREN, ")"));
                i++;
            } else if (c == '%') {
                tokens.add(new Token(TokenType.PERCENT, "%"));
                i++;
            } else if (c == '√') {
                tokens.add(new Token(TokenType.SQRT, "√"));
                i++;
            } else if (Character.isLetter(c)) {
                int start = i;
                while (i < n && Character.isLetter(expr.charAt(i))) {
                    i++;
                }
                String func = expr.substring(start, i).toLowerCase(Locale.US);
                if (func.equals("sin") || func.equals("cos") || func.equals("tan")
                        || func.equals("log") || func.equals("sqrt")) {
                    tokens.add(new Token(func.equals("sqrt") ? TokenType.SQRT : TokenType.FUNCTION, func));
                } else {
                    throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
                }
            } else {
                throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
            }
        }
        return tokens;
    }

    /**
     * Grammar:
     * expression := term (('+' | '-') term)*
     * term       := unary (('*' | '/') unary | implicitMul)*
     * unary      := ('+' | '-') unary | power
     * power      := postfix ('^' unary)?
     * postfix    := primary ('%')*
     * primary    := NUMBER | '(' expression ')' | ('√' | FUNCTION) primary
     */
    private class Parser {
        private final List<Token> tokens;
        private final boolean degreeMode;
        private int pos = 0;

        Parser(List<Token> tokens, boolean degreeMode) {
            this.tokens = tokens;
            this.degreeMode = degreeMode;
        }

        boolean isAtEnd() {
            return pos >= tokens.size();
        }

        private Token peek() {
            return tokens.get(pos);
        }

        private Token consume() {
            return tokens.get(pos++);
        }

        double parseExpression() throws CalculatorException {
            double left = parseTerm();
            while (!isAtEnd() && peek().type == TokenType.OPERATOR
                    && (peek().text.equals("+") || peek().text.equals("-"))) {
                String op = consume().text;
                double right = parseTerm();
                left = op.equals("+") ? add(left, right) : subtract(left, right);
            }
            return left;
        }

        private double parseTerm() throws CalculatorException {
            double left = parseUnary();
            while (!isAtEnd()) {
                Token next = peek();
                if (next.type == TokenType.OPERATOR && (next.text.equals("*") || next.text.equals("/"))) {
                    String op = consume().text;
                    double right = parseUnary();
                    left = op.equals("*") ? multiply(left, right) : divide(left, right);
                } else if (next.type == TokenType.LPAREN
                        || next.type == TokenType.FUNCTION
                        || next.type == TokenType.SQRT) {
                    // Implicit multiplication: e.g., 2(3+4), 2sin(30), 2√9
                    double right = parseUnary();
                    left = multiply(left, right);
                } else {
                    break;
                }
            }
            return left;
        }

        private double parseUnary() throws CalculatorException {
            if (!isAtEnd() && peek().type == TokenType.OPERATOR
                    && (peek().text.equals("+") || peek().text.equals("-"))) {
                String op = consume().text;
                double value = parseUnary();
                return op.equals("-") ? -value : value;
            }
            return parsePower();
        }

        private double parsePower() throws CalculatorException {
            double base = parsePostfix();
            if (!isAtEnd() && peek().type == TokenType.OPERATOR && peek().text.equals("^")) {
                consume();
                double exponent = parseUnary();
                return power(base, exponent);
            }
            return base;
        }

        private double parsePostfix() throws CalculatorException {
            double value = parsePrimary();
            while (!isAtEnd() && peek().type == TokenType.PERCENT) {
                consume();
                value = percentage(value);
            }
            return value;
        }

        private double parsePrimary() throws CalculatorException {
            if (isAtEnd()) {
                throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
            }
            Token token = consume();

            switch (token.type) {
                case NUMBER:
                    try {
                        return Double.parseDouble(token.text);
                    } catch (NumberFormatException e) {
                        throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
                    }

                case LPAREN:
                    if (!isAtEnd() && peek().type == TokenType.RPAREN) {
                        throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
                    }
                    double inside = parseExpression();
                    if (isAtEnd() || peek().type != TokenType.RPAREN) {
                        throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
                    }
                    consume(); // consume ')'
                    return inside;

                case SQRT:
                    double radicand = parsePower();
                    return squareRoot(radicand);

                case FUNCTION:
                    double arg = parsePower();
                    switch (token.text) {
                        case "sin":
                            return sine(arg, degreeMode);
                        case "cos":
                            return cosine(arg, degreeMode);
                        case "tan":
                            return tangent(arg, degreeMode);
                        case "log":
                            return logarithm(arg);
                        default:
                            throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
                    }

                default:
                    throw new CalculatorException(CalculatorException.ErrorType.SYNTAX_ERROR, "Invalid expression");
            }
        }
    }
}
