package Interpreter;

import semantic.Type;

import java.util.*;

public class Value {
    public enum TypeTag {
        NUMBER, STRING, BOOLEAN, ARRAY, STRUCT, NIL, FUNCTION, STRUCT_TYPE, FUNCTION_TYPE
    }

    private final TypeTag tag;
    private final Object value;
    private StructType structType;
    private Type arrayType;

    public StructType getStructType() { return structType; }
    public void setStructType(StructType structType) { this.structType = structType; }
    public Type getArrayType() { return arrayType; }
    public void setArrayType(Type type) { this.arrayType = type; }

    public Value(TypeTag tag, Object value) {
        this.tag = tag;
        this.value = value;
    }

    public static Value number(double num) { return new Value(TypeTag.NUMBER, num); }
    public static Value string(String str) { return new Value(TypeTag.STRING, str); }
    public static Value bool(boolean b) { return new Value(TypeTag.BOOLEAN, b); }

    public static Value array(List<Value> elements) {
        Value arr = new Value(TypeTag.ARRAY, new ArrayList<>(elements));
        return arr;
    }

    public static Value struct(Map<String, Value> fields) {
        return new Value(TypeTag.STRUCT, new HashMap<>(fields));
    }

    public static Value nil() { return new Value(TypeTag.NIL, null); }
    public static Value function(FunctionValue func) { return new Value(TypeTag.FUNCTION, func); }
    public static Value functionType(FunctionValue func) { return new Value(TypeTag.FUNCTION_TYPE, func); }
    public static Value structType(StructType structType) { return new Value(TypeTag.STRUCT_TYPE, structType); }

    public TypeTag getTag() { return tag; }
    public Object getValue() { return value; }

    public double asNumber() {
        if (tag == TypeTag.NUMBER) {
            return (double) value;
        }
        if (tag == TypeTag.STRING) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException e) {
                throw new RuntimeException("Cannot convert string to number: " + value);
            }
        }
        throw new RuntimeException("Expected number, got " + tag);
    }

    public String asString() {
        switch (tag) {
            case STRING:
                return (String) value;
            case NUMBER:
                double num = (double) value;
                if (num == (long) num) {
                    return Long.toString((long) num);
                }
                return Double.toString(num);
            case BOOLEAN:
                return Boolean.toString((boolean) value);
            case NIL:
                return "nil";
            case ARRAY:
                return asArray().toString();
            case STRUCT:
                Map<String, Value> structMap = asStruct();
                StringBuilder sb = new StringBuilder();
                sb.append(structType != null ? structType.getName() : "struct");
                sb.append("{ ");
                boolean first = true;
                for (Map.Entry<String, Value> entry : structMap.entrySet()) {
                    if (!first) sb.append(", ");
                    first = false;
                    sb.append(entry.getKey()).append(": ").append(entry.getValue());
                }
                sb.append(" }");
                return sb.toString();
            case FUNCTION:
                return value.toString();
            case FUNCTION_TYPE:
                return value.toString();
            case STRUCT_TYPE:
                return value.toString();
            default:
                return String.valueOf(value);
        }
    }

    public boolean asBoolean() {
        switch (tag) {
            case BOOLEAN: return (boolean) value;
            case NUMBER:  return asNumber() != 0;
            case STRING:  return !((String) value).isEmpty();
            case NIL:     return false;
            default:      return true;
        }
    }

    @SuppressWarnings("unchecked")
    public List<Value> asArray() {
        if (tag != TypeTag.ARRAY) {
            throw new RuntimeException("Expected array, got " + tag);
        }
        return (List<Value>) value;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Value> asStruct() {
        if (tag != TypeTag.STRUCT) {
            throw new RuntimeException("Expected struct, got " + tag);
        }
        return (Map<String, Value>) value;
    }

    public FunctionValue asFunction() {
        if (tag != TypeTag.FUNCTION) {
            throw new RuntimeException("Expected function, got " + tag);
        }
        return (FunctionValue) value;
    }

    public FunctionValue asFunctionType() {
        if (tag != TypeTag.FUNCTION_TYPE) {
            throw new RuntimeException("Expected function type, got " + tag);
        }
        return (FunctionValue) value;
    }

    public StructType asStructType() {
        if (tag != TypeTag.STRUCT_TYPE) {
            throw new RuntimeException("Expected struct type, got " + tag);
        }
        return (StructType) value;
    }

    public boolean isCallable() {
        return tag == TypeTag.FUNCTION || tag == TypeTag.FUNCTION_TYPE;
    }

    public FunctionValue getCallableFunction() {
        if (tag == TypeTag.FUNCTION) {
            return asFunction();
        }
        if (tag == TypeTag.FUNCTION_TYPE) {
            return asFunctionType();
        }
        throw new RuntimeException("Value is not callable: " + tag);
    }

    public Value add(Value other) {
        if (tag == TypeTag.NUMBER && other.tag == TypeTag.NUMBER) {
            return number(asNumber() + other.asNumber());
        }
        return string(asString() + other.asString());
    }

    public Value subtract(Value other) {
        checkNumber(other);
        return number(asNumber() - other.asNumber());
    }

    public Value multiply(Value other) {
        checkNumber(other);
        return number(asNumber() * other.asNumber());
    }

    public Value divide(Value other) {
        checkNumber(other);
        if (other.asNumber() == 0) throw new RuntimeException("Division by zero");
        return number(asNumber() / other.asNumber());
    }

    public Value negate() {
        checkNumber();
        return number(-asNumber());
    }

    public Value not() {
        return bool(!asBoolean());
    }

    public boolean valueEquals(Value other) {
        if (this == other) return true;
        if (other == null) return false;
        if (tag != other.tag) return false;

        switch (tag) {
            case NUMBER:
                return Math.abs(asNumber() - other.asNumber()) < 1e-12;
            case STRING:
                return asString().equals(other.asString());
            case BOOLEAN:
                return asBoolean() == other.asBoolean();
            case NIL:
                return true;
            case ARRAY:
                return arrayValueEquals(other);
            case STRUCT:
                return structValueEquals(other);
            case FUNCTION:
                return asFunction() == other.asFunction();
            case FUNCTION_TYPE:
                return asFunctionType() == other.asFunctionType();
            case STRUCT_TYPE:
                StructType thisType = asStructType();
                StructType otherType = other.asStructType();
                return thisType.equals(otherType);
            default:
                return Objects.equals(value, other.value);
        }
    }

    private boolean arrayValueEquals(Value other) {
        List<Value> thisList = asArray();
        List<Value> otherList = other.asArray();
        if (thisList.size() != otherList.size()) return false;
        for (int i = 0; i < thisList.size(); i++) {
            if (!thisList.get(i).valueEquals(otherList.get(i))) return false;
        }
        return true;
    }

    private boolean structValueEquals(Value other) {
        Map<String, Value> thisMap = asStruct();
        Map<String, Value> otherMap = other.asStruct();
        if (thisMap.size() != otherMap.size()) return false;
        for (Map.Entry<String, Value> entry : thisMap.entrySet()) {
            String key = entry.getKey();
            if (!otherMap.containsKey(key)) return false;
            if (!entry.getValue().valueEquals(otherMap.get(key))) return false;
        }
        return true;
    }

    public Value equals(Value other) { return bool(valueEquals(other)); }
    public Value notEquals(Value other) { return bool(!valueEquals(other)); }

    public Value lessThan(Value other) {
        checkNumber(other);
        return bool(asNumber() < other.asNumber());
    }

    public Value lessOrEqual(Value other) {
        checkNumber(other);
        return bool(asNumber() <= other.asNumber());
    }

    public Value greaterThan(Value other) {
        checkNumber(other);
        return bool(asNumber() > other.asNumber());
    }

    public Value greaterOrEqual(Value other) {
        checkNumber(other);
        return bool(asNumber() >= other.asNumber());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        return valueEquals((Value) obj);
    }

    @Override
    public int hashCode() {
        switch (tag) {
            case NUMBER: return Double.hashCode(asNumber());
            case STRING: return asString().hashCode();
            case BOOLEAN: return Boolean.hashCode(asBoolean());
            case NIL: return 0;
            case ARRAY: return asArray().hashCode();
            case STRUCT: return asStruct().hashCode();
            case STRUCT_TYPE:
                return asStructType().hashCode();
            case FUNCTION:
            case FUNCTION_TYPE:
                return System.identityHashCode(value);
            default: return Objects.hashCode(value);
        }
    }

    @Override
    public String toString() {
        return asString();
    }

    private void checkNumber() {
        if (tag != TypeTag.NUMBER && tag != TypeTag.STRING) {
            throw new RuntimeException("Expected number, got " + tag);
        }
    }

    private void checkNumber(Value other) {
        boolean thisOk = tag == TypeTag.NUMBER || tag == TypeTag.STRING;
        boolean otherOk = other.tag == TypeTag.NUMBER || other.tag == TypeTag.STRING;
        if (!thisOk || !otherOk) {
            throw new RuntimeException("Expected numbers, got " + tag + " and " + other.tag);
        }
    }
}