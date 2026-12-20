import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/**
 * Merges classes.dex into an aapt2-linked APK and ensures all STORED entries
 * (especially resources.arsc) are 4-byte aligned (Android zipalign equivalent).
 */
public class ApkPacker {
    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("Usage: ApkPacker <base.apk> <classes.dex> <out-aligned.apk>");
            System.exit(1);
        }
        File baseApk = new File(args[0]);
        File dexFile = new File(args[1]);
        File outApk = new File(args[2]);

        List<EntryData> entries = new ArrayList<>();
        try (ZipFile zf = new ZipFile(baseApk)) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry ze = en.nextElement();
                String name = ze.getName();
                if (name.equals("classes.dex") || name.startsWith("META-INF/")) {
                    continue;
                }
                byte[] data;
                try (InputStream is = zf.getInputStream(ze)) {
                    data = is.readAllBytes();
                }
                boolean stored = ze.getMethod() == ZipEntry.STORED
                        || name.equals("resources.arsc")
                        || name.endsWith(".png")
                        || name.endsWith(".webp")
                        || name.endsWith(".so");
                entries.add(new EntryData(name, data, stored));
            }
        }
        byte[] dexBytes = readFile(dexFile);
        entries.add(new EntryData("classes.dex", dexBytes, false));

        try (FileOutputStream fos = new FileOutputStream(outApk);
             BufferedOutputStream bos = new BufferedOutputStream(fos)) {
            long offset = 0;
            List<CentralRecord> records = new ArrayList<>();
            long dosTime = 0; // reproducible

            for (EntryData e : entries) {
                byte[] nameBytes = e.name.getBytes(StandardCharsets.UTF_8);
                int method = e.stored ? ZipEntry.STORED : ZipEntry.DEFLATED;
                CRC32 crc = new CRC32();
                crc.update(e.data);
                long crcVal = crc.getValue();

                byte[] payload = e.stored ? e.data : deflate(e.data);
                byte[] extra = new byte[0];
                if (e.stored) {
                    int align = e.name.endsWith(".so") ? 4096 : 4;
                    long dataStart = offset + 30 + nameBytes.length;
                    int rem = (int) (dataStart % align);
                    if (rem != 0) {
                        int pad = align - rem;
                        extra = new byte[pad];
                    }
                }

                // Local File Header
                long lfhOffset = offset;
                writeInt(bos, 0x04034b50); // sig
                writeShort(bos, 20);       // version needed
                writeShort(bos, 0);        // flags
                writeShort(bos, method);   // method
                writeInt(bos, (int) dosTime);
                writeInt(bos, (int) crcVal);
                writeInt(bos, payload.length);
                writeInt(bos, e.data.length);
                writeShort(bos, nameBytes.length);
                writeShort(bos, extra.length);
                bos.write(nameBytes);
                bos.write(extra);
                bos.write(payload);

                offset += 30L + nameBytes.length + extra.length + payload.length;
                records.add(new CentralRecord(nameBytes, method, crcVal, payload.length, e.data.length, lfhOffset, extra));
            }

            long cdOffset = offset;
            long cdSize = 0;
            for (CentralRecord r : records) {
                writeInt(bos, 0x02014b50);
                writeShort(bos, 20);
                writeShort(bos, 20);
                writeShort(bos, 0);
                writeShort(bos, r.method);
                writeInt(bos, (int) dosTime);
                writeInt(bos, (int) r.crc);
                writeInt(bos, r.compSize);
                writeInt(bos, r.uncompSize);
                writeShort(bos, r.name.length);
                writeShort(bos, 0); // extra length in CD
                writeShort(bos, 0); // comment
                writeShort(bos, 0); // disk
                writeShort(bos, 0); // int attrs
                writeInt(bos, 0);   // ext attrs
                writeInt(bos, (int) r.offset);
                bos.write(r.name);
                cdSize += 46L + r.name.length;
            }

            // EOCD
            writeInt(bos, 0x06054b50);
            writeShort(bos, 0);
            writeShort(bos, 0);
            writeShort(bos, records.size());
            writeShort(bos, records.size());
            writeInt(bos, (int) cdSize);
            writeInt(bos, (int) cdOffset);
            writeShort(bos, 0);
        }
        System.out.println("Packed & 4-byte aligned: " + outApk.getAbsolutePath() + " (" + outApk.length() + " bytes)");
    }

    private static byte[] deflate(byte[] input) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, true);
        deflater.setInput(input);
        deflater.finish();
        ByteArrayOutputStream baos = new ByteArrayOutputStream(input.length / 2);
        byte[] buf = new byte[8192];
        while (!deflater.finished()) {
            int n = deflater.deflate(buf);
            baos.write(buf, 0, n);
        }
        deflater.end();
        return baos.toByteArray();
    }

    private static byte[] readFile(File f) throws IOException {
        try (FileInputStream fis = new FileInputStream(f)) {
            return fis.readAllBytes();
        }
    }

    private static void writeShort(OutputStream os, int v) throws IOException {
        os.write(v & 0xFF);
        os.write((v >>> 8) & 0xFF);
    }

    private static void writeInt(OutputStream os, int v) throws IOException {
        os.write(v & 0xFF);
        os.write((v >>> 8) & 0xFF);
        os.write((v >>> 16) & 0xFF);
        os.write((v >>> 24) & 0xFF);
    }

    private static class EntryData {
        final String name;
        final byte[] data;
        final boolean stored;
        EntryData(String name, byte[] data, boolean stored) {
            this.name = name; this.data = data; this.stored = stored;
        }
    }

    private static class CentralRecord {
        final byte[] name;
        final int method;
        final long crc;
        final int compSize;
        final int uncompSize;
        final long offset;
        final byte[] extra;
        CentralRecord(byte[] name, int method, long crc, int compSize, int uncompSize, long offset, byte[] extra) {
            this.name = name; this.method = method; this.crc = crc;
            this.compSize = compSize; this.uncompSize = uncompSize; this.offset = offset; this.extra = extra;
        }
    }
}
