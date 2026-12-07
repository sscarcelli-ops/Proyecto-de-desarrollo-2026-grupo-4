# Frontend

Aplicación web de la plataforma (React 19, TypeScript, Vite, Ant Design 6). Cómo levantar todo el sistema, los
ambientes y los usuarios de prueba están en el [README principal](../README.md).

## Comandos

```bash
npm install
npm run dev         # http://localhost:5173; /api se reenvía al backend (http://localhost:8080)
npm run build       # chequeo de tipos y compilación a dist/
npm run lint        # ESLint
npm run api:types   # regenera src/shared/api/schema.d.ts desde Swagger (con el backend corriendo)
```

Si el backend corre en otra dirección o puerto, copiar `.env.example` a `.env` y cambiar `BACKEND_URL`.

## Estructura de `src/`

- `app/`: providers globales, `theme.ts` (paleta y estilos, único lugar con colores) y los layouts.
- `features/<dominio>/`: `api/` (llamadas HTTP y hooks de TanStack Query), `components/` y `pages/`.
- `shared/`: cliente HTTP, manejo del token y de errores, componentes comunes (`TablaResponsiva`,
  `EncabezadoPagina`, `PaginaFormulario`...), hooks (`useParametrosUrl`, `usePantalla`) y tipos.
- `routes/`: rutas, constantes de paths y guards por rol y por estado del perfil.

En Docker la app compilada la sirve nginx (`nginx/`), que también reenvía `/api` al backend y agrega los headers de
seguridad.
