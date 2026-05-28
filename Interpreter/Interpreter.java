package Interpreter;

import pars.Ast.Expression.*;
import pars.Ast.Statement.*;
import org.example.TokenType;
import semantic.Type;
import semantic.TypeKind;

import java.util.*;

public class Interpreter implements ExpressionVisitor<Value>, StatementVisitor<Void> {

    private Environment environment = new Environment();

    public Environment getEnvironment() { return environment; }
    public void setEnvironment(Environment env) { this.environment = env; }

    public void executeStatement(Statement stmt) {
        stmt.accept(this);
    }

    public void interpret(List<Statement> statements) {
        TypeChecker.clearStructRegistry();

        try {
            for (Statement stmt : statements) {
                executeStatement(stmt);
            }
        } catch (ReturnSignal e) {
            System.err.println("Runtime Error: 'return' outside function");
        } catch (RuntimeException e) {
            System.err.println("Runtime Error: " + e.getMessage());
        }
    }

    private Value evaluate(Expression expr) {
        return expr.accept(this);
    }

    @Override
    public Void visitBlock(BlockStatement stmt) {
        Environment previous = environment;
        environment = environment.createChild();

        try {
            for (Statement s : stmt.getStatements()) {
                executeStatement(s);
            }
        } finally {
            environment = previous;
        }
        return null;
    }

    @Override
    public Void visitExpressionStatement(ExpressionStatement stmt) {
        evaluate(stmt.getExpression());
        return null;
    }

    @Override
    public Void visitFunctionDeclaration(FunctionDeclaration stmt) {
        FunctionValue func = new FunctionValue(stmt, environment);
        environment.define(stmt.getName(), Value.function(func));
        return null;
    }

    @Override
    public Void visitIf(IfStatement stmt) {
        Value condition = evaluate(stmt.getCondition());
        if (condition.asBoolean()) {
            executeStatement(stmt.getThenBranch());
        } else if (stmt.getElseBranch() != null) {
            executeStatement(stmt.getElseBranch());
        }
        return null;
    }

    @Override
    public Void visitPrint(PrintStatement stmt) {
        Value value = evaluate(stmt.getExpression());
        System.out.println(value);
        return null;
    }

    @Override
    public Void visitReturn(ReturnStatement stmt) {
        Value result;
        if (stmt.hasValue()) {
            result = evaluate(stmt.getValue());
        } else {
            result = Value.nil();
        }
        throw new ReturnSignal(result);
    }

    @Override
    public Void visitStructDeclaration(StructDeclaration stmt) {
        StructType structType = new StructType(stmt);
        environment.define(stmt.getName(), Value.structType(structType));
        TypeChecker.registerStruct(stmt);
        return null;
    }

    @Override
    public Void visitVar(VarStatement stmt) {
        Value value;

        if (stmt.hasInitializer()) {
            Expression initializer = stmt.getInitializer();

            if (initializer instanceof StructLiteralExpression structLit) {
                if (structLit.getStructName() == null && stmt.hasExplicitType()) {
                    String structName = stmt.getType().getStructName();
                    if (structName != null) {
                        structLit.setStructName(structName);
                    }
                }
            }

            value = evaluate(initializer);
        } else {
            value = Value.nil();
        }

        if (stmt.hasExplicitType()) {
            environment.define(stmt.getName(), value, stmt.getType());
        } else {
            environment.define(stmt.getName(), value);
        }
        return null;
    }

    @Override
    public Void visitWhile(WhileStatement stmt) {
        while (evaluate(stmt.getCondition()).asBoolean()) {
            executeStatement(stmt.getBody());
        }
        return null;
    }

    @Override
    public Value visitArrayAccess(ArrayAccessExpression expr) {
        Value array = evaluate(expr.getArray());
        Value index = evaluate(expr.getIndex());

        List<Value> list = array.asArray();
        int idx = (int) index.asNumber();

        if (idx < 0 || idx >= list.size()) {
            throw new RuntimeException("Array index out of bounds: " + idx);
        }

        return list.get(idx);
    }

    @Override
    public Value visitAssign(AssignExpression expr) {
        Value value = evaluate(expr.getValue());

        if (expr.getTarget() instanceof VariableExpression var) {
            Type varType = environment.getVariableType(var.getName());
            if (varType != null && !TypeChecker.isTypeCompatible(value, varType)) {
                throw new RuntimeException("Type mismatch for variable '" + var.getName() +
                        "': expected " + varType + ", got " + value.getTag());
            }
            environment.set(var.getName(), value);
        } else if (expr.getTarget() instanceof FieldAccessExpression field) {
            Value target = evaluate(field.getTarget());
            if (target.getTag() != Value.TypeTag.STRUCT) {
                throw new RuntimeException("Cannot access field on non-struct value");
            }

            StructType structType = target.getStructType();
            if (structType != null) {
                Type fieldType = structType.getFieldType(field.getField());
                if (fieldType != null && !TypeChecker.isTypeCompatible(value, fieldType)) {
                    throw new RuntimeException("Type mismatch for field '" + field.getField() +
                            "': expected " + fieldType + ", got " + value.getTag());
                }
            }

            target.asStruct().put(field.getField(), value);
        } else if (expr.getTarget() instanceof ArrayAccessExpression arr) {
            Value array = evaluate(arr.getArray());
            Value index = evaluate(arr.getIndex());
            int idx = (int) index.asNumber();
            List<Value> list = array.asArray();
            if (idx < 0 || idx >= list.size()) {
                throw new RuntimeException("Array index out of bounds: " + idx);
            }

            Type arrayType = array.getArrayType();
            if (arrayType != null && arrayType.getElementType() != null) {
                Type elementType = arrayType.getElementType();
                if (!TypeChecker.isTypeCompatible(value, elementType)) {
                    throw new RuntimeException("Type mismatch for array element: expected " +
                            elementType + ", got " + value.getTag());
                }
            }

            list.set(idx, value);
        } else {
            throw new RuntimeException("Invalid assignment target");
        }

        return value;
    }

    @Override
    public Value visitBinary(BinaryExpression expr) {
        Value left = evaluate(expr.getLeft());
        Value right = evaluate(expr.getRight());

        switch (expr.getOperator()) {
            case PLUS: return left.add(right);
            case MINUS: return left.subtract(right);
            case STAR: return left.multiply(right);
            case SLASH: return left.divide(right);
            case EQEQ: return Value.bool(left.valueEquals(right));
            case NEQ: return Value.bool(!left.valueEquals(right));
            case LT: return left.lessThan(right);
            case LTEQ: return left.lessOrEqual(right);
            case GT: return left.greaterThan(right);
            case GTEQ: return left.greaterOrEqual(right);
            case AND: return Value.bool(left.asBoolean() && right.asBoolean());
            case OR: return Value.bool(left.asBoolean() || right.asBoolean());
            case STAR_STAR: return Value.number(Math.pow(left.asNumber(), right.asNumber()));
            default:
                throw new RuntimeException("Unknown binary operator: " + expr.getOperator());
        }
    }

    @Override
    public Value visitBooleanLiteral(BooleanLiteralExpression expr) {
        return Value.bool(expr.getValue());
    }

    @Override
    public Value visitCall(CallExpression expr) {
        Value callee = evaluate(expr.getCallee());

        if (!callee.isCallable()) {
            throw new RuntimeException("Cannot call non-function value: " + callee.getTag());
        }

        FunctionValue function = callee.getCallableFunction();
        List<Value> args = new ArrayList<>();
        for (Expression arg : expr.getArguments()) {
            args.add(evaluate(arg));
        }

        return function.call(args, this);
    }

    @Override
    public Value visitFieldAccess(FieldAccessExpression expr) {
        Value target = evaluate(expr.getTarget());

        if (target.getTag() != Value.TypeTag.STRUCT) {
            throw new RuntimeException("Cannot access field on non-struct value: " + target.getTag());
        }

        Map<String, Value> struct = target.asStruct();

        if (!struct.containsKey(expr.getField())) {
            throw new RuntimeException("Field '" + expr.getField() + "' not found");
        }

        return struct.get(expr.getField());
    }

    @Override
    public Value visitNumber(NumberExpression expr) {
        return Value.number(expr.getValue());
    }

    @Override
    public Value visitPostfix(PostfixExpression expr) {
        Expression target = expr.getOperand();

        Value oldValue = evaluate(target);

        if (oldValue.getTag() != Value.TypeTag.NUMBER) {
            throw new RuntimeException("Cannot increment/decrement non-number value: " + oldValue.getTag());
        }

        double oldNum = oldValue.asNumber();
        double newNum = expr.getOperator() == TokenType.PLUS_PLUS ? oldNum + 1 : oldNum - 1;
        Value newVal = Value.number(newNum);

        if (target instanceof VariableExpression var) {
            Type varType = environment.getVariableType(var.getName());
            if (varType != null && !TypeChecker.isTypeCompatible(newVal, varType)) {
                throw new RuntimeException("Type mismatch for variable '" + var.getName() +
                        "': expected " + varType + ", got number");
            }
            environment.set(var.getName(), newVal);
        } else if (target instanceof FieldAccessExpression field) {
            Value obj = evaluate(field.getTarget());
            if (obj.getTag() != Value.TypeTag.STRUCT) {
                throw new RuntimeException("Cannot access field on non-struct value");
            }
            StructType structType = obj.getStructType();
            if (structType != null) {
                Type fieldType = structType.getFieldType(field.getField());
                if (fieldType != null && !TypeChecker.isTypeCompatible(newVal, fieldType)) {
                    throw new RuntimeException("Type mismatch for field '" + field.getField() +
                            "': expected " + fieldType + ", got number");
                }
            }
            obj.asStruct().put(field.getField(), newVal);
        } else if (target instanceof ArrayAccessExpression arr) {
            Value array = evaluate(arr.getArray());
            Value index = evaluate(arr.getIndex());
            List<Value> list = array.asArray();
            int idx = (int) index.asNumber();
            if (idx < 0 || idx >= list.size()) {
                throw new RuntimeException("Array index out of bounds: " + idx);
            }
            Type arrayType = array.getArrayType();
            if (arrayType != null && arrayType.getElementType() != null) {
                if (!TypeChecker.isTypeCompatible(newVal, arrayType.getElementType())) {
                    throw new RuntimeException("Type mismatch for array element: expected " +
                            arrayType.getElementType() + ", got number");
                }
            }
            list.set(idx, newVal);
        } else {
            throw new RuntimeException("Invalid operand for increment/decrement: " + target.getClass().getSimpleName());
        }

        return expr.isPrefix() ? newVal : Value.number(oldNum);
    }

    @Override
    public Value visitString(StringExpression expr) {
        return Value.string(expr.getValue());
    }

    @Override
    public Value visitTernary(TernaryExpression expr) {
        Value condition = evaluate(expr.getCondition());
        if (condition.asBoolean()) {
            return evaluate(expr.getThenExpr());
        } else {
            return evaluate(expr.getElseExpr());
        }
    }

    @Override
    public Value visitUnary(UnaryExpression expr) {
        Value right = evaluate(expr.getRight());

        switch (expr.getOperator()) {
            case MINUS: return right.negate();
            case EXCL: return right.not();
            default:
                throw new RuntimeException("Unknown unary operator: " + expr.getOperator());
        }
    }

    @Override
    public Value visitArrayLiteral(ArrayLiteralExpression expr) {
        List<Value> elements = new ArrayList<>();
        for (Expression elem : expr.getElements()) {
            elements.add(evaluate(elem));
        }
        Value arr = Value.array(elements);

        if (!elements.isEmpty()) {
            Type commonType = null;
            for (Value elem : elements) {
                Type elemType = TypeChecker.inferTypeFromValue(elem);
                if (commonType == null) {
                    commonType = elemType;
                } else if (!elemType.equals(commonType)) {
                    commonType = Type.commonSupertype(commonType, elemType);
                    if (commonType == null || commonType.isUnknown()) {
                        commonType = Type.dynamic();
                    }
                }
            }
            if (commonType != null && !commonType.isUnknown()) {
                arr.setArrayType(Type.arrayOf(commonType));
            }
        }

        return arr;
    }

    @Override
    public Value visitStructLiteral(StructLiteralExpression expr) {
        String structName = expr.getStructName();

        if (structName == null) {
            throw new RuntimeException("Struct literal without struct name. Use: StructName { field: value }");
        }

        Value structTypeValue = environment.get(structName);
        if (structTypeValue.getTag() != Value.TypeTag.STRUCT_TYPE) {
            throw new RuntimeException("'" + structName + "' is not a struct type");
        }

        StructType structType = structTypeValue.asStructType();

        Value instance = structType.createInstance();
        Map<String, Value> fields = instance.asStruct();

        for (Map.Entry<String, Expression> field : expr.getFields().entrySet()) {
            String fieldName = field.getKey();
            if (!structType.hasField(fieldName)) {
                throw new RuntimeException("Field '" + fieldName + "' not found in struct '" + structName + "'");
            }

            Value fieldValue = evaluate(field.getValue());

            Type expectedType = structType.getFieldType(fieldName);
            if (expectedType != null && !TypeChecker.isTypeCompatible(fieldValue, expectedType)) {
                throw new RuntimeException("Type mismatch for field '" + fieldName +
                        "': expected " + expectedType + ", got " + fieldValue.getTag());
            }

            fields.put(fieldName, fieldValue);
        }

        return instance;
    }

    @Override
    public Value visitVariable(VariableExpression expr) {
        return environment.get(expr.getName());
    }
}