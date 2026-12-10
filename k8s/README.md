# Kubernetes deployment (development and validation)

## Prerequisites

- An authorized Kubernetes cluster and kubectl connected to the intended context.
- Access to the PetClinic image published by the successful Docker Build workflow.
- A dedicated namespace. The examples below assume a new, empty namespace.

## Credentials

Keep database credentials outside the Git repository. Create a restricted local environment file containing:

```properties
username=petclinic
database=petclinic
password=<replace-with-a-strong-random-password>
```

Replace the placeholder before use. The manifests read these values from the `demo-db` Kubernetes Secret. The PetClinic datasource is configured explicitly via Spring environment variables, not Service Binding.

From the repository root in PowerShell:

```powershell
$ctx = kubectl config current-context
$ns = "petclinic-demo"
$secretFile = Read-Host "Absolute path to the credentials file"
kubectl --context $ctx create namespace $ns
# Stop if namespace creation fails.
kubectl --context $ctx -n $ns create secret generic demo-db --from-env-file="$secretFile"
# Stop if Secret creation fails.
```

Remove the local credentials file securely when no longer needed. Do not share Secret contents. Existing deployments require coordinated credential rotation.

## Deploy a verified image

The manifest uses the project registry's `latest` tag as a development default. Do not deploy until the corresponding Docker Build has successfully published the hardened image. For reproducible deployments, use its verified registry digest (or the commit-specific SHA tag if a digest is not available).

```powershell
$image = Read-Host "Verified PetClinic registry image reference (prefer name@sha256:digest)"
kubectl --context $ctx -n $ns apply -f k8s/db.yml
kubectl --context $ctx -n $ns rollout status deployment/demo-db --timeout=300s
# Stop if rollout fails.
kubectl set image --local -f k8s/petclinic.yml "workload=$image" -o yaml |
    kubectl --context $ctx -n $ns apply -f -
kubectl --context $ctx -n $ns rollout status deployment/petclinic --timeout=300s
kubectl --context $ctx -n $ns get deployments,pods,services
```

For a private repository, configure an authorized image pull Secret in the namespace before deployment. Never commit registry credentials.

## Functional validation

```powershell
kubectl --context $ctx -n $ns exec deployment/petclinic -- curl -fsS http://127.0.0.1:8080/livez
kubectl --context $ctx -n $ns exec deployment/petclinic -- curl -fsS http://127.0.0.1:8080/readyz
kubectl --context $ctx -n $ns port-forward service/petclinic 18080:80
```

Open http://localhost:18080 and stop port forwarding with Ctrl+C. The manifest preserves the NodePort service for the demo; use ClusterIP and port forwarding when external exposure is not needed.

## Security and limitations

Both workloads run with explicit non-root UIDs/GIDs, read-only root filesystems, no privilege escalation, all capabilities dropped, RuntimeDefault seccomp, resource requests/limits and no automatic ServiceAccount token. Dedicated writable volumes support runtime files. The local Docker Desktop validation used PetClinic UID 10001, PostgreSQL UID 10002 and PostgreSQL 18.4; both deployments became Ready with no restarts, HTTP 200, UP health probes and 10 owners in the database. The test used the locally built image, a temporary `Never` pull policy for PetClinic, and ClusterIP. The committed pull policy is `Always`.

The database uses `emptyDir`: data is lost when the pod is removed. This is not a production deployment. PostgreSQL authentication rules confirmed trust for local and loopback connections and SCRAM-SHA-256 for other network connections; production requires reviewed authentication rules, least-privilege database roles, durable storage, backups, network policies, TLS where appropriate, and Kubernetes Secret access controls and encryption at rest. Resource settings require workload-specific validation.
