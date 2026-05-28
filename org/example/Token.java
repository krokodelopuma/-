package org.example;

import java.util.Objects;

public class Token {
    private final TokenType type;
    private final String lexeme;
    private final int position;
    private final int line;
    private final int column;

    public Token(TokenType type, String lexeme, int position, int line, int column) {
        this.type = type;
        this.lexeme = lexeme;
        this.position = position;
        this.line = line;
        this.column = column;
    }

    public TokenType getType() {
        return type;
    }

    public String getLexeme() {
        return lexeme;
    }

    public int getPosition() {
        return position;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }

    @Override
    public String toString() {
        return "[" + line + ":" + column + "] Token(" + type + ", '" + lexeme + "')";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Token token = (Token) o;
        return position == token.position &&
                line == token.line &&
                column == token.column &&
                type == token.type &&
                Objects.equals(lexeme, token.lexeme);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, lexeme, position, line, column);
    }
}