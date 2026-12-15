# Horivya

- Base funcional: Taskfern, MIT, commit `58430971243bc7df3a22838ef7904356c5e67464`.
- Referencia complementaria: Agendula, MIT, Codeberg commit `df725bb35fb5f9160e54aa64e52301bd55d10038`.
- Mantener licencias y atribuciones; no añadir KUI, anuncios, suscripciones ni dependencias redundantes.
- La compilación oficial requiere Gradle/AGP/Kotlin/Compose; el toolchain Buddy local solo soporta Java/Android framework.
- Ver `docs/DEPENDENCIES.md` antes de incorporar librerías. No crear funcionalidades nuevas en la fase de preparación.
- Toda funcionalidad nueva debe incluir recursos localizados para español de España (`values-es`) e inglés (`values`/`values-en`); no añadir texto visible hardcodeado.
- Para cambios en Horivya AI, seguir `.agents/skills/horivya-gemini/SKILL.md`. Las acciones manuales y por IA deben compartir casos de uso y pruebas de restricciones.
