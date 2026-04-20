# 🔄 Reinstalación Limpia con Encriptación

## Problema Identificado
El APK instalado es antiguo y no incluye el código de encriptación.

## Solución Rápida (3 pasos)

### Paso 1: Desinstalar App Antigua
En tu dispositivo Android:
- Configuración → Aplicaciones → Note Taking App → Desinstalar

O desde ADB (si está disponible):
```bash
adb uninstall com.example.notetakingapp
```

---

### Paso 2: Recompilar el Proyecto

Desde la carpeta del proyecto:

```bash
# Limpiar compilación anterior
./gradlew clean

# Compilar versión nueva
./gradlew assembleDebug
```

Esto tomará 1-3 minutos. Deberías ver:
```
BUILD SUCCESSFUL in XXs
```

---

### Paso 3: Instalar Nueva Versión

**Opción A: Desde Android Studio**
1. Build → Build Bundle(s) / APK(s) → Build APK(s)
2. Cuando termine, clic en "locate" 
3. Copiar APK al dispositivo e instalar

**Opción B: Transferir APK manualmente**
1. El APK está en: `app/build/outputs/apk/debug/app-debug.apk`
2. Transfiérelo a tu dispositivo (USB, email, cloud)
3. En el dispositivo, abre el archivo APK e instala
4. Permite "Instalar desde fuentes desconocidas" si es necesario

---

## Verificar Instalación Correcta

### Prueba #1: Diálogo de Exportación
1. Abre la app
2. Toca el menú (⋮ tres puntos arriba)
3. Selecciona "Exportar Notas"

**Debe aparecer:**
```
┌─────────────────────────────┐
│ Proteger Exportación        │
│                             │
│ ¿Desea proteger el archivo  │
│ con contraseña?             │
│                             │
│ [________________]          │
│ Contraseña (opcional)       │
│                             │
│ [Encriptado] [Sin Encriptar]│
│          [Cancelar]         │
└─────────────────────────────┘
```

**Si aparece selector de archivos directamente:**
❌ Sigues teniendo la versión antigua - repite los pasos

---

### Prueba #2: Exportar con Contraseña
1. En el diálogo, escribe una contraseña (ej: "Test123!")
2. Toca "Encriptado"
3. Selecciona ubicación para guardar
4. Debe decir: "X (Encriptado) Notas exportadas correctamente"

---

### Prueba #3: Verificar Archivo
1. Abre el archivo exportado con un editor de texto
2. **Si está encriptado:** Verás caracteres aleatorios ilegibles
3. **Si NO está encriptado:** Verás JSON legible (esto es un error)

**Ejemplo encriptado (CORRECTO):**
```
Â§Ñ!xK9#mP$vL2@nR7&jF4*hT8^wQ1@cY6%bN3+dE5...
```

**Ejemplo NO encriptado (INCORRECTO):**
```json
{
  "notes": [...],
  "categories": [...]
}
```

---

## Troubleshooting

### Problema: "No aparece el diálogo"
**Causa:** APK antiguo instalado

**Solución:**
1. Verifica fecha del APK:
   ```bash
   ls -lh app/build/outputs/apk/debug/app-debug.apk
   ```
   Debe ser de HOY (últimos minutos)

2. Si es antiguo, recompila:
   ```bash
   ./gradlew clean && ./gradlew assembleDebug --rerun-tasks
   ```

3. Desinstala completamente la app del dispositivo
4. Instala el nuevo APK

---

### Problema: "El diálogo aparece pero el archivo es JSON"
**Causa:** La contraseña no se está pasando correctamente

**Verificación:**
1. En el diálogo, asegúrate de tocar el botón **"Encriptado"** (no "Sin Encriptar")
2. Escribe una contraseña antes de tocar "Encriptado"

**Logs de verificación:**
Conecta el dispositivo y ejecuta:
```bash
adb logcat | grep MainActivity
```

Debes ver:
```
MainActivity: Starting encrypted export with password
MainActivity: === EXPORT STARTED ===
MainActivity: Password: SET
```

---

### Problema: "Error al compilar"
**Causa:** Errores de sintaxis o dependencias

**Solución:**
```bash
# Limpiar todo
./gradlew clean
rm -rf .gradle/
rm -rf build/
rm -rf app/build/

# Recompile desde cero
./gradlew assembleDebug --no-build-cache
```

Si hay errores específicos, copia el mensaje de error y búscalo en el código.

---

## Checklist Final

Antes de reportar que no funciona, verifica:

- [ ] APK compilado tiene timestamp reciente (últimos 5 minutos)
- [ ] App antigua desinstalada completamente
- [ ] Nueva app instalada desde el APK recién compilado
- [ ] Al tocar "Exportar" aparece diálogo de contraseña
- [ ] Escribiste una contraseña antes de exportar
- [ ] Tocaste el botón "Encriptado" (no "Sin Encriptar")
- [ ] Toast dice "(Encriptado)" después de exportar
- [ ] Archivo abierto en editor muestra binario ilegible

---

## Comando Mágico de Un Solo Paso

Si tienes ADB configurado, ejecuta esto desde la carpeta del proyecto:

```bash
./gradlew clean && \
./gradlew assembleDebug && \
adb uninstall com.example.notetakingapp && \
sleep 2 && \
adb install app/build/outputs/apk/debug/app-debug.apk && \
echo "✅ ¡LISTO! Abre la app y prueba exportar."
```

Esto hará todo automáticamente:
1. Limpia compilación anterior
2. Compila versión nueva
3. Desinstala app antigua
4. Instala app nueva
5. Te avisa cuando termine

---

## Contacto para Ayuda

Si después de seguir estos pasos la encriptación aún no funciona:

1. Ejecuta el diagnóstico:
   ```bash
   bash diagnose.sh
   ```

2. Captura los logs mientras exportas:
   ```bash
   adb logcat -c
   adb logcat | grep -E "MainActivity|NoteExportImport|EncryptionHelper" > logs.txt
   ```

3. Intenta exportar con contraseña

4. Detén los logs (Ctrl+C)

5. Comparte:
   - Output de `diagnose.sh`
   - Archivo `logs.txt`
   - Descripción exacta de lo que ves en pantalla

---

**Última actualización:** 2026-04-16 14:30
**Versión del código:** 2.0 con encriptación AES-256
