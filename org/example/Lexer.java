package org.example;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Lexer {
    private final String input;
    private int position;
    private int line = 1;
    private int column = 1;

    private static final Map<String, TokenType> KEYWORDS = Map.ofEntries(
            Map.entry("var", TokenType.VAR),
            Map.entry("print", TokenType.PRINT),
            Map.entry("if", TokenType.IF),
            Map.entry("else", TokenType.ELSE),
            Map.entry("while", TokenType.WHILE),
            Map.entry("fun", TokenType.FUN),
            Map.entry("return", TokenType.RETURN),
            Map.entry("struct", TokenType.STRUCT),
            Map.entry("true", TokenType.TRUE),
            Map.entry("false", TokenType.FALSE),
            Map.entry("nil", TokenType.NIL)
    );


    private static final Map<String, TokenType> OPERATORS = Map.ofEntries(
            Map.entry("==", TokenType.EQEQ),
            Map.entry("!=", TokenType.NEQ),
            Map.entry("<=", TokenType.LTEQ),
            Map.entry(">=", TokenType.GTEQ),
            Map.entry("&&", TokenType.AND),
            Map.entry("||", TokenType.OR),
            Map.entry("+", TokenType.PLUS),
            Map.entry("-", TokenType.MINUS),
            Map.entry("*", TokenType.STAR),
            Map.entry("/", TokenType.SLASH),
            Map.entry("=", TokenType.EQ),
            Map.entry("<", TokenType.LT),
            Map.entry(">", TokenType.GT),
            Map.entry("!", TokenType.EXCL),
            Map.entry("(", TokenType.LPAREN),
            Map.entry(")", TokenType.RPAREN),
            Map.entry("{", TokenType.LBRACE),
            Map.entry("}", TokenType.RBRACE),
            Map.entry("[", TokenType.LBRACKET),
            Map.entry("]", TokenType.RBRACKET),
            Map.entry(",", TokenType.COMMA),
            Map.entry(".", TokenType.DOT),
            Map.entry(";", TokenType.SEMICOLON),
            Map.entry("++", TokenType.PLUS_PLUS),
            Map.entry("--", TokenType.MINUS_MINUS),
            Map.entry("?", TokenType.QUESTION),
            Map.entry(":", TokenType.COLON),
            Map.entry("**", TokenType.STAR_STAR)
    );

    public Lexer(String input) {
        this.input = input != null ? input : "";
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();

        while (!isAtEnd()) {
            char c = peek();

            if (Character.isWhitespace(c)) {
                if (c == '\r') {
                    next();
                    continue;
                }
                next();
                continue;
            }

            // Однострочные комментарии //
            if (c == '/' && peekNext() == '/') {
                skipLineComment();
                continue;
            }

            // Многострочные комментарии /* */
            if (c == '/' && peekNext() == '*') {
                skipBlockComment();
                continue;
            }

            if (Character.isDigit(c)) {
                tokens.add(readNumber());
                continue;
            }

            if (Character.isLetter(c) || c == '_') {
                tokens.add(readIdentifierOrKeyword());
                continue;
            }

            if (c == '"') {
                tokens.add(readString());
                continue;
            }

            if (c == '.' && Character.isDigit(peekNext())) {
                tokens.add(readDecimalNumberStartingWithDot());
                continue;
            }

            tokens.add(readOperatorOrPunctuation());
        }

        tokens.add(new Token(TokenType.EOF, "\0", position, line, column));
        return tokens;
    }

    private boolean isAtEnd() {
        return position >= input.length();
    }

    private char peek() {
        return isAtEnd() ? '\0' : input.charAt(position);
    }

    private char peekNext() {
        return (position + 1 >= input.length()) ? '\0' : input.charAt(position + 1);
    }

    private char next() {
        if (isAtEnd()) return '\0';
        char current = input.charAt(position++);
        if (current == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return current;
    }

    private void skipLineComment() {
        while (!isAtEnd() && peek() != '\n') {
            next();
        }
    }

    private void skipBlockComment() {
        next(); // пропускаем /
        next(); // пропускаем *

        while (!isAtEnd()) {
            if (peek() == '*' && peekNext() == '/') {
                next(); // пропускаем *
                next(); // пропускаем /
                return;
            }
            next();
        }

        throw new LexerException("[Lexer Error] Unterminated block comment at line " + line + ", column " + column);
    }

    private Token readNumber() {
        int startPos = position;
        int startLine = line;
        int startCol = column;
        boolean hasDecimalPoint = false;

        // Целая часть
        while (Character.isDigit(peek())) {
            next();
        }

        // Десятичная часть
        if (peek() == '.' && Character.isDigit(peekNext())) {
            hasDecimalPoint = true;
            next(); // пропускаем точку
            while (Character.isDigit(peek())) {
                next();
            }
        }

        // Экспоненциальная часть (e+10, e-5, E3)
        if (peek() == 'e' || peek() == 'E') {
            next(); // пропускаем e или E

            if (peek() == '+' || peek() == '-') {
                next(); // пропускаем знак
            }

            if (!Character.isDigit(peek())) {
                throw new LexerException("[Lexer Error] Invalid number format: expected digit after exponent at line " + line + ", column " + column);
            }

            while (Character.isDigit(peek())) {
                next();
            }
        }

        String text = input.substring(startPos, position);

        // Проверка на валидность числа
        try {
            Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new LexerException("[Lexer Error] Invalid number format '" + text + "' at line " + startLine + ", column " + startCol);
        }

        return new Token(TokenType.NUMBER, text, startPos, startLine, startCol);
    }

    private Token readIdentifierOrKeyword() {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        while (Character.isLetterOrDigit(peek()) || peek() == '_') {
            next();
        }


        String text = input.substring(startPos, position);
        TokenType type = KEYWORDS.getOrDefault(text, TokenType.ID);
        if (Character.isDigit(text.charAt(0))) {
            throw new LexerException("Invalid identifier '" + text + "'");
        }
        return new Token(type, text, startPos, startLine, startCol);
    }

    // Lexer.java - исправленный метод readString()
    private Token readString() {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        next(); // пропускаем открывающую кавычку
        StringBuilder sb = new StringBuilder();

        while (!isAtEnd() && peek() != '"') {
            char c = next();
            if (c == '\\') {
                if (isAtEnd()) {
                    throw new LexerException("[Lexer Error] Unterminated string after escape at line " + line + ", column " + column);
                }
                char esc = next();
                switch (esc) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case 'r' -> sb.append('\r');
                    case '0' -> sb.append('\0');
                    default -> throw new LexerException(
                            "[Lexer Error] Invalid escape sequence '\\" + esc + "' at line " + line + ", column " + column
                    );
                }
            } else {
                sb.append(c);
            }
        }

        if (isAtEnd()) {
            throw new LexerException("[Lexer Error] Unterminated string at line " + startLine + ", column " + startCol);
        }

        next(); // закрывающая кавычка

        return new Token(TokenType.STRING, sb.toString(), startPos, startLine, startCol);
    }

    private Token readOperatorOrPunctuation() {
        int startPos = position;
        int startLine = line;
        int startCol = column;

        if (position + 1 < input.length()) {
            String twoChars = input.substring(position, position + 2);
            if (OPERATORS.containsKey(twoChars)) {
                next();
                next();
                return new Token(OPERATORS.get(twoChars), twoChars, startPos, startLine, startCol);
            }
        }

        String oneChar = String.valueOf(peek());
        if (OPERATORS.containsKey(oneChar)) {
            next();
            return new Token(OPERATORS.get(oneChar), oneChar, startPos, startLine, startCol);
        }

        char badChar = peek();
        throw new LexerException("[Lexer Error] Unexpected character '" + badChar +
                "' at line " + startLine + ", column " + startCol);
    }

    private Token readDecimalNumberStartingWithDot() {
        int startPos = position;
        int startLine = line;
        int startCol = column;
        next();
        while (Character.isDigit(peek())) {
            next();
        }

        if (peek() == 'e' || peek() == 'E') {
            next();
            if (peek() == '+' || peek() == '-') {
                next();
            }
            if (!Character.isDigit(peek())) {
                throw new LexerException("[Lexer Error] Invalid number format after exponent at line " + line + ", column " + column);
            }
            while (Character.isDigit(peek())) {
                next();
            }
        }

        String text = "0" + input.substring(startPos, position);
        return new Token(TokenType.NUMBER, text, startPos, startLine, startCol);
    }
}