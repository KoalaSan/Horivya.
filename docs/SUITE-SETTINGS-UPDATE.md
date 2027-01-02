# Ajustes y actualización de Horivya

- Se conserva el onboarding existente y el marcador DataStore `onboarding_done` sin migraciones.
- Cabecera propia Nocturne, versión real y responsable de mantenimiento en Acerca de. Créditos originales MIT y bibliotecas se mantienen.
- Se conserva el canal alpha: 1.1.6 corresponde a `v1.1.116-alpha` y la comparación usa code116, no la versión mostrada. La siguiente versión debe conservar package `com.horivya.app.debug` (también en release; no cambiar el sufijo por compatibilidad y OAuth) y el certificado existente.
- El panel común de actualización conserva copia previa, verificación del APK, huella SHA-256, control de tamaño y firma, opción de reintentar o continuar explícitamente sin copia, consentimiento de Android y manual independiente de la preferencia automática.
- Las notas completas se muestran como texto sin HTML; el progreso es medido, indeterminado solo cuando el total no se conoce o se está verificando. La instalación exige una acción separada al terminar la descarga.
- El icono de inicio conserva el mismo componente y el arte Nocturne; la máscara monocroma adopta una libreta gótica con el check de Horivya.
- No se cambia ni publica versión en esta PR. La versión y firma necesitan validación de candidato y actualización real sobre APK publicado.
