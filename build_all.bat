@echo off
setlocal enabledelayedexpansion
echo ==========================================
echo Building Laychen's Lie for All Targets
echo ==========================================

echo [1/10] Building Forge 1.20.1...
pushd forge-1.20.1
call gradlew.bat jar
popd
if errorlevel 1 goto error

echo [2/10] Building Fabric 1.20.1...
pushd fabric-1.20.1
call gradlew.bat build
popd
if errorlevel 1 goto error

echo [3/10] Building Fabric 1.21.1...
pushd fabric-1.21.1
call gradlew.bat build
popd
if errorlevel 1 goto error

echo [4/10] Building NeoForge 1.21.1...
pushd neoforge-1.21.1
call gradlew.bat build
popd
if errorlevel 1 goto error

echo [5/10] Building Fabric 1.21.7...
pushd fabric-1.21.7
call gradlew.bat build
popd
if errorlevel 1 goto error

echo [6/10] Building Fabric 1.21.8...
pushd fabric-1.21.8
call gradlew.bat build
popd
if errorlevel 1 goto error

echo [7/10] Building Fabric 1.21.11...
pushd fabric-1.21.11
call gradlew.bat build
popd
if errorlevel 1 goto error

echo [8/10] Building Fabric 26.1...
pushd fabric-26.1
call gradlew.bat build
popd
if errorlevel 1 goto error

echo [9/10] Building Fabric 26.2...
pushd fabric-26.2
call gradlew.bat build
popd
if errorlevel 1 goto error

echo [10/10] Building Fabric 26.3...
pushd fabric-26.3
call gradlew.bat build
popd
if errorlevel 1 goto error

echo ==========================================
echo All modules built successfully!
echo Copying jars to jars\ ...
if not exist jars mkdir jars
copy /y forge-1.20.1\build\libs\laychenslie-forge-1.20.1-2.0.0.jar jars\
copy /y fabric-1.20.1\build\libs\laychenslie-fabric-1.20.1-2.0.0.jar jars\
copy /y fabric-1.21.1\build\libs\laychenslie-fabric-1.21.1-2.0.0.jar jars\
copy /y neoforge-1.21.1\build\libs\laychenslie-neoforge-1.21.1-2.0.0.jar jars\
copy /y fabric-1.21.7\build\libs\laychenslie-fabric-1.21.7-2.0.0.jar jars\
copy /y fabric-1.21.8\build\libs\laychenslie-fabric-1.21.8-2.0.0.jar jars\
copy /y fabric-1.21.11\build\libs\laychenslie-fabric-1.21.11-2.0.0.jar jars\
copy /y fabric-26.1\build\libs\laychenslie-fabric-26.1-2.0.0.jar jars\
copy /y fabric-26.2\build\libs\laychenslie-fabric-26.2-2.0.0.jar jars\
copy /y fabric-26.3\build\libs\laychenslie-fabric-26.3-2.0.0.jar jars\
echo ==========================================
echo All 10 jars are in D:\spawner\jars\
echo ==========================================
goto end

:error
echo Build failed!
exit /b 1

:end
