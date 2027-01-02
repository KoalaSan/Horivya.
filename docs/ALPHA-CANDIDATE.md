# Candidato alpha sin publicación

El flujo `.github/workflows/alpha-candidate.yml` se ejecuta manualmente únicamente sobre master y no publica ni cambia una Release. Utiliza el certificado alpha persistente ya existente, con permiso de contenido de sólo lectura, y exporta APK, checksum y metadata para QA. No cambia la configuración ni el mecanismo de publicación vigente.

Para 1.1.7: version_name=1.1.7, version_code=117; el tag resultante es v1.1.117-alpha. Los inputs deben superar version.properties de la versión publicada. La firma permanece idéntica (huella SHA-256 86fe97125eed4389b4d93a21596ecf653dc4359dcba5010477a97446d79cf894).

Sólo tras verificar el candidato real y actualizar desde el APK publicado sin borrar datos, valorar el bump de version.properties y las notas del tag. El flujo oficial alpha-release.yml se activa automáticamente al publicar dichos cambios en master: no hacer ese bump por adelantado. Si la protección de GitHub limita una ejecución, usar su revisión oficial; nunca deshabilitarla.
