@echo off

rem  MPAZ PRO 2.0 - Compila los 6 servicios y levanta Docker
rem  Uso: doble clic, o desde la carpeta backend: build-all.bat
rem  No borra contenedores, imagenes ni datos de otros proyectos.

for %%S in (api-gateway auth-service contenidos-service actividades-service progreso-service admin-service) do (
    echo.
    echo ===== Compilando %%S =====
    pushd %%S
    call .\mvnw clean package -DskipTests -s ..\configuracion-maven\settings.xml
    if errorlevel 1 (
        echo.
        echo ERROR: %%S no compilo. Revisa el mensaje de arriba.
        popd
        exit /b 1
    )
    popd
)

echo.
echo ===== Levantando los contenedores =====
docker compose up -d --build

echo.
echo Listo. La API queda en http://localhost:9090