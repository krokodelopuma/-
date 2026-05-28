// pars/Ast/Expression/ArrayLiteralExpression.java - НОВЫЙ ФАЙЛ
package pars.Ast.Expression;

import java.util.List;
import java.util.Objects;

public class ArrayLiteralExpression extends Expression {
    private final List<Expression> elements;

    public ArrayLiteralExpression(List<Expression> elements) {
        this.elements = elements;
    }

    public List<Expression> getElements() {
        return elements;
    }

    @Override
    public <R> R accept(ExpressionVisitor<R> visitor) {
        return visitor.visitArrayLiteral(this);
    }

    @Override
    public String toString() {
        return elements.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ArrayLiteralExpression that = (ArrayLiteralExpression) o;
        return Objects.equals(elements, that.elements);
    }

    @Override
    public int hashCode() {
        return Objects.hash(elements);
    }
}