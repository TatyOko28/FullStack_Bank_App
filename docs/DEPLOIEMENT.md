# Déploiement

## Tout dans Docker, sur votre machine

```bash
docker compose -f compose.yaml -f compose.app.yaml up --build
```

## Kubernetes

Il faut un cluster, un contrôleur Ingress NGINX, un PostgreSQL et un Redis (de préférence gérés et sauvegardés).

1. Générez la clé de signature des jetons. Ne la mettez jamais dans Git.

   ```bash
   openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out jwt-private.pem
   ```

2. Créez le secret. `CARD_HMAC_SECRET` ne doit plus changer ensuite.

   ```bash
   kubectl create namespace bank
   kubectl -n bank create secret generic digital-bank \
     --from-literal=DB_USERNAME=... --from-literal=DB_PASSWORD=... --from-literal=REDIS_PASSWORD=... \
     --from-literal=CARD_HMAC_SECRET="$(openssl rand -hex 32)" \
     --from-literal=ADMIN_EMAIL=... --from-literal=ADMIN_PASSWORD=... \
     --from-file=jwt-private.pem
   ```

3. Créez le certificat TLS `digital-bank-tls` (ou utilisez cert-manager), adaptez `values.yaml`, puis installez :

   ```bash
   helm upgrade --install bank deploy/helm/digital-bank -n bank \
     --set image.repository=ghcr.io/votre-compte/digital-banking --set image.tag=1.0.0 --set ingress.host=banque.exemple.fr
   ```

Swagger est désactivé en production. Les métriques sont sur le port 8081, que l'Ingress n'expose pas.

## GitHub Actions

| Événement | Résultat |
|---|---|
| Pull request | Tests et contrôle du chart |
| Push sur `main` | Idem, puis image publiée sur `ghcr.io` |
| Tag `v1.0.0` | Idem, puis déploiement Helm |

Dans *Settings > Environments*, créez `production` avec le secret `KUBE_CONFIG`, la variable `APP_HOST`
et, de préférence, une approbation manuelle. Si l'image est privée, renseignez `imagePullSecrets` dans `values.yaml`.
