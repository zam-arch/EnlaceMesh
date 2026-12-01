package com.zg.enlacemesh;
import android.bluetooth.*;
import java.io.*;
import java.util.UUID;
import java.util.concurrent.*;

/** One secure RFCOMM peer, one listener; UI must grant BLUETOOTH_CONNECT first. */
final class Link {
    static final UUID SERVICE = UUID.fromString("ea81795a-876d-4d40-8a80-a7d2893419ed");
    interface Events { void status(String text); void connected(String peer); void frame(Wire.Frame f); void disconnected(); void failed(UUID id); }
    final BluetoothAdapter adapter; final Events events;
    private final ExecutorService io = Executors.newCachedThreadPool();
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private BluetoothServerSocket server;
    private BluetoothSocket socket, pending;
    private boolean stopped, listening, dialing;
    Link(BluetoothAdapter adapter, Events events) { this.adapter=adapter; this.events=events; }
    synchronized void listen() {
        if (stopped || listening) return; listening=true;
        io.execute(() -> {
            BluetoothServerSocket local = null;
            try {
                local = adapter.listenUsingRfcommWithServiceRecord("Enlace Mesh", SERVICE);
                synchronized (this) { if (stopped) return; server=local; }
                events.status("Disponible para recibir conexiones");
                while (true) { BluetoothSocket incoming=local.accept(); attach(incoming); }
            } catch (IOException | RuntimeException e) { synchronized(this) { if (!stopped) events.status("Escucha detenida: revisa Bluetooth"); } }
            finally { close(local); synchronized(this) { if(server==local) server=null; listening=false; } }
        });
    }
    synchronized void connect(BluetoothDevice device) {
        if (stopped || socket!=null || dialing) return;
        dialing=true;
        io.execute(() -> {
            BluetoothSocket candidate=null;
            try {
                candidate=device.createRfcommSocketToServiceRecord(SERVICE);
                synchronized(this) { if(stopped) return; pending=candidate; }
                events.status("Conectando…"); candidate.connect(); attach(candidate); candidate=null;
            } catch(IOException | RuntimeException e) { synchronized(this) { if(!stopped && socket==null) events.status("No se pudo conectar. Abre la app en el otro teléfono."); } }
            finally { close(candidate); synchronized(this) { pending=null; dialing=false; } }
        });
    }
    private void attach(BluetoothSocket s) {
        synchronized(this) {
            if(stopped || socket!=null) { close(s); return; }
            socket=s;
            String name=s.getRemoteDevice().getName(); events.connected(name==null?"Teléfono cercano":name);
        }
        io.execute(() -> {
            try { DataInputStream in=new DataInputStream(s.getInputStream()); while(true) { Wire.Frame f=Wire.read(in); synchronized(this) { if(socket!=s || stopped) return; events.frame(f); } } }
            catch(IOException | RuntimeException e) { disconnect(s); }
        });
    }
    synchronized boolean send(Wire.Frame f) {
        BluetoothSocket current=socket;
        if(stopped || current==null) return false;
        writer.execute(() -> {
            try { Wire.write(new DataOutputStream(current.getOutputStream()),f); }
            catch(IOException | RuntimeException e) { events.failed(f.id()); disconnect(current); }
        }); return true;
    }
    synchronized void disconnect() { if(socket!=null) disconnect(socket); }
    private synchronized void disconnect(BluetoothSocket s) {
        if(socket!=s) return;
        socket=null; close(s); if(!stopped) events.disconnected();
    }
    synchronized void stop() { stopped=true; close(server); close(pending); close(socket); server=null; pending=null; socket=null; io.shutdownNow(); writer.shutdownNow(); }
    static void close(java.io.Closeable c) { if(c!=null) try { c.close(); } catch(IOException ignored){} }
}
