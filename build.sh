#!/bin/sh
# Compila e testa o app dentro do Docker. O APK sai em app/build/outputs/apk/debug/.
set -e
cd "$(dirname "$0")"
docker build --platform linux/amd64 -t genesisbjj-android .
# O volume guarda o cache e a chave de assinatura de debug entre compilacoes.
docker run --rm --platform linux/amd64 \
    -v "$PWD":/project \
    -v genesisbjj-gradle:/root/.gradle \
    -v genesisbjj-android-home:/root/.android \
    genesisbjj-android gradle --no-daemon testDebugUnitTest assembleDebug
