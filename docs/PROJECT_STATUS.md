# Estado de Enlace Mesh — 2026-11-30

- v0.2.5: implementación experimental de Ping Mesh en la rama feature/ping-mesh. Base v0.2.4 (5675824). No había commits posteriores de Claude en la rama al iniciar.
- Pruebas locales Java: 123 comprobaciones (93 previas + 30 PingBook); resultados en tests/result.txt. No se ha compilado Android ni validado físicamente esta versión.
- Confirmado por el usuario en versiones previas: BLE sin Internet ni emparejamiento; bloques de 244 bytes en v0.2.3. Pendiente validación bidireccional física de v0.2.4/v0.2.5.
- Ping: reto y respuesta autenticados, RTT monotónico, cola independiente volátil, límites y expiración. No es medición de distancia ni prueba de presencia continua; no cuenta saltos. Todos los nodos deben actualizarse; ambos extremos deben guardar sus códigos públicos mutuamente. Ver README.
- Siguiente: compilar con SDK del usuario y probar dos teléfonos en modo avión con Bluetooth, luego 3 teléfonos sin enlace directo A-C. Evaluar recuperación de mensajes, RTT y diagnóstico de ambos extremos. Mantener app abierta hasta implementar servicio de fondo.
- Pendiente: auditoría de seguridad, funcionamiento en segundo plano, historial robusto, QR, Material 3, grupos, multimedia, pruebas urbanas, APK/AAB release firmado y publicación. No introducir Firebase obligatorio, publicidad ni suscripciones.
- Repositorio público desde 30 de noviembre de 2026. No subir claves, contraseñas, tokens, APK ni datos personales. No gastar GitHub Actions sin necesidad. No se ha integrado código parcial no entregado de Claude.
