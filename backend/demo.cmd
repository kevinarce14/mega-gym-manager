@echo off
rem Inicia el backend con datos de demostracion, en una base aparte (megagym_demo).
rem   demo.cmd         inicia la demo y conserva los cambios que hayas hecho
rem   demo.cmd reset   borra la demo y la vuelve a cargar, con las fechas al dia
setlocal
cd /d "%~dp0"

set DEMO_RESET=false
if /i "%~1"=="reset" set DEMO_RESET=true

docker compose -f ..\docker-compose.yml up -d --wait
if errorlevel 1 (
  echo No se pudo iniciar PostgreSQL. Fijate que Docker Desktop este abierto.
  exit /b 1
)

rem Crea la base la primera vez. Usa las variables que ya tiene el contenedor.
docker exec megagym-postgres sh -c "psql -U $POSTGRES_USER -d $POSTGRES_DB -tAc \"SELECT 1 FROM pg_database WHERE datname = 'megagym_demo'\" | grep -q 1 || createdb -U $POSTGRES_USER megagym_demo"
if errorlevel 1 (
  echo No se pudo crear la base megagym_demo.
  exit /b 1
)

call "%~dp0mvnw.cmd" spring-boot:run "-Dspring-boot.run.profiles=demo"
