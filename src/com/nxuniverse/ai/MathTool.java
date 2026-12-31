package com.nxuniverse.ai;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ferramenta matemática de verificação: avalia expressões aritméticas com
 * um analisador próprio (sem eval), para conferir contas no aparelho antes
 * de a IA responder. Suporta + - * / ^ parênteses, sqrt(), pi e e.
 */
public class MathTool {
    private final String s; private int pos;
    private MathTool(String s) { this.s = s; }

    public static Double evaluate(String expr) {
        try {
            MathTool p = new MathTool(expr.replace(',', '.').replace('×', '*').replace('÷', '/').replace(" ", ""));
            double v = p.expr();
            if (p.pos != p.s.length() || Double.isNaN(v) || Double.isInfinite(v)) return null;
            return v;
        } catch (Exception e) { return null; }
    }

    /** Procura uma expressão matemática na pergunta e devolve a verificação, ou null. */
    public static String verifyInText(String text) {
        if (text == null) return null;
        Matcher m = Pattern.compile("([0-9][0-9\\.,\\s]*\\s*[-+*/^×÷]\\s*[-+0-9\\(][0-9\\.,\\s\\(\\)\\-+*/^×÷]*)").matcher(text);
        while (m.find()) {
            String candidate = m.group(1).trim();
            if (candidate.length() < 3) continue;
            Double v = evaluate(candidate);
            if (v != null) {
                String formatted = v == Math.floor(v) && Math.abs(v) < 1e15
                        ? String.valueOf((long) (double) v)
                        : String.format(java.util.Locale.US, "%.6f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
                return "Verificação matemática feita no aparelho: " + candidate + " = " + formatted + ".";
            }
        }
        return null;
    }

    private double expr() {
        double v = term();
        while (pos < s.length() && (s.charAt(pos) == '+' || s.charAt(pos) == '-')) {
            char op = s.charAt(pos++);
            double r = term();
            v = op == '+' ? v + r : v - r;
        }
        return v;
    }
    private double term() {
        double v = power();
        while (pos < s.length() && (s.charAt(pos) == '*' || s.charAt(pos) == '/')) {
            char op = s.charAt(pos++);
            double r = power();
            v = op == '*' ? v * r : v / r;
        }
        return v;
    }
    private double power() {
        double base = unary();
        if (pos < s.length() && s.charAt(pos) == '^') {
            pos++;
            return Math.pow(base, power());
        }
        return base;
    }
    private double unary() {
        if (pos < s.length() && s.charAt(pos) == '-') { pos++; return -unary(); }
        if (pos < s.length() && s.charAt(pos) == '+') { pos++; return unary(); }
        return atom();
    }
    private double atom() {
        if (pos >= s.length()) throw new IllegalArgumentException("fim inesperado");
        char c = s.charAt(pos);
        if (c == '(') {
            pos++; double v = expr();
            if (pos >= s.length() || s.charAt(pos) != ')') throw new IllegalArgumentException(")");
            pos++; return v;
        }
        if (s.startsWith("sqrt", pos)) {
            pos += 4; double v = atom(); return Math.sqrt(v);
        }
        if (s.startsWith("pi", pos)) { pos += 2; return Math.PI; }
        int start = pos;
        while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) pos++;
        if (start == pos) throw new IllegalArgumentException("número esperado");
        return Double.parseDouble(s.substring(start, pos));
    }
}
