package test;

import org.example.Lexer;
import org.example.LexerException;
import org.example.Token;
import pars.Ast.Statement.Statement;
import pars.AstPrinter;
import pars.Parser;
import pars.ParserException;

import java.util.List;

public class ParserTest {

    public static void main(String[] args) {
        System.out.println("=== PARSER TESTS ===\n");

        testVariablesAndExpressions();
        testControlFlow();
        testFunctions();
        testStructures();
        testArrays();
        testComplexProgram();
        testErrorHandling();

        System.out.println("\n=== PARSER TESTS COMPLETE ===");
    }

    private static void testVariablesAndExpressions() {
        System.out.println("--- Test 1: Variables and Expressions ---");
        String code = """
            var a = 10;
            var b = 20;
            var c = a + b * 2;
            var d = (a > b) ? a : b;
            var e = 2 ** 3;
            var counter = 0;
            counter++;
            ++counter;
            counter--;
            --counter;
            print c;
            print d;
            print e;
            print counter;
            """;
        runParserTest(code);
    }

    private static void testControlFlow() {
        System.out.println("--- Test 2: Control Flow (if/while) ---");
        String code = """
            var limit = 10;
            var current = 0;
            
            while (current < limit) {
                if (current == 5) {
                    print current * 100;
                } else {
                    print current;
                }
                current = current + 1;
            }
            
            var result = (10 > 5) ? "Yes" : "No";
            print result;
            """;
        runParserTest(code);
    }

    private static void testFunctions() {
        System.out.println("--- Test 3: Functions ---");
        String code = """
            fun factorial(n: number): number {
                if (n <= 1) {
                    return 1;
                } else {
                    return n * factorial(n - 1);
                }
            }
            
            fun square(x: number): number {
                return x * x;
            }
            
            fun greet(name: string) {
                print "Hello, " + name;
            }
            
            var result = factorial(5);
            print square(10);
            greet("World");
            """;
        runParserTest(code);
    }

    private static void testStructures() {
        System.out.println("--- Test 4: Structures ---");
        String code = """
            struct Point {
                x: number;
                y: number;
            }
            
            struct Rectangle {
                width: number;
                height: number;
            }
            
            struct Person {
                name: string;
                age: number;
            }
            
            var p: Point = Point { x: 10, y: 20 };
            var rect: Rectangle = Rectangle { width: 100, height: 50 };
            var person: Person = Person { name: "Alice", age: 30 };
            
            print p.x;
            print rect.width * rect.height;
            print person.name;
            
            p.x = 30;
            print p.x;
            """;
        runParserTest(code);
    }

    private static void testArrays() {
        System.out.println("--- Test 5: Arrays ---");
        String code = """
            var numbers: array<number> = [1, 2, 3, 4, 5];
            var mixed = [1, "two", 3, "four"];
            var matrix = [[1, 2], [3, 4], [5, 6]];
            var empty = [];
            
            print numbers[0];
            print matrix[1][0];
            print mixed[1];
            
            numbers[2] = 100;
            print numbers;
            """;
        runParserTest(code);
    }

    private static void testComplexProgram() {
        System.out.println("--- Test 6: Complex Program (All Features) ---");
        String code = """
            struct Point {
                x: number;
                y: number;
            }
            
            fun distance(p1: Point, p2: Point): number {
                var dx = p1.x - p2.x;
                var dy = p1.y - p2.y;
                return (dx * dx + dy * dy) ** 0.5;
            }
            
            var points: array<Point> = [
                Point { x: 0, y: 0 },
                Point { x: 3, y: 4 },
                Point { x: 6, y: 8 }
            ];
            
            var i = 0;
            while (i < 3) {
                var p = points[i];
                print "Point " + i + ": (" + p.x + ", " + p.y + ")";
                i = i + 1;
            }
            
            var d = distance(points[0], points[2]);
            print "Distance: " + d;
            
            var counter = 0;
            while (counter < 3) {
                print "Counter: " + counter;
                counter = counter + 1;
            }
            """;
        runParserTest(code);
    }

    private static void testErrorHandling() {
        System.out.println("--- Test 7: Error Handling ---");

        String[] errorCodes = {
                "var x = 10",
                "print;",
                "if (x > 5 {",
                "var = 10;",
                "fun test() {",
                "struct Point { x: number",
                "var arr = [1, 2, 3",
                "var p = Point { x: 10 }",
                "var q = { x: 10, y: 20 }"
        };

        for (int i = 0; i < errorCodes.length; i++) {
            System.out.println("  Test " + (i + 1) + ": " + errorCodes[i]);
            try {
                Lexer lexer = new Lexer(errorCodes[i]);
                List<Token> tokens = lexer.tokenize();
                Parser parser = new Parser(tokens);
                List<Statement> ast = parser.parse();
                System.out.println("    Unexpected: no error detected");
            } catch (ParserException e) {
                System.out.println("    Parser Error: " + e.getMessage());
            } catch (LexerException e) {
                System.out.println("    Lexer Error: " + e.getMessage());
            }
            System.out.println();
        }
    }

    private static void runParserTest(String code) {
        System.out.println("Code:\n" + code);
        System.out.println("--- AST ---");

        try {
            Lexer lexer = new Lexer(code);
            List<Token> tokens = lexer.tokenize();
            Parser parser = new Parser(tokens);
            List<Statement> ast = parser.parse();

            System.out.println("Parsing successful! " + ast.size() + " top-level statements.");
            AstPrinter printer = new AstPrinter();
            printer.print(ast);

        } catch (ParserException e) {
            System.err.println("Parser Error: " + e.getMessage());
        } catch (LexerException e) {
            System.err.println("Lexer Error: " + e.getMessage());
        }
        System.out.println();
    }
}