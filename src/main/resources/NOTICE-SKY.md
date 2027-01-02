# Cielo Revil integrado en Hombrosafío 0.14.0

La animación original de grieta pertenece a Alvaro842, proyecto Dedsafio4-Remake:
https://github.com/Alvaro842DEV/Dedsafio4-Remake
Base: aadab8b277ff964b872e54dd505da5c02527afc5 (v1.0.0+1.21.11-neoforge).
Se conservan LGPL-3.0, COPYING-GPL-3.0 y los créditos del autor.

Integración: código del port Fabric 26.3, shaders y mixins incorporados directamente al
JAR de Hombrosafío; registro de networking y cliente en los entrypoints del mismo mod.
Se conservan los identificadores de shaders/paquetes y /dedsafio start/reset/stop.
No se instala ni se necesita un mod separado dedsafio4remake; su JAR antiguo debe retirarse.
La ruleta mantiene su disparo explícito por el administrador y el cierre inverso del cielo.
No se activan eventos, reglas, terreno o variantes automáticamente.
