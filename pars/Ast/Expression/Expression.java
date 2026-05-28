package pars.Ast.Expression;

public abstract class Expression {
    public abstract <R> R accept(ExpressionVisitor<R> visitor);
}