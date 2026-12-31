public class CPUTest {
    private static int passed = 0;
    private static int failed = 0;

    private static MemoryAndRegisters hardware;
    private static ALUAndIO aluIo;
    private static CPU cpu;

    public static void main(String[] args) {
        testArithmeticAndLogic();
        testMemory();
        testCompareAndOutput();
        testInput();
        testCommentsAndLowercase();
        testNoHalt();
        testError("Unknown instruction", "JUMP 1", "Unknown instruction");
        testError("Missing operand", "ADD R1, R2", "Invalid syntax");
        testError("Not a number", "LOAD R1, abc", "Expected a whole number");
        testError("Invalid register", "LOAD R5, 10", "Invalid register");
        testError("Invalid memory address", "STORE 20, R1", "Invalid memory address");

        System.out.println();
        System.out.println("========== SUMMARY ==========");
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);
    }

    // Load a program and print a trace line for every step
    private static void run(String title, String source) {
        System.out.println();
        System.out.println("========== " + title + " ==========");

        hardware = new MemoryAndRegisters();
        aluIo = new ALUAndIO(null, null);
        cpu = new CPU(hardware, aluIo);
        cpu.loadProgram(source);
        execute();
    }

    private static void execute() {
        int limit = 100;
        while (!cpu.isHalted() && limit-- > 0) {
            System.out.println(cpu.step(true));
            System.out.println("    Activity: " + cpu.getLastActivity());
        }
    }

    private static void check(String name, int expected, int actual) {
        boolean ok = expected == actual;
        if (ok) {
            passed++;
        } else {
            failed++;
        }
        System.out.println((ok ? "[PASS] " : "[FAIL] ") + name
                + " | expected=" + expected + " actual=" + actual);
    }

    private static void testArithmeticAndLogic() {
        run("Arithmetic and Logic",
                "LOAD R1, 12\n"
              + "LOAD R2, 10\n"
              + "ADD R3, R1, R2\n"
              + "SUB R0, R1, R2\n"
              + "HALT");
        check("ADD 12 + 10", 22, hardware.getRegister("R3"));
        check("SUB 12 - 10", 2, hardware.getRegister("R0"));

        run("AND and OR",
                "LOAD R1, 12\n"
              + "LOAD R2, 10\n"
              + "AND R3, R1, R2\n"
              + "OR R0, R1, R2\n"
              + "HALT");
        check("AND 12, 10", 8, hardware.getRegister("R3"));
        check("OR 12, 10", 14, hardware.getRegister("R0"));
    }

    private static void testMemory() {
        run("Memory STORE and LOADM",
                "LOAD R1, 55\n"
              + "STORE 5, R1\n"
              + "LOADM R2, 5\n"
              + "HALT");
        check("Memory[5]", 55, hardware.readMemory(5));
        check("R2 loaded from memory", 55, hardware.getRegister("R2"));
    }

    private static void testCompareAndOutput() {
        run("CMP and OUTPUT",
                "LOAD R1, 7\n"
              + "LOAD R2, 7\n"
              + "CMP R1, R2\n"
              + "OUTPUT R1\n"
              + "HALT");
        System.out.println("CMP flag: " + aluIo.getCompareFlag());
        check("CMP is EQUAL", 1, "EQUAL".equals(aluIo.getCompareFlag()) ? 1 : 0);
        check("Output value", 7, aluIo.getOutputHistory().get(0));
        check("Halted after HALT", 1, cpu.isHalted() ? 1 : 0);
    }

    private static void testInput() {
        System.out.println();
        System.out.println("========== INPUT ==========");

        hardware = new MemoryAndRegisters();
        aluIo = new ALUAndIO(null, null);
        cpu = new CPU(hardware, aluIo);
        cpu.loadProgram("INPUT R0\nOUTPUT R0\nHALT");
        aluIo.addTestInput(20); // must come after loadProgram, which resets inputs
        execute();
        check("R0 from INPUT", 20, hardware.getRegister("R0"));
    }

    private static void testCommentsAndLowercase() {
        run("Comments, blank lines, lowercase",
                "; this is a comment\n"
              + "\n"
              + "load R1, 3   ; inline comment\n"
              + "halt");
        check("Program line count", 2, cpu.getProgramLines().size());
        check("R1", 3, hardware.getRegister("R1"));
    }

    private static void testNoHalt() {
        run("Program without HALT", "LOAD R1, 1");
        check("Halted at end of program", 1, cpu.isHalted() ? 1 : 0);
    }

    private static void testError(String title, String source, String expected) {
        String actual = "no exception thrown";
        try {
            run(title, source);
        } catch (IllegalArgumentException e) {
            actual = e.getMessage();
        }
        boolean ok = actual.startsWith(expected);
        if (ok) {
            passed++;
        } else {
            failed++;
        }
        System.out.println((ok ? "[PASS] " : "[FAIL] ") + title
                + " | input=" + source + " | expected=" + expected + " | actual=" + actual);
    }
}