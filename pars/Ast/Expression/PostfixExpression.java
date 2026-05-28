package pars.Ast.Expression;

import org.example.TokenType;
import java.util.Objects;

public class PostfixExpression extends Expression {
    private final Expression operand;
    private final TokenType operator;  // PLUS_PLUS или MINUS_MINUS
    private final boolean isPrefix;    // true для ++i, false для i++

    public PostfixExpression(Expression operand, TokenType operator, boolean isPrefix) {
        this.operand = operand;
        this.operator = operator;
        this.isPrefix = isPrefix;
    }

    public Expression getOperand() {
        return operand;
    }

    public TokenType getOperator() {
        return operator;
    }

    public boolean isPrefix() {
        return isPrefix;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitPostfix(this);  // ИСПРАВЛЕНО
    }

    @Override
    public String toString() {
        if (isPrefix) {
            return operator + operand.toString();
        } else {
            return operand.toString() + operator;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PostfixExpression that = (PostfixExpression) o;
        return isPrefix == that.isPrefix &&
                Objects.equals(operand, that.operand) &&
                operator == that.operator;
    }

    @Override
    public int hashCode() {
        return Objects.hash(operand, operator, isPrefix);
    }
}