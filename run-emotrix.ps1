# EMOTRIX Studio One-Click Launcher (Windows 11)
$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
$env:Path = "$env:JAVA_HOME\bin;C:\tools\apache-maven-3.9.6\bin;$env:Path"
$env:EMOTRIX_CASCADE_PATH = "C:\models\haarcascade_frontalface_default.xml"
$env:EMOTRIX_FER_MODEL_PATH = "C:\models\emotion-ferplus-8.onnx"

Set-Location $PSScriptRoot
Write-Host "Starting EMOTRIX Studio (Obsidian & Crimson Edition)..." -ForegroundColor Cyan
mvn -q compile exec:java
