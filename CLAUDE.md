# Enlace Mesh — instrucciones de trabajo

Base importada: v0.2.4, 30 de noviembre de 2026. Leer `README.md` y `docs/EnlaceMesh-instrucciones-Claude.txt` antes de modificar código. La nota antigua sobre repositorio no confirmado queda superada: este es el repositorio oficial de trabajo.

- No reiniciar ni modificar otros proyectos. Crear ramas de trabajo desde la última base verificable, integrar cambios revisados y no sobrescribir trabajo del otro asistente. Registrar commits y mantener un estado de traspaso actualizado.
- Próximo objetivo: v0.2.5 Ping Mesh autenticado, RTT monotónico, expiración y protección de la cola de texto, seguido de pruebas físicas A-B-C. Claude describió trabajo parcial sobre PING/PONG y PingBook, pero no entregó código ni commit verificable; no asumir que existe en esta base.
- Mantener Java nativo, Gradle, `com.zg.enlacemesh`, privacidad local, acceso gratuito y sin anuncios, ni servidores, Google Login o Firebase obligatorios. No prometer alcance sin una ruta física.
- El usuario compila en Windows con `.\COMPILAR.cmd`. Conservar firma debug local y datos al actualizar. Preparar más adelante `PUBLICAR.cmd` para APK release y AAB firmado con JKS local, sin contraseñas ni claves en Git. No consumir GitHub Actions sin necesidad. Confirmar requisitos de publicación de Google Play y Huawei AppGallery.
- No confundir pruebas Java, compilación Android y validación física. La v0.2.4 tiene 93 comprobaciones Java registradas, compilación y pruebas físicas aún no confirmadas. No declarar que el ping o alcance urbano funcionan hasta medirlos.

Al finalizar cada bloque: commit, cambios, pruebas realmente ejecutadas, limitaciones y siguiente paso. Consultar `docs/PROJECT_STATUS.md`.
