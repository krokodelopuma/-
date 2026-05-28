package test;

import org.example.Lexer;
import org.example.Token;
import pars.Ast.Statement.Statement;
import pars.Parser;
import semantic.SemanticAnalyzer;

import java.util.List;

public class SemanticTest {

    public static void main(String[] args) {
        System.out.println("=== SEMANTIC ANALYZER TESTS ===\n");

        testVariableErrors();
        testFunctionErrors();
        testStructureErrors();
        testArrayErrors();
        testTypeCompatibility();
        testCorrectPrograms();

        System.out.println("\n=== SEMANTIC ANALYZER TESTS COMPLETE ===");
    }

    private static void testVariableErrors() {
        System.out.println("--- Test 1: Variable Errors ---");
        String code = """
            var limit = 10;
            var current;
            
            print limit;
            print current;
            
            current = 5;
            print current;
            
            if (unknownVar > 0) {
                print 123;
            }
            
            {
                var x = 10;
                var y;
                print x;
            }
            
            z = 100;
            """;
        analyzeCode(code);
    }

    private static void testFunctionErrors() {
        System.out.println("--- Test 2: Function Errors ---");
        String code = """
            fun add(a: number, b: number): number {
                return a + b;
            }
            
            fun wrongReturn(): number {
                print "no return";
            }
            
            fun wrongParamType(a: string): number {
                return a + 5;
            }
            
            fun missingReturn(): number {
                if (true) {
                    return 1;
                }
            }
            
            var result = add(5, "10");
            print result;
            """;
        analyzeCode(code);
    }

    private static void testStructureErrors() {
        System.out.println("--- Test 3: Structure Errors ---");
        String code = """
            struct Point {
                x: number;
                y: number;
            }
            
            struct ColorPoint {
                x: number;
                y: number;
                color: string;
            }
            
            var p: Point = Point { x: 10, y: 20 };
            print p.x;
            print p.z;
            
            var q: Point = 5;
            
            var r: Point = Point { x: 10 };
            
            var cp: ColorPoint = ColorPoint { x: 10, y: 20 };
            
            var wrong: Point = ColorPoint { x: 10, y: 20, color: "red" };
            """;
        analyzeCode(code);
    }

    private static void testArrayErrors() {
        System.out.println("--- Test 4: Array Errors ---");
        String code = """
            var arr: array<number> = [1, 2, 3];
            print arr[0];
            print arr["5"];
            arr[1] = "hello";
            
            var mixed = [1, "two", 3];
            var typed: array<number> = [1, 2, "three"];
            """;
        analyzeCode(code);
    }

    private static void testTypeCompatibility() {
        System.out.println("--- Test 5: Type Compatibility ---");
        String code = """
            var a = 5;
            var b = 10;
            
            var max = (a > b) ? a : b;
            var wrong = (5 > 3) ? "yes" : 10;
            
            var counter = 0;
            counter++;
            ++counter;
            
            var str = "hello";
            str++;
            
            var power = 2 ** 3;
            var wrongPower = "2" ** 3;
            
            var boolVal = true;
            var invalidOp = boolVal + 5;
            """;
        analyzeCode(code);
    }

    private static void testCorrectPrograms() {
        System.out.println("--- Test 6: Correct Programs (No Errors) ---");

        System.out.println("  Program 1: Factorial");
        String code1 = """
            fun factorial(n: number): number {
                if (n <= 1) {
                    return 1;
                } else {
                    return n * factorial(n - 1);
                }
            }
            var result = factorial(5);
            print result;
            """;
        analyzeCode(code1);

        System.out.println("  Program 2: Array sum");
        String code2 = """
            var arr: array<number> = [1, 2, 3, 4, 5];
            var sum = 0;
            var i = 0;
            while (i < 5) {
                sum = sum + arr[i];
                i = i + 1;
            }
            print sum;
            """;
        analyzeCode(code2);

        System.out.println("  Program 3: Nested structures");
        String code3 = """
            struct Point {
                x: number;
                y: number;
            }
            struct Rectangle {
                p1: Point;
                p2: Point;
            }
            var rect: Rectangle = Rectangle { p1: Point { x: 0, y: 0 }, p2: Point { x: 10, y: 10 } };
            var width = rect.p2.x - rect.p1.x;
            var height = rect.p2.y - rect.p1.y;
            print width * height;
            """;
        analyzeCode(code3);

        System.out.println("  Program 4: Function composition");
        String code4 = """
            fun square(x: number): number {
                return x * x;
            }
            fun double(x: number): number {
                return x * 2;
            }
            var result = double(square(5));
            print result;
            """;
        analyzeCode(code4);

        System.out.println("  Program 5: Complex conditions");
        String code5 = """
            var a = 10;
            var b = 20;
            var c = 30;
            var result = (a > b) ? ((b > c) ? a : b) : ((a > c) ? a : c);
            print result;
            """;
        analyzeCode(code5);
    }

    private static void analyzeCode(String code) {
        System.out.println("Code:\n" + code);
        System.out.println("--- Analysis ---");

        try {
            Lexer lexer = new Lexer(code);
            List<Token> tokens = lexer.tokenize();
            Parser parser = new Parser(tokens);
            List<Statement> ast = parser.parse();
            SemanticAnalyzer analyzer = new SemanticAnalyzer();
            analyzer.analyze(ast);
            List<String> errors = analyzer.getErrors();

            if (errors.isEmpty()) {
                System.out.println("Result: No semantic errors!");
            } else {
                System.out.println("Result: Found " + errors.size() + " error(s):");
                for (String err : errors) {
                    System.out.println("  • " + err);
                }
            }
        } catch (Exception e) {
            System.out.println("Result: Parser/Lexer error: " + e.getMessage());
        }
        System.out.println();
    }
}