// SPDX-License-Identifier: GPL-3.0-only
package org.nimbusrecomp.launcher;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

/** Verifies GameCube ISO/GCM/NKit discs and optional main.dol SHA-256 (zero retail bitmap asset extraction). */
final class Disc {
    private Disc() { }

    static final class Invalid extends IllegalArgumentException {
        Invalid(String reason) { super(reason); }
    }

    static final class Info {
        final String gameId;
        final String internalTitle;

        Info(String gameId, String internalTitle) {
            this.gameId = gameId;
            this.internalTitle = internalTitle;
        }
    }

    private static ByteBuffer read(FileChannel file, long offset, ByteBuffer bytes, int length) throws IOException {
        bytes.clear();
        bytes.limit(length);
        while (bytes.hasRemaining()) {
            if (file.read(bytes, offset + bytes.position()) <= 0) throw new EOFException();
        }
        bytes.flip();
        return bytes;
    }

    static String peekGameId(FileChannel file) throws IOException {
        if (file.size() < 0x20) return null;
        ByteBuffer buf = ByteBuffer.allocate(0x20);
        read(file, 0, buf, 0x20);
        if (buf.getInt(0x1c) != 0xc2339f3d) return null;
        return new String(buf.array(), 0, 6, StandardCharsets.US_ASCII).trim().toUpperCase(Locale.ROOT);
    }

    static Info inspectAndVerify(FileChannel file, String wantId, String wantTitle, String wantDolSha) throws IOException {
        ByteBuffer buf = ByteBuffer.allocate(64 * 1024);
        read(file, 0, buf, 0x440);
        if (buf.getInt(0x1c) != 0xc2339f3d)
            throw new Invalid("Choose a valid GameCube ISO, GCM, or NKit ISO.");
        String id = new String(buf.array(), 0, 6, StandardCharsets.US_ASCII).trim().toUpperCase(Locale.ROOT);
        if (!wantId.isEmpty() && !id.equals(wantId.toUpperCase(Locale.ROOT)))
            throw new Invalid("Wrong disc: found " + id + ", expected " + wantTitle + " (" + wantId + ").");
        String hdrTitle = cstr(buf.array(), 0x20, 64, StandardCharsets.ISO_8859_1);

        long dol = Integer.toUnsignedLong(buf.getInt(0x420));

        read(file, dol, buf, 0x100);
        long length = 0x100;
        for (int i = 0; i < 18; ++i) {
            long size = Integer.toUnsignedLong(buf.getInt(0x90 + i * 4));
            if (size != 0) length = Math.max(length, Integer.toUnsignedLong(buf.getInt(i * 4)) + size);
        }
        if (dol < 0x440 || length > 64L * 1024 * 1024 || dol + length > file.size())
            throw new Invalid("The disc appears incomplete or truncated. Check your dump.");

        if (wantDolSha != null && wantDolSha.matches("[0-9a-fA-F]{64}")) {
            MessageDigest digest;
            try { digest = MessageDigest.getInstance("SHA-256"); }
            catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
            for (long pos = 0; pos < length; pos += buf.capacity()) {
                digest.update(read(file, dol + pos, buf, (int) Math.min(buf.capacity(), length - pos)));
            }
            StringBuilder actual = new StringBuilder(64);
            for (byte b : digest.digest()) {
                actual.append(Character.forDigit((b & 255) >>> 4, 16));
                actual.append(Character.forDigit(b & 15, 16));
            }
            if (!wantDolSha.toLowerCase(Locale.ROOT).contentEquals(actual))
                throw new Invalid(id + " has a different main.dol revision than this core was lifted from.");
        }

        return new Info(id, hdrTitle);
    }

    private static String cstr(byte[] a, int off, int maxLen, Charset cs) {
        int end = off;
        int lim = Math.min(a.length, off + maxLen);
        while (end < lim && a[end] != 0) ++end;
        return new String(a, off, end - off, cs).trim();
    }
}
