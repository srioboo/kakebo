# Kakebo - Sistema de Finanzas Personales 💰

> 📚 **[Wiki del proyecto](https://github.com/srioboo/kakebo/wiki)** — guía de usuario, arquitectura, backend/frontend y contribución. Contrato de API canónico: `docs/api-contract.md`.

Aplicación web para gestionar ingresos y gastos basada en el método **Kakebo** (家計簿) japonés.

**Stack**: Spring Boot 3.x (backend) + SvelteKit 2 (frontend) + PostgreSQL/H2

---

## 🚀 Quick Start (5 minutos)

### Requisitos Previos
- **Java 21+** - Para Spring Boot (`java -version`)
- **Node.js 18+** - Para SvelteKit (`node -v`)
- **npm** - Gestor de paquetes (`npm -v`)
- **SDKMAN** - Para activar automáticamente la versión correcta de Java al arrancar con `dev.sh`

### ⚡ La Forma Más Rápida

```bash
# Posiciónate en la raíz del proyecto
cd kakebo

# macOS/Linux: Usa el script helper
./dev.sh start

# Windows: Usa el batch script
dev.bat start
```

> `dev.sh start` y `dev.bat start` comprueban Docker/Podman al inicio y muestran un selector si hace falta arrancar el runtime. `dev.sh` también activa Java 21.0.2-graalce con SDKMAN antes de iniciar el backend.

**¡Listo!** Abre tu navegador:
- 🌐 Frontend: http://localhost:5173
- 🔗 Backend: http://localhost:9090
- 📚 Swagger: http://localhost:9090/swagger-ui.html

> **Nota**: El primer inicio descargará dependencias (puede tardar 1-2 minutos)

### 📖 Si Prefieres Configurar Manualmente

**Terminal 1: Backend**
```bash
cd kakebo-backend
./mvnw spring-boot:run -Dspring.profiles.active=dev
```

**Terminal 2: Frontend (en otra terminal)**
```bash
cd kakebo-front
npm install --legacy-peer-deps
npm run dev
```

---

## ⚙️ Configuración del Frontend

Crear `.env.local` en `kakebo-front/`:

```env
VITE_API_BASE_URL=http://localhost:9090
```

---

## 📚 Documentación

Toda la documentación en profundidad vive en la **[Wiki del proyecto](https://github.com/srioboo/kakebo/wiki)**:

| Tema | Wiki |
|---|---|
| 📘 Guía de usuario (uso de la app, método kakebo) | [Uso-Diario](https://github.com/srioboo/kakebo/wiki/Uso-Diario), [Filtros-y-Resumen](https://github.com/srioboo/kakebo/wiki/Filtros-y-Resumen) |
| 🗺️ Estructura del proyecto y monorepo | [Arquitectura-General](https://github.com/srioboo/kakebo/wiki/Arquitectura-General) |
| 🔌 Endpoints y contrato de API | [Contrato-API](https://github.com/srioboo/kakebo/wiki/Contrato-API) (canónico en `docs/api-contract.md`) |
| 🏗️ Backend (arquitectura, entornos, testing, calidad) | [Backend-Arquitectura](https://github.com/srioboo/kakebo/wiki/Backend-Arquitectura) y páginas relacionadas |
| 🎨 Frontend (rutas, flujo de datos, i18n) | [Frontend-Arquitectura](https://github.com/srioboo/kakebo/wiki/Frontend-Arquitectura) |
| 🐛 Troubleshooting de arranque | [Primeros-Pasos](https://github.com/srioboo/kakebo/wiki/Primeros-Pasos) |
| 🤝 Ramas, commits y Pull Requests | [Contribucion](https://github.com/srioboo/kakebo/wiki/Contribucion) |

Referencias para agentes de IA: [`AGENTS.md`](./AGENTS.md), [`kakebo-backend/AGENTS.md`](./kakebo-backend/AGENTS.md), [`kakebo-front/AGENTS.md`](./kakebo-front/AGENTS.md).

---

## 📄 Licencia

[Especificar licencia aquí]

---

## 💡 Próximas Mejoras

- [ ] Análisis y gráficos de gastos
- [ ] Categorización automática
- [ ] Exportar datos (PDF, Excel)
- [ ] Aplicación mobile (React Native)
- [ ] Sincronización multi-dispositivo
- [ ] Presupuestos y alertas

---

**¿Problemas?** Abre un issue o revisa la [Wiki](https://github.com/srioboo/kakebo/wiki).
