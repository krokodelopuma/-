package pars.Ast.Expression;

import java.util.Objects;

public class FieldAccessExpression extends Expression {
    private final Expression target;
    private final String field;

    public FieldAccessExpression(Expression target, String field) {
        this.target = target;
        this.field = field;
    }

    public Expression getTarget() {
        return target;
    }

    public String getField() {
        return field;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitFieldAccess(this);
    }

    @Override
    public String toString() {
        return target + "." + field;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FieldAccessExpression that = (FieldAccessExpression) o;
        return Objects.equals(target, that.target) &&
                Objects.equals(field, that.field);
    }

    @Override
    public int hashCode() {
        return Objects.hash(target, field);
    }
}