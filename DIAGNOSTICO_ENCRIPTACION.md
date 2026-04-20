# Diagnóstico de Problemas de Encriptación

## Problema Reportado
La app compilada no muestra el diálogo de contraseña y exporta archivos sin encriptar.

## Posibles Causas y Soluciones

### 1. APK Antiguo Instalado
**Síntoma:** La app no muestra diálogo de contraseña al exportar

**Causa más común:** El APK instalado es una versión anterior sin los cambios de encriptación

**Solución:**
```bash
# Desinstalar completamente la app antigua
adb uninstall com.example.notetakingapp

# Limpiar build anterior
./gradlew clean

# Compilar nueva versión
./gradlew assembleDebug

# Instalar nueva versión
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

### 2. Verificar Logs de la App

Conecta tu dispositivo y ejecuta:

```bash
# Monitorear logs en tiempo real
adb logcat | grep -E "MainActivity|NoteExportImport|EncryptionHelper"

# Luego intenta exportar con contraseña
```

**Deberías ver:**
```
MainActivity: === EXPORT STARTED ===
MainActivity: Data: X notes, Y categories, Z tags
MainActivity: Password: SET (o NULL)
MainActivity: Calling exportNotesEncrypted...
NoteExportImport: Starting export: X notes, Y categories, Z tags
NoteExportImport: Export will be encrypted with password protection
NoteExportImport: JSON generated, size: XXXX bytes
EncryptionHelper: Starting encryption of XXXX bytes
EncryptionHelper: Encryption successful: YYYY bytes
NoteExportImport: Encrypted data size: YYYY bytes
NoteExportImport: Successfully wrote YYYY bytes to file
MainActivity: Export result: SUCCESS
MainActivity: Toast shown: X (Encriptado) Notas exportadas correctamente
MainActivity: === EXPORT COMPLETED ===
```

**Si NO ves estos logs:**
- El código nuevo no se compiló
- Estás usando un APK antiguo

---

### 3. Verificar Código Compilado

#### Paso 1: Verificar que EncryptionHelper existe
```bash
ls -la app/src/main/java/com/example/notetakingapp/util/EncryptionHelper.kt
```

Debe existir y tener ~180 líneas

#### Paso 2: Verificar imports en MainActivity
```bash
grep -n "import android.widget.EditText" app/src/main/java/com/example/notetakingapp/MainActivity.kt
```

Debe aparecer la línea del import

#### Paso 3: Verificar función showExportPasswordDialog
```bash
grep -n "showExportPasswordDialog" app/src/main/java/com/example/notetakingapp/MainActivity.kt
```

Debe aparecer en múltiples líneas

---

### 4. Probar Manualmente el Flujo

#### Prueba A: Menú Exportar
1. Abre la app
2. Toca el menú (tres puntos arriba a la derecha)
3. Selecciona "Exportar Notas"

**Resultado esperado:** Aparece diálogo con título "Proteger Exportación"

**Si aparece selector de archivos directamente:** 
- ❌ El código nuevo NO está instalado
- Necesitas recompilar y reinstalar

#### Prueba B: Después de Compilar
```bash
# Forzar recompilación completa
./gradlew clean
./gradlew assembleDebug --rerun-tasks

# Verificar timestamp del APK
ls -lh app/build/outputs/apk/debug/app-debug.apk

# Debe ser de AHORA (últimos minutos)
```

---

### 5. Errores Comunes de Compilación

#### Error: "Unresolved reference: EditText"
**Solución:** Agregar import faltante
```kotlin
import android.widget.EditText
```

#### Error: "Unresolved reference: EncryptionHelper"
**Causa:** El archivo EncryptionHelper.kt no está en la ubicación correcta

**Verificar:**
```bash
find . -name "EncryptionHelper.kt"
```

Debe estar en: `app/src/main/java/com/example/notetakingapp/util/EncryptionHelper.kt`

#### Error de compilación genérico
**Solución:**
```bash
# Limpiar todo
./gradlew clean

# Eliminar caché
rm -rf .gradle/
rm -rf build/
rm -rf app/build/

# Recompilar desde cero
./gradlew assembleDebug
```

---

### 6. Verificar Versión Instalada

#### Método 1: Desde ADB
```bash
# Obtener información de la app instalada
adb shell dumpsys package com.example.notetakingapp | grep versionName
```

#### Método 2: Desde el Dispositivo
1. Configuración → Aplicaciones → Note Taking App
2. Verificar fecha de instalación
3. Si es antigua, desinstalar y reinstalar

---

### 7. Debugging Paso a Paso

#### Paso 1: Verificar que el menú llama al método correcto

Agregar log temporal en `onOptionsItemSelected`:

```kotlin
R.id.action_export -> {
    android.util.Log.d("DEBUG", "EXPORT MENU CLICKED!")
    showExportPasswordDialog()
    true
}
```

Recompilar y verificar log al tocar "Exportar Notas"

#### Paso 2: Verificar que el diálogo se crea

Agregar log en `showExportPasswordDialog`:

```kotlin
private fun showExportPasswordDialog() {
    android.util.Log.d("DEBUG", "Creating password dialog")
    // ... resto del código
}
```

#### Paso 3: Verificar que la contraseña se guarda

Agregar log en `startEncryptedExport`:

```kotlin
private fun startEncryptedExport(password: String) {
    android.util.Log.d("DEBUG", "Password received: ${password.length} chars")
    pendingExportPassword = password
    android.util.Log.d("DEBUG", "pendingExportPassword set: ${pendingExportPassword != null}")
    // ... resto del código
}
```

---

### 8. Solución Nuclear (Último Recurso)

Si nada funciona, reconstrucción completa:

```bash
# 1. Desinstalar app
adb uninstall com.example.notetakingapp

# 2. Limpiar proyecto completamente
./gradlew clean
rm -rf .gradle/
rm -rf .idea/
rm -rf build/
rm -rf app/build/
rm -rf app/.kotlin/

# 3. Invalidar caché de Android Studio
# Android Studio → File → Invalidate Caches / Restart

# 4. Recompile from scratch
./gradlew assembleDebug --no-build-cache --rerun-tasks

# 5. Instalar
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 6. Verificar logs
adb logcat -c  # Limpiar logs
adb logcat | grep -E "MainActivity|NoteExportImport|EncryptionHelper"
```

---

### 9. Verificación Rápida del APK

Para verificar si el APK contiene el código nuevo:

```bash
# Descompilar APK (requiere apktool)
apktool d app-debug.apk -o output_folder

# Buscar clases de encriptación
grep -r "EncryptionHelper" output_folder/

# O buscar strings del diálogo
grep -r "Proteger Exportación" output_folder/
```

---

### 10. Checklist de Verificación

- [ ] EncryptionHelper.kt existe en util/
- [ ] MainActivity.kt tiene función showExportPasswordDialog()
- [ ] Proyecto compila sin errores
- [ ] APK generado tiene timestamp reciente
- [ ] App antigua desinstalada
- [ ] Nueva app instalada correctamente
- [ ] Al tocar "Exportar" aparece diálogo
- [ ] Logs muestran "=== EXPORT STARTED ==="
- [ ] Archivo exportado con contraseña es binario (no legible)
- [ ] Archivo exportado sin contraseña es JSON (legible)

---

## Comando de Verificación Rápida

Ejecuta esto para verificar el estado actual:

```bash
#!/bin/bash
echo "=== DIAGNÓSTICO DE ENCRIPTACIÓN ==="
echo ""
echo "1. Verificando EncryptionHelper.kt..."
if [ -f "app/src/main/java/com/example/notetakingapp/util/EncryptionHelper.kt" ]; then
    echo "   ✅ EncryptionHelper.kt encontrado"
    lines=$(wc -l < "app/src/main/java/com/example/notetakingapp/util/EncryptionHelper.kt")
    echo "   Tamaño: $lines líneas"
else
    echo "   ❌ EncryptionHelper.kt NO encontrado"
fi

echo ""
echo "2. Verificando función en MainActivity..."
if grep -q "showExportPasswordDialog" app/src/main/java/com/example/notetakingapp/MainActivity.kt; then
    echo "   ✅ Función showExportPasswordDialog encontrada"
else
    echo "   ❌ Función showExportPasswordDialog NO encontrada"
fi

echo ""
echo "3. Verificando llamada a exportNotesEncrypted..."
if grep -q "exportNotesEncrypted" app/src/main/java/com/example/notetakingapp/MainActivity.kt; then
    echo "   ✅ Llamada a exportNotesEncrypted encontrada"
else
    echo "   ❌ Llamada a exportNotesEncrypted NO encontrada"
fi

echo ""
echo "4. Verificando APK..."
if [ -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    echo "   ✅ APK encontrado"
    ls -lh app/build/outputs/apk/debug/app-debug.apk
else
    echo "   ❌ APK NO encontrado - necesitas compilar"
fi

echo ""
echo "5. Verificando app instalada..."
if adb shell pm list packages | grep -q "com.example.notetakingapp"; then
    echo "   ✅ App instalada"
    adb shell dumpsys package com.example.notetakingapp | grep versionName
else
    echo "   ⚠️  App NO instalada"
fi

echo ""
echo "=== FIN DEL DIAGNÓSTICO ==="
```

---

## Solución Más Probable

**90% de probabilidad:** Tienes un APK antiguo instalado

**Pasos para solucionar:**
1. Desinstala la app actual: `adb uninstall com.example.notetakingapp`
2. Limpia el proyecto: `./gradlew clean`
3. Compila de nuevo: `./gradlew assembleDebug`
4. Instala: `adb install app/build/outputs/apk/debug/app-debug.apk`
5. Prueba exportar - debería aparecer el diálogo

**Si el diálogo aparece pero el archivo sigue siendo JSON:**
- El problema está en NoteExportImportHelper
- Revisa que `exportNotesEncrypted` esté siendo llamado
- Verifica logs de EncryptionHelper
