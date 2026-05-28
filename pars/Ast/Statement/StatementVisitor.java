package pars.Ast.Statement;

public interface StatementVisitor<R> {
    R visitBlock(BlockStatement stmt);
    R visitExpressionStatement(ExpressionStatement stmt);
    R visitFunctionDeclaration(FunctionDeclaration stmt);
    R visitIf(IfStatement stmt);
    R visitPrint(PrintStatement stmt);
    R visitReturn(ReturnStatement stmt);
    R visitStructDeclaration(StructDeclaration stmt);
    R visitVar(VarStatement stmt);
    R visitWhile(WhileStatement stmt);
}