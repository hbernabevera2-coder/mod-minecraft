# Subir SlayFrame a GitHub

El proyecto ya tiene **git inicializado** y el primer commit hecho.

## Opción A — Automático (recomendado)

1. Abre **PowerShell** en esta carpeta:
   ```
   C:\Users\berna\Downloads\berna-mogged-mod
   ```

2. Inicia sesión en GitHub (solo la primera vez):
   ```
   gh auth login
   ```
   - Elige **GitHub.com**
   - **HTTPS**
   - **Login with a web browser** y pega el código

3. Sube el repo:
   ```
   .\scripts\publish-github.ps1
   ```

Tu repo quedará en: `https://github.com/TU_USUARIO/slayframe`

---

## Opción B — Manual en la web

1. Entra en https://github.com/new
2. Nombre del repo: **slayframe**
3. Público → **Create repository**
4. En PowerShell:

```powershell
cd C:\Users\berna\Downloads\berna-mogged-mod
git remote add origin https://github.com/TU_USUARIO/slayframe.git
git push -u origin main
```

(Sustituye `TU_USUARIO` por tu usuario de GitHub.)

---

## Release (JAR para descargar)

En GitHub: **Releases** → **Create a new release** → sube:
`release\slayframe-1.3.0.jar` (compílalo antes con `.\gradlew.bat build` si no existe).
