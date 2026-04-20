# Corrección de Dependencias Duplicadas - commonmark

## Problema Identificado

La compilación fallaba con el error:
```
Duplicate class org.commonmark.Extension found in modules 
commonmark-0.13.0.jar (com.atlassian.commonmark:commonmark:0.13.0) and 
commonmark-0.24.0.jar (org.commonmark:commonmark:0.24.0)
```

### Causa
Las dependencias de Markwon (`io.noties.markwon:*`) estaban trayendo transitivamente una versión antigua de `commonmark` (0.13.0 del grupo `com.atlassian.commonmark`), que entraba en conflicto con la versión explícitamente declarada `org.commonmark:commonmark:0.24.0`.

## Solución Aplicada

Se modificó el archivo `app/build.gradle.kts` para excluir la dependencia conflictiva de todas las bibliotecas Markwon:

### Cambios Realizados

```kotlin
// Antes:
implementation("io.noties.markwon:core:4.6.2")
implementation("io.noties.markwon:ext-tables:4.6.2")
implementation("io.noties.markwon:ext-strikethrough:4.6.2")
implementation("io.noties.markwon:ext-tasklist:4.6.2")
implementation("io.noties.markwon:syntax-highlight:4.6.2")
implementation("com.itextpdf:itext7-core:7.2.5")

// Después:
implementation("io.noties.markwon:core:4.6.2") {
    exclude(group = "com.atlassian.commonmark", module = "commonmark")
}
implementation("io.noties.markwon:ext-tables:4.6.2") {
    exclude(group = "com.atlassian.commonmark", module = "commonmark")
}
implementation("io.noties.markwon:ext-strikethrough:4.6.2") {
    exclude(group = "com.atlassian.commonmark", module = "commonmark")
}
implementation("io.noties.markwon:ext-tasklist:4.6.2") {
    exclude(group = "com.atlassian.commonmark", module = "commonmark")
}
implementation("io.noties.markwon:syntax-highlight:4.6.2") {
    exclude(group = "com.atlassian.commonmark", module = "commonmark")
}
implementation("com.itextpdf:itext7-core:7.2.5") {
    exclude(group = "com.atlassian.commonmark", module = "commonmark")
}
```

## Pasos Siguientes

1. **En Android Studio:**
   - Haz clic en **"Sync Project with Gradle Files"** (icono de elefante con flecha azul)
   - Espera a que termine la sincronización
   - Ejecuta **Build > Rebuild Project**

2. **O desde la terminal:**
   ```bash
   ./gradlew clean
   ./gradlew build
   ```

## Verificación

Después de aplicar estos cambios, la compilación debería completarse exitosamente sin errores de clases duplicadas.

Si aparecen otros errores de compilación, por favor comparte el mensaje de error completo para continuar con la solución.

---

## Actualización 2026-04-17: Corrección de annotations-java5

### Problema Adicional Identificado:
```
Duplicate class org.jetbrains.annotations.NotNull found in modules 
annotations-23.0.0.jar (org.jetbrains:annotations:23.0.0) and 
annotations-java5-17.0.0.jar (org.jetbrains:annotations-java5:17.0.0)
```

### Solución Aplicada:
Se agregó una estrategia de resolución global en `app/build.gradle.kts`:

```kotlin
// Resolve dependency conflicts
configurations.all {
    resolutionStrategy {
        // Force consistent annotation versions
        force("org.jetbrains:annotations:23.0.0")
        // Exclude old annotations-java5 in favor of newer annotations
        exclude(group = "org.jetbrains", module = "annotations-java5")
    }
}
```

Esto fuerza el uso de la versión más reciente de las anotaciones de JetBrains y excluye la versión antigua `annotations-java5`.

---
*Fecha de corrección: 2026-04-17*
*Última actualización: 2026-04-17 14:30*
