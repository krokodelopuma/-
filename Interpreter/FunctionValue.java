package Interpreter;

import pars.Ast.Statement.FunctionDeclaration;
import pars.Ast.Statement.Parameter;
import semantic.Type;
import semantic.TypeKind;

import java.util.List;

public class FunctionValue {
    private final FunctionDeclaration declaration;
    private final Environment closure;

    public FunctionValue(FunctionDeclaration declaration, Environment closure) {
        this.declaration = declaration;
        this.closure = closure;
    }

    public FunctionDeclaration getDeclaration() {
        return declaration;
    }

    public Environment getClosure() {
        return closure;
    }

    public String getName() {
        return declaration.getName();
    }

    public List<Parameter> getParameters() {
        return declaration.getParameters();
    }

    public Type getReturnType() {
        return declaration.getReturnType();
    }

    /**
     * Вызывает функцию с переданными аргументами
     */
    public Value call(List<Value> args, Interpreter interpreter) {
        if (args.size() != declaration.getParameters().size()) {
            throw new RuntimeException("Expected " + declaration.getParameters().size() +
                    " arguments, got " + args.size());
        }

        List<Parameter> params = declaration.getParameters();
        for (int i = 0; i < params.size(); i++) {
            Parameter param = params.get(i);
            Type paramType = param.getType();
            Value argValue = args.get(i);

            if (paramType != null && !TypeChecker.isTypeCompatible(argValue, paramType)) {
                throw new RuntimeException("Type mismatch for parameter '" + param.getName() +
                        "' in function '" + declaration.getName() + "': expected " + paramType +
                        ", got " + argValue.getTag());
            }
        }

        Environment callEnv = new Environment(closure);

        for (int i = 0; i < params.size(); i++) {
            Parameter param = params.get(i);
            Value argValue = args.get(i);
            Type paramType = param.getType();

            if (paramType != null) {
                callEnv.define(param.getName(), argValue, paramType);
            } else {
                callEnv.define(param.getName(), argValue);
            }
        }

        Environment previousEnv = interpreter.getEnvironment();
        interpreter.setEnvironment(callEnv);

        Value result;
        try {
            interpreter.executeStatement(declaration.getBody());
            result = Value.nil();
        } catch (ReturnSignal signal) {
            result = signal.value;

            Type returnType = declaration.getReturnType();
            if (returnType != null && !returnType.isDynamic()) {
                if (returnType.getKind() == TypeKind.VOID) {
                    if (result.getTag() != Value.TypeTag.NIL) {
                        throw new RuntimeException("Void function '" + declaration.getName() +
                                "' cannot return a value");
                    }
                } else {
                    if (!TypeChecker.isTypeCompatible(result, returnType)) {
                        throw new RuntimeException("Type mismatch in function '" + declaration.getName() +
                                "': expected return type " + returnType + ", got " + result.getTag());
                    }
                }
            }
        } finally {
            interpreter.setEnvironment(previousEnv);
        }

        return result != null ? result : Value.nil();
    }

    @Override
    public String toString() {
        return "<function " + declaration.getName() + ">";
    }
}