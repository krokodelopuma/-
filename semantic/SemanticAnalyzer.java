package semantic;

import pars.Ast.Expression.*;
import pars.Ast.Statement.*;

import java.util.*;

public class SemanticAnalyzer {

    private SemanticEnvironment environment = new SemanticEnvironment();
    private final List<String> errors = new ArrayList<>();
    private final Set<String> warned = new HashSet<>();
    private FunctionSymbol currentFunction = null;
    private boolean inLoop = false;

    public List<String> getErrors() {
        return errors;
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public void analyze(List<Statement> statements) {
        environment = new SemanticEnvironment();

        // Первый проход: регистрация функций и структур
        for (Statement s : statements) {
            if (s instanceof FunctionDeclaration func) {
                registerFunction(func);
            } else if (s instanceof StructDeclaration struct) {
                registerStruct(struct);
            }
        }

        // Второй проход: анализ тел функций и остальных statements
        for (Statement s : statements) {
            if (s instanceof FunctionDeclaration func) {
                analyzeFunction(func);
            } else {
                visitStatement(s);
            }
        }

        checkUnused(environment);
    }

    private void registerFunction(FunctionDeclaration func) {
        List<Type> paramTypes = new ArrayList<>();
        for (Parameter p : func.getParameters()) {
            Type paramType = p.getType();
            if (paramType == null || paramType.isDynamic()) {
                paramType = Type.dynamic();
            } else {
                paramType = resolveType(paramType);
            }
            paramTypes.add(paramType);
        }

        Type returnType = func.getReturnType();
        if (returnType == null || returnType.isDynamic()) {
            returnType = Type.dynamic();
        } else {
            returnType = resolveType(returnType);
        }

        FunctionSymbol symbol = new FunctionSymbol(
                func.getName(),
                paramTypes,
                returnType
        );

        if (!environment.defineFunction(func.getName(), symbol)) {
            errors.add("Функция '" + func.getName() + "' уже объявлена.");
        }
    }

    private void registerStruct(StructDeclaration struct) {
        if (!environment.defineStruct(struct.getName(), struct)) {
            errors.add("Структура '" + struct.getName() + "' уже объявлена.");
            return;
        }
        Type canonical = environment.getOrCreateStructType(struct.getName());
        struct.setType(canonical);
    }

    private void analyzeFunction(FunctionDeclaration func) {
        SemanticEnvironment prevEnv = environment;
        FunctionSymbol prevFunc = currentFunction;

        environment = new SemanticEnvironment(environment);

        FunctionSymbol registeredFunction = environment.getFunction(func.getName());
        if (registeredFunction != null) {
            currentFunction = registeredFunction;
        } else {
            List<Type> paramTypes = func.getParameters().stream()
                    .map(p -> {
                        Type t = p.getType();
                        return t != null ? resolveType(t) : Type.dynamic();
                    })
                    .toList();
            Type returnType = func.getReturnType() != null ? resolveType(func.getReturnType()) : Type.dynamic();
            currentFunction = new FunctionSymbol(func.getName(), paramTypes, returnType);
            environment.defineFunction(func.getName(), currentFunction);
        }

        // Регистрируем функцию как переменную в текущем окружении (для рекурсии)
        Type functionType = Type.function(currentFunction.getReturnType(), currentFunction.getParameterTypes());
        environment.defineVariable(func.getName(), true, functionType);

        List<Parameter> params = func.getParameters();
        for (int i = 0; i < params.size(); i++) {
            Parameter p = params.get(i);
            Type paramType = p.getType();
            if (paramType == null || paramType.isDynamic()) {
                paramType = Type.dynamic();
            } else {
                paramType = resolveType(paramType);
            }
            environment.defineVariable(p.getName(), true, paramType);
        }

        func.getBody().accept(new StatementVisitorImpl());

        Type returnType = currentFunction.getReturnType();
        if (returnType != null && !returnType.isDynamic() && returnType.getKind() != TypeKind.VOID) {
            boolean hasReturn = checkHasReturn(func.getBody());
            if (!hasReturn) {
                errors.add("Функция '" + func.getName() + "' должна возвращать значение типа " + returnType);
            }
        }

        environment = prevEnv;
        currentFunction = prevFunc;
    }

    private boolean checkHasReturn(Statement body) {
        if (body instanceof ReturnStatement) {
            return true;
        }
        if (body instanceof BlockStatement block) {
            for (Statement stmt : block.getStatements()) {
                if (stmt instanceof ReturnStatement) {
                    return true;
                }
                if (stmt instanceof IfStatement ifStmt) {
                    boolean thenHasReturn = checkHasReturn(ifStmt.getThenBranch());
                    boolean elseHasReturn = ifStmt.getElseBranch() != null && checkHasReturn(ifStmt.getElseBranch());
                    if (thenHasReturn && elseHasReturn) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private class StatementVisitorImpl implements StatementVisitor<Void> {
        @Override
        public Void visitBlock(BlockStatement stmt) {
            analyzeBlock(stmt);
            return null;
        }

        @Override
        public Void visitExpressionStatement(ExpressionStatement stmt) {
            visitExpression(stmt.getExpression());
            return null;
        }

        @Override
        public Void visitFunctionDeclaration(FunctionDeclaration stmt) {
            return null;
        }

        @Override
        public Void visitIf(IfStatement stmt) {
            analyzeIf(stmt);
            return null;
        }

        @Override
        public Void visitPrint(PrintStatement stmt) {
            analyzePrint(stmt);
            return null;
        }

        @Override
        public Void visitReturn(ReturnStatement stmt) {
            analyzeReturn(stmt);
            return null;
        }

        @Override
        public Void visitStructDeclaration(StructDeclaration stmt) {
            return null;
        }

        @Override
        public Void visitVar(VarStatement stmt) {
            analyzeVar(stmt);
            return null;
        }

        @Override
        public Void visitWhile(WhileStatement stmt) {
            analyzeWhile(stmt);
            return null;
        }
    }

    private void visitStatement(Statement stmt) {
        stmt.accept(new StatementVisitorImpl());
    }

    // ========== унифицированная проверка совместимости ==========
    private boolean isRuntimeCompatible(Type actual, Type expected) {
        if (expected == null || expected.isDynamic()) return true;
        if (actual == null) return expected.isDynamic();
        if (actual.equals(expected)) return true;

        // Автоконверсия number -> string
        if (expected.isString() && actual.isNumber()) return true;

        // Структуры: сравниваем по полям
        if (expected.isStruct() && actual.isStruct()) {
            StructDeclaration expectedStruct = environment.getStruct(expected.getStructName());
            StructDeclaration actualStruct = environment.getStruct(actual.getStructName());
            if (expectedStruct == null || actualStruct == null) return false;
            return expectedStruct.isCompatibleWith(actualStruct);
        }

        // Функции: сигнатура
        if (expected.isFunction() && actual.isFunction()) {
            // Проверка возвращаемого типа (ковариантность)
            if (!actual.getReturnType().isAssignableTo(expected.getReturnType())) {
                return false;
            }
            // Проверка параметров (контравариантность)
            if (expected.getParameterTypes().size() != actual.getParameterTypes().size()) {
                return false;
            }
            for (int i = 0; i < expected.getParameterTypes().size(); i++) {
                if (!expected.getParameterTypes().get(i).isAssignableTo(actual.getParameterTypes().get(i))) {
                    return false;
                }
            }
            return true;
        }

        return false;
    }

    private void analyzeVar(VarStatement stmt) {
        Type declaredType = stmt.hasExplicitType() ? resolveType(stmt.getType()) : null;
        Type initType = null;

        if (stmt.hasInitializer()) {
            Expression init = stmt.getInitializer();

            if (init instanceof StructLiteralExpression structLit) {
                if (structLit.getStructName() == null && stmt.hasExplicitType() && declaredType != null && declaredType.isStruct()) {
                    String structName = declaredType.getStructName();
                    if (structName != null) {
                        structLit.setStructName(structName);
                    }
                }
            }

            initType = visitExpression(init);
        }

        Type finalType;
        if (declaredType != null) {
            finalType = declaredType;
            if (stmt.hasInitializer() && initType != null && !isRuntimeCompatible(initType, finalType)) {
                errors.add("Несовместимые типы: нельзя присвоить " + initType +
                        " переменной типа " + finalType);
            }
        } else if (stmt.hasInitializer() && initType != null) {
            finalType = initType;
        } else {
            finalType = Type.dynamic();
        }

        if (!environment.defineVariable(stmt.getName(), stmt.hasInitializer(), finalType)) {
            errors.add("Переменная '" + stmt.getName() + "' уже объявлена.");
        }
    }

    private void analyzePrint(PrintStatement stmt) {
        visitExpression(stmt.getExpression());
    }

    private void analyzeBlock(BlockStatement stmt) {
        SemanticEnvironment prev = environment;
        environment = new SemanticEnvironment(prev);

        for (Statement s : stmt.getStatements()) {
            visitStatement(s);
        }

        checkUnused(environment);
        environment = prev;
    }

    private void analyzeIf(IfStatement stmt) {
        Type cond = visitExpression(stmt.getCondition());
        if (!cond.isBoolean() && !cond.isDynamic()) {
            errors.add("Условие if должно быть boolean, получено: " + cond);
        }

        visitStatement(stmt.getThenBranch());
        if (stmt.getElseBranch() != null) {
            visitStatement(stmt.getElseBranch());
        }
    }

    private void analyzeWhile(WhileStatement stmt) {
        Type cond = visitExpression(stmt.getCondition());
        if (!cond.isBoolean() && !cond.isDynamic()) {
            errors.add("Условие while должно быть boolean, получено: " + cond);
        }

        boolean prevInLoop = inLoop;
        inLoop = true;
        visitStatement(stmt.getBody());
        inLoop = prevInLoop;
    }

    private void analyzeReturn(ReturnStatement stmt) {
        if (currentFunction == null) {
            errors.add("Return вне функции.");
            return;
        }

        Type returnType = currentFunction.getReturnType();

        if (returnType.isDynamic() || returnType.getKind() == TypeKind.VOID) {
            if (stmt.hasValue()) {
                errors.add("Void/dynamic функция не должна возвращать значение.");
            }
            return;
        }

        if (!stmt.hasValue()) {
            errors.add("Функция должна возвращать значение типа " + returnType);
            return;
        }

        Type valueType = visitExpression(stmt.getValue());
        if (!isRuntimeCompatible(valueType, returnType)) {
            errors.add("Несовместимые типы: функция возвращает " + returnType +
                    ", но получено " + valueType);
        }
    }

    private class ExpressionVisitorImpl implements ExpressionVisitor<Type> {
        @Override
        public Type visitArrayAccess(ArrayAccessExpression expr) {
            return analyzeArrayAccess(expr);
        }

        @Override
        public Type visitAssign(AssignExpression expr) {
            return analyzeAssign(expr);
        }

        @Override
        public Type visitBinary(BinaryExpression expr) {
            return analyzeBinary(expr);
        }

        @Override
        public Type visitBooleanLiteral(BooleanLiteralExpression expr) {
            return Type.bool();
        }

        @Override
        public Type visitCall(CallExpression expr) {
            return analyzeCall(expr);
        }

        @Override
        public Type visitFieldAccess(FieldAccessExpression expr) {
            return analyzeFieldAccess(expr);
        }

        @Override
        public Type visitNumber(NumberExpression expr) {
            return Type.number();
        }

        @Override
        public Type visitPostfix(PostfixExpression expr) {
            return analyzePostfix(expr);
        }

        @Override
        public Type visitString(StringExpression expr) {
            return Type.string();
        }

        @Override
        public Type visitTernary(TernaryExpression expr) {
            return analyzeTernary(expr);
        }

        @Override
        public Type visitUnary(UnaryExpression expr) {
            return analyzeUnary(expr);
        }

        @Override
        public Type visitVariable(VariableExpression expr) {
            return analyzeVarExpr(expr);
        }

        @Override
        public Type visitArrayLiteral(ArrayLiteralExpression expr) {
            return analyzeArrayLiteral(expr);
        }

        @Override
        public Type visitStructLiteral(StructLiteralExpression expr) {
            return analyzeStructLiteral(expr);
        }
    }

    private Type visitExpression(Expression expr) {
        return expr.accept(new ExpressionVisitorImpl());
    }

    private Type analyzeVarExpr(VariableExpression expr) {
        SymbolInfo s = environment.getVariable(expr.getName());

        if (s == null) {
            errors.add("Использование необъявленной переменной '" + expr.getName() + "'.");
            return Type.dynamic();
        }

        s.setUsed(true);

        if (!s.isInitialized()) {
            errors.add("Использование неинициализированной переменной '" + expr.getName() + "'.");
        }

        return s.getType();
    }

    private Type analyzeAssign(AssignExpression expr) {
        Type targetType = getAssignTargetType(expr.getTarget());
        Type valueType = visitExpression(expr.getValue());

        if (!isRuntimeCompatible(valueType, targetType)) {
            errors.add("Несовместимые типы: нельзя присвоить " + valueType +
                    " цели типа " + targetType);
        }

        if (expr.getTarget() instanceof VariableExpression varExpr) {
            SymbolInfo s = environment.getVariable(varExpr.getName());
            if (s != null) {
                s.setInitialized(true);
                if (s.getType().isDynamic() && !valueType.isDynamic()) {
                    s.setType(valueType);
                }
            }
        }

        return targetType;
    }

    private Type getAssignTargetType(Expression target) {
        if (target instanceof VariableExpression var) {
            SymbolInfo s = environment.getVariable(var.getName());
            return s != null ? s.getType() : Type.dynamic();
        }
        if (target instanceof FieldAccessExpression field) {
            Type structType = visitExpression(field.getTarget());
            if (structType.isStruct()) {
                StructDeclaration struct = environment.getStruct(structType.getStructName());
                if (struct != null) {
                    Type fieldType = struct.getCanonicalFieldType(field.getField());
                    return fieldType != null ? fieldType : Type.dynamic();
                }
            }
            return Type.dynamic();
        }
        if (target instanceof ArrayAccessExpression arr) {
            Type arrayType = visitExpression(arr.getArray());
            if (arrayType.isArray()) {
                return arrayType.getElementType();
            }
            return Type.dynamic();
        }
        return Type.dynamic();
    }

    private Type analyzeBinary(BinaryExpression expr) {
        Type left = visitExpression(expr.getLeft());
        Type right = visitExpression(expr.getRight());

        switch (expr.getOperator()) {
            case PLUS:
                if (left.isNumber() && right.isNumber()) return Type.number();
                if (left.isString() || right.isString()) return Type.string();
                if (left.isDynamic() || right.isDynamic()) return Type.dynamic();
                errors.add("Оператор + не применим к типам " + left + " и " + right);
                return Type.dynamic();

            case MINUS:
            case STAR:
            case SLASH:
            case STAR_STAR:
                if (left.isNumber() && right.isNumber()) return Type.number();
                if (left.isDynamic() || right.isDynamic()) return Type.dynamic();
                errors.add("Арифметическая операция требует числа, получено: " + left + " и " + right);
                return Type.dynamic();

            case LT:
            case GT:
            case LTEQ:
            case GTEQ:
            case EQEQ:
            case NEQ:
                return Type.bool();

            case AND:
            case OR:
                if (left.isBoolean() && right.isBoolean()) return Type.bool();
                if (left.isDynamic() || right.isDynamic()) return Type.dynamic();
                errors.add("Логическая операция требует boolean, получено: " + left + " и " + right);
                return Type.dynamic();

            default:
                return Type.dynamic();
        }
    }

    private Type analyzeUnary(UnaryExpression expr) {
        Type right = visitExpression(expr.getRight());

        switch (expr.getOperator()) {
            case MINUS:
                if (right.isNumber()) return Type.number();
                if (right.isDynamic()) return Type.dynamic();
                errors.add("Унарный - применим только к числам, получено: " + right);
                return Type.dynamic();

            case EXCL:
                if (right.isBoolean()) return Type.bool();
                if (right.isDynamic()) return Type.dynamic();
                errors.add("Оператор ! применим только к boolean, получено: " + right);
                return Type.dynamic();

            default:
                return Type.dynamic();
        }
    }

    private Type analyzeArrayAccess(ArrayAccessExpression expr) {
        Type arrayType = visitExpression(expr.getArray());
        Type indexType = visitExpression(expr.getIndex());

        if (!indexType.isNumber() && !indexType.isDynamic()) {
            errors.add("Индекс массива должен быть числом, получено: " + indexType);
        }

        if (arrayType.isArray()) {
            return arrayType.getElementType();
        }
        if (arrayType.isDynamic()) {
            return Type.dynamic();
        }
        errors.add("Оператор [] применим только к массивам, получено: " + arrayType);
        return Type.dynamic();
    }

    private Type analyzeCall(CallExpression expr) {
        Type calleeType = visitExpression(expr.getCallee());

        if (calleeType.isFunction()) {
            List<Type> expectedParamTypes = calleeType.getParameterTypes();
            List<Expression> args = expr.getArguments();

            if (expectedParamTypes.size() != args.size()) {
                errors.add("Неверное количество аргументов: ожидается " +
                        expectedParamTypes.size() + ", получено " + args.size());
                return calleeType.getReturnType();
            }

            for (int i = 0; i < args.size(); i++) {
                Type argType = visitExpression(args.get(i));
                Type expectedType = expectedParamTypes.get(i);
                if (!isRuntimeCompatible(argType, expectedType)) {
                    errors.add("Несовместимый тип аргумента " + (i + 1) +
                            ": ожидается " + expectedType + ", получено " + argType);
                }
            }

            return calleeType.getReturnType();
        }

        if (calleeType.isDynamic()) {
            return Type.dynamic();
        }

        errors.add("Вызов возможен только для функций, получено: " + calleeType);
        return Type.dynamic();
    }

    private Type analyzeFieldAccess(FieldAccessExpression expr) {
        Type targetType = visitExpression(expr.getTarget());

        if (targetType.isStruct()) {
            String structName = targetType.getStructName();
            StructDeclaration struct = environment.getStruct(structName);
            if (struct == null) {
                errors.add("Структура '" + structName + "' не объявлена.");
                return Type.dynamic();
            }

            Type fieldType = struct.getCanonicalFieldType(expr.getField());
            if (fieldType == null) {
                errors.add("Поле '" + expr.getField() + "' не найдено в структуре '" + structName + "'.");
                return Type.dynamic();
            }

            return resolveType(fieldType);
        }

        if (targetType.isDynamic()) {
            return Type.dynamic();
        }

        errors.add("Оператор . применим только к структурам, получено: " + targetType);
        return Type.dynamic();
    }

    private Type analyzePostfix(PostfixExpression expr) {
        Type operandType = visitExpression(expr.getOperand());

        if (!operandType.isNumber() && !operandType.isDynamic()) {
            errors.add("Операторы ++ и -- применимы только к числам, получено: " + operandType);
        }

        if (expr.getOperand() instanceof VariableExpression varExpr) {
            SymbolInfo s = environment.getVariable(varExpr.getName());
            if (s != null) {
                s.setInitialized(true);
            }
        }

        return Type.number();
    }

    private Type analyzeTernary(TernaryExpression expr) {
        Type conditionType = visitExpression(expr.getCondition());

        if (!conditionType.isBoolean() && !conditionType.isDynamic()) {
            errors.add("Условие в тернарном операторе должно быть boolean, получено: " + conditionType);
        }

        Type thenType = visitExpression(expr.getThenExpr());
        Type elseType = visitExpression(expr.getElseExpr());

        if (thenType.equals(elseType)) {
            return thenType;
        }
        if (thenType.isNumber() && elseType.isNumber()) {
            return Type.number();
        }
        if (thenType.isString() || elseType.isString()) {
            return Type.string();
        }
        if (thenType.isDynamic() || elseType.isDynamic()) {
            return Type.dynamic();
        }

        Type common = Type.commonSupertype(thenType, elseType);
        if (common != null && !common.isUnknown()) {
            return common;
        }

        return Type.dynamic();
    }

    private Type analyzeArrayLiteral(ArrayLiteralExpression expr) {
        Type elementType = null;

        for (Expression elem : expr.getElements()) {
            Type elemType = visitExpression(elem);
            if (elementType == null) {
                elementType = elemType;
            } else if (!elementType.equals(elemType)) {
                Type common = Type.commonSupertype(elementType, elemType);
                if (common != null && !common.isUnknown()) {
                    elementType = common;
                } else {
                    errors.add("Массив не может содержать элементы несовместимых типов: " +
                            elementType + " и " + elemType);
                    elementType = Type.dynamic();
                }
            }
        }

        if (elementType == null) {
            elementType = Type.dynamic();
        }

        return environment.getOrCreateArrayType(elementType);
    }

    private Type analyzeStructLiteral(StructLiteralExpression expr) {
        String structName = expr.getStructName();

        if (structName == null) {
            errors.add("Структурный литерал должен указывать имя структуры (например, Point { x: 10, y: 20 })");
            return Type.dynamic();
        }

        StructDeclaration struct = environment.getStruct(structName);
        if (struct == null) {
            errors.add("Неизвестная структура: '" + structName + "'");
            return Type.dynamic();
        }

        Map<String, Expression> providedFields = expr.getFields();
        Map<String, Type> expectedFields = struct.getCanonicalFields();

        // Проверка на лишние поля
        for (String fieldName : providedFields.keySet()) {
            if (!expectedFields.containsKey(fieldName)) {
                errors.add("Поле '" + fieldName + "' не существует в структуре '" + structName +
                        "'. Доступные поля: " + expectedFields.keySet());
            }
        }

        // Проверка на отсутствующие поля
        for (Map.Entry<String, Type> expected : expectedFields.entrySet()) {
            String fieldName = expected.getKey();
            if (!providedFields.containsKey(fieldName)) {
                errors.add("Отсутствует обязательное поле '" + fieldName + "' в структуре '" + structName + "'");
            }
        }

        // Проверка типов полей - ИСПРАВЛЕНО: используем isRuntimeCompatible
        for (Map.Entry<String, Expression> field : providedFields.entrySet()) {
            String fieldName = field.getKey();
            Type expectedType = expectedFields.get(fieldName);

            if (expectedType != null) {
                Expression fieldValue = field.getValue();
                Type fieldType = visitExpression(fieldValue);
                if (!isRuntimeCompatible(fieldType, expectedType)) {
                    errors.add("Несовместимые типы для поля '" + fieldName + "': ожидается " +
                            expectedType + ", получено " + fieldType);
                }
            }
        }

        Type canonical = struct.getType();
        return canonical != null ? canonical : Type.struct(structName);
    }

    private void checkUnused(SemanticEnvironment env) {
        for (SymbolInfo s : env.getLocalVariables()) {
            if (!s.isUsed() && s.isInitialized()) {
                String key = System.identityHashCode(env) + ":" + s.getName();
                if (!warned.contains(key)) {
                    warned.add(key);
                    errors.add("[Semantic Warning] Переменная '" + s.getName() + "' объявлена, но не использовалась.");
                }
            }
        }
    }

    private Type resolveType(Type t) {
        if (t == null) return Type.dynamic();
        if (t.getKind() == TypeKind.ARRAY) {
            Type elem = t.getElementType();
            Type resolvedElem = resolveType(elem);
            return environment.getOrCreateArrayType(resolvedElem);
        }
        if (t.getKind() == TypeKind.STRUCT) {
            String name = t.getStructName();
            if (name == null) return Type.dynamic();
            Type st = environment.getOrCreateStructType(name);
            return st;
        }
        if (t.getKind() == TypeKind.FUNCTION) {
            Type returnType = resolveType(t.getReturnType());
            List<Type> paramTypes = new ArrayList<>();
            if (t.getParameterTypes() != null) {
                for (Type param : t.getParameterTypes()) {
                    paramTypes.add(resolveType(param));
                }
            }
            return Type.function(returnType, paramTypes);
        }
        return t;
    }
}