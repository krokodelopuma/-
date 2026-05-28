package pars;

import org.example.Token;
import org.example.TokenType;
import pars.Ast.Expression.*;
import pars.Ast.Statement.*;
import semantic.Type;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Parser {
    private final List<Token> tokens;
    private int position;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.position = 0;
    }

    public List<Statement> parse() {
        List<Statement> statements = new ArrayList<>();
        while (!isAtEnd()) {
            statements.add(parseDeclaration());
        }
        return statements;
    }

    private Statement parseDeclaration() {
        if (match(TokenType.VAR)) return parseVarDeclaration();
        if (match(TokenType.FUN)) return parseFunctionDeclaration();
        if (match(TokenType.STRUCT)) return parseStructDeclaration();
        return parseStatement();
    }

    private Statement parseFunctionDeclaration() {
        Token name = consume(TokenType.ID, "Ожидается имя функции.");

        consume(TokenType.LPAREN, "Ожидается '(' после имени функции.");

        List<Parameter> params = new ArrayList<>();

        if (!check(TokenType.RPAREN)) {
            do {
                Token paramName = consume(TokenType.ID, "Ожидается имя параметра.");

                Type paramType = Type.dynamic();
                if (match(TokenType.COLON)) {
                    paramType = parseType();
                }

                params.add(new Parameter(paramName.getLexeme(), paramType));
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RPAREN, "Ожидается ')' после параметров.");

        Type returnType = Type.dynamic();
        if (match(TokenType.COLON)) {
            returnType = parseType();
        }

        Statement body = parseStatement();

        return new FunctionDeclaration(name.getLexeme(), params, returnType, body);
    }

    private Statement parseStructDeclaration() {
        Token name = consume(TokenType.ID, "Ожидается имя структуры.");
        consume(TokenType.LBRACE, "Ожидается '{' после имени структуры.");

        Map<String, Type> fields = new HashMap<>();

        while (!check(TokenType.RBRACE)) {
            Token fieldName = consume(TokenType.ID, "Ожидается имя поля.");
            consume(TokenType.COLON, "Ожидается ':' после имени поля.");
            Type fieldType = parseType();
            fields.put(fieldName.getLexeme(), fieldType);
            consume(TokenType.SEMICOLON, "Ожидается ';' после объявления поля.");
        }

        consume(TokenType.RBRACE, "Ожидается '}' после структуры.");

        return new StructDeclaration(name.getLexeme(), fields);
    }

    private Type parseType() {
        if (match(TokenType.ID)) {
            String typeName = previous().getLexeme();

            if (typeName.equals("array") && match(TokenType.LT)) {
                Type elementType = parseType();
                consume(TokenType.GT, "Ожидается '>' после типа элемента массива.");
                return Type.arrayOf(elementType);
            }

            return switch (typeName) {
                case "number" -> Type.number();
                case "string" -> Type.string();
                case "bool" -> Type.bool();
                default -> Type.struct(typeName);
            };
        }
        throw error(peek(), "Ожидается тип (number, string, bool, array<type> или имя структуры)");
    }

    private Statement parseStatement() {
        if (match(TokenType.IF)) return parseIfStatement();
        if (match(TokenType.WHILE)) return parseWhileStatement();
        if (match(TokenType.PRINT)) return parsePrintStatement();
        if (match(TokenType.LBRACE)) return new BlockStatement(parseBlock());
        if (match(TokenType.RETURN)) return parseReturnStatement();
        return parseExpressionStatement();
    }

    private Statement parseVarDeclaration() {
        Token name = consume(TokenType.ID, "Ожидается имя переменной.");

        Type varType = null;
        if (match(TokenType.COLON)) {
            varType = parseType();
        }

        Expression initializer = null;
        if (match(TokenType.EQ)) {
            initializer = parseExpression();
        }

        consume(TokenType.SEMICOLON, "Ожидается ';' после объявления переменной.");

        if (varType != null) {
            return new VarStatement(name.getLexeme(), varType, initializer);
        }
        return new VarStatement(name.getLexeme(), initializer);
    }

    private Statement parseIfStatement() {
        consume(TokenType.LPAREN, "Ожидается '(' после 'if'.");
        Expression condition = parseExpression();
        consume(TokenType.RPAREN, "Ожидается ')' после условия 'if'.");

        Statement thenBranch = parseStatement();
        Statement elseBranch = null;

        if (match(TokenType.ELSE)) {
            elseBranch = parseStatement();
        }

        return new IfStatement(condition, thenBranch, elseBranch);
    }

    private Statement parseReturnStatement() {
        Expression value = null;
        if (!check(TokenType.SEMICOLON)) {
            value = parseExpression();
        }
        consume(TokenType.SEMICOLON, "Ожидается ';' после return.");
        return new ReturnStatement(value);
    }

    private Statement parseWhileStatement() {
        consume(TokenType.LPAREN, "Ожидается '(' после 'while'.");
        Expression condition = parseExpression();
        consume(TokenType.RPAREN, "Ожидается ')' после условия 'while'.");

        Statement body = parseStatement();
        return new WhileStatement(condition, body);
    }

    private Statement parsePrintStatement() {
        Expression value = parseExpression();
        consume(TokenType.SEMICOLON, "Ожидается ';' после значения.");
        return new PrintStatement(value);
    }

    private Statement parseExpressionStatement() {
        Expression expr = parseExpression();
        consume(TokenType.SEMICOLON, "Ожидается ';' после выражения.");
        return new ExpressionStatement(expr);
    }

    private List<Statement> parseBlock() {
        List<Statement> statements = new ArrayList<>();

        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            statements.add(parseDeclaration());
        }

        consume(TokenType.RBRACE, "Ожидается '}' после блока.");
        return statements;
    }

    private Expression parseExpression() {
        return parseTernary();
    }

    private Expression parseTernary() {
        Expression expr = parseAssignment();

        if (match(TokenType.QUESTION)) {
            Expression thenExpr = parseExpression();
            consume(TokenType.COLON, "Ожидается ':' в тернарном операторе");
            Expression elseExpr = parseExpression();
            return new TernaryExpression(expr, thenExpr, elseExpr);
        }

        return expr;
    }

    private Expression parseAssignment() {
        Expression expr = parseLogicalOr();

        if (match(TokenType.EQ)) {
            Token equals = previous();
            Expression value = parseAssignment();

            if (expr instanceof VariableExpression ||
                    expr instanceof FieldAccessExpression ||
                    expr instanceof ArrayAccessExpression) {
                return new AssignExpression(expr, value);
            }

            throw error(equals, "Недопустимая цель для присваивания.");
        }

        return expr;
    }

    private Expression parseLogicalOr() {
        Expression expr = parseLogicalAnd();

        while (match(TokenType.OR)) {
            TokenType op = previous().getType();
            Expression right = parseLogicalAnd();
            expr = new BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parseLogicalAnd() {
        Expression expr = parseEquality();

        while (match(TokenType.AND)) {
            TokenType op = previous().getType();
            Expression right = parseEquality();
            expr = new BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parseEquality() {
        Expression expr = parseComparison();

        while (match(TokenType.EQEQ, TokenType.NEQ)) {
            TokenType op = previous().getType();
            Expression right = parseComparison();
            expr = new BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parseComparison() {
        Expression expr = parseTerm();

        while (match(TokenType.LT, TokenType.LTEQ, TokenType.GT, TokenType.GTEQ)) {
            TokenType op = previous().getType();
            Expression right = parseTerm();
            expr = new BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parseTerm() {
        Expression expr = parseFactor();

        while (match(TokenType.PLUS, TokenType.MINUS)) {
            TokenType op = previous().getType();
            Expression right = parseFactor();
            expr = new BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parseFactor() {
        Expression expr = parseExponentiation();

        while (match(TokenType.STAR, TokenType.SLASH)) {
            TokenType op = previous().getType();
            Expression right = parseExponentiation();
            expr = new BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parseUnary() {
        if (match(TokenType.EXCL, TokenType.MINUS)) {
            TokenType op = previous().getType();
            Expression right = parseUnary();
            return new UnaryExpression(op, right);
        }

        if (match(TokenType.PLUS_PLUS, TokenType.MINUS_MINUS)) {
            TokenType op = previous().getType();
            Expression operand = parseUnary();
            return new PostfixExpression(operand, op, true);
        }

        return parsePostfix();
    }

    private Expression parseExponentiation() {
        Expression expr = parseUnary();

        while (match(TokenType.STAR_STAR)) {
            TokenType op = previous().getType();
            Expression right = parseUnary();
            expr = new BinaryExpression(expr, op, right);
        }

        return expr;
    }

    private Expression parsePostfix() {
        Expression expr = parsePrimary();

        if (match(TokenType.PLUS_PLUS, TokenType.MINUS_MINUS)) {
            TokenType op = previous().getType();
            return new PostfixExpression(expr, op, false);
        }

        return expr;
    }

    private Expression parsePrimary() {
        if (match(TokenType.NUMBER)) {
            double value = Double.parseDouble(previous().getLexeme());
            return new NumberExpression(value);
        }

        if (match(TokenType.STRING)) {
            String value = previous().getLexeme();
            return new StringExpression(value);
        }

        if (match(TokenType.LBRACKET)) {
            return parseArrayLiteral();
        }

        if (match(TokenType.LBRACE)) {
            throw error(peek(), "Anonymous structs are not allowed. Use: StructName { field: value }");
        }

        if (match(TokenType.ID)) {
            String name = previous().getLexeme();
            Expression expr = new VariableExpression(name);

            if (match(TokenType.LPAREN)) {
                List<Expression> args = new ArrayList<>();

                if (!check(TokenType.RPAREN)) {
                    do {
                        args.add(parseExpression());
                    } while (match(TokenType.COMMA));
                }

                consume(TokenType.RPAREN, "Ожидается ')' после аргументов.");
                expr = new CallExpression(expr, args);
            }

            while (match(TokenType.LBRACKET)) {
                Expression index = parseExpression();
                consume(TokenType.RBRACKET, "Ожидается ']' после индекса массива.");
                expr = new ArrayAccessExpression(expr, index);
            }

            while (match(TokenType.DOT)) {
                Token field = consume(TokenType.ID, "Ожидается имя поля.");
                expr = new FieldAccessExpression(expr, field.getLexeme());
            }

            if (match(TokenType.LBRACE)) {
                return parseStructLiteralWithName(name, expr);
            }

            return expr;
        }

        if (match(TokenType.TRUE)) return new BooleanLiteralExpression(true);
        if (match(TokenType.FALSE)) return new BooleanLiteralExpression(false);

        if (match(TokenType.LPAREN)) {
            Expression expr = parseExpression();
            consume(TokenType.RPAREN, "Ожидается ')' после выражения.");
            return expr;
        }

        Token token = peek();
        throw error(token, "Ожидается выражение.");
    }

    private Expression parseStructLiteralWithName(String structName, Expression baseExpr) {
        Map<String, Expression> fields = parseStructFields();
        return new StructLiteralExpression(structName, fields);
    }

    private Map<String, Expression> parseStructFields() {
        Map<String, Expression> fields = new HashMap<>();

        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            Token fieldName = consume(TokenType.ID, "Ожидается имя поля.");
            consume(TokenType.COLON, "Ожидается ':' после имени поля.");
            Expression value = parseExpression();
            fields.put(fieldName.getLexeme(), value);

            if (!check(TokenType.RBRACE)) {
                if (match(TokenType.COMMA, TokenType.SEMICOLON)) {
                } else if (!check(TokenType.RBRACE)) {
                    consume(TokenType.COMMA, "Ожидается ',' или ';' между полями структуры.");
                }
            }
        }

        consume(TokenType.RBRACE, "Ожидается '}' после инициализации структуры.");

        return fields;
    }

    private boolean match(TokenType... types) {
        for (TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private boolean check(TokenType type) {
        if (isAtEnd()) return false;
        return peek().getType() == type;
    }

    private Token advance() {
        if (!isAtEnd()) position++;
        return previous();
    }

    private boolean isAtEnd() {
        return peek().getType() == TokenType.EOF;
    }

    private Token peek() {
        return tokens.get(position);
    }

    private Token previous() {
        return tokens.get(position - 1);
    }

    private Token consume(TokenType type, String message) {
        if (check(type)) return advance();
        Token token = peek();
        throw error(token, message);
    }

    private ParserException error(Token token, String message) {
        String full = "[Parser Error] Line " + token.getLine() + ", Col " + token.getColumn() + ": " + message;
        return new ParserException(full);
    }

    private Expression parseArrayLiteral() {
        List<Expression> elements = new ArrayList<>();

        if (!check(TokenType.RBRACKET)) {
            do {
                elements.add(parseExpression());
            } while (match(TokenType.COMMA));
        }

        consume(TokenType.RBRACKET, "Ожидается ']' после элементов массива.");
        return new ArrayLiteralExpression(elements);
    }
}