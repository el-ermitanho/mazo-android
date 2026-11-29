# ADR 0004 — Instalación asistida, no silenciosa

- **Estado:** aceptada
- **Fecha:** 28 nov 2026

## Contexto
Una actualización «de tienda» idealmente se instala sola, pero Android no deja instalar en silencio sin ser propietario del dispositivo (root/MDM).

## Decisión
El Mazo **descarga** el APK y **abre el instalador del sistema**; el usuario concede «Instalar apps desconocidas» una vez y **confirma cada instalación**.

## Consecuencias
- Simple y seguro, sin root; el usuario siempre ve qué se instala.
- No es 100% automático (un toque por actualización). Aceptado como límite de la plataforma.
