package pars;

import pars.Ast.Expression.*;
import pars.Ast.Statement.*;

import java.util.List;
import java.util.Map;

public class AstPrinter {

    public void print(List<Statement> statements) {
        System.out.println("Root (Program)");
        for (int i = 0; i < statements.size(); i++) {
            printNode(statements.get(i), "", i == statements.size() - 1);
        }
    }

    private void printNode(Object node, String indent, boolean isLast) {
        if (node == null) return;

        String marker = isLast ? "└── " : "├── ";
        System.out.print(indent + marker);

        String childIndent = indent + (isLast ? "    " : "│   ");

        // ===== STATEMENTS =====
        if (node instanceof VarStatement v) {
            System.out.println("VarStatement: " + v.getName());
            if (v.getInitializer() != null) {
                printNode(v.getInitializer(), childIndent, true);
            }

        } else if (node instanceof PrintStatement p) {
            System.out.println("PrintStatement");
            printNode(p.getExpression(), childIndent, true);

        } else if (node instanceof IfStatement i) {
            System.out.println("IfStatement");
            printNode(i.getCondition(), childIndent, false);
            printNode(i.getThenBranch(), childIndent, i.getElseBranch() == null);
            if (i.getElseBranch() != null) {
                printNode(i.getElseBranch(), childIndent, true);
            }

        } else if (node instanceof WhileStatement w) {
            System.out.println("WhileStatement");
            printNode(w.getCondition(), childIndent, false);
            printNode(w.getBody(), childIndent, true);

        } else if (node instanceof BlockStatement b) {
            System.out.println("BlockStatement");
            List<Statement> stmts = b.getStatements();
            for (int j = 0; j < stmts.size(); j++) {
                printNode(stmts.get(j), childIndent, j == stmts.size() - 1);
            }

        } else if (node instanceof ExpressionStatement e) {
            System.out.println("ExpressionStatement");
            printNode(e.getExpression(), childIndent, true);

        } else if (node instanceof FunctionDeclaration f) {
            System.out.println("FunctionDeclaration: " + f.getName() + " -> " + f.getReturnType());
            String paramsIndent = childIndent + (isLast ? "    " : "│   ");
            for (Parameter p : f.getParameters()) {
                System.out.println(paramsIndent + "├── Parameter: " + p.getName() + ": " + p.getType());
            }
            printNode(f.getBody(), childIndent, true);

        } else if (node instanceof ReturnStatement r) {
            System.out.println("ReturnStatement" + (r.hasValue() ? "" : " (void)"));
            if (r.hasValue()) {
                printNode(r.getValue(), childIndent, true);
            }

        } else if (node instanceof StructDeclaration s) {
            System.out.println("StructDeclaration: " + s.getName());
            for (var field : s.getFields().entrySet()) {
                System.out.println(childIndent + "├── Field: " + field.getKey() + ": " + field.getValue());
            }

            // ===== EXPRESSIONS =====
        } else if (node instanceof BinaryExpression bin) {
            System.out.println("BinaryExpression: " + bin.getOperator());
            printNode(bin.getLeft(), childIndent, false);
            printNode(bin.getRight(), childIndent, true);

        } else if (node instanceof UnaryExpression un) {
            System.out.println("UnaryExpression: " + un.getOperator());
            printNode(un.getRight(), childIndent, true);

        } else if (node instanceof AssignExpression assign) {
            System.out.println("AssignExpression:");
            printNode(assign.getTarget(), childIndent, false);
            printNode(assign.getValue(), childIndent, true);

        } else if (node instanceof ArrayAccessExpression arr) {
            System.out.println("ArrayAccessExpression:");
            printNode(arr.getArray(), childIndent, false);
            printNode(arr.getIndex(), childIndent, true);

            // pars/AstPrinter.java - добавить в соответствующий блок
        } else if (node instanceof ArrayLiteralExpression arrLit) {
            System.out.println("ArrayLiteral: " + arrLit.getElements().size() + " elements");
            String elemIndent = childIndent + (isLast ? "    " : "│   ");
            List<Expression> elems = arrLit.getElements();
            for (int i = 0; i < elems.size(); i++) {
                boolean isLastElem = (i == elems.size() - 1);
                printNode(elems.get(i), elemIndent, isLastElem);
            }

            // В AstPrinter.java, в метод printNode, добавить после обработки ArrayLiteralExpression:

        } else if (node instanceof StructLiteralExpression structLit) {
            System.out.println("StructLiteral: " + (structLit.getStructName() != null ? structLit.getStructName() : "anonymous"));
            String fieldsIndent = childIndent + (isLast ? "    " : "│   ");
            var fields = structLit.getFields();
            int fieldCount = fields.size();
            int idx = 0;
            for (Map.Entry<String, Expression> field : fields.entrySet()) {
                boolean isLastField = (idx == fieldCount - 1);
                System.out.print(fieldsIndent + (isLastField ? "└── " : "├── "));
                System.out.println("Field: " + field.getKey() + " = ");
                printNode(field.getValue(), fieldsIndent + (isLastField ? "    " : "│   "), true);
                idx++;
            }


        } else if (node instanceof CallExpression call) {
            System.out.println("CallExpression:");
            printNode(call.getCallee(), childIndent, false);
            String argsIndent = childIndent + "│   ";
            List<Expression> args = call.getArguments();
            for (int i = 0; i < args.size(); i++) {
                boolean isLastArg = (i == args.size() - 1);
                String argMarker = isLastArg ? "└── " : "├── ";
                System.out.print(argsIndent + argMarker);
                System.out.println("Argument " + i + ":");
                printNode(args.get(i), argsIndent + (isLastArg ? "    " : "│   "), true);
            }

        } else if (node instanceof FieldAccessExpression field) {
            System.out.println("FieldAccessExpression:");
            printNode(field.getTarget(), childIndent, false);
            System.out.println(childIndent + "└── Field: " + field.getField());

        } else if (node instanceof PostfixExpression post) {
            String prefix = post.isPrefix() ? "prefix" : "postfix";
            System.out.println("PostfixExpression: " + post.getOperator() + " (" + prefix + ")");
            printNode(post.getOperand(), childIndent, true);

        } else if (node instanceof TernaryExpression tern) {
            System.out.println("TernaryExpression:");
            printNode(tern.getCondition(), childIndent, false);
            printNode(tern.getThenExpr(), childIndent, false);
            printNode(tern.getElseExpr(), childIndent, true);

            // ===== LITERALS =====
        } else if (node instanceof NumberExpression num) {
            System.out.println("Number: " + num.getValue());

        } else if (node instanceof StringExpression str) {
            System.out.println("String: \"" + str.getValue() + "\"");

        } else if (node instanceof BooleanLiteralExpression bool) {
            System.out.println("Boolean: " + bool.getValue());

        } else if (node instanceof VariableExpression varExpr) {
            System.out.println("Variable: " + varExpr.getName());

        } else {
            System.out.println("Unknown Node: " + node.getClass().getSimpleName());
        }
    }
}