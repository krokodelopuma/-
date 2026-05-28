package pars.Ast.Statement;

import pars.Ast.Expression.Expression;
import semantic.Type;
import java.util.Objects;

public class VarStatement extends Statement {
    private final String name;
    private final Type type;
    private final Expression initializer;

    public VarStatement(String name, Expression initializer) {
        this(name, null, initializer);
    }

    public VarStatement(String name, Type type, Expression initializer) {
        this.name = name;
        this.type = type;
        this.initializer = initializer;
    }

    public String getName() {
        return name;
    }

    public Type getType() {
        return type;
    }

    public boolean hasExplicitType() {
        return type != null;
    }

    public Expression getInitializer() {
        return initializer;
    }

    public boolean hasInitializer() {
        return initializer != null;
    }

    @Override
    public <R> R accept(StatementVisitor<R> visitor) {
        return visitor.visitVar(this);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("var ").append(name);
        if (type != null) {
            sb.append(": ").append(type);
        }
        if (initializer != null) {
            sb.append(" = ").append(initializer);
        }
        sb.append(";");
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        VarStatement that = (VarStatement) o;
        return Objects.equals(name, that.name) &&
                Objects.equals(type, that.type) &&
                Objects.equals(initializer, that.initializer);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, type, initializer);
    }
}