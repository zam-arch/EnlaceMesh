# Estado de traspaso — 2026-11-30

- Base oficial importada: v0.2.4. El código de Android, scripts y pruebas proceden del ZIP de traspaso. `docs/EnlaceMesh-codigo-v0.2.4-Claude.txt` es una copia textual de referencia, no la fuente a editar.
- Confirmado físicamente en versiones anteriores: mensajes BLE directos sin Internet ni emparejamiento; bloque 244 B en v0.2.3. Pendiente validar recuperación completa y retorno bidireccional de v0.2.4 en Android.
- Evidencia registrada en el traspaso: 93/93 comprobaciones Java (13 Wire, 27 Mesh, 10 PeerSchedule, 20 RadioPolicy, 23 PullStream). No son pruebas físicas ni compilación de APK. Ver `tests/result.txt` y `docs/pruebas-traspaso.txt`.
- Siguiente trabajo: implementar Ping Mesh v0.2.5 en rama `feature/ping-mesh`; no incorporar código parcial de Claude sin revisarlo. Probar PING/PONG autenticado, RTT, pérdida de ruta, reintentos, expiración, duplicados y prioridad del texto. Prueba física con dos móviles y después tres nodos sin enlace A-C directo.
- Pendiente: servicio en segundo plano, seguridad auditada, historial robusto, QR, interfaz Material 3, grupos, multimedia, pruebas urbanas y publicación. No utilizar como sistema de emergencia ni para información sensible hasta la validación correspondiente.
- No se ha creado clave de publicación ni se ha generado AAB. No guardar claves, contraseñas, APK, datos personales ni local.properties en Git.

Este repositorio sustituye la transferencia manual de ZIP como fuente compartida. Mantener una sola historia y documentar el SHA de cada entrega. No confundir el código de referencia con el código que se está editando.
