#!/bin/bash

echo "╔═══════════════════════════════════════════════════════════╗"
echo "║   DIAGNÓSTICO DEL SISTEMA DE ENCRIPTACIÓN                ║"
echo "╚═══════════════════════════════════════════════════════════╝"
echo ""

# Colores para output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

check_pass() {
    echo -e "${GREEN}✅ $1${NC}"
}

check_fail() {
    echo -e "${RED}❌ $1${NC}"
}

check_warn() {
    echo -e "${YELLOW}⚠️  $1${NC}"
}

echo "1. Verificando archivos de encriptación..."
if [ -f "app/src/main/java/com/example/notetakingapp/util/EncryptionHelper.kt" ]; then
    lines=$(wc -l < "app/src/main/java/com/example/notetakingapp/util/EncryptionHelper.kt")
    check_pass "EncryptionHelper.kt encontrado ($lines líneas)"
else
    check_fail "EncryptionHelper.kt NO encontrado"
fi

echo ""
echo "2. Verificando código en MainActivity..."
if grep -q "showExportPasswordDialog" app/src/main/java/com/example/notetakingapp/MainActivity.kt 2>/dev/null; then
    check_pass "Función showExportPasswordDialog encontrada"
else
    check_fail "Función showExportPasswordDialog NO encontrada"
fi

if grep -q "exportNotesEncrypted" app/src/main/java/com/example/notetakingapp/MainActivity.kt 2>/dev/null; then
    check_pass "Llamada a exportNotesEncrypted encontrada"
else
    check_fail "Llamada a exportNotesEncrypted NO encontrada"
fi

if grep -q "pendingExportPassword" app/src/main/java/com/example/notetakingapp/MainActivity.kt 2>/dev/null; then
    check_pass "Variable pendingExportPassword encontrada"
else
    check_fail "Variable pendingExportPassword NO encontrada"
fi

echo ""
echo "3. Verificando NoteExportImportHelper..."
if grep -q "fun exportNotesEncrypted" app/src/main/java/com/example/notetakingapp/util/NoteExportImportHelper.kt 2>/dev/null; then
    check_pass "Función exportNotesEncrypted encontrada"
else
    check_fail "Función exportNotesEncrypted NO encontrada"
fi

echo ""
echo "4. Verificando APK compilado..."
if [ -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    size=$(ls -lh app/build/outputs/apk/debug/app-debug.apk | awk '{print $5}')
    date=$(ls -lh app/build/outputs/apk/debug/app-debug.apk | awk '{print $6, $7, $8}')
    check_pass "APK encontrado (Tamaño: $size, Fecha: $date)"
    
    # Verificar antigüedad (más de 1 hora)
    if [ $(find app/build/outputs/apk/debug/app-debug.apk -mmin +60 2>/dev/null | wc -l) -eq 1 ]; then
        check_warn "El APK tiene más de 1 hora - deberías recompilar"
    fi
else
    check_fail "APK NO encontrado - necesitas compilar"
    echo ""
    echo "   Para compilar ejecuta:"
    echo "   ./gradlew clean && ./gradlew assembleDebug"
fi

echo ""
echo "5. Verificando app instalada en dispositivo..."
if command -v adb &> /dev/null; then
    if adb shell pm list packages 2>/dev/null | grep -q "com.example.notetakingapp"; then
        check_pass "App instalada en el dispositivo"
        
        version=$(adb shell dumpsys package com.example.notetakingapp 2>/dev/null | grep versionName | head -1)
        echo "   $version"
        
        echo ""
        echo "   ¿Deseas desinstalar la versión antigua? (s/n)"
        read -r response
        if [[ "$response" =~ ^[sSyY]$ ]]; then
            echo "   Desinstalando..."
            adb uninstall com.example.notetakingapp
            check_pass "App desinstalada"
        fi
    else
        check_warn "App NO instalada en el dispositivo"
    fi
else
    check_warn "ADB no encontrado - no se puede verificar instalación"
fi

echo ""
echo "╔═══════════════════════════════════════════════════════════╗"
echo "║   RESUMEN Y SIGUIENTES PASOS                              ║"
echo "╚═══════════════════════════════════════════════════════════╝"
echo ""

# Determinar acción recomendada
if [ ! -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    echo "📋 ACCIÓN REQUERIDA:"
    echo "   El APK no existe. Debes compilar el proyecto."
    echo ""
    echo "   Ejecuta:"
    echo "   ./gradlew clean && ./gradlew assembleDebug"
elif [ $(find app/build/outputs/apk/debug/app-debug.apk -mmin +60 2>/dev/null | wc -l) -eq 1 ]; then
    echo "📋 ACCIÓN RECOMENDADA:"
    echo "   El APK es antiguo. Recompila para incluir los cambios de encriptación."
    echo ""
    echo "   Ejecuta:"
    echo "   ./gradlew clean && ./gradlew assembleDebug"
    echo "   adb install -r app/build/outputs/apk/debug/app-debug.apk"
else
    echo "✅ TODO PARECE CORRECTO:"
    echo "   Los archivos están presentes y el APK es reciente."
    echo ""
    echo "   Si la encriptación aún no funciona:"
    echo "   1. Desinstala la app del dispositivo"
    echo "   2. Instala el APK nuevo"
    echo "   3. Prueba exportar - debe aparecer diálogo"
    echo ""
    echo "   Para ver logs en tiempo real:"
    echo "   adb logcat | grep -E 'MainActivity|NoteExportImport|EncryptionHelper'"
fi

echo ""
echo "═══════════════════════════════════════════════════════════"
