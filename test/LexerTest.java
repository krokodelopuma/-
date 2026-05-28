package test;

import org.example.Lexer;
import org.example.LexerException;
import org.example.Token;
import org.example.TokenType;

import java.util.List;

public class LexerTest {

    public static void main(String[] args) {
        System.out.println("=== LEXER TESTS ===\n");

        testBasicTokens();
        testNumbers();
        testStrings();
        testOperators();
        testComments();
        testKeywords();
        testErrorHandling();

        System.out.println("\n=== LEXER TESTS COMPLETE ===");
    }

    private static void testBasicTokens() {
        System.out.println("--- Test 1: Basic Tokens ---");
        String code = "var x = 123; print x + 5;";
        runLexerTest(code);
    }

    private static void testNumbers() {
        System.out.println("--- Test 2: Numbers ---");
        String code = "123 3.14 0.5 1000 .5 1e10 2.5e-3 3E+5";
        runLexerTest(code);
    }

    private static void testStrings() {
        System.out.println("--- Test 3: Strings ---");
        String code = "\"Hello\" \"World\" \"Hello\\nWorld\" \"Tab\\tHere\" \"Quote\\\"Test\"";
        runLexerTest(code);
    }

    private static void testOperators() {
        System.out.println("--- Test 4: Operators ---");
        String code = "+ - * / = == != < > <= >= && || ! ++ -- ? : . , ; ( ) { } [ ] **";
        runLexerTest(code);
    }

    private static void testComments() {
        System.out.println("--- Test 5: Comments ---");
        String code = """
            // This is a line comment
            var x = 10; // inline comment
            /* Block comment */
            var y = 20;
            /* Multi-line
               block
               comment */
            var z = 30;
            """;
        runLexerTest(code);
    }

    private static void testKeywords() {
        System.out.println("--- Test 6: Keywords ---");
        String code = "var print if else while fun return struct true false nil";
        runLexerTest(code);
    }

    private static void testErrorHandling() {
        System.out.println("--- Test 7: Error Handling ---");

        String[] invalidCodes = {
                "\"Unterminated string",
                "var x = @#$%",
                "/* Unclosed block comment"
        };

        for (int i = 0; i < invalidCodes.length; i++) {
            System.out.println("  Test " + (i + 1) + ": " + invalidCodes[i]);
            try {
                Lexer lexer = new Lexer(invalidCodes[i]);
                List<Token> tokens = lexer.tokenize();
                System.out.println("    Unexpected: no error detected");
            } catch (LexerException e) {
                System.out.println("    Error caught: " + e.getMessage());
            }
        }
    }

    private static void runLexerTest(String code) {
        System.out.println("Input: " + code.replace("\n", "\\n"));
        try {
            Lexer lexer = new Lexer(code);
            List<Token> tokens = lexer.tokenize();
            System.out.println("Tokens:");
            for (Token token : tokens) {
                if (token.getType() != TokenType.EOF) {
                    System.out.println("  " + token);
                }
            }
        } catch (LexerException e) {
            System.err.println("Error: " + e.getMessage());
        }
        System.out.println();
    }
}