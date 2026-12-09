package illa4257.i4Utils.io;

import illa4257.i4Utils.Recycler;

import java.io.*;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.AsynchronousFileChannel;
import java.nio.channels.CompletionHandler;
import java.nio.charset.Charset;
import java.nio.file.Files;

public class IOs {
    public static final int BUFFER_SIZE = 1024 * 1024;

    private static final ThreadLocal<byte[]> BA = ThreadLocal.withInitial(() -> new byte[BUFFER_SIZE]);

    private static final ByteBuffer BB = ByteBuffer.allocateDirect(BUFFER_SIZE);

    public static final Recycler<ByteArrayOutputStream>
            BYTE_ARRAY_OUTPUT_STREAM = new Recycler<>(ByteArrayOutputStream::new, ByteArrayOutputStream::reset);

    private interface IReader {
        byte[] run(final InputStream inputStream) throws IOException;
    }

    @SuppressWarnings({"JavaReflectionMemberAccess", "RedundantSuppression"})
    private static IReader detectReader() {
        try {
            final Method m = InputStream.class.getMethod("readAllBytes");
            return is -> {
                try {
                    return (byte[]) m.invoke(is);
                } catch (final Throwable ex) {
                    if (ex instanceof InvocationTargetException) {
                        final Throwable e = ((InvocationTargetException) ex).getTargetException();
                        if (e instanceof NullPointerException)
                            throw (NullPointerException) e;
                        throw (IOException) e;
                    }
                    throw new IOException(ex);
                }
            };
        } catch (final NoSuchMethodException ignored) {}
        try {
            final Class<?> c = Class.forName("sun.misc.IOUtils");
            try {
                final Method m = c.getDeclaredMethod("readAllBytes", InputStream.class);
                return is -> {
                    try {
                        return (byte[]) m.invoke(null, is);
                    } catch (final Throwable ex) {
                        if (ex instanceof InvocationTargetException) {
                            final Throwable e = ((InvocationTargetException) ex).getTargetException();
                            if (e instanceof NullPointerException)
                                throw (NullPointerException) e;
                            throw (IOException) e;
                        }
                        throw new IOException(ex);
                    }
                };
            } catch (final NoSuchMethodException ignored) {}
            try {
                final Method m = c.getDeclaredMethod("readAllBytes", InputStream.class);
                return is -> {
                    try {
                        return (byte[]) m.invoke(null, is);
                    } catch (final Throwable ex) {
                        if (ex instanceof InvocationTargetException) {
                            final Throwable e = ((InvocationTargetException) ex).getTargetException();
                            if (e instanceof NullPointerException)
                                throw (NullPointerException) e;
                            throw (IOException) e;
                        }
                        throw new IOException(ex);
                    }
                };
            } catch (final NoSuchMethodException ignored) {}
            try {
                final Method m = c.getDeclaredMethod("readAllBytes", InputStream.class, int.class, boolean.class);
                return is -> {
                    try {
                        return (byte[]) m.invoke(null, is, -1, true);
                    } catch (final Throwable ex) {
                        if (ex instanceof InvocationTargetException) {
                            final Throwable e = ((InvocationTargetException) ex).getTargetException();
                            if (e instanceof NullPointerException)
                                throw (NullPointerException) e;
                            throw (IOException) e;
                        }
                        throw new IOException(ex);
                    }
                };
            } catch (final NoSuchMethodException ignored) {}
        } catch (final ClassNotFoundException ignored) {}
        return is -> {
            if (is == null)
                throw new NullPointerException("InputStream is null!");
            final ByteArrayOutputStream r = BYTE_ARRAY_OUTPUT_STREAM.get();
            try {
                final byte[] buff = BA.get();
                for (int len = is.read(buff, 0, buff.length); len > -1; len = is.read(buff, 0, buff.length))
                    r.write(buff, 0, len);
                return r.toByteArray();
            } finally {
                BYTE_ARRAY_OUTPUT_STREAM.recycle(r);
            }
        };
    }

    private static final IReader reader;

    static {
        reader = detectReader();
    }

    public static byte[] readAllBytes(final InputStream inputStream, final boolean close) throws IOException {
        try {
            return reader.run(inputStream);
        } finally {
            if (close)
                inputStream.close();
        }
    }

    @SuppressWarnings("RedundantSuppression")
    public static byte[] readAllBytes(final InputStream inputStream) throws IOException {
        //noinspection TryFinallyCanBeTryWithResources
        try {
            return reader.run(inputStream);
        } finally {
            inputStream.close();
        }
    }

    public static byte[] readAllBytes(final File path) throws IOException {
        try (final InputStream fis = Files.newInputStream(path.toPath())) {
            return reader.run(fis);
        }
    }

    public static <A> void preallocate(final AsynchronousFileChannel channel, final long offset, final long length,
                                       final A attachment, final CompletionHandler<Long, A> handler) {
        if (length == 0)
            return;
        final ByteBuffer b = BB.duplicate();
        new CompletionHandler<Integer, Void>() {
            private long l = offset, r = length;

            @Override
            public void completed(final Integer result, final Void ignored) {
                r -= result;
                l += result;
                b.position(0);
                if (r == 0) {
                    handler.completed(length, attachment);
                    return;
                }
                if (r > 0)
                    b.limit((int) Math.min(b.capacity(), r));
                channel.write(b, l, null, this);
            }

            @Override public void failed(final Throwable exc, final Void ignored) { handler.failed(exc, attachment); }
        }.completed(0, null);
    }

    public static byte[] toBytes(final Charset charset, final char[] charArray) {
        return (charset != null ? charset : Charset.defaultCharset()).encode(CharBuffer.wrap(charArray)).array();
    }

    public static char readChar(final Reader reader) throws IOException {
        final int r = reader.read();
        if (r == -1)
            throw new EOFException("End of stream reached while trying to read a byte.");
        return (char) r;
    }

    /**
     * Tries to read a byte, if it reaches the end, it throws IOException.
     * @param is InputStream
     * @return byte
     * @throws IOException if any input stream throws IOException, or if it reaches the end.
     */
    public static byte readByte(final InputStream is) throws IOException {
        final int r = is.read();
        if (r == -1)
            throw new EOFException("End of stream reached while trying to read a byte.");
        return (byte) r;
    }

    /**
     * Tries to read a byte, if it reaches the end, it throws IOException.
     * @param is InputStream
     * @return byte
     * @throws IOException if any input stream throws IOException, or if it reaches the end.
     */
    public static int readByteI(final InputStream is) throws IOException {
        final int r = is.read();
        if (r == -1)
            throw new EOFException("End of stream reached while trying to read a byte.");
        return r;
    }

    /**
     * Reads the whole array, if it fails then it throws IOException.
     * @param stream InputStream
     * @param array Result
     * @param length Number of bytes to read
     * @throws IOException if any input stream throws IOException, or if it reaches the end.
     */
    public static void readByteArray(final InputStream stream, final byte[] array, final int length) throws IOException {
        if (length > array.length)
            throw new IndexOutOfBoundsException(length + " > " + array.length);
        for (int i = 0; i < length; i++)
            array[i] = readByte(stream);
    }

    /**
     * Reads the whole array, if it fails then it throws IOException.
     * @param stream InputStream
     * @param array Result
     * @throws IOException if any input stream throws IOException, or if it reaches the end.
     */
    public static void readByteArray(final InputStream stream, final byte[] array) throws IOException {
        for (int i = 0; i < array.length; i++)
            array[i] = readByte(stream);
    }

    /**
     * Creates and reads the whole array, if it fails then it throws IOException.
     * @param stream InputStream
     * @param length Length of the byte array
     * @throws IOException if any input stream throws IOException, or if it reaches the end.
     */
    public static byte[] readByteArray(final InputStream stream, final int length) throws IOException {
        final byte[] array = new byte[length];
        readByteArray(stream, array);
        return array;
    }

    public static byte[] readByteArray(final ByteBuffer buffer, final int length) throws IOException {
        final byte[] array = new byte[length];
        buffer.get(array);
        return array;
    }

    /**
     * Reads short in big endian order.
     *
     * <pre>
     * {@code (readByte(stream) << 8) + readByte(stream) }
     * </pre>
     *
     * @param stream InputStream
     * @return Integer
     * @throws IOException if any input stream throws IOException, or if it reaches the end.
     */
    public static int readBEShortI(final InputStream stream) throws IOException {
        return (readByteI(stream) << 8) | readByteI(stream);
    }

    public static int readBEShortI(final ByteBuffer buffer) {
        return ((buffer.get() & 0xFF) << 8) | (buffer.get() & 0xFF);
    }

    /**
     * Reads short in big endian order.
     *
     * <pre>
     * {@code (readByte(stream) << 8) + readByte(stream) }
     * </pre>
     *
     * @param stream InputStream
     * @return Integer
     * @throws IOException if any input stream throws IOException, or if it reaches the end.
     */
    public static short readBEShort(final InputStream stream) throws IOException {
        return (short) ((readByteI(stream) << 8) | readByteI(stream));
    }

    /**
     * Reads integer in big endian order.
     *
     * <pre>
     * {@code (readByteI(stream) << 24) | (readByteI(stream) << 16) | (readByteI(stream) << 8) | readByteI(stream) }
     * </pre>
     *
     * @param stream InputStream
     * @return Integer
     * @throws IOException if any input stream throws IOException, or if it reaches the end.
     */
    public static int readBEInt(final InputStream stream) throws IOException {
        return (readByteI(stream) << 24) | (readByteI(stream) << 16) + (readByteI(stream) << 8) | readByteI(stream);
    }

    public static int readBEInt(final byte[] stream, final int offset) {
        return  ((stream[offset + 4] & 0xFF) << 24) |
                ((stream[offset + 5] & 0xFF) << 16) |
                ((stream[offset + 6] & 0xFF) <<  8) |
                 (stream[offset + 7] & 0xFF);
    }

    public static int readLEInt(final InputStream stream) throws IOException {
        return readByteI(stream) | (readByteI(stream) << 8) + (readByteI(stream) << 16) | (readByteI(stream) << 24);
    }

    /**
     * Reads long in big endian order.
     *
     * <pre>
     * {@code
     * ((long) readByte(stream) << 56) +
     * ((long) readByte(stream) << 48) +
     * ((long) readByte(stream) << 40) +
     * ((long) readByte(stream) << 32) +
     * ((long) readByte(stream) << 24) +
     * ((long) readByte(stream) << 16) +
     * ((long) readByte(stream) <<  8) +
     *  (long) readByte(stream)
     * }
     * </pre>
     *
     * @param stream InputStream
     * @return Integer
     * @throws IOException if any input stream throws IOException, or if it reaches the end.
     */
    public static long readBELong(final InputStream stream) throws IOException {
        return ((long) readByteI(stream) << 56) |
               ((long) readByteI(stream) << 48) |
               ((long) readByteI(stream) << 40) |
               ((long) readByteI(stream) << 32) |
               ((long) readByteI(stream) << 24) |
               ((long) readByteI(stream) << 16) |
               ((long) readByteI(stream) <<  8) |
                (long) readByteI(stream);
    }

    public static long readBELong(final byte[] stream, final int offset) {
        return  ((long) (stream[offset    ] & 0xFF) << 56) |
                ((long) (stream[offset + 1] & 0xFF) << 48) |
                ((long) (stream[offset + 2] & 0xFF) << 40) |
                ((long) (stream[offset + 3] & 0xFF) << 32) |
                ((long) (stream[offset + 4] & 0xFF) << 24) |
                ((long) (stream[offset + 5] & 0xFF) << 16) |
                ((long) (stream[offset + 6] & 0xFF) <<  8) |
                 (long) (stream[offset + 7] & 0xFF);
    }

    public static long readBELong(final ByteBuffer buffer) {
        return ((long) (buffer.get() & 0xFF) << 56) |
                ((long) (buffer.get() & 0xFF) << 48) |
                ((long) (buffer.get() & 0xFF) << 40) |
                ((long) (buffer.get() & 0xFF) << 32) |
                ((long) (buffer.get() & 0xFF) << 24) |
                ((long) (buffer.get() & 0xFF) << 16) |
                ((long) (buffer.get() & 0xFF) << 8) |
                (long) (buffer.get() & 0xFF);
    }

    public static long readLELong(final InputStream stream) throws IOException {
        return  (long) readByteI(stream) |
                ((long) readByteI(stream) <<  8) |
                ((long) readByteI(stream) << 16) |
                ((long) readByteI(stream) << 24) |
                ((long) readByteI(stream) << 32) |
                ((long) readByteI(stream) << 40) |
                ((long) readByteI(stream) << 48) |
                ((long) readByteI(stream) << 56);
    }

    public static long readLELong(final byte[] stream, final int offset) {
        return  (long) (stream[offset    ] & 0xFF) |
                ((long) (stream[offset + 1] & 0xFF) << 8) |
                ((long) (stream[offset + 2] & 0xFF) << 16) |
                ((long) (stream[offset + 3] & 0xFF) << 24) |
                ((long) (stream[offset + 4] & 0xFF) << 32) |
                ((long) (stream[offset + 5] & 0xFF) << 40) |
                ((long) (stream[offset + 6] & 0xFF) << 48) |
                ((long) (stream[offset + 7] & 0xFF) << 56);
    }

    public static int readLEVarInt(final InputStream is) throws IOException {
        int value = 0;
        for (byte position = 0; position < 32; position += 7) {
            final byte currentByte = readByte(is);
            value |= (currentByte & 0x7F) << position;
            if ((currentByte & 0x80) == 0)
                return value;
        }
        throw new IOException("VarInt overflow");
    }

    public static int readBEVarInt(final InputStream is) throws IOException {
        int value = 0;
        for (byte position = 0; position < 32; position += 7) {
            final byte currentByte = readByte(is);
            value = (value << 7) | (currentByte & 0x7F);
            if ((currentByte & 0x80) == 0)
                return value;
        }
        throw new IOException("VarInt overflow");
    }

    public static long readLEVarLong(final InputStream is) throws IOException {
        long value = 0;
        for (byte position = 0; position < 64; position += 7) {
            final byte currentByte = readByte(is);
            value |= (currentByte & 0x7FL) << position;
            if ((currentByte & 0x80) == 0)
                return value;
        }
        throw new IOException("VarLong overflow");
    }

    public static long readBEVarLong(final InputStream is) throws IOException {
        long value = 0;
        for (byte position = 0; position < 64; position += 7) {
            final byte currentByte = readByte(is);
            value = (value << 7) | (currentByte & 0x7F);
            if ((currentByte & 0x80) == 0)
                return value;
        }
        throw new IOException("VarLong overflow");
    }

    public static float readBEFloat(final InputStream stream) throws IOException {
        return Float.intBitsToFloat(readBEInt(stream));
    }

    public static float readBEFloat(final byte[] stream, final int offset) {
        return Float.intBitsToFloat(readBEInt(stream, offset));
    }

    public static double readBEDouble(final InputStream stream) throws IOException {
        return Double.longBitsToDouble(readBELong(stream));
    }

    public static double readBEDouble(final byte[] stream, final int offset) {
        return Double.longBitsToDouble(readBELong(stream, offset));
    }

    /**
     * Writes in big-endian order.
     *
     * <pre>
     * {@code
     * stream.write(number >> 8);
     * stream.write(number);
     * }
     * </pre>
     *
     * @param stream OutputStream
     * @param number Short
     */
    public static void writeBEShort(final OutputStream stream, final int number) throws IOException {
        stream.write(number >> 8);
        stream.write(number);
    }

    public static void writeBEShort(final ByteBuffer buf, final int number) {
        buf.put((byte) ((number >> 8) & 0xFF));
        buf.put((byte) (number & 0xFF));
    }

    public static void writeBEShort(final byte[] buff, final int number, final int offset) {
        buff[offset] = (byte) ((number >> 8) & 0xFF);
        buff[offset + 1] = (byte) (number & 0xFF);
    }

    /**
     * Writes in little-endian order.
     *
     * <pre>
     * {@code
     * stream.write(number & 0xFF);
     * stream.write((number >> 8) & 0xFF);
     * }
     * </pre>
     *
     * @param stream OutputStream
     * @param number Short
     */
    public static void writeLEShort(final OutputStream stream, final int number) throws IOException {
        stream.write(number & 0xFF);
        stream.write((number >> 8)  & 0xFF);
    }

    public static void writeLEShort(final byte[] buff, final int number, final int offset) {
        buff[offset] = (byte) number;
        buff[offset + 1] = (byte) (number >> 8);
    }

    /**
     * Writes in big-endian order.
     *
     * <pre>
     * {@code
     * stream.write(number >> 24);
     * stream.write(number >> 16);
     * stream.write(number >> 8);
     * stream.write(number);
     * }
     * </pre>
     *
     * @param stream OutputStream
     * @param number Integer
     */
    public static void writeBEInt(final OutputStream stream, final int number) throws IOException {
        stream.write(number >> 24);
        stream.write(number >> 16);
        stream.write(number >> 8);
        stream.write(number);
    }

    public static void writeBEInt(final ByteBuffer buf, final int number) {
        buf.put((byte) ((number >> 24) & 0xFF));
        buf.put((byte) ((number >> 16) & 0xFF));
        buf.put((byte) ((number >> 8) & 0xFF));
        buf.put((byte) (number & 0xFF));
    }

    public static void writeBEInt(final byte[] buff, final int number, final int offset) {
        buff[offset] = (byte) ((number >> 24) & 0xFF);
        buff[offset + 1] = (byte) ((number >> 16) & 0xFF);
        buff[offset + 2] = (byte) ((number >> 8) & 0xFF);
        buff[offset + 3] = (byte) (number & 0xFF);
    }

    public static void writeLEInt(final OutputStream stream, final int number) throws IOException {
        stream.write(number);
        stream.write(number >> 8);
        stream.write(number >> 16);
        stream.write(number >> 24);
    }

    /**
     * Writes in big-endian order.
     *
     * <pre>
     * {@code
     * stream.write((int) (number >> 56));
     * stream.write((int) (number >> 48));
     * stream.write((int) (number >> 40));
     * stream.write((int) (number >> 32));
     * stream.write((int) (number >> 24));
     * stream.write((int) (number >> 16));
     * stream.write((int) (number >> 8));
     * stream.write((int) number);
     * }
     * </pre>
     *
     * @param stream OutputStream
     * @param number Long
     */
    public static void writeBELong(final OutputStream stream, final long number) throws IOException {
        stream.write((int) (number >> 56));
        stream.write((int) (number >> 48));
        stream.write((int) (number >> 40));
        stream.write((int) (number >> 32));
        stream.write((int) (number >> 24));
        stream.write((int) (number >> 16));
        stream.write((int) (number >> 8));
        stream.write((int) number);
    }

    public static void writeBELong(final ByteBuffer buf, final long number) {
        buf.put((byte) ((number >> 56) & 0xFF));
        buf.put((byte) ((number >> 48) & 0xFF));
        buf.put((byte) ((number >> 40) & 0xFF));
        buf.put((byte) ((number >> 32) & 0xFF));
        buf.put((byte) ((number >> 24) & 0xFF));
        buf.put((byte) ((number >> 16) & 0xFF));
        buf.put((byte) ((number >> 8) & 0xFF));
        buf.put((byte) (number & 0xFF));
    }

    public static void writeBELong(final byte[] buff, final long number, final int offset) {
        buff[offset] = (byte) ((number >> 56) & 0xFF);
        buff[offset + 1] = (byte) ((number >> 48) & 0xFF);
        buff[offset + 2] = (byte) ((number >> 40) & 0xFF);
        buff[offset + 3] = (byte) ((number >> 32) & 0xFF);
        buff[offset + 4] = (byte) ((number >> 24) & 0xFF);
        buff[offset + 5] = (byte) ((number >> 16) & 0xFF);
        buff[offset + 6] = (byte) ((number >> 8) & 0xFF);
        buff[offset + 7] = (byte) (number & 0xFF);
    }

    public static void writeBEDouble(final ByteBuffer buf, final double number) {
        final long bits = Double.doubleToRawLongBits(number);
        buf.put((byte) (bits >>> 56));
        buf.put((byte) (bits >>> 48));
        buf.put((byte) (bits >>> 40));
        buf.put((byte) (bits >>> 32));
        buf.put((byte) (bits >>> 24));
        buf.put((byte) (bits >>> 16));
        buf.put((byte) (bits >>> 8));
        buf.put((byte) bits);
    }
}