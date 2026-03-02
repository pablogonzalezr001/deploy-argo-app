# Guía de GitOps con Argo CD e Image Updater en Minikube

Para lograr que Argo CD detecte la creación de la nueva imagen en Docker Hub (`pablogonzalezr001`), actualice los manifiestos y la despliegue automáticamente en tu clúster (Minikube), necesitas seguir una estrategia GitOps.

Aquí tienes los pasos exactos para configurarlo:

## 1. Preparar el repositorio de Manifiestos (GitOps Repo)

Argo CD necesita un **repositorio secundario** (distinto al del código fuente) donde vivan los manifiestos de Kubernetes (YAMLs o Helm charts).
1. Crea un repositorio en GitHub, por ejemplo: `gitops-argo-deploy`.
2. Dentro de este repositorio, añade la estructura básica de Kubernetes para ambos servicios:
   - `api-gateway-deployment.yaml`
   - `microservice-one-deployment.yaml`

Asegúrate de que en tus despliegues las imágenes apunten al tag que vas a manejar:
```yaml
    image: docker.io/pablogonzalezr001/api-gateway:latest
```

## 2. Iniciar y configurar Kubernetes (Minikube)

Dado que ya tienes Minikube instalado, inícialo (si no lo has hecho ya):
```bash
minikube start
```

## 3. Instalar Argo CD en Minikube

Instalamos Argo CD en su propio namespace dentro del clúster:
```bash
kubectl create namespace argocd
kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml
```

*Para acceder a la UI de Argo CD:*
```bash
# Hacemos port-forwarding para poder abrir localhost:8080 en el navegador
kubectl port-forward svc/argocd-server -n argocd 8080:443
```
*Para obtener la contraseña inicial (`admin`):*
```bash
kubectl -n argocd get secret argocd-initial-admin-secret -o jsonpath="{.data.password}" | base64 -d; echo
```

## 4. Instalar Argo CD Image Updater

El Image Updater es un componente adicional que monitorea el container registry y hace commits al repositorio de manifiestos cuando detecta una nueva imagen.

```bash
kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj-labs/argocd-image-updater/stable/manifests/install.yaml

0r 

kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj-labs/argocd-image-updater/v0.18.0/manifests/install.yaml
```

## 5. Configurar los Secretos de Docker Hub y GitHub

El Image Updater necesitará permisos para leer de Docker Hub y permisos para hacer "commit y push" a tu repositorio Git con los manifiestos.

### A. Secreto de Docker Hub
Si tu imagen es pública en Docker Hub, Image Updater puede leerla por defecto. Si tienes "rate limits" o imágenes privadas, crea un secret:
```bash
kubectl create secret docker-registry docker-hub-cred \
  --docker-server=https://index.docker.io/v1/ \
  --docker-username=pablogonzalezr001 \
  --docker-password=<tu-token> \
  --docker-email=<tu-email> \
  -n argocd
```

### B. Secreto de GitHub para el write-back
Crea un secret con tu token de GitHub (Personal Access Token o PAT) para que el Image Updater pueda actualizar los tags en el repositorio:
```bash
kubectl create secret generic git-creds \
  --from-literal=username=<tu-usuario-github> \
  --from-literal=password=<tu-PAT> \
  -n argocd
```

## 6. Crear la Application de Argo CD (La magia)

Para enlazar todo, creas un manifiesto de tipo [Application](file:///Users/pablogonzalezramirez/workspace/antigravity/ci-cd/own/deploy-argo-app/api-gateway/src/main/java/com/antigravity/gateway/GatewayApplication.java#6-14) de Argo CD, pero le agregas las **Anotaciones de Image Updater**. Este es un ejemplo para el `api-gateway`:

```yaml
apiVersion: argoproj.io/v1alpha1
kind: Application
metadata:
  name: api-gateway-app
  namespace: argocd
  annotations:
    # Habilitamos el monitoreo para esta imagen
    argocd-image-updater.argoproj.io/image-list: myimage=docker.io/pablogonzalezr001/api-gateway
    # Le decimos que haga commit directamente al repo de Git
    argocd-image-updater.argoproj.io/write-back-method: argocd
    # Opcional: Estrategia de versión (por ej. digest o latest)
    argocd-image-updater.argoproj.io/myimage.update-strategy: latest
spec:
  project: default
  source:
    repoURL: 'https://github.com/<tu-usuario>/gitops-argo-deploy.git'
    targetRevision: main
    path: path/al/manifesto
  destination:
    server: 'https://kubernetes.default.svc'
    namespace: default
  syncPolicy:
    automated:
      prune: true
      selfHeal: true
```

### Resumen del ciclo completo:
1. Haces un push o merge a la rama [main](file:///Users/pablogonzalezramirez/workspace/antigravity/ci-cd/own/deploy-argo-app/microservice-one/src/main/java/com/antigravity/microserviceone/MicroserviceOneApplication.java#9-12) de este proyecto de código.
2. **GitHub Actions** compila el software, crea la imagen y hace push a Docker Hub con un nuevo tag o actualizando `latest`.
3. **Argo CD Image Updater** (en Minikube) detecta la actualización en Docker Hub.
4. Argo CD edita el manifiesto YAML en tu repositorio de Git y le hace `git commit & push`.
5. **Argo CD** detecta este cambio en Git y despliega la nueva versión en tu clúster de forma automática.
