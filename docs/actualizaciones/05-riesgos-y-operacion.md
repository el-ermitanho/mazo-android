# 5. Riesgos y operación

| # | Riesgo | Mitigación |
|---|---|---|
| R1 | Clave de release filtrada → APK falso aceptado como actualización | Secreto en Actions, nunca en el repo; rotación = otra reinstalación única; revisión con `auditoria-seguridad` |
| R2 | Migración de firma borra el progreso | Es **una sola vez** por app; avisar antes; hacer app por app; exportar datos si la app lo permite |
| R3 | `versionCode` no sube y El Mazo no detecta | Derivarlo en CI (`git rev-list --count HEAD`), no a mano |
| R4 | Repos privados: El Mazo no baja el APK | Publicar solo el binario al Pages público, o dejar «desde el PC» |
| R5 | Instalación no silenciosa molesta | Es un límite de Android (sin root); se asume. Confirmación por app |
| R6 | APK manipulado en descarga | HTTPS; verificar applicationId; (futuro) verificar la firma esperada |
| R7 | Pages con binarios grandes | Mejor el APK como asset de release y solo el manifiesto en Pages |

## Operación
- **Publicar una versión nueva:** push a main → el CI compila, firma, publica APK y actualiza `versions.json`. No hay pasos manuales.
- **Primera vez por app:** migrar la firma (reinstalar una vez).
- **Si El Mazo dice «sin datos»:** repo privado sin binario público, sin internet, o cupo de la API de GitHub agotado (el manifiesto en Pages no gasta cupo de API: es un archivo estático, ventaja frente a consultar commits).
- **Rotación de clave:** genera `.jks` nuevo, reemplaza el secreto, avisa que toca reinstalar una vez.

## Alcance por ahora
- Empezar con **una app con CI** (El Mazo mismo o Los Enamorados) como piloto.
- Apps privadas (audionovel-*, templanza, el-mundo): decidir binario público o «desde el PC».
