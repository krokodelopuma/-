package pars.Ast.Expression;

/**
 * Тернарный условный оператор: condition ? thenExpr : elseExpr
 * Пример: var max = (a > b) ? a : b;
 */
public class TernaryExpression extends Expression {
    private final Expression condition;
    private final Expression thenExpr;
    private final Expression elseExpr;

    public TernaryExpression(Expression condition, Expression thenExpr, Expression elseExpr) {
        this.condition = condition;
        this.thenExpr = thenExpr;
        this.elseExpr = elseExpr;
    }

    public Expression getCondition() {
        return condition;
    }

    public Expression getThenExpr() {
        return thenExpr;
    }

    public Expression getElseExpr() {
        return elseExpr;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitTernary(this);
    }

    @Override
    public String toString() {
        return "(" + condition + " ? " + thenExpr + " : " + elseExpr + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TernaryExpression that = (TernaryExpression) o;
        return condition.equals(that.condition) &&
                thenExpr.equals(that.thenExpr) &&
                elseExpr.equals(that.elseExpr);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(condition, thenExpr, elseExpr);
    }
}