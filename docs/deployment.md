# Despliegue

Kakebo se despliega como imagenes Docker privadas. El entorno de destino (homelab)
**solo descarga las imagenes**: no necesita acceso al codigo ni a este repositorio.

## Imagenes

| Imagen | Dockerfile | Puerto | Configuracion en runtime |
|--------|-----------|--------|--------------------------|
| `kakebo-backend` | `kakebo-backend/Dockerfile` | 9090 | `KAKEBO_DB_URL`, `KAKEBO_DB_USERNAME`, `KAKEBO_DB_PASSWORD`, `KAKEBO_CORS_ALLOWED_ORIGINS` (opcional). Perfil `prod` (PostgreSQL + Flyway). Healthcheck en `/actuator/health`. |
| `kakebo-front` | `kakebo-front/Dockerfile` | 3000 | `API_BASE_URL` (p. ej. `http://kakebo-backend:9090`). Detras de un proxy: `PROTOCOL_HEADER=x-forwarded-proto` (o `ORIGIN` con la URL publica) para que los form actions pasen la comprobacion CSRF. |

`kakebo-admin` no se despliega todavia.

## Publicar una version

1. Etiqueta la release: `git tag v1.2.0 && git push origin v1.2.0`.
2. `.github/workflows/docker-publish.yml` construye las dos imagenes y las sube a
   `ghcr.io/<owner>/kakebo-backend` y `ghcr.io/<owner>/kakebo-front` con los tags
   `1.2.0`, `1.2`, `sha-<commit>` y `latest`.
3. La primera vez, comprueba en GitHub > Packages que los dos paquetes son
   **privados**.

Build local, sin publicar:

```bash
docker build -t kakebo-backend:dev kakebo-backend
docker build -t kakebo-front:dev kakebo-front
```

## Consumo desde el homelab

El homelab necesita un token de solo lectura (`read:packages`) para hacer
`docker login ghcr.io`, y fija la version a desplegar en su propio `.env`.
El nombre de las imagenes tampoco se versiona alli.

> **Ojo con `sudo`:** Docker guarda las credenciales en el `~/.docker/config.json`
> del usuario que ejecuta el cliente. Si el stack se levanta con `sudo`, el login
> tiene que hacerse tambien como root; si no, GHCR responde `unauthorized` (y
> Compose interrumpe el resto de descargas, que fallan con `No such image`):
>
> ```bash
> cat token.txt | sudo docker login ghcr.io -u <owner> --password-stdin
> ```
>
> La alternativa es no usar `sudo` si el usuario esta en el grupo `docker`.

## Base de datos

En una base vacia, Flyway crea las tablas `t_expenses` y `t_incomes`. Ojo: las
migraciones `V20241027_1_0_2` y `V20241027_1_0_3` insertan filas de ejemplo
(`gasto1`, `ingeso1`...) que se pueden borrar tras el primer arranque.
