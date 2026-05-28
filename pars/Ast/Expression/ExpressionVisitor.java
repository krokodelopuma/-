package pars.Ast.Expression;

public interface ExpressionVisitor<R> {
    R visitArrayAccess(ArrayAccessExpression expr);
    R visitAssign(AssignExpression expr);
    R visitBinary(BinaryExpression expr);
    R visitBooleanLiteral(BooleanLiteralExpression expr);
    R visitCall(CallExpression expr);
    R visitFieldAccess(FieldAccessExpression expr);
    R visitNumber(NumberExpression expr);
    R visitPostfix(PostfixExpression expr);
    R visitString(StringExpression expr);
    R visitTernary(TernaryExpression expr);
    R visitUnary(UnaryExpression expr);
    R visitVariable(VariableExpression expr);
    R visitArrayLiteral(ArrayLiteralExpression expr);
    R visitStructLiteral(StructLiteralExpression expr);
}