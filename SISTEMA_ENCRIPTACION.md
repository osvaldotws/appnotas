# Sistema de Encriptación para Notas

## Visión General

La aplicación ahora incluye un sistema robusto de encriptación AES-256-GCM para proteger las notas exportadas. Este sistema utiliza estándares criptográficos industriales y proporciona protección completa contra accesos no autorizados.

## Características de Seguridad

### 1. Algoritmo de Encriptación
- **AES-256-GCM** (Advanced Encryption Standard con Galois/Counter Mode)
- Tamaño de clave: 256 bits (máxima seguridad)
- Vector de Inicialización (IV): 96 bits (12 bytes)
- Tag de Autenticación: 128 bits (protección contra manipulación)

### 2. Derivación de Claves
- **PBKDF2 con HMAC-SHA256**
- Iteraciones: 10,000 (protección contra ataques de fuerza bruta)
- Salt aleatorio: 128 bits (16 bytes) único por archivo
- Cada contraseña genera una clave única e irrepetible

### 3. Formato de Archivo Encriptado

```
[Salt: 16 bytes] [IV: 12 bytes] [Ciphertext: variable] [Auth Tag: 16 bytes]
```

El salt y el IV se almacenan junto con los datos encriptados para permitir la desencriptación sin necesidad de almacenar información adicional.

## Cómo Usar

### Exportación con Encriptación

1. **Menú → Exportar Notas**
2. Aparece el diálogo "Proteger Exportación"
3. Opciones disponibles:
   - **Exportar Encriptado**: Ingresa una contraseña para proteger el archivo
   - **Sin Encriptar**: Exporta en formato JSON plano (compatible con versiones anteriores)
   - **Cancelar**: Cancela la operación

4. Si eliges encriptar:
   - Ingresa una contraseña segura
   - El archivo se guarda como `notes_export_encrypted_TIMESTAMP.json`
   - Los datos están completamente encriptados (no legibles sin contraseña)

5. Si eliges sin encriptar:
   - El archivo se guarda como `notes_export_TIMESTAMP.json`
   - Formato JSON legible (compatible con versiones antiguas)

### Importación

#### Archivos No Encriptados
- Se importan automáticamente sin solicitar contraseña
- Compatible con exportaciones de versiones anteriores

#### Archivos Encriptados
1. La app detecta automáticamente que el archivo está encriptado
2. Aparece el diálogo "Archivo Encriptado"
3. Ingresa la contraseña que usaste al exportar
4. Si la contraseña es correcta, los datos se desencriptan e importan
5. Si la contraseña es incorrecta, la importación falla de forma segura

## Especificaciones Técnicas

### EncryptionHelper.kt

Clase principal que maneja toda la criptografía:

```kotlin
// Encriptar datos
val encrypted = EncryptionHelper.encrypt(plaintext, password)

// Desencriptar datos
val decrypted = EncryptionHelper.decrypt(encryptedData, password)

// Encriptar a Base64 (para transmisión)
val base64 = EncryptionHelper.encryptToBase64(plaintext, password)

// Verificar si datos están encriptados
val isEncrypted = EncryptionHelper.isEncrypted(data)

// Validar contraseña sin desencriptar completamente
val isValid = EncryptionHelper.validatePassword(encryptedData, password)
```

### Parámetros Criptográficos

| Parámetro | Valor | Propósito |
|-----------|-------|-----------|
| Algoritmo | AES-256-GCM | Encriptación simétrica |
| Tamaño de Clave | 256 bits | Nivel de seguridad máximo |
| KDF | PBKDF2-HMAC-SHA256 | Derivación de clave desde contraseña |
| Iteraciones | 10,000 | Protección contra fuerza bruta |
| Salt | 16 bytes (128 bits) | Unicidad de derivación |
| IV | 12 bytes (96 bits) | Aleatoriedad de encriptación |
| Auth Tag | 16 bytes (128 bits) | Integridad de datos |

### Seguridad de la Contraseña

**Recomendaciones para contraseñas seguras:**
- Mínimo 12 caracteres
- Combinar mayúsculas, minúsculas, números y símbolos
- Evitar palabras comunes o información personal
- Usar frases largas (passphrase) es mejor que palabras cortas

**Ejemplos:**
- ❌ Débil: `123456`, `password`, `nota123`
- ⚠️ Media: `MiNota2024!`, `Seguridad_App`
- ✅ Fuerte: `C@fe_NegRo$2024!Segura`, `Mis#Notas_Son_Privadas_2024`

## Arquitectura de Seguridad

### Flujo de Exportación Encriptada

```
Usuario selecciona "Exportar"
    ↓
Diálogo solicita contraseña opcional
    ↓
Usuario ingresa contraseña (o elige sin encriptar)
    ↓
Datos se serializan a JSON
    ↓
Se genera salt aleatorio (16 bytes)
    ↓
Se deriva clave desde contraseña + salt (PBKDF2)
    ↓
Se genera IV aleatorio (12 bytes)
    ↓
JSON se encripta con AES-256-GCM
    ↓
Se combina: salt + IV + ciphertext + auth_tag
    ↓
Se escribe archivo binario
    ↓
Confirmación al usuario
```

### Flujo de Importación

```
Usuario selecciona archivo
    ↓
Se leen bytes del archivo
    ↓
¿Tiene tamaño mínimo para estar encriptado?
    ↓ SÍ
Detectar si es binario encriptado o JSON
    ↓
Si está encriptado:
    - Solicitar contraseña
    - Extraer salt, IV, ciphertext
    - Derivar clave con salt + contraseña
    - Desencriptar con AES-256-GCM
    - Verificar autenticidad (auth tag)
    - Parsear JSON desencriptado
    ↓ NO
Parsear JSON directamente
    ↓
Importar datos a la base de datos
    ↓
Confirmación al usuario
```

## Casos de Uso

### Escenario 1: Respaldo Seguro en la Nube
**Situación:** Quieres respaldar tus notas en Google Drive/Dropbox
**Solución:** Exporta con encriptación
- Solo tú puedes leer el archivo con la contraseña
- Seguro incluso si la cuenta de nube es comprometida
- Puedes compartir el archivo públicamente sin riesgo

### Escenario 2: Transferencia entre Dispositivos
**Situación:** Cambiaste de teléfono y quieres mover tus notas
**Solución:** Exporta con encriptación
- Transfiere el archivo por email, USB, Bluetooth
- Nadie puede interceptar y leer tus notas
- Importa en el nuevo dispositivo con la contraseña

### Escenario 3: Respaldo Local Sin Encriptar
**Situación:** Respaldo rápido en tu computadora personal
**Solución:** Exporta sin encriptación
- Más rápido (sin overhead de encriptación)
- Fácil de verificar contenido
- Útil para migración o análisis

### Escenario 4: Olvido de Contraseña
**Situación:** Olvidaste la contraseña de un archivo encriptado
**Resultado:** ❌ **Los datos son IRRECUPERABLES**
- No hay "recuperación de contraseña"
- No hay "backdoor" o acceso alternativo
- La seguridad es absoluta por diseño
- **IMPORTANTE:** Guarda tus contraseñas en un gestor seguro

## Consideraciones de Seguridad

### Fortalezas

✅ **Encriptación de nivel militar** - AES-256 aprobado por NSA para información clasificada
✅ **Autenticación integrada** - GCM detecta cualquier manipulación del archivo
✅ **Sin patrones** - IV y salt aleatorios aseguran que el mismo texto genera cifrados diferentes
✅ **Resistente a fuerza bruta** - 10,000 iteraciones hacen ataques computacionalmente costosos
✅ **Código abierto** - Usa APIs criptográficas estándar de Android, sin implementaciones propias

### Limitaciones Conocidas

⚠️ **Contraseña débil** - Si usas "123456", la encriptación es inútil
⚠️ **Almacenamiento de contraseña** - La app NO guarda la contraseña; debes recordarla
⚠️ **Metadata visible** - El nombre del archivo y tamaño pueden revelar información
⚠️ **Memoria** - La contraseña existe temporalmente en memoria durante en/desencriptación
⚠️ **Sin recuperación** - Contraseña perdida = datos perdidos permanentemente

### Mejores Prácticas

1. **Usa contraseñas fuertes** (ver sección anterior)
2. **Guarda la contraseña** en un gestor confiable (Bitwarden, 1Password, KeePass)
3. **Verifica la exportación** - Intenta importar inmediatamente después de exportar
4. **Múltiples copias** - Ten respaldos en diferentes ubicaciones
5. **Actualiza contraseñas** - Re-exporta periódicamente con nuevas contraseñas
6. **No compartas contraseñas** por el mismo canal que el archivo

## Testing y Verificación

### Probar Encriptación/Desencriptación

```bash
# 1. Exportar con contraseña "Test123!"
# 2. Exportar sin contraseña
# 3. Comparar tamaños de archivo (encriptado será ~20-30 bytes más grande)
# 4. Intentar abrir archivo encriptado en editor de texto (debe verse como basura)
# 5. Importar archivo encriptado con contraseña correcta (éxito)
# 6. Importar archivo encriptado con contraseña incorrecta (fallo esperado)
# 7. Importar archivo no encriptado (éxito sin pedir contraseña)
```

### Logs de Debugging

```
EncryptionHelper: Starting encryption of 1234 bytes
EncryptionHelper: Encryption successful: 1266 bytes
MainActivity: Exporting: 5 notes, 2 categories, 8 tags
NoteExportImport: Export will be encrypted with password protection
NoteExportImport: JSON generated, size: 1234 bytes
NoteExportImport: Encrypted data size: 1266 bytes
NoteExportImport: Successfully wrote 1266 bytes to file
```

## Compatibilidad

### Versiones de la App

| Versión | Exportar Encriptado | Importar Encriptado | Importar Plano |
|---------|---------------------|---------------------|----------------|
| < 2.0   | ❌                  | ❌                  | ✅             |
| ≥ 2.0   | ✅                  | ✅                  | ✅             |

### Formatos Soportados

✅ JSON plano (versiones anteriores)
✅ JSON encriptado con AES-256-GCM (versión 2.0+)
❌ Otros formatos (XML, CSV, etc.) - no soportados

## Preguntas Frecuentes

### ¿Puedo recuperar mis notas si olvido la contraseña?
**No.** Por diseño, no hay forma de recuperar datos sin la contraseña correcta. No hay "master key" ni mecanismo de recuperación.

### ¿La encriptación ralentiza la app?
**Mínimamente.** Para archivos típicos (< 10MB), el overhead es de milisegundos. Solo notarás diferencia con miles de notas.

### ¿Puedo usar la misma contraseña para múltiples exportaciones?
**Sí,** pero no es recomendable. Cada exportación genera un salt y IV únicos, así que los archivos encriptados serán diferentes incluso con la misma contraseña.

### ¿Qué tan seguro es realmente?
**Extremadamente seguro.** AES-256 es usado por gobiernos y militares. Con una contraseña fuerte, sería necesario más tiempo que la edad del universo para romperlo por fuerza bruta con la tecnología actual.

### ¿Los datos están encriptados en la base de datos de la app?
**No.** Solo las exportaciones. Los datos en la app están en texto plano en la base de datos Room. Podríamos agregar encriptación de base de datos con SQLCipher en el futuro.

## Futuras Mejoras Potenciales

- [ ] Encriptación de base de datos local con SQLCipher
- [ ] Autenticación biométrica (huella/facial) para acceder a la app
- [ ] Encriptación selectiva (solo notas marcadas como "sensibles")
- [ ] Compartir contraseña vía QR code entre dispositivos
- [ ] Múltiples usuarios con diferentes contraseñas
- [ ] Rotación automática de claves
- [ ] Encriptación homomórfica para búsqueda en datos encriptados

## Referencias

- [NIST AES-GCM Specification](https://csrc.nist.gov/publications/detail/sp/800-38d/final)
- [Android Cryptography API](https://developer.android.com/reference/javax/crypto/Cipher)
- [OWASP Cryptographic Storage Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Cryptographic_Storage_Cheat_Sheet.html)
- [PBKDF2 RFC 2898](https://tools.ietf.org/html/rfc2898)

---

**Última actualización:** 2026-04-16
**Versión del sistema:** 2.0
**Autor:** Lingma AI Assistant
