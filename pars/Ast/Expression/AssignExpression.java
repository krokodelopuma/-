package pars.Ast.Expression;

import java.util.Objects;

public class AssignExpression extends Expression {
    private final Expression target;  // VariableExpression, FieldAccessExpression, ArrayAccessExpression
    private final Expression value;

    public AssignExpression(Expression target, Expression value) {
        this.target = target;
        this.value = value;
    }

    public Expression getTarget() {
        return target;
    }

    public Expression getValue() {
        return value;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitAssign(this);
    }

    @Override
    public String toString() {
        return target + " = " + value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AssignExpression that = (AssignExpression) o;
        return Objects.equals(target, that.target) &&
                Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(target, value);
    }
}