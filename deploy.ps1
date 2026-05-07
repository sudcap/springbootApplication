# Demo Application Deployment Script (PowerShell)
# Usage: .\deploy.ps1 -Mode local|docker|aks

param(
    [Parameter(Position=0)]
    [ValidateSet("local", "docker", "aks")]
    [string]$Mode = "local"
)

$ErrorActionPreference = "Stop"

$AppName = "demo"
$ImageName = "$AppName`:latest"
$RegistryName = "demoaksregistry"
$RgName = "demo-rg"
$AksName = "demo-aks"

Write-Host "=== Deploying in mode: $Mode ==="

# Build the application
Write-Host "Building application..."
Set-Location $PSScriptRoot
& .\mvnw.cmd clean package -DskipTests -q

Write-Host "Build complete!"

# ============================================
# LOCAL RUN
# ============================================
if ($Mode -eq "local") {
    Write-Host "Starting application locally..."
    java -jar target\demo-0.0.1-SNAPSHOT.jar
    exit 0
}

# ============================================
# DOCKER
# ============================================
if ($Mode -eq "docker") {
    Write-Host "Building Docker image..."
    docker build -t $ImageName .
    
    Write-Host "Running Docker container..."
    docker run -p 8080:8080 --name $AppName $ImageName
    exit 0
}

# ============================================
# AKS DEPLOYMENT
# ============================================
if ($Mode -eq "aks") {
    Write-Host "Deploying to Azure Kubernetes Service..."
    
    # Login to Azure
    Write-Host "Logging into Azure..."
    az login --output none
    
    # Create resource group if not exists
    Write-Host "Creating resource group..."
    $null = az group create --name $RgName --location eastus --output none 2>$null
    
    # Create AKS cluster if not exists
    Write-Host "Creating AKS cluster..."
    $null = az aks create `
        --resource-group $RgName `
        --name $AksName `
        --node-count 1 `
        --enable-managed-identity `
        --generate-ssh-keys `
        --output none 2>$null
    
    # Create container registry if not exists
    Write-Host "Creating container registry..."
    $null = az acr create `
        --resource-group $RgName `
        --name $RegistryName `
        --sku Basic `
        --output none 2>$null
    
    # Login to ACR
    Write-Host "Logging into container registry..."
    az acr login --name $RegistryName --output none
    
    # Tag and push image
    $FullImage = "$RegistryName.azurecr.io/$ImageName"
    Write-Host "Pushing image to ACR..."
    docker tag $ImageName $FullImage
    docker push $FullImage
    
    # Get AKS credentials
    Write-Host "Configuring kubectl..."
    az aks get-credentials `
        --resource-group $RgName `
        --name $AksName `
        --overwrite-existing `
        --output none
    
    # Create Kubernetes deployment
    Write-Host "Deploying to Kubernetes..."
    $deploymentYaml = @"
apiVersion: apps/v1
kind: Deployment
metadata:
  name: $AppName
spec:
  replicas: 1
  selector:
    matchLabels:
      app: $AppName
  template:
    metadata:
      labels:
        app: $AppName
    spec:
      containers:
      - name: $AppName
        image: $FullImage
        ports:
        - containerPort: 8080
        resources:
          requests:
            memory: "256Mi"
            cpu: "250m"
          limits:
            memory: "512Mi"
            cpu: "500m"
---
apiVersion: v1
kind: Service
metadata:
  name: $AppName
spec:
  type: LoadBalancer
  selector:
    app: $AppName
  ports:
  - port: 80
    targetPort: 8080
"@
    
    $deploymentYaml | kubectl apply -f -
    
    Write-Host "Waiting for deployment..."
    kubectl rollout status deployment/$AppName --timeout=120s
    
    # Get external IP
    Write-Host "Getting external IP..."
    kubectl get svc $AppName
    
    Write-Host "=== Deployment complete! ==="
    exit 0
}

Write-Host "Invalid mode. Use: local, docker, or aks"
exit 1