package illa4257.i4Utils.ir.bytecode;

import illa4257.i4Utils.io.IOs;
import illa4257.i4Utils.ir.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class BytecodeASM {
    public final short major, minor;

    public BytecodeASM(final short major, final short minor) {
        this.major = major;
        this.minor = minor;
    }

    public static final BytecodeASM java8 = new BytecodeASM((short) 52, (short) 0);

    public static class NameAndType {
        public final String name, descriptor;

        public NameAndType(final String name, final String descriptor) {
            this.name = name;
            this.descriptor = descriptor;
        }

        public NameAndType(final IRFieldRef ref) {
            name = ref.name;
            descriptor = ref.type.toJava();
        }

        public NameAndType(final IRMethodRef ref) {
            name = ref.name;
            descriptor = descriptor(ref);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, descriptor);
        }

        @Override
        public boolean equals(final Object obj) {
            if (obj instanceof NameAndType) {
                final NameAndType nt = (NameAndType) obj;
                return nt.name.equals(name) && nt.descriptor.equals(descriptor);
            }
            return super.equals(obj);
        }
    }

    public static class ConstPool {
        public final ArrayList<String>
                utf8Pool = new ArrayList<>(),
                clsPool = new ArrayList<>(),
                strPool = new ArrayList<>();
        public final ArrayList<NameAndType> nameAndTypes = new ArrayList<>();
        public final ArrayList<IRFieldRef> fieldRefPool = new ArrayList<>();
        public final ArrayList<IRMethodRef> methodRefPool = new ArrayList<>();

        public int getUtf8(final String s) {
            final int r = utf8Pool.indexOf(s);
            if (r == -1)
                throw new RuntimeException("No utf8 " + s);
            return r + 1;
        }

        public int addUtf8(final String o) {
            final int r = utf8Pool.indexOf(o);
            if (r == -1) {
                utf8Pool.add(o);
                return utf8Pool.size();
            }
            return r + 1;
        }

        public int getCls(final String s) {
            final int r = clsPool.indexOf(s);
            if (r == -1)
                throw new RuntimeException("No class " + s);
            return utf8Pool.size() + r + 1;
        }

        public int addCls(final String o) {
            final int r = clsPool.indexOf(o);
            if (r == -1) {
                addUtf8(o);
                clsPool.add(o);
                return clsPool.size();
            }
            return r + 1;
        }

        public int getStr(final String s) {
            final int r = strPool.indexOf(s);
            if (r == -1)
                throw new RuntimeException("No str " + s);
            return utf8Pool.size() + clsPool.size() + r + 1;
        }

        public int addStr(final String o) {
            final int r = strPool.indexOf(o);
            if (r == -1) {
                addUtf8(o);
                strPool.add(o);
                return strPool.size();
            }
            return r + 1;
        }

        public int getNameAndType(final NameAndType nt) {
            final int r = nameAndTypes.indexOf(nt);
            if (r == -1)
                throw new RuntimeException("No name and type " + nt);
            return utf8Pool.size() + clsPool.size() + strPool.size() + r + 1;
        }

        public void addNameAndType(final NameAndType nt) {
            if (nameAndTypes.contains(nt))
                return;
            addUtf8(nt.name);
            addUtf8(nt.descriptor);
            nameAndTypes.add(nt);
        }

        public int getFieldRef(final IRFieldRef ref) {
            final int r = fieldRefPool.indexOf(ref);
            if (r == -1)
                throw new RuntimeException("No field ref " + ref);
            return utf8Pool.size() + clsPool.size() + strPool.size() + nameAndTypes.size() + r + 1;
        }

        public void addFieldRef(final IRFieldRef ref) {
            if (fieldRefPool.contains(ref))
                return;
            addCls(ref.cls);
            addNameAndType(new NameAndType(ref));
            fieldRefPool.add(ref);
        }

        public int getMethodRef(final IRMethodRef ref) {
            final int r = methodRefPool.indexOf(ref);
            if (r == -1)
                throw new RuntimeException("No method ref " + ref);
            return utf8Pool.size() + clsPool.size() + strPool.size() + nameAndTypes.size() + fieldRefPool.size() + r + 1;
        }

        public void addMethodRef(final IRMethodRef ref) {
            if (methodRefPool.contains(ref))
                return;
            addCls(ref.cls);
            addNameAndType(new NameAndType(ref));
            methodRefPool.add(ref);
        }

        public short size() {
            return (short) (
                    utf8Pool.size() +
                            strPool.size() +
                            clsPool.size() +
                            nameAndTypes.size() +
                            fieldRefPool.size() +
                            methodRefPool.size() +
                            1);
        }
    }

    public static String descriptor(final IRMethodRef method) {
        final StringBuilder b = new StringBuilder();
        b.append('(');
        for (final IRType t : method.params)
            t.toJava(b);
        b.append(')');
        method.type.toJava(b);
        return b.toString();
    }

    public static String descriptor(final IRMethod method) {
        final StringBuilder b = new StringBuilder();
        b.append('(');
        for (final IRType t : method.argumentsTypes)
            t.toJava(b);
        b.append(')');
        method.type.toJava(b);
        return b.toString();
    }

    public void writeClass(final OutputStream o, final IRClass cls) throws IOException {
        IOs.writeBEInt(o, ClassFile.MAGIC);
        IOs.writeBEShort(o, minor);
        IOs.writeBEShort(o, major);

        final ConstPool pool = new ConstPool();
        pool.addCls(cls.name);
        pool.addCls(cls.superName);
        if (cls.sourceFile != null) {
            pool.addUtf8("SourceFile");
            pool.addUtf8(cls.sourceFile);
        }

        if (!cls.methods.isEmpty()) {
            pool.addUtf8("Code");
            for (final IRMethod m : cls.methods) {
                pool.addUtf8(m.name);
                pool.addUtf8(descriptor(m));
                scanCode(pool, m.instructions);
            }
        }

        IOs.writeBEShort(o, pool.size());

        for (final String s : pool.utf8Pool) {
            o.write(1);
            final byte[] d = s.getBytes(StandardCharsets.UTF_8);
            IOs.writeBEShort(o, d.length);
            o.write(d);
        }
        for (final String s : pool.clsPool) {
            o.write(7);
            IOs.writeBEShort(o, pool.getUtf8(s));
        }
        for (final String s : pool.strPool) {
            o.write(8);
            IOs.writeBEShort(o, pool.getUtf8(s));
        }
        for (final NameAndType nt : pool.nameAndTypes) {
            o.write(12);
            IOs.writeBEShort(o, pool.getUtf8(nt.name));
            IOs.writeBEShort(o, pool.getUtf8(nt.descriptor));
        }
        for (final IRFieldRef ref : pool.fieldRefPool) {
            o.write(9);
            IOs.writeBEShort(o, pool.getCls(ref.cls));
            IOs.writeBEShort(o, pool.getNameAndType(new NameAndType(ref)));
        }
        for (final IRMethodRef ref : pool.methodRefPool) {
            o.write(10);
            IOs.writeBEShort(o, pool.getCls(ref.cls));
            IOs.writeBEShort(o, pool.getNameAndType(new NameAndType(ref)));
        }

        IOs.writeBEShort(o, IRFlag.toJava(cls.flags));
        IOs.writeBEShort(o, pool.getCls(cls.name));
        IOs.writeBEShort(o, pool.getCls(cls.superName));

        final ByteArrayOutputStream block = new ByteArrayOutputStream(), block2 = new ByteArrayOutputStream();

        IOs.writeBEShort(o, 0);

        IOs.writeBEShort(o, 0);

        IOs.writeBEShort(o, cls.methods.size());
        for (final IRMethod m : cls.methods) {
            IOs.writeBEShort(o, IRFlag.toJava(m.flags));
            IOs.writeBEShort(o, pool.getUtf8(m.name));
            IOs.writeBEShort(o, pool.getUtf8(descriptor(m)));

            IOs.writeBEShort(o, 1);

            IOs.writeBEShort(o, pool.getUtf8("Code"));
            writeCode(block, block2, pool, m.argumentsTypes.size() + (m.flags.contains(IRFlag.STATIC) ? 0 : 1), m.instructions);
            IOs.writeBEInt(o, block.size());
            block.writeTo(o);
            block.reset();
        }

        if (cls.sourceFile == null)
            IOs.writeBEShort(o, 0);
        else {
            IOs.writeBEShort(o, 1);
            IOs.writeBEShort(o, pool.getUtf8("SourceFile"));
            IOs.writeBEInt(o, 2);
            IOs.writeBEShort(o, pool.getUtf8(cls.sourceFile));
        }
    }

    public void scanCode(final ConstPool pool, final List<Inst> instructions) {
        for (final Inst inst : instructions)
            switch (inst.opcode) {
                case GET_STATIC:
                    if (inst.params.length != 1)
                        throw new RuntimeException("GET_STATIC " + Arrays.toString(inst.params));
                    pool.addFieldRef((IRFieldRef) inst.params[0]);
                    break;
                case STORE:
                    if (inst.params.length != 1)
                        throw new RuntimeException("STORE " + Arrays.toString(inst.params));
                    final Object o = inst.params[0];
                    if (o instanceof String)
                        pool.addStr((String) o);
                    else if (!(o instanceof IRRegister || o instanceof IRArg))
                        System.out.println("Unknown " + o);
                    break;
                case INVOKE_VIRTUAL:
                case INVOKE_SPECIAL:
                    pool.addMethodRef((IRMethodRef) inst.params[0]);
                    break;
            }
    }

    public void writeCode(final OutputStream out, final ByteArrayOutputStream o, final ConstPool pool, final int locals, final List<Inst> instructions) throws IOException {
        short stack = 0, maxStack = 0, maxLocals = 0;
        for (final Inst inst : instructions)
            switch (inst.opcode) {
                case GET_STATIC: {
                    o.write(178);
                    final IRFieldRef ref = (IRFieldRef) inst.params[0];
                    IOs.writeBEShort(o, pool.getFieldRef(ref));
                    if (++stack > maxStack)
                        maxStack = stack;
                    break;
                }
                case STORE:
                    if (inst.output == Const.STACK_1) {
                        final Object p1 = inst.params[0];
                        if (p1 instanceof String) {
                            final int r = pool.getStr((String) p1);
                            if (r < 256) {
                                o.write(18);
                                o.write(r);
                            } else {
                                o.write(19);
                                IOs.writeBEShort(o, r);
                            }
                        } else if (p1 instanceof IRRegister) {
                            final IRRegister reg = (IRRegister) p1;
                            if (reg.index > 3)
                                throw new RuntimeException("Too big index " + reg.index);
                            o.write(42 + reg.index);
                        } else {
                            System.out.println("Unknown thing " + p1);
                            break;
                        }
                        if (++stack > maxStack)
                            maxStack = stack;
                    } else if (inst.output instanceof IRRegister) {
                        final IRRegister reg = (IRRegister) inst.output;
                        final Object p1 = inst.params[0];
                        if (p1 instanceof IRArg) {
                            final IRArg a = (IRArg) p1;
                            if (reg.index != a.index)
                                throw new RuntimeException("Can't mix indexes of args " + reg + " vs " + a);
                            break;
                        }
                        System.out.println("Unknown output " + inst.output);
                    } else
                        System.out.println("Unknown output " + inst.output);
                    break;
                case INVOKE_VIRTUAL: {
                    o.write(182);
                    final IRMethodRef ref = (IRMethodRef) inst.params[0];
                    IOs.writeBEShort(o, pool.getMethodRef(ref));
                    stack -= (short) (ref.params.size() + 1);
                    if (ref.type.kind != IRType.Kind.VOID) {
                        if (inst.output == Const.STACK_1)
                            stack++;
                        else if (inst.output == Const.STACK_2)
                            stack += 2;
                        else
                            throw new RuntimeException("Unknown output " + inst.output);
                        if (stack > maxStack)
                            maxStack = stack;
                    }
                    break;
                }
                case INVOKE_SPECIAL: {
                    o.write(183);
                    final IRMethodRef ref = (IRMethodRef) inst.params[0];
                    IOs.writeBEShort(o, pool.getMethodRef(ref));
                    if (ref.type.kind != IRType.Kind.VOID) {
                        if (inst.output == Const.STACK_1)
                            stack++;
                        else if (inst.output == Const.STACK_2)
                            stack += 2;
                        else
                            throw new RuntimeException("Unknown output " + inst.output);
                        if (stack > maxStack)
                            maxStack = stack;
                    }
                    break;
                }
                case RETURN:
                    o.write(177);
                    break;
                default:
                    System.out.println("Unknown instruction " + inst);
                    //throw new RuntimeException("Unknown instruction " + inst);
                    break;
            }
        IOs.writeBEShort(out, maxStack);
        IOs.writeBEShort(out, maxLocals + locals);
        IOs.writeBEInt(out, o.size());
        o.writeTo(out);
        o.reset();
        IOs.writeBEShort(out, 0);
        IOs.writeBEShort(out, 0);
    }
}