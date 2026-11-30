@echo off
title CampusCarry Backend (Spring Boot)
echo Starting CampusCarry Backend...
cd /d "%~dp0backend"
call mvnw.cmd spring-boot:run
pause
