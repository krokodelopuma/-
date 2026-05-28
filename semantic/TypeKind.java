package semantic;

public enum TypeKind {
    NUMBER,
    STRING,
    BOOLEAN,
    ARRAY,
    STRUCT,
    FUNCTION,
    VOID,
    DYNAMIC,    // Явная динамическая типизация (рантайм)
    UNKNOWN     // Только для ошибок/неопределённости
}