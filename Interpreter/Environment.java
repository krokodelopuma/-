package Interpreter;

import pars.Ast.Statement.Parameter;
import semantic.Type;
import semantic.TypeKind;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Environment {
    private final Environment parent;
    private final Map<String, Value> variables = new HashMap<>();
    private final Map<String, Type> variableTypes = new HashMap<>();

    public Environment() {
        this(null);
    }

    public Environment(Environment parent) {
        this.parent = parent;
    }

    public void define(String name, Value value) {
        define(name, value, null);
    }

    public void define(String name, Value value, Type type) {
        variables.put(name, value);
        if (type != null) {
            variableTypes.put(name, type);
        } else if (value != null) {
            Type inferredType = TypeChecker.inferTypeFromValue(value);
            if (inferredType != null) {
                Type existing = variableTypes.get(name);
                if (existing == null || existing.isDynamic()) {
                    variableTypes.put(name, inferredType);
                }
            }
        }
    }

    public void set(String name, Value value) {
        if (variables.containsKey(name)) {
            Type expectedType = variableTypes.get(name);

            if (expectedType != null && expectedType.isDynamic()) {
                Type newType = TypeChecker.inferTypeFromValue(value);
                if (newType != null && !newType.isDynamic()) {
                    variableTypes.put(name, newType);
                }
                variables.put(name, value);
                return;
            }

            if (expectedType != null && !TypeChecker.isTypeCompatible(value, expectedType)) {
                throw new RuntimeException("Type mismatch for variable '" + name +
                        "': expected " + expectedType + ", got " + value.getTag());
            }
            variables.put(name, value);
        } else if (parent != null) {
            parent.set(name, value);
        } else {
            throw new RuntimeException("Undefined variable: " + name);
        }
    }

    public Value get(String name) {
        if (variables.containsKey(name)) {
            return variables.get(name);
        } else if (parent != null) {
            return parent.get(name);
        } else {
            throw new RuntimeException("Undefined variable: " + name);
        }
    }

    public Type getVariableType(String name) {
        if (variableTypes.containsKey(name)) {
            return variableTypes.get(name);
        } else if (parent != null) {
            return parent.getVariableType(name);
        } else {
            return null;
        }
    }

    public void setVariableType(String name, Type type) {
        if (variableTypes.containsKey(name)) {
            variableTypes.put(name, type);
        } else if (parent != null) {
            parent.setVariableType(name, type);
        }
    }

    public boolean hasVariable(String name) {
        return variables.containsKey(name) || (parent != null && parent.hasVariable(name));
    }

    public Environment createChild() {
        return new Environment(this);
    }

    public void dumpTypes() {
        System.out.println("Environment types:");
        for (Map.Entry<String, Type> entry : variableTypes.entrySet()) {
            System.out.println("  " + entry.getKey() + " : " + entry.getValue());
        }
        if (parent != null) {
            System.out.println("  (parent)");
            parent.dumpTypes();
        }
    }
}