package test;

public class MainTest {
    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║                    RUNNING ALL TESTS                        ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝\n");

        String[] testClasses = {
                "test.LexerTest",
                "test.ParserTest",
                "test.SemanticTest",
                "test.InterpreterTest"
        };

        for (String testClass : testClasses) {
            System.out.println("\n" + "=".repeat(70));
            System.out.println("RUNNING: " + testClass);
            System.out.println("=".repeat(70) + "\n");

            try {
                Class<?> clazz = Class.forName(testClass);
                clazz.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
            } catch (Exception e) {
                System.err.println("Failed to run " + testClass + ": " + e.getMessage());
            }

            System.out.println("\n" + "-".repeat(70) + "\n");
        }

        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║                    ALL TESTS COMPLETED                       ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");
    }
}