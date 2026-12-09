package illa4257.i4test;

import illa4257.i4Utils.ir.*;
import illa4257.i4Utils.ir.bytecode.BytecodeASM;
import illa4257.i4Utils.ir.bytecode.ClassFile;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;

public class Test {
    public static void main(final String[] args) throws Exception {
        try (final OutputStream o = Files.newOutputStream(new File("t.class").toPath())) {
            /*final IRClass c = new IRClass();
            c.name = "t";
            c.superName = "java/lang/Object";
            c.flags.add(IRFlag.PUBLIC);
            c.flags.add(IRFlag.SUPER);

            final IRMethod m = new IRMethod();
            m.name = "main";
            m.argumentsTypes.add(new IRType("java/lang/String", 1));
            m.type = new IRType(IRType.Kind.VOID);
            m.flags.add(IRFlag.PUBLIC);
            m.flags.add(IRFlag.STATIC);
            m.instructions.add(new Inst(Opcode.GET_STATIC, Const.STACK_1, new Object[] { new IRFieldRef("java/lang/System", "out", new IRType("java/io/PrintStream")) }));
            m.instructions.add(new Inst(Opcode.STORE, Const.STACK_1, new Object[] { "Hello, world!" }));
            m.instructions.add(new Inst(Opcode.INVOKE_VIRTUAL, new Object[] {
                    new IRMethodRef("java/io/PrintStream", "println", new IRType(IRType.Kind.VOID)).addParam(new IRType("java/lang/String")),
                    Const.STACK_1,
                    Const.STACK_1,
            }));
            m.instructions.add(new Inst(Opcode.RETURN, 0));

            c.methods.add(m);*/
            IRClass cls;
            try (final InputStream is = Files.newInputStream(new File("test.class").toPath())) {
                cls = ClassFile.parse(is).toIRClass();
            }
            cls.name = "t";

            final BytecodeASM asm = BytecodeASM.java8;
            asm.writeClass(o, cls);
        }
    }
}