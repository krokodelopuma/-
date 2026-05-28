package test;

import Interpreter.Interpreter;
import org.example.Lexer;
import org.example.Token;
import pars.Parser;
import pars.Ast.Statement.Statement;

import java.util.List;

public class InterpreterTest {

    public static void main(String[] args) {
        System.out.println("=== INTERPRETER TESTS ===\n");

        testBasicOperations();
        testFunctions();
        testStructures();
        testArrays();
        testAdvancedFeatures();

        System.out.println("\n=== INTERPRETER TESTS COMPLETE ===");
    }

    private static void testBasicOperations() {
        System.out.println("--- Test 1: Basic Operations ---");
        String code = """
            print "=== Basic Operations ===";
            
            var a = 10;
            var b = 3;
            print "10 + 3 = " + (a + b);
            print "10 - 3 = " + (a - b);
            print "10 * 3 = " + (a * b);
            print "10 / 3 = " + (a / b);
            print "2 ** 3 = " + (2 ** 3);
            
            print "10 > 3: " + (a > b);
            print "10 == 10: " + (a == 10);
            print "10 != 3: " + (a != b);
            
            var counter = 0;
            print "Initial: " + counter;
            print "Postfix: " + counter++;
            print "After: " + counter;
            print "Prefix: " + ++counter;
            print "Final: " + counter;
            
            var condition = (10 > 5) ? "Yes" : "No";
            print "Ternary: " + condition;
            
            var powerResult = 2 ** 3 ** 2;
            print "2 ** 3 ** 2 = " + powerResult;
            """;

        runTest(code);
    }

    private static void testFunctions() {
        System.out.println("--- Test 2: Functions ---");
        String code = """
            print "=== Functions ===";
            
            fun square(x: number): number {
                return x * x;
            }
            
            fun factorial(n: number): number {
                if (n <= 1) {
                    return 1;
                } else {
                    return n * factorial(n - 1);
                }
            }
            
            fun max(x: number, y: number): number {
                if (x > y) {
                    return x;
                } else {
                    return y;
                }
            }
            
            fun greet(name: string) {
                print "Hello, " + name + "!";
            }
            
            fun fib(n: number): number {
                if (n <= 1) {
                    return n;
                } else {
                    return fib(n - 1) + fib(n - 2);
                }
            }
            
            print "Square of 5: " + square(5);
            print "Factorial of 5: " + factorial(5);
            print "Max of 15 and 8: " + max(15, 8);
            print "Max of 3 and 7: " + max(3, 7);
            print "Fibonacci of 6: " + fib(6);
            greet("Alice");
            """;

        runTest(code);
    }

    private static void testStructures() {
        System.out.println("--- Test 3: Structures ---");
        String code = """
            print "=== Structures ===";
            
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
            
            struct ColorPoint {
                x: number;
                y: number;
                color: string;
            }
            
            var p: Point = Point { x: 10, y: 20 };
            print "Point: x = " + p.x + ", y = " + p.y;
            
            p.x = 30;
            p.y = 40;
            print "After change: x = " + p.x + ", y = " + p.y;
            
            var rect: Rectangle = Rectangle { width: 100, height: 50 };
            print "Rectangle area: " + (rect.width * rect.height);
            
            var person: Person = Person { name: "Bob", age: 25 };
            print "Person: " + person.name + ", age " + person.age;
            
            var cp: ColorPoint = ColorPoint { x: 5, y: 10, color: "red" };
            print "ColorPoint: (" + cp.x + ", " + cp.y + ") color: " + cp.color;
            
            fun isAdult(p: Person): bool {
                return p.age >= 18;
            }
            
            print person.name + " is adult: " + isAdult(person);
            
            fun movePoint(p: Point, dx: number, dy: number): Point {
                return Point { x: p.x + dx, y: p.y + dy };
            }
            
            var moved = movePoint(p, 5, 5);
            print "Moved point: (" + moved.x + ", " + moved.y + ")";
            """;

        runTest(code);
    }

    private static void testArrays() {
        System.out.println("--- Test 4: Arrays ---");
        String code = """
            print "=== Arrays ===";
            
            var numbers: array<number> = [1, 2, 3, 4, 5];
            print "Array: " + numbers;
            print "First: " + numbers[0];
            print "Last: " + numbers[4];
            
            numbers[2] = 100;
            print "After change: " + numbers;
            
            var sum = 0;
            var i = 0;
            while (i < 5) {
                sum = sum + numbers[i];
                i = i + 1;
            }
            print "Sum: " + sum;
            
            var mixed = [1, "two", 3, "four"];
            print "Mixed array: " + mixed;
            
            var matrix = [[1, 2], [3, 4], [5, 6]];
            print "Matrix[1][0]: " + matrix[1][0];
            
            var empty = [];
            print "Empty array: " + empty;
            
            var strArray: array<string> = ["apple", "banana", "cherry"];
            print "String array: " + strArray;
            print "Second element: " + strArray[1];
            
            strArray[0] = "orange";
            print "After change: " + strArray;
            """;

        runTest(code);
    }

    private static void testAdvancedFeatures() {
        System.out.println("--- Test 5: Advanced Features ---");
        String code = """
            print "=== Advanced Features ===";
            
            struct Point {
                x: number;
                y: number;
            }
            
            struct Line {
                start: Point;
                end: Point;
            }
            
            fun square(x: number): number {
                return x * x;
            }
            
            fun max(x: number, y: number): number {
                if (x > y) {
                    return x;
                } else {
                    return y;
                }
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
            print "Distance between (0,0) and (6,8): " + d;
            
            var line: Line = Line { start: Point { x: 0, y: 0 }, end: Point { x: 10, y: 10 } };
            print "Line length: " + distance(line.start, line.end);
            
            print "=== Scope Test ===";
            var global = "global";
            print "Global: " + global;
            
            {
                var local = "local";
                print "Local: " + local;
                print "Global accessible: " + global;
                
                {
                    var nested = "nested";
                    print "Nested: " + nested;
                    print "Local accessible: " + local;
                }
                
                var shadow = "inner";
                print "Inner shadow: " + shadow;
            }
            
            var shadow = "outer";
            print "Outer shadow: " + shadow;
            
            print "=== Nested Function Calls ===";
            print "square(square(3)) = " + square(square(3));
            print "max(max(10, 20), max(5, 15)) = " + max(max(10, 20), max(5, 15));
            """;

        runTest(code);
    }

    private static void runTest(String code) {
        System.out.println("--- Output ---");

        try {
            Lexer lexer = new Lexer(code);
            List<Token> tokens = lexer.tokenize();
            Parser parser = new Parser(tokens);
            List<Statement> ast = parser.parse();
            Interpreter interpreter = new Interpreter();
            interpreter.interpret(ast);
        } catch (Exception e) {
            System.err.println("Runtime Error: " + e.getMessage());
        }

        System.out.println("--- End ---\n");
    }
}