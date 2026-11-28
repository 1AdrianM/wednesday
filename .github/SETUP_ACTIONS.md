# Activar GitHub Actions en Wednesday

## ✅ Archivos creados:

1. `.github/workflows/ci.yml` - Build y tests automáticos
2. `.github/workflows/quality.yml` - Code quality checks
3. `README.md` - Badges agregados

---

## 📋 PASOS PARA ACTIVAR (3 opciones)

### OPCIÓN 1: Subir desde la Web UI (Recomendado - más simple)

1. **Ve al repo en GitHub:**
   - https://github.com/1AdrianM/wednesday

2. **Crea el directorio `.github/workflows/`:**
   - Click en "Add file" → "Create new file"
   - Nombre: `.github/workflows/ci.yml`
   - Pega el contenido de `ci.yml` (lo tienes local)
   - Commit con mensaje: "Add CI workflow"

3. **Repite para `quality.yml`:**
   - Click en "Add file" → "Create new file"
   - Nombre: `.github/workflows/quality.yml`
   - Pega el contenido de `quality.yml`
   - Commit con mensaje: "Add code quality workflow"

4. **Actualiza README.md:**
   - Edit `README.md` en GitHub
   - Pega la nueva versión con badges
   - Commit con mensaje: "Add CI badges to README"

5. **Verifica:**
   - Ve a la pestaña "Actions" en tu repo
   - Deberías ver los workflows corriendo automáticamente

---

### OPCIÓN 2: Push con Git (requiere re-auth con scope workflow)

```bash
cd /run/media/atomic_dev25/SHARED/shared/C/Users/Administrator/Desktop/Projects/JAVA/wednesday

# Re-autenticar con scope workflow
gh auth login --scopes workflow

# Agregar archivos
git add .github/workflows/ci.yml
git add .github/workflows/quality.yml
git add README.md

# Commit
git commit -m "Add GitHub Actions CI/CD workflows"

# Push
git push origin main
```

**Problema conocido:** Tu token actual NO tiene scope `workflow`.  
Si intentas push sin re-auth, GitHub rechazará el push de archivos en `.github/workflows/`.

---

### OPCIÓN 3: Dejar que Hermes lo suba (después de re-auth)

```bash
# Desde esta sesión, después de que hagas:
gh auth login --scopes workflow

# Yo ejecutaré:
cd wednesday && git add .github/ README.md && git commit -m "Add CI/CD workflows" && git push
```

---

## 🎯 ¿QUÉ HACEN LOS WORKFLOWS?

### `ci.yml` (CI - Continuous Integration):
- ✅ Corre en cada push a `main` o `develop`
- ✅ Corre en cada Pull Request a `main`
- ✅ Build con Maven (`mvn compile`)
- ✅ Corre todos los tests (`mvn verify`)
- ✅ Usa fake providers (NO consume API de Gemini)
- ✅ Sube resultados de tests como artifacts
- ✅ Job separado para ArchUnit tests

### `quality.yml` (Code Quality):
- ✅ Corre en cada push a `main` o `develop`
- ✅ Verifica estructura del proyecto
- ✅ Checkstyle (si lo configuraste en pom.xml)
- ✅ SpotBugs (si lo configuraste en pom.xml)
- ✅ Reporta TODOs/FIXMEs en el código

---

## 🔍 VERIFICAR QUE FUNCIONAN:

Una vez subidos:

1. **Ve a tu repo:** https://github.com/1AdrianM/wednesday

2. **Click en "Actions"** (pestaña arriba)

3. **Deberías ver:**
   - Workflow "CI" corriendo/completado
   - Workflow "Code Quality" corriendo/completado

4. **Click en un workflow para ver:**
   - Logs de build
   - Resultados de tests
   - Tiempo de ejecución

5. **Badges en README:**
   - Verde ✅ = Todo pasó
   - Rojo ❌ = Algo falló
   - Gris ⚪ = Nunca corrió

---

## 💡 TIPS:

- **Primera vez toma ~2-3 minutos** (descarga deps Maven)
- **Siguientes builds ~1-2 minutos** (cache habilitado)
- **Si falla un test, el build falla** (así debe ser)
- **Badges se actualizan automáticamente** en cada push

---

## 🚨 SI ALGO FALLA:

1. Ve a "Actions" → Click en el workflow fallido
2. Click en el job fallido (ej: "Build and Test")
3. Expande el step que falló
4. Copia el error y dímelo

---

## ✅ PRÓXIMOS PASOS (opcional):

Una vez funcionando, puedes agregar:

1. **Dependabot** (updates automáticos de deps)
2. **Code coverage badge** (Codecov/Coveralls)
3. **Deploy automático** (si haces deploy en algún lugar)
4. **Release workflow** (auto-tag/changelog)

---

**¿Qué opción prefieres? (1, 2 o 3)**
