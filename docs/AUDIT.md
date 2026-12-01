# Auditoría v0.2.6 — alcance y hallazgos

## En la aplicación
Chats > Auditoría ejecuta cinco pruebas sintéticas de criptografía, deduplicación, fragmentación y Ping A–B–C, y comprueba la correspondencia de claves locales. Inspecciona una instantánea de paquetes en memoria sin modificarla: autentica los que pertenecen al dispositivo, comprueba estructura de paquetes de retransmisión opacos y cuenta vencidos, inválidos y paquetes sin contacto. También consulta permisos declarados, permisos BLE y estado de la radio. Las métricas de la sesión cuentan tramas GATT aceptadas/rechazadas, sesiones completas, algunos errores BLE identificados por los mensajes de estado, texto y recibos finales; no son contadores de entrega de extremo a extremo salvo los recibos autenticados. Se reinician al recrear la actividad. El informe se copia manualmente; no contiene cuerpos de mensajes ni claves ni direcciones Bluetooth. No se realiza escaneo extra ni envío real de pruebas.

## Riesgos abiertos de la revisión estática
- Alto: cola persistente compartida de 160 paquetes y expiración de 48 horas, incluyendo mensajes, recibos y retransmisiones. Puede saturarse e impedir nuevos mensajes o recibos. Separar historial y transporte, aplicar cuotas y política de expulsión.
- Alto: la aplicación no ofrece servicio en primer plano; Android puede suspender o finalizar el proceso. No hay garantía de entrega con pantalla apagada.
- Alto: no se ha auditado criptografía de forma independiente; ECDH estático no da secreto hacia adelante y los metadatos son visibles. Comparar códigos de contacto por canal confiable; el nombre local no autentica al usuario. Un mensaje válido de un desconocido puede agregar contacto en el diseño actual.
- Medio: Ping usa ranuras sobrantes; puede esperar cuando hay lotes llenos de texto. RTT incluye esperas de cola; el timeout no prueba ausencia de ruta. Sin métricas físicas por salto.
- Medio: persistencia mediante SharedPreferences y escritura síncrona; medir latencia, recuperación ante fallos, uso de disco y ANR en Android.
- Medio: las métricas locales no cubren todos los fallos de GATT, no incluyen consumo, latencia de interfaz, seguridad del sistema ni pérdida de paquetes a escala urbana. No son certificación ni auditoría independiente.

## Prueba física propuesta
Actualiza ambos móviles, modo avión + solo Bluetooth, 10 textos en ambas direcciones, 5 ping espaciados y una prueba de desconexión/reencuentro. Copia el informe de ambos y comprueba que los recibos coinciden con los textos realmente recibidos. Luego realiza A–B–C sin enlace A–C. Prueba lista de chats, búsqueda, nombres, cambio de contacto con borrador, botón atrás y teclado. La cola tiene ventana de 48 h; no borrar datos al actualizar.
