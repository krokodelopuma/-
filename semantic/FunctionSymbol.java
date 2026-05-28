package semantic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class FunctionSymbol {
    private final String name;
    private final List<Type> parameterTypes;
    private final Type returnType;
    private final Type functionType;

    public FunctionSymbol(String name, List<Type> parameterTypes, Type returnType) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Function name cannot be null or empty");
        }

        this.name = name;
        this.parameterTypes = parameterTypes != null
                ? Collections.unmodifiableList(new ArrayList<>(parameterTypes))
                : Collections.emptyList();
        this.returnType = returnType != null ? returnType : Type.dynamic();
        this.functionType = Type.function(this.returnType, this.parameterTypes);
    }

    public String getName() {
        return name;
    }

    public List<Type> getParameterTypes() {
        return parameterTypes;
    }

    public Type getReturnType() {
        return returnType;
    }

    public Type getFunctionType() {
        return functionType;
    }

    public int getArity() {
        return parameterTypes.size();
    }

    public boolean isCompatibleWith(List<Type> argumentTypes) {
        if (argumentTypes == null) return false;
        if (parameterTypes.size() != argumentTypes.size()) return false;

        for (int i = 0; i < parameterTypes.size(); i++) {
            if (!argumentTypes.get(i).isAssignableTo(parameterTypes.get(i))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("fun ").append(name).append("(");
        for (int i = 0; i < parameterTypes.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(parameterTypes.get(i));
        }
        sb.append("): ").append(returnType);
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FunctionSymbol that = (FunctionSymbol) o;
        return Objects.equals(name, that.name) &&
                Objects.equals(parameterTypes, that.parameterTypes) &&
                Objects.equals(returnType, that.returnType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, parameterTypes, returnType);
    }
}