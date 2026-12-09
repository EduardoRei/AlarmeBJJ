# Genesis BJJ Timer

Timer de rounds para a equipe Genesis BJJ (Android 7.0 ou superior, sem login).

![Tela inicial do Genesis BJJ Timer](docs/tela-inicial.png)

## Recursos
- Tempo de round e descanso em minutos e segundos; de 1 a 100 rounds.
- Até 10 treinos personalizados salvos com nome.
- PARAR / CONTINUAR, REINICIAR (volta o período atual, mantendo o round), PULAR e ENCERRAR.
- Funciona em retrato e paisagem; a tela fica ligada durante o treino.
- Contagem 3, 2, 1 e gongo no início; gongo no fim do round e do treino (volume de mídia).
- Aviso de tempo final opcional, com a quantidade de segundos configurável.

## Instalar no tablet ou celular
1. Abra a [última versão](https://github.com/EduardoRei/AlarmeBJJ/releases/latest) no navegador do aparelho.
2. Baixe `GenesisBJJTimer.apk`.
3. Abra o arquivo, permita "instalar apps desconhecidos" e toque em **Instalar**.

O "Download ZIP" do GitHub contém só o código-fonte e não instala o app.

## Compilar
Abra a pasta no Android Studio, ou rode:

    ./gradlew testDebugUnitTest assembleDebug

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`.
