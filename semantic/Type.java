package semantic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Type {
    private final TypeKind kind;
    private final Type elementType;
    private final String structName;
    private final Type returnType;
    private final List<Type> parameterTypes;

    // Чёткое разделение: DYNAMIC (рантайм) vs UNKNOWN (ошибка)
    private static final Type NUMBER = new Type(TypeKind.NUMBER, null, null, null, null);
    private static final Type STRING = new Type(TypeKind.STRING, null, null, null, null);
    private static final Type BOOLEAN = new Type(TypeKind.BOOLEAN, null, null, null, null);
    private static final Type DYNAMIC = new Type(TypeKind.DYNAMIC, null, null, null, null);
    private static final Type UNKNOWN = new Type(TypeKind.UNKNOWN, null, null, null, null);
    private static final Type VOID = new Type(TypeKind.VOID, null, null, null, null);

    private Type(TypeKind kind, Type elementType, String structName, Type returnType, List<Type> parameterTypes) {
        this.kind = kind;
        this.elementType = elementType;
        this.structName = structName;
        this.returnType = returnType;
        this.parameterTypes = parameterTypes != null ? Collections.unmodifiableList(new ArrayList<>(parameterTypes)) : null;
    }

    public static Type number() { return NUMBER; }
    public static Type string() { return STRING; }
    public static Type bool() { return BOOLEAN; }
    public static Type dynamic() { return DYNAMIC; }
    public static Type unknown() { return UNKNOWN; }
    public static Type _void() { return VOID; }

    public static Type arrayOf(Type elementType) {
        Type effectiveElement = elementType != null ? elementType : DYNAMIC;
        return new Type(TypeKind.ARRAY, effectiveElement, null, null, null);
    }

    public static Type struct(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Struct name cannot be null or empty");
        }
        return new Type(TypeKind.STRUCT, null, name, null, null);
    }

    public static Type function(Type returnType, List<Type> parameterTypes) {
        Type effectiveReturnType = returnType != null ? returnType : DYNAMIC;
        List<Type> effectiveParams = parameterTypes != null ? parameterTypes : Collections.emptyList();
        return new Type(TypeKind.FUNCTION, null, null, effectiveReturnType, effectiveParams);
    }

    public static Type function(Type returnType, Type... parameterTypes) {
        List<Type> params = new ArrayList<>();
        if (parameterTypes != null) {
            for (Type param : parameterTypes) {
                params.add(param != null ? param : DYNAMIC);
            }
        }
        return function(returnType, params);
    }

    public TypeKind getKind() { return kind; }
    public Type getElementType() { return elementType; }
    public String getStructName() { return structName; }
    public Type getReturnType() { return returnType; }
    public List<Type> getParameterTypes() { return parameterTypes; }
    public int getArity() { return parameterTypes != null ? parameterTypes.size() : 0; }

    public boolean isPrimitive() {
        return kind == TypeKind.NUMBER || kind == TypeKind.STRING ||
                kind == TypeKind.BOOLEAN || kind == TypeKind.VOID;
    }

    public boolean isArray() { return kind == TypeKind.ARRAY; }
    public boolean isStruct() { return kind == TypeKind.STRUCT; }
    public boolean isUnknown() { return kind == TypeKind.UNKNOWN; }
    public boolean isDynamic() { return kind == TypeKind.DYNAMIC; }
    public boolean isVoid() { return kind == TypeKind.VOID; }
    public boolean isNumber() { return kind == TypeKind.NUMBER; }
    public boolean isString() { return kind == TypeKind.STRING; }
    public boolean isBoolean() { return kind == TypeKind.BOOLEAN; }
    public boolean isFunction() { return kind == TypeKind.FUNCTION; }

    public boolean isAssignableTo(Type other) {
        if (other == null) return false;
        if (this.equals(other)) return true;

        // DYNAMIC совместим с чем угодно (как в Python)
        if (this.isDynamic() || other.isDynamic()) return true;

        // UNKNOWN не совместим ни с чем (кроме DYNAMIC, уже проверено)
        if (this.isUnknown() || other.isUnknown()) return false;

        // Автоконверсия number → string
        if (other.isString() && this.isNumber()) return true;

        if (this.isArray() && other.isArray()) {
            return this.elementType.isAssignableTo(other.elementType);
        }

        if (this.isStruct() && other.isStruct()) {
            // Структурная совместимость проверяется внешне (через StructDeclaration)
            // Здесь только базовое сравнение имён
            return this.structName != null && this.structName.equals(other.structName);
        }

        if (this.isFunction() && other.isFunction()) {
            if (this.returnType == null || other.returnType == null) {
                // Если тип возврата не указан, считаем совместимым
            } else if (!this.returnType.isAssignableTo(other.returnType)) {
                return false;
            }

            if (this.parameterTypes == null || other.parameterTypes == null) {
                return true;
            }
            if (this.parameterTypes.size() != other.parameterTypes.size()) {
                return false;
            }

            // Контравариантность параметров
            for (int i = 0; i < this.parameterTypes.size(); i++) {
                if (!other.parameterTypes.get(i).isAssignableTo(this.parameterTypes.get(i))) {
                    return false;
                }
            }
            return true;
        }

        return false;
    }

    public static Type commonSupertype(Type a, Type b) {
        if (a == null || b == null) return DYNAMIC;
        if (a.equals(b)) return a;
        if (a.isDynamic()) return b;
        if (b.isDynamic()) return a;
        if (a.isUnknown()) return b;
        if (b.isUnknown()) return a;

        if ((a.isNumber() && b.isString()) || (a.isString() && b.isNumber())) {
            return STRING;
        }

        if (a.isNumber() && b.isNumber()) return NUMBER;
        if (a.isString() && b.isString()) return STRING;
        if (a.isBoolean() && b.isBoolean()) return BOOLEAN;

        if (a.isFunction() && b.isFunction()) {
            Type commonReturn = commonSupertype(a.getReturnType(), b.getReturnType());
            if (a.getArity() != b.getArity()) return DYNAMIC;
            List<Type> commonParams = new ArrayList<>();
            for (int i = 0; i < a.getArity(); i++) {
                commonParams.add(commonSupertype(
                        a.getParameterTypes().get(i),
                        b.getParameterTypes().get(i)
                ));
            }
            return function(commonReturn, commonParams);
        }

        return DYNAMIC;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        Type type = (Type) o;

        if (kind != type.kind) return false;
        if (!Objects.equals(elementType, type.elementType)) return false;
        if (!Objects.equals(structName, type.structName)) return false;
        if (!Objects.equals(returnType, type.returnType)) return false;
        return Objects.equals(parameterTypes, type.parameterTypes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(kind, elementType, structName, returnType, parameterTypes);
    }

    @Override
    public String toString() {
        return switch (kind) {
            case NUMBER -> "number";
            case STRING -> "string";
            case BOOLEAN -> "bool";
            case VOID -> "void";
            case DYNAMIC -> "dynamic";
            case UNKNOWN -> "unknown";
            case ARRAY -> "array<" + elementType + ">";
            case STRUCT -> structName != null ? structName : "struct";
            case FUNCTION -> {
                StringBuilder sb = new StringBuilder("fn(");
                if (parameterTypes != null) {
                    for (int i = 0; i < parameterTypes.size(); i++) {
                        if (i > 0) sb.append(", ");
                        sb.append(parameterTypes.get(i));
                    }
                }
                sb.append(") -> ").append(returnType != null ? returnType : "dynamic");
                yield sb.toString();
            }
        };
    }
}