package com.zg.enlacemesh;

import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.Context;
import android.os.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Single outgoing GATT session, incoming inbox, staged deadlines and bounded retry. */
final class BleMesh {
    static final UUID SERVICE=UUID.fromString("0d299d00-760a-4ec9-a1e3-365bab240002"), INBOX=UUID.fromString("0d299d01-760a-4ec9-a1e3-365bab240002"), FAST=UUID.fromString("0d299d02-760a-4ec9-a1e3-365bab240002"), PULL=UUID.fromString("0d299d03-760a-4ec9-a1e3-365bab240002");
    interface Events { List<byte[]> batch(String address); boolean receive(byte[] frame); void sent(String address,byte[] frame); void status(String text); void nearby(int count); }
    final Context ctx; final BluetoothManager manager; final BluetoothAdapter adapter; final Events events;
    final Handler h=new Handler(Looper.getMainLooper()); final Map<String,Mesh.Assembly> incoming=new HashMap<>();
    final LinkedHashMap<String,Peer> peers=new LinkedHashMap<>();
    final Map<String,Inbound> inbound=new HashMap<>();
    static final class Inbound {final BluetoothDevice device;long touch=now();int limit=20;PullStream pull;Inbound(BluetoothDevice d){device=d;}}
    BluetoothGattCharacteristic pullTarget; Mesh.Assembly pullAssembly; int pulled,reads;
    BluetoothGattServer server; BluetoothLeScanner scanner; BluetoothLeAdvertiser advertiser; BluetoothGatt client;
    BluetoothGattCharacteristic target; ArrayDeque<byte[]> parts=new ArrayDeque<>(),frames=new ArrayDeque<>(); byte[] activeFrame;
    boolean running,pendingKick,overlap; long started,nextRadio,lastKick=-RadioPolicy.MIN_GAP; int completed,writes,limit=20; Peer active;
    enum Stage { IDLE,CONNECT,DISCOVER,MTU,WRITE,READ }
    Stage stage=Stage.IDLE;
    static final class Peer {BluetoothDevice device;long seen,due,lastFinish,fastAfter;int failures;Peer(BluetoothDevice d,long t){device=d;seen=t;due=t+jitter();}}
    static long jitter(){return ThreadLocalRandom.current().nextLong(250,1001);}
    static long now(){return SystemClock.elapsedRealtime();}
    BleMesh(Context c,BluetoothManager m,Events e){ctx=c;manager=m;adapter=m.getAdapter();events=e;}
    final Runnable tick=new Runnable(){public void run(){if(!running)return;long t=now();peers.values().removeIf(p->p!=active&&t-p.seen>RadioPolicy.PEER_STALE);Iterator<Map.Entry<String,Inbound>> stale=inbound.entrySet().iterator();while(stale.hasNext()){Map.Entry<String,Inbound> e=stale.next();if(t-e.getValue().touch>RadioPolicy.INBOUND_STALE){incoming.remove(e.getKey());BluetoothDevice d=e.getValue().device;stale.remove();try{if(server!=null)server.cancelConnection(d);}catch(Exception ignored){}events.status("Entrada BLE vencida · cierre solicitado");}}events.nearby(peers.size());if(client==null&&inbound.isEmpty()&&t>=nextRadio){Peer next=null;for(Peer p:peers.values())if(t>=p.due&&(next==null||p.due<next.due))next=p;if(next!=null)connect(next);}h.postDelayed(this,400);}};
    void kick(){if(!running)return;if(client!=null){pendingKick=true;return;}long t=now();if(t-lastKick<RadioPolicy.MIN_GAP)return;lastKick=t;for(Peer p:peers.values())p.due=RadioPolicy.expedite(t,p.due,p.lastFinish,p.failures);h.removeCallbacks(tick);h.post(tick);}
    final Runnable timeout=()->{if(client!=null)finish(false,"Tiempo agotado · fase "+stage);};
    void deadline(Stage s,long ms){stage=s;h.removeCallbacks(timeout);h.postDelayed(timeout,RadioPolicy.remaining(now(),started,ms));}
    ScanCallback scanCallback; AdvertiseCallback advCallback;
    final DiscoveryRecovery scanRecovery=new DiscoveryRecovery(), advRecovery=new DiscoveryRecovery();
    final Runnable scanRetry=()->startScan();
    final Runnable advRetry=()->startAdvertise();
    void stopScan(){ScanCallback old=scanCallback;scanCallback=null;if(old!=null&&scanner!=null)try{scanner.stopScan(old);}catch(Exception ignored){}}
    void stopAdvertise(){AdvertiseCallback old=advCallback;advCallback=null;if(old!=null&&advertiser!=null)try{advertiser.stopAdvertising(old);}catch(Exception ignored){}}
    void scanFailure(int error){
        stopScan();h.removeCallbacks(scanRetry);int attempt=scanRecovery.failure();
        if(!running)return;
        if(!DiscoveryRecovery.retryScan(error)||!scanRecovery.allowed(attempt)){events.status("Búsqueda BLE detenida · código "+error+" · pausa y reactiva");return;}
        long delay=DiscoveryRecovery.delay(attempt);events.status("Recuperación búsqueda BLE · código "+error+" · intento "+attempt+" · "+delay+" ms");h.postDelayed(scanRetry,delay);
    }
    void startScan(){
        if(!running||scanCallback!=null)return;
        ScanCallback callback=new ScanCallback(){
            @Override public void onScanResult(int type,ScanResult result){h.post(()->{if(!running||scanCallback!=this)return;scanRecovery.healthy();String addr=result.getDevice().getAddress();long t=now();Peer p=peers.get(addr);if(p==null){if(peers.size()>=64)return;peers.put(addr,new Peer(result.getDevice(),t));}else{p.seen=t;p.device=result.getDevice();}});}
            @Override public void onScanFailed(int error){h.post(()->{if(running&&scanCallback==this)scanFailure(error);});}
        };scanCallback=callback;
        try{scanner.startScan(Collections.singletonList(new ScanFilter.Builder().setServiceUuid(new ParcelUuid(SERVICE)).build()),new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),callback);}catch(SecurityException e){stopScan();events.status("Búsqueda BLE detenida · permiso revocado");}catch(Exception e){scanFailure(-1);}
    }
    void advertiseFailure(int error){
        stopAdvertise();h.removeCallbacks(advRetry);int attempt=advRecovery.failure();
        if(!running)return;
        if(!DiscoveryRecovery.retryAdvertise(error)||!advRecovery.allowed(attempt)){events.status("Anuncio BLE detenido · código "+error+" · pausa y reactiva");return;}
        long delay=DiscoveryRecovery.delay(attempt);events.status("Recuperación anuncio BLE · código "+error+" · intento "+attempt+" · "+delay+" ms");h.postDelayed(advRetry,delay);
    }
    void startAdvertise(){
        if(!running||advCallback!=null)return;
        AdvertiseCallback callback=new AdvertiseCallback(){
            @Override public void onStartSuccess(AdvertiseSettings s){h.post(()->{if(running&&advCallback==this){advRecovery.healthy();events.status("Red BLE activa · sin emparejamiento");}});}
            @Override public void onStartFailure(int error){h.post(()->{if(running&&advCallback==this)advertiseFailure(error);});}
        };advCallback=callback;
        try{advertiser.startAdvertising(new AdvertiseSettings.Builder().setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED).setConnectable(true).setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM).build(),new AdvertiseData.Builder().addServiceUuid(new ParcelUuid(SERVICE)).setIncludeDeviceName(false).build(),callback);}catch(SecurityException e){stopAdvertise();events.status("Anuncio BLE detenido · permiso revocado");}catch(Exception e){advertiseFailure(4);}
    }
    final BluetoothGattServerCallback serverCallback=new BluetoothGattServerCallback(){
        @Override public void onServiceAdded(int status,BluetoothGattService service){h.post(()->{if(!running)return;if(status!=BluetoothGatt.GATT_SUCCESS){events.status("Error al crear buzón BLE: "+status);return;}startAdvertise();});}
        @Override public void onConnectionStateChange(BluetoothDevice d,int status,int state){h.post(()->{if(!running)return;String a=d.getAddress();if(state==BluetoothProfile.STATE_DISCONNECTED){incoming.remove(a);inbound.remove(a);nextRadio=Math.max(nextRadio,now()+jitter());}else if(state==BluetoothProfile.STATE_CONNECTED&&inbound.size()<16){incoming.remove(a);inbound.put(a,new Inbound(d));if(client!=null){overlap=true;events.status("Sesiones simultáneas BLE · intercambio en curso");}}});}
        @Override public void onMtuChanged(BluetoothDevice d,int mtu){h.post(()->{Inbound i=inbound.get(d.getAddress());if(i!=null){i.limit=RadioPolicy.chunkLimit(mtu);i.touch=now();}});}
        @Override public void onCharacteristicReadRequest(BluetoothDevice d,int req,int offset,BluetoothGattCharacteristic ch){h.post(()->{
            if(!running||server==null)return;String addr=d.getAddress();int status=BluetoothGatt.GATT_FAILURE;byte[] value=null;Inbound i=inbound.get(addr);
            try{if(offset==0&&PULL.equals(ch.getUuid())&&i!=null){i.touch=now();if(i.pull==null)i.pull=new PullStream(events.batch(addr),i.limit);byte[] confirmed=i.pull.confirmPrevious();if(confirmed!=null)events.sent(addr,confirmed);value=i.pull.peek();status=BluetoothGatt.GATT_SUCCESS;}}catch(Exception e){events.status("Error preparando respuesta BLE");}
            try{if(server.sendResponse(d,req,status,0,value)&&status==BluetoothGatt.GATT_SUCCESS)i.pull.sentResponse();}catch(Exception e){events.status("Error respuesta BLE");}
        });}
        @Override public void onCharacteristicWriteRequest(BluetoothDevice d,int req,BluetoothGattCharacteristic ch,boolean prepared,boolean response,int offset,byte[] value){byte[] data=value.clone();h.post(()->{if(!running||server==null)return;int result=BluetoothGatt.GATT_FAILURE;try{if(!prepared&&offset==0&&(INBOX.equals(ch.getUuid())||FAST.equals(ch.getUuid()))){String addr=d.getAddress();Inbound i=inbound.get(addr);if(i!=null)i.touch=now();if(i!=null&&(incoming.containsKey(addr)||incoming.size()<16)){Mesh.Assembly a=incoming.computeIfAbsent(addr,k->new Mesh.Assembly());byte[] full=a.accept(data,FAST.equals(ch.getUuid())?244:20);if(full==null||events.receive(full))result=BluetoothGatt.GATT_SUCCESS;}}}catch(Exception ignored){}try{if(response)server.sendResponse(d,req,result,0,null);}catch(Exception ignored){}});}
    };
    boolean start(){if(running)return true;try{scanner=adapter.getBluetoothLeScanner();advertiser=adapter.getBluetoothLeAdvertiser();if(scanner==null||advertiser==null){events.status("Este teléfono no admite búsqueda y anuncio BLE");return false;}running=true;server=manager.openGattServer(ctx,serverCallback);if(server==null)throw new IllegalStateException("GATT server");BluetoothGattService service=new BluetoothGattService(SERVICE,BluetoothGattService.SERVICE_TYPE_PRIMARY);for(UUID id:new UUID[]{INBOX,FAST})service.addCharacteristic(new BluetoothGattCharacteristic(id,BluetoothGattCharacteristic.PROPERTY_WRITE,BluetoothGattCharacteristic.PERMISSION_WRITE));service.addCharacteristic(new BluetoothGattCharacteristic(PULL,BluetoothGattCharacteristic.PROPERTY_READ,BluetoothGattCharacteristic.PERMISSION_READ));if(!server.addService(service))throw new IllegalStateException("addService");startScan();h.post(tick);return true;}catch(Exception e){stop();events.status("No se pudo activar BLE: "+e.getClass().getSimpleName());return false;}}
    void connect(Peer p){overlap=false;active=p;started=now();completed=0;writes=0;pulled=0;reads=0;limit=20;pullTarget=null;pullAssembly=new Mesh.Assembly();try{events.status("Conectando con nodo BLE…");client=p.device.connectGatt(ctx,false,clientCallback,BluetoothDevice.TRANSPORT_LE);if(client==null)throw new IllegalStateException();deadline(Stage.CONNECT,RadioPolicy.CONNECT);}catch(Exception e){finish(false,"No se pudo conectar");}}
    final BluetoothGattCallback clientCallback=new BluetoothGattCallback(){
        @Override public void onConnectionStateChange(BluetoothGatt g,int status,int state){h.post(()->{if(g!=client)return;if(status!=BluetoothGatt.GATT_SUCCESS||state==BluetoothProfile.STATE_DISCONNECTED){finish(false,"Conexión BLE cerrada · código "+status+" · fase "+stage);return;}if(state==BluetoothProfile.STATE_CONNECTED&&stage==Stage.CONNECT){try{deadline(Stage.DISCOVER,RadioPolicy.DISCOVER);if(!g.discoverServices())finish(false,"No se inició búsqueda GATT");}catch(Exception e){finish(false,"Error búsqueda GATT");}}});}
        @Override public void onServicesDiscovered(BluetoothGatt g,int status){h.post(()->{if(g!=client||stage!=Stage.DISCOVER)return;try{BluetoothGattService s=g.getService(SERVICE);if(status!=BluetoothGatt.GATT_SUCCESS||s==null||(target=s.getCharacteristic(INBOX))==null){finish(false,"Buzón BLE no disponible");return;}pullTarget=s.getCharacteristic(PULL);if(pullTarget==null)events.status("PULL no disponible · sesión solo envío");if(s.getCharacteristic(FAST)!=null&&now()>=active.fastAfter){deadline(Stage.MTU,RadioPolicy.MTU);if(g.requestMtu(247))return;}beginBatch(g);}catch(Exception e){finish(false,"Error preparando intercambio");}});}
        @Override public void onMtuChanged(BluetoothGatt g,int mtu,int status){h.post(()->{if(g!=client||stage!=Stage.MTU)return;if(status==BluetoothGatt.GATT_SUCCESS){BluetoothGattService s=g.getService(SERVICE);BluetoothGattCharacteristic fast=s==null?null:s.getCharacteristic(FAST);if(fast!=null){target=fast;limit=RadioPolicy.chunkLimit(mtu);}}else if(active!=null)active.fastAfter=now()+RadioPolicy.FAST_RETRY;beginBatch(g);});}
        @Override public void onCharacteristicRead(BluetoothGatt g,BluetoothGattCharacteristic c,int status){byte[] v=c.getValue();onRead(g,c,status,v==null?null:v.clone());}
        @Override public void onCharacteristicRead(BluetoothGatt g,BluetoothGattCharacteristic c,byte[] value,int status){onRead(g,c,status,value==null?null:value.clone());}
        void onRead(BluetoothGatt g,BluetoothGattCharacteristic c,int status,byte[] value){h.post(()->{if(g!=client||stage!=Stage.READ||!PULL.equals(c.getUuid()))return;try{
            if(status!=BluetoothGatt.GATT_SUCCESS||value==null)throw new java.io.IOException("lectura "+status);reads++;
            if(PullStream.isEnd(value)){if(pullAssembly.b!=null)throw new java.io.IOException("trama incompleta");completeSession();return;}
            byte[] frame=pullAssembly.accept(value,244);if(frame!=null){if(!events.receive(frame))throw new java.io.IOException("paquete rechazado");pulled++;}readNext();
        }catch(Exception e){finish(false,"Lectura BLE interrumpida · "+e.getMessage());}});}
        @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int status){h.post(()->{if(g!=client||stage!=Stage.WRITE||target==null||!target.getUuid().equals(c.getUuid()))return;if(status!=BluetoothGatt.GATT_SUCCESS){finish(false,"Escritura BLE rechazada · código "+status);return;}writes++;if(parts.isEmpty()&&activeFrame!=null){events.sent(g.getDevice().getAddress(),activeFrame);activeFrame=null;completed++;}writeNext();});}
    };
    void beginBatch(BluetoothGatt g){try{events.status("Intercambiando · bloque "+limit+" B");parts.clear();frames.clear();activeFrame=null;frames.addAll(events.batch(g.getDevice().getAddress()));writeNext();}catch(Exception e){finish(false,"Error preparando intercambio");}}
    void writeNext(){if(client==null)return;if(now()-started>=RadioPolicy.TOTAL){finish(false,"Límite total de intercambio");return;}if(parts.isEmpty()){if(frames.isEmpty()){if(pullTarget!=null)readNext();else completeSession();return;}activeFrame=frames.removeFirst();parts.addAll(Mesh.chunks(activeFrame,limit));}byte[] data=parts.removeFirst();try{deadline(Stage.WRITE,RadioPolicy.WRITE);boolean ok;if(Build.VERSION.SDK_INT>=33)ok=client.writeCharacteristic(target,data,BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)==BluetoothStatusCodes.SUCCESS;else{target.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);target.setValue(data);ok=client.writeCharacteristic(target);}if(!ok)finish(false,"Bluetooth ocupado");}catch(Exception e){finish(false,"Error de escritura BLE");}}
    void readNext(){if(client==null)return;if(now()-started>=RadioPolicy.TOTAL){finish(false,"Límite total de intercambio");return;}try{deadline(Stage.READ,RadioPolicy.WRITE);if(!client.readCharacteristic(pullTarget))finish(false,"Bluetooth ocupado en lectura");}catch(Exception e){finish(false,"Error de lectura BLE");}}
    void completeSession(){finish(true,"Red activa · enviados "+Math.max(0,completed-1)+" · recibidos "+Math.max(0,pulled-1)+" · "+writes+" escrituras / "+reads+" lecturas · bloque "+limit+" B");}
    void finish(boolean success,String message){h.removeCallbacks(timeout);BluetoothGatt old=client;Peer p=active;Stage ended=stage;client=null;active=null;stage=Stage.IDLE;target=null;pullTarget=null;pullAssembly=null;parts.clear();frames.clear();activeFrame=null;long t=now();if(p!=null){p.lastFinish=t;p.failures=success?0:Math.min(8,p.failures+1);if(!success&&(ended==Stage.MTU||limit>20))p.fastAfter=t+RadioPolicy.FAST_RETRY;p.due=t+RadioPolicy.delay(success,completed>1||pulled>1,p.failures,jitter());nextRadio=t+RadioPolicy.MIN_GAP+jitter();if(overlap)nextRadio=Math.max(nextRadio,t+RadioPolicy.overlapDelay(ThreadLocalRandom.current().nextLong(4001)));}if(old!=null){try{old.disconnect();}catch(Exception ignored){}try{old.close();}catch(Exception ignored){}}if(message!=null&&running)events.status(message+" · "+(t-started)+" ms");if(pendingKick&&running){pendingKick=false;h.postDelayed(()->kick(),RadioPolicy.MIN_GAP);}}
    void stop(){running=false;pendingKick=false;h.removeCallbacksAndMessages(null);finish(false,null);stopScan();stopAdvertise();scanRecovery.healthy();advRecovery.healthy();try{if(server!=null)server.close();}catch(Exception ignored){}server=null;incoming.clear();inbound.clear();peers.clear();events.nearby(0);}
}
