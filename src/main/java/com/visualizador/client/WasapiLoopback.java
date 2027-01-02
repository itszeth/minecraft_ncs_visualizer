package com.visualizador.client;

import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Guid.GUID;
import com.sun.jna.platform.win32.Ole32;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;

/** Graba lo que suena en la salida predeterminada de Windows (WASAPI loopback). */
final class WasapiLoopback {
    private static final int CLSCTX_ALL = 23;
    private static final int LOOPBACK = 0x00020000;
    private static final int FLAG_SILENT = 0x2;

    private static Pointer call(Pointer obj, int index, Object... args) {
        PointerByReference out = new PointerByReference();
        Object[] all = new Object[args.length + 1];
        System.arraycopy(args, 0, all, 0, args.length);
        all[args.length] = out;
        invoke(obj, index, all);
        return out.getValue();
    }

    private static void invoke(Pointer obj, int index, Object... args) {
        Pointer vtable = obj.getPointer(0);
        Function f = Function.getFunction(vtable.getPointer((long) index * Native.POINTER_SIZE));
        Object[] all = new Object[args.length + 1];
        all[0] = obj;
        System.arraycopy(args, 0, all, 1, args.length);
        int hr = f.invokeInt(all);
        if (hr < 0) throw new IllegalStateException("WASAPI 0x" + Integer.toHexString(hr) + " (metodo " + index + ")");
    }

    private static void release(Pointer obj) {
        if (obj == null) return;
        Function.getFunction(obj.getPointer(0).getPointer(2L * Native.POINTER_SIZE)).invokeInt(new Object[]{obj});
    }

    /** Captura hasta que haya un error o 5 s de silencio (así sigue los cambios de dispositivo). */
    static void capture(Analyzer analyzer) throws InterruptedException {
        Ole32.INSTANCE.CoInitializeEx(Pointer.NULL, 0);
        Pointer enumerator = null, device = null, client = null, capture = null;
        try {
            PointerByReference ref = new PointerByReference();
            int hr = Ole32.INSTANCE.CoCreateInstance(
                    new GUID("{BCDE0395-E52F-467C-8E3D-C4579291692E}"), null, CLSCTX_ALL,
                    new GUID("{A95664D2-9614-4F35-A746-DE8DB63617E6}"), ref).intValue();
            if (hr < 0) throw new IllegalStateException("CoCreateInstance 0x" + Integer.toHexString(hr));
            enumerator = ref.getValue();
            device = call(enumerator, 4, 0, 0);
            client = call(device, 3, new GUID("{1CB9AD4C-DBFA-4C32-B178-C2F568A703B2}"), CLSCTX_ALL, Pointer.NULL);

            Pointer format = call(client, 8);
            int channels = format.getShort(2);
            int rate = format.getInt(4);
            int align = format.getShort(12);
            int bits = format.getShort(14);
            try {
                if (bits != 32 && bits != 16) throw new IllegalStateException("Formato de " + bits + " bits");
                invoke(client, 3, 0, LOOPBACK, 2_000_000L, 0L, format, Pointer.NULL);
            } finally {
                Ole32.INSTANCE.CoTaskMemFree(format);
            }
            capture = call(client, 14, new GUID("{C8ADBD64-E71E-48A0-A4DE-185C395CD317}"));
            invoke(client, 10);

            IntByReference packet = new IntByReference(), frames = new IntByReference(), flags = new IntByReference();
            PointerByReference data = new PointerByReference();
            long lastSound = System.currentTimeMillis();
            while (System.currentTimeMillis() - lastSound < 5000) {
                invoke(capture, 5, packet);
                if (packet.getValue() == 0) {
                    Thread.sleep(10);
                    if (System.currentTimeMillis() - lastSound > 100) analyzer.silence();
                    continue;
                }
                invoke(capture, 3, data, frames, flags, Pointer.NULL, Pointer.NULL);
                int count = frames.getValue();
                boolean silent = (flags.getValue() & FLAG_SILENT) != 0;
                if (!silent) {
                    byte[] bytes = data.getValue().getByteArray(0, count * align);
                    java.nio.ByteBuffer buf = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                    for (int i = 0; i < count; i++) {
                        float mono = 0;
                        for (int c = 0; c < channels; c++) {
                            int off = i * align + c * (bits / 8);
                            mono += bits == 32 ? buf.getFloat(off) : buf.getShort(off) / 32768f;
                        }
                        analyzer.push(mono / channels, rate);
                    }
                    lastSound = System.currentTimeMillis();
                } else {
                    analyzer.silence();
                }
                invoke(capture, 4, count);
            }
            invoke(client, 11);
        } finally {
            release(capture);
            release(client);
            release(device);
            release(enumerator);
            Ole32.INSTANCE.CoUninitialize();
        }
    }
}
