# Kubernetes Deployment

## Prerequisites

- A configured Kubernetes cluster.
- kubectl installed and connected to the intended cluster.
- A dedicated namespace or an existing authorized namespace.

## Secure database credentials

Database credentials must not be stored in version-controlled manifests.

Before deploying the application, create a local environment file outside the Git repository containing the following keys:

```properties
type=postgresql
provider=postgresql
host=demo-db
port=5432
database=petclinic
username=petclinic
password=<replace-with-a-strong-random-password>
```

Replace the password placeholder with a strong, randomly generated password. Restrict access to this file and do not commit or share it.

Verify the Kubernetes context:

```powershell
kubectl config current-context
```

Create the database Secret in the intended namespace. The following example uses the default namespace and assumes a new deployment:

```powershell
$secretFile = Read-Host "Absolute path to the credentials file"

kubectl create secret generic demo-db `
    --namespace=default `
    --type=servicebinding.io/postgresql `
    --from-env-file="$secretFile"
```

Do not proceed if Secret creation fails. Existing deployments require coordinated credential rotation instead of creating or replacing credentials independently.

Remove the temporary credentials file securely when it is no longer needed.

## Deploy PostgreSQL and PetClinic

From the repository root:

```powershell
kubectl apply --namespace=default -f k8s/db.yml
kubectl apply --namespace=default -f k8s/petclinic.yml
```

Check the deployment status:

```powershell
kubectl get deployments,pods,services --namespace=default
```

## Security configuration

Automatic Service Account token mounting is disabled because these workloads do not require access to the Kubernetes API.

CPU, memory and ephemeral storage requests and limits are configured for both containers.

The resource settings are intended as initial development values and must be validated against actual workload requirements before production deployment.

Kubernetes Secrets require appropriate access controls and encryption at rest in production environments.