package Interpreter;

import pars.Ast.Statement.StructDeclaration;
import semantic.Type;
import java.util.HashMap;
import java.util.Map;

public class StructType {
    private final StructDeclaration declaration;

    public StructType(StructDeclaration declaration) {
        if (declaration == null) {
            throw new IllegalArgumentException("StructDeclaration cannot be null");
        }
        this.declaration = declaration;
    }

    public Value createInstance() {
        Map<String, Value> fields = new HashMap<>();
        for (var field : declaration.getFields().entrySet()) {
            String fieldName = field.getKey();
            Type fieldType = field.getValue();
            Value defaultValue = getDefaultValueForType(fieldType);
            fields.put(fieldName, defaultValue);
        }
        Value instance = Value.struct(fields);
        instance.setStructType(this);
        return instance;
    }

    private Value getDefaultValueForType(Type type) {
        if (type == null) return Value.nil();

        switch (type.getKind()) {
            case NUMBER:
                return Value.number(0);
            case STRING:
                return Value.string("");
            case BOOLEAN:
                return Value.bool(false);
            case ARRAY:
                return Value.array(new java.util.ArrayList<>());
            case DYNAMIC:
            case UNKNOWN:
            case STRUCT:
                return Value.nil();
            default:
                return Value.nil();
        }
    }

    public StructDeclaration getDeclaration() {
        return declaration;
    }

    public boolean hasField(String name) {
        return declaration.hasField(name);
    }

    public Type getFieldType(String name) {
        return declaration.getFieldType(name);
    }

    public String getName() {
        return declaration.getName();
    }

    public Map<String, Type> getFields() {
        return declaration.getFields();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        StructType other = (StructType) obj;

        if (!declaration.getName().equals(other.declaration.getName())) {
            return false;
        }

        Map<String, Type> thisFields = getFields();
        Map<String, Type> otherFields = other.getFields();

        if (thisFields.size() != otherFields.size()) {
            return false;
        }

        for (Map.Entry<String, Type> entry : thisFields.entrySet()) {
            String fieldName = entry.getKey();
            Type thisFieldType = entry.getValue();
            Type otherFieldType = otherFields.get(fieldName);

            if (otherFieldType == null) {
                return false;
            }

            if (!thisFieldType.equals(otherFieldType)) {
                return false;
            }
        }

        return true;
    }

    @Override
    public int hashCode() {
        int result = declaration.getName().hashCode();
        for (Map.Entry<String, Type> entry : getFields().entrySet()) {
            result = 31 * result + entry.getKey().hashCode();
            result = 31 * result + entry.getValue().hashCode();
        }
        return result;
    }

    @Override
    public String toString() {
        return "<struct " + declaration.getName() + ">";
    }
}