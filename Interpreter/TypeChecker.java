package Interpreter;

import pars.Ast.Statement.Parameter;
import pars.Ast.Statement.StructDeclaration;
import semantic.Type;

import java.util.List;
import java.util.Map;

/**
 * Единый утилитарный класс для проверки совместимости типов
 */
public class TypeChecker {

    private static final Map<String, StructDeclaration> structRegistry = new java.util.HashMap<>();

    /**
     * Регистрирует структуру для проверки типов
     */
    public static void registerStruct(StructDeclaration struct) {
        structRegistry.put(struct.getName(), struct);
    }

    /**
     * Очищает реестр структур
     */
    public static void clearStructRegistry() {
        structRegistry.clear();
    }

    /**
     * Проверяет совместимость значения с ожидаемым типом
     */
    public static boolean isTypeCompatible(Value value, Type expectedType) {
        if (expectedType == null || expectedType.isDynamic()) return true;
        if (value == null) return expectedType.isDynamic();

        switch (expectedType.getKind()) {
            case NUMBER:
                return value.getTag() == Value.TypeTag.NUMBER;

            case STRING:
                return value.getTag() == Value.TypeTag.STRING;

            case BOOLEAN:
                return value.getTag() == Value.TypeTag.BOOLEAN;

            case ARRAY:
                return value.getTag() == Value.TypeTag.ARRAY;

            case STRUCT:
                if (value.getTag() != Value.TypeTag.STRUCT) return false;

                StructType structType = value.getStructType();
                if (structType == null) return false;

                String expectedStructName = expectedType.getStructName();
                if (expectedStructName == null) return false;

                // ЕДИНАЯ ПРОВЕРКА СТРУКТУР: по полям, а не только по имени
                StructDeclaration expectedStruct = structRegistry.get(expectedStructName);
                StructDeclaration actualStruct = structType.getDeclaration();

                if (expectedStruct != null && actualStruct != null) {
                    return expectedStruct.isCompatibleWith(actualStruct);
                }

                // Fallback: сравниваем имена
                return structType.getName().equals(expectedStructName);

            case FUNCTION:
                return isFunctionCompatible(value, expectedType);

            default:
                return true;
        }
    }

    /**
     * Проверяет совместимость функции с ожидаемым типом
     */
    private static boolean isFunctionCompatible(Value value, Type expectedType) {
        if (value.getTag() != Value.TypeTag.FUNCTION &&
                value.getTag() != Value.TypeTag.FUNCTION_TYPE) {
            return false;
        }

        FunctionValue func = value.getTag() == Value.TypeTag.FUNCTION ?
                value.asFunction() : value.asFunctionType();

        // Проверка возвращаемого типа
        Type funcReturnType = func.getReturnType();
        Type expectedReturnType = expectedType.getReturnType();
        if (!isTypeCompatibleForType(funcReturnType, expectedReturnType)) {
            return false;
        }

        // Проверка параметров
        List<Type> expectedParams = expectedType.getParameterTypes();
        List<Parameter> actualParams = func.getParameters();

        if (expectedParams.size() != actualParams.size()) {
            return false;
        }

        for (int i = 0; i < expectedParams.size(); i++) {
            Type actualParamType = actualParams.get(i).getType();
            Type expectedParamType = expectedParams.get(i);

            if (expectedParamType != null && expectedParamType.isDynamic()) {
                continue;
            }

            if (!isTypeCompatibleForType(actualParamType, expectedParamType)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Проверяет совместимость типа с ожидаемым типом
     */
    public static boolean isTypeCompatibleForType(Type actual, Type expected) {
        if (expected == null || expected.isDynamic()) return true;
        if (actual == null) return expected.isDynamic();
        if (actual.equals(expected)) return true;
        // number совместим с string (автоконверсия)
        if (expected.isString() && actual.isNumber()) return true;
        return false;
    }

    /**
     * Проверяет совместимость типа значения с ожидаемым типом
     */
    public static boolean isTypeCompatibleForType(Value value, Type expected) {
        if (value == null) return expected == null || expected.isDynamic();
        Type actual = inferTypeFromValue(value);
        return isTypeCompatibleForType(actual, expected);
    }

    /**
     * Выводит тип из значения Value
     */
    public static Type inferTypeFromValue(Value value) {
        if (value == null) return Type.dynamic();

        switch (value.getTag()) {
            case NUMBER:
                return Type.number();
            case STRING:
                return Type.string();
            case BOOLEAN:
                return Type.bool();
            case ARRAY:
                Type elementType = value.getArrayType();
                if (elementType == null) {
                    java.util.List<Value> elements = value.asArray();
                    if (!elements.isEmpty()) {
                        elementType = inferTypeFromValue(elements.get(0));
                    }
                    if (elementType == null) {
                        elementType = Type.dynamic();
                    }
                }
                return Type.arrayOf(elementType);
            case STRUCT:
                StructType structType = value.getStructType();
                if (structType != null) {
                    return Type.struct(structType.getName());
                }
                return Type.dynamic();
            case FUNCTION:
            case FUNCTION_TYPE:
                return Type.dynamic();
            case STRUCT_TYPE:
                StructType st = value.asStructType();
                return Type.struct(st.getName());
            default:
                return Type.dynamic();
        }
    }
}