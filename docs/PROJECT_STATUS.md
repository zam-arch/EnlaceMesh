# v0.3.0 — recuperación del descubrimiento BLE

- Base v0.2.9 (9ff7c25). Se estudiaron BluetoothConnectionManager.kt, BluetoothGattClientManager.kt y BluetoothGattServerManager.kt de permissionlesstech/bitchat-android. Referencia de arquitectura; implementación propia Java, sin copiar código GPL. README y LICENSE.md de Android discrepan (dominio público frente a GPLv3).
- Recuperación de errores explícitos de escaneo y anuncio con callbacks por intento, espera de 35/70/120 s y hasta seis reintentos consecutivos por componente. Un resultado válido de búsqueda o anuncio iniciado reinicia su contador. Sin reiniciar por mera ausencia de vecinos. Permiso revocado y errores permanentes requieren intervención. No se garantiza recuperación de fallos silenciosos de la radio.
- Las conexiones entrantes vencidas solicitan cierre GATT y limpian fragmentos; se rechazan escrituras sin sesión registrada. Auditoría contabiliza reintentos programados, descubrimiento detenido y entradas vencidas, separados de sesiones completadas.
- Sin cambios de formato, cifrado, identidad, historial, perfil, Ping Mesh ni UI salvo versión. Mismos permisos y firma local.
- Java: 195 comprobaciones ejecutadas, 18 nuevas de recuperación. No se compiló Android ni se probaron callbacks reales, errores 133 ni operación con pantalla apagada. Ver tests/result.txt.
- Probar dos teléfonos actualizados sin desinstalar: 10 mensajes por sentido, 3 pings, separar y acercar; probar desactivar/reactivar red y copiar auditoría de ambos. No forzar errores de Bluetooth mediante cambios del sistema. La recuperación de errores explícitos no garantiza corregir todos los fallos GATT.
- Siguiente etapa: servicio de primer plano con notificación y ciclo de vida independiente de Activity; después cola/historial separados, retransmisión acotada y pruebas físicas A-B-C. No introducir Nostr ni Internet obligatorio.

# v0.2.9 — teclado y estabilidad de chat

- Se elimina el desplazamiento `fullScroll(FOCUS_DOWN)` durante las actualizaciones BLE: podía transferir el foco del editor a las burbujas. El desplazamiento usa coordenadas después del layout, sin solicitar foco ni mostrar/ocultar el teclado.
- Los recibos actualizan solo el pie de la burbuja; los mensajes nuevos se anexan cuando conservan el orden. Si cambia el contacto o expira/reordena el historial, se reconstruye solo el listado. Se conserva la posición al leer mensajes antiguos; al enviar o abrir chat se sigue el final. Se cancela el desplazamiento pendiente al salir.
- Diagnóstico local registra foco del editor y visibilidad del teclado (API 30+), sin contenido escrito. Sin cambios en BLE, protocolo, datos, perfil ni firma.
- Validación local: 165 comprobaciones Java anteriores y 12 nuevas de política de viewport (ver tests/result.txt); no simulan IME ni prueban Android real. Compilar con `.\COMPILAR.cmd` y probar escribir sin enviar mientras el otro teléfono envía mensajes, llegan recibos, se ejecuta ping y se reconecta BLE. Confirmar cursor, borrador y teclado; comprobar que Atrás sí oculta el teclado y que se puede desplazar/seleccionar texto. Si falla, copiar diagnóstico y modelo de teclado.

# v0.2.8 — perfil personal y navegación

- Chats, Red y Perfil son pantallas separadas. El acceso de red y diagnóstico queda en Red y en el menú; el acceso al perfil también aparece en la cabecera. El chat individual y Ping Mesh se conservan.
- Perfil: nombre opcional (40 caracteres Unicode), descripción local (120 caracteres), avatar de inicial y acceso al código público. Guardado local en las preferencias existentes; no cambia la identidad ni la clave. No hay fotos ni sincronización automática del nombre todavía.
- Compartir tarjeta es voluntario y exporta únicamente nombre y código público; importar admite tanto tarjeta como código antiguo. El nombre es una declaración del contacto, no una identidad verificada; se conserva cualquier alias local existente. La descripción no se incluye en la tarjeta ni en BLE.
- Sin cambios en permisos, BLE, cifrado, colas, Ping Mesh ni identificador del paquete. Actualizar los dos teléfonos sin desinstalar; usar la misma firma debug. El nombre y la descripción no se almacenan en Firebase.
- Validación: 148 comprobaciones de regresión anteriores + 17 nuevas de ProfileCard ejecutadas con Java. No se ha compilado Android ni probado visualmente este diseño. Ver tests/result.txt. Queda pendiente probar guardado y reapertura del perfil, importar la tarjeta en otro teléfono, navegación con teclado y red activa, chats y ping en los dos dispositivos.
- Compilar con `.\COMPILAR.cmd`; archivo `EnlaceMesh-v0.2.8-debug.apk`.

# v0.2.7 — corrección de latencia y Ping Mesh

Prueba física v0.2.6: 16 sesiones BLE completas, 12 fallos (8 plazos), 28 recibos finales registrados, 0 PONG autenticados y 93/160 paquetes. Se identificó inanición del control cuando cuatro paquetes de datos llenan el lote. Ahora se reserva un turno para control pendiente y quedan tres para texto/recibos; cuando no hay control pendiente se usan cuatro. El historial destinado al propio nodo no se reenvía; sigue guardado. Reintento de control cada 5 s por vecino, sin cambiar el reintento de texto de 120 s. El tiempo máximo del ping sigue en 60 s. Auditoría separa confirmaciones GATT de PONG autenticado, registra ausencia de PULL, contactos no guardados y solapamientos. Tras solapamiento se amplía aleatoriamente la espera saliente a 2.5–6.5 s; no garantiza eliminar colisiones. La falta de PULL puede deberse a versión diferente o descubrimiento/caché GATT; no se confirma su causa. Actualizar ambos teléfonos, conservar datos y firma, pausar y reactivar Bluetooth si PULL sigue ausente. Probar 3 pings con cola cargada, 5 textos por sentido y copiar auditoría de ambos. No se han ejecutado pruebas físicas ni compilación Android de esta versión en este entorno. No se cambia formato de paquetes, identidad ni interfaz. La cola persistente sigue limitada a 160 paquetes y 48 h; no se ha resuelto la saturación de almacenamiento ni se ha validado alcance urbano.

# Estado v0.2.6

- Base v0.2.5, commit 10968f8. Rediseño de chats y auditoría técnica local. No se modificó el protocolo BLE/Mesh ni la identidad.
- Pruebas Java: 123 previas, 5 comprobaciones sintéticas dentro de auditoría, y 3 comprobaciones del nuevo test (contadores, ejecución del autotest e integridad local). Ver tests/result.txt. No compilación Android ni prueba física en este entorno.
- Hallazgos y plan de validación: docs/AUDIT.md. Pendiente prueba v0.2.5/v0.2.6 en teléfonos, alcance A–B–C, cola e historial separados, servicio de fondo y publicación.

# Estado de Enlace Mesh — 2026-11-30

- v0.2.5: implementación experimental de Ping Mesh en la rama feature/ping-mesh. Base v0.2.4 (5675824). No había commits posteriores de Claude en la rama al iniciar.
- Pruebas locales Java: 123 comprobaciones (93 previas + 30 PingBook); resultados en tests/result.txt. No se ha compilado Android ni validado físicamente esta versión.
- Confirmado por el usuario en versiones previas: BLE sin Internet ni emparejamiento; bloques de 244 bytes en v0.2.3. Pendiente validación bidireccional física de v0.2.4/v0.2.5.
- Ping: reto y respuesta autenticados, RTT monotónico, cola independiente volátil, límites y expiración. No es medición de distancia ni prueba de presencia continua; no cuenta saltos. Todos los nodos deben actualizarse; ambos extremos deben guardar sus códigos públicos mutuamente. Ver README.
- Siguiente: compilar con SDK del usuario y probar dos teléfonos en modo avión con Bluetooth, luego 3 teléfonos sin enlace directo A-C. Evaluar recuperación de mensajes, RTT y diagnóstico de ambos extremos. Mantener app abierta hasta implementar servicio de fondo.
- Pendiente: auditoría de seguridad, funcionamiento en segundo plano, historial robusto, QR, Material 3, grupos, multimedia, pruebas urbanas, APK/AAB release firmado y publicación. No introducir Firebase obligatorio, publicidad ni suscripciones.
- Repositorio público desde 30 de noviembre de 2026. No subir claves, contraseñas, tokens, APK ni datos personales. No gastar GitHub Actions sin necesidad. No se ha integrado código parcial no entregado de Claude.
