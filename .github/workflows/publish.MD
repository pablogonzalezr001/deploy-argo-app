He añadido la configuración que pedías. Ahora tienes dos archivos de GitHub Actions en .github/workflows/:

docker-publish.yml (el que ya teníamos).
aws-ecr-publish.yml (el nuevo para AWS ECR).
¿Cómo funciona el cambio (Toggle)?
Agregué una condición a ambos archivos usando Variables de entorno del repositorio de GitHub (vars).

Si creas una variable de entorno en GitHub llamada PUBLISH_TARGET y le pones de valor aws-ecr, entonces cuando hagas push a la rama main solo se ejecutará el pipeline de AWS ECR.
Si esa variable tiene el valor dockerhub (o si simplemente no existe la variable), solo se ejecutará el pipeline de Docker Hub.
Además, a ambos les agregué el comando workflow_dispatch, así que si alguna vez necesitas forzar la ejecución manual de cualquiera de ellos desde la pestaña "Actions" en GitHub, puedes hacerlo con un click de botón.

Qué necesitas configurar en GitHub para AWS:
Si vas a activar el de AWS (PUBLISH_TARGET=aws-ecr), asegúrate de ir a las configuraciones de Secretos y Variables de tu repositorio en GitHub y guardar lo siguiente:

En Secrets (Secretos confidenciales):

AWS_ACCESS_KEY_ID: Tu access key de IAM.
AWS_SECRET_ACCESS_KEY: Tu secret key de IAM.
En Variables (Variables públicas):

PUBLISH_TARGET: aws-ecr (para activar este flujo).
AWS_REGION: La región donde tienes tus repositorios ECR (por defecto le puse us-east-1, pero puedes sobrescribirlo con esta variable).
El pipeline por detrás usará automáticamente el Login de ECR para autenticarse, sacar la ruta del registry de tu cuenta, etiquetar las imágenes y enviarlas a ECR en vez de a Docker Hub.