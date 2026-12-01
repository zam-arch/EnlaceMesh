package com.zg.enlacemesh;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.UUID;

/** Protocol v1: bounded UTF-8 frames; receipt acknowledges in-memory acceptance. */
public final class Wire {
    public static final int MAX_BYTES = 8192;
    static final int MAGIC = 0x454D3031;
    public static final int MESSAGE = 1, ACK = 2;
    public record Frame(int kind, UUID id, String text) {}
    public static Frame message(String text) { return new Frame(MESSAGE, UUID.randomUUID(), text); }
    public static Frame ack(UUID id) { return new Frame(ACK, id, ""); }
    public static void write(DataOutputStream out, Frame frame) throws IOException {
        if (frame == null || frame.id() == null || frame.text() == null) throw new IOException("Invalid frame");
        byte[] body = frame.text().getBytes(StandardCharsets.UTF_8);
        validate(frame.kind(), body.length);
        out.writeInt(MAGIC); out.writeByte(frame.kind());
        out.writeLong(frame.id().getMostSignificantBits()); out.writeLong(frame.id().getLeastSignificantBits());
        out.writeInt(body.length); out.write(body); out.flush();
    }
    public static Frame read(DataInputStream in) throws IOException {
        if (in.readInt() != MAGIC) throw new IOException("Invalid protocol");
        int kind = in.readUnsignedByte(); UUID id = new UUID(in.readLong(), in.readLong());
        int length = in.readInt(); validate(kind, length);
        byte[] body = new byte[length]; in.readFully(body);
        String value = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(body)).toString();
        return new Frame(kind, id, value);
    }
    static void validate(int kind, int length) throws IOException {
        if (kind != MESSAGE && kind != ACK) throw new IOException("Unknown frame type");
        if (length < 0 || length > MAX_BYTES || (kind == ACK && length != 0) || (kind == MESSAGE && length == 0)) throw new IOException("Invalid frame length");
    }
}
