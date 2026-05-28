package org.example;

public enum TokenType {
    // Литералы и идентификаторы
    NUMBER,
    STRING,
    ID,

    // Ключевые слова
    VAR,
    PRINT,
    IF,
    ELSE,
    WHILE,
    FUN,
    RETURN,
    TRUE,
    FALSE,
    STRUCT,
    NIL,

    // Операторы
    PLUS, MINUS, STAR, SLASH, STAR_STAR,  // + - * / **
    EQ, EQEQ, EXCL, NEQ,
    LT, GT, LTEQ, GTEQ,
    AND, OR,

    // Инкремент/декремент
    PLUS_PLUS,
    MINUS_MINUS,

    // Пунктуация
    LPAREN, RPAREN,
    LBRACE, RBRACE,
    LBRACKET, RBRACKET,
    SEMICOLON,
    COMMA,
    DOT,
    QUESTION,
    COLON,

    EOF
}