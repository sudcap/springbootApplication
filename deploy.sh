#!/bin/bash

# Demo Application Deployment Script
# Usage: ./deploy.sh [local|docker|aks]

set -e

MODE=${1:-local}
APP_NAME="demo"
IMAGE_NAME="${APP_NAME}:latest"
REGISTRY_NAME="demoaksregistry"
RG_NAME="demo-rg"
AKS_NAME="demo-aks"

echo "=== Deploying in mode: $MODE ==="

# Build the application
echo "Building application..."
cd "$(dirname "$0")"
./mvnw clean package -DskipTests -q

echo "Build complete!"

# ============================================
# LOCAL RUN
# ============================================
if [ "$MODE" = "local" ]; then
    echo "Starting application locally..."
    java -jar target/demo-0.0.1-SNAPSHOT.jar
    exit 0
fi

# ============================================
# DOCKER
# ============================================
if [ "$MODE" = "docker" ]; then
    echo "Building Docker image..."
    docker build -t $IMAGE_NAME .
    
    echo "Running Docker container..."
    docker run -p 8080:8080 --name $APP_NAME $IMAGE_NAME
    exit 0
fi

# ============================================
# AKS DEPLOYMENT
# ============================================
if [ "$MODE" = "aks" ]; then
    echo "Deploying to Azure Kubernetes Service..."
    
    # Login to Azure
    echo "Logging into Azure..."
    az login --output none
    
    # Create resource group if not exists
    echo "Creating resource group..."
    az group create --name $RG_NAME --location eastus --output none 2>/dev/null || true
    
    # Create AKS cluster if not exists
    echo "Creating AKS cluster..."
    az aks create \
        --resource-group $RG_NAME \
        --name $AKS_NAME \
        --node-count 1 \
        --enable-managed-identity \
        --generate-ssh-keys \
        --output none 2>/dev/null || true
    
    # Create container registry if not exists
    echo "Creating container registry..."
    az acr create \
        --resource-group $RG_NAME \
        --name $REGISTRY_NAME \
        --sku Basic \
        --output none 2>/dev/null || true
    
    # Login to ACR
    echo "Logging into container registry..."
    az acr login --name $REGISTRY_NAME --output none
    
    # Tag and push image
    FULL_IMAGE="${REGISTRY_NAME}.azurecr.io/${IMAGE_NAME}"
    echo "Pushing image to ACR..."
    docker tag $IMAGE_NAME $FULL_IMAGE
    docker push $FULL_IMAGE
    
    # Get AKS credentials
    echo "Configuring kubectl..."
    az aks get-credentials \
        --resource-group $RG_NAME \
        --name $AKS_NAME \
        --overwrite-existing \
        --output none
    
    # Create Kubernetes deployment
    echo "Deploying to Kubernetes..."
    cat <<EOF | kubectl apply -f -
apiVersion: apps/v1
kind: Deployment
metadata:
  name: $APP_NAME
spec:
  replicas: 1
  selector:
    matchLabels:
      app: $APP_NAME
  template:
    metadata:
      labels:
        app: $APP_NAME
    spec:
      containers:
      - name: $APP_NAME
        image: $FULL_IMAGE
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
  name: $APP_NAME
spec:
  type: LoadBalancer
  selector:
    app: $APP_NAME
  ports:
  - port: 80
    targetPort: 8080
EOF
    
    echo "Waiting for deployment..."
    kubectl rollout status deployment/$APP_NAME --timeout=120s
    
    # Get external IP
    echo "Getting external IP..."
    kubectl get svc $APP_NAME
    
    echo "=== Deployment complete! ==="
    exit 0
fi

echo "Invalid mode. Use: local, docker, or aks"
exit 1