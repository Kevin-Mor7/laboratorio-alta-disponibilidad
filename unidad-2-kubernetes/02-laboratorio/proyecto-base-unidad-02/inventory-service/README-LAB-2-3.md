# Laboratorio 2.3 — Configuración Externa y Escalamiento Automático en Kubernetes

**Instituto Tecnológico de Querétaro**

**Autor:** Kevin Mora Monje  
**Fecha:** 9 de diciembre de 2026  
**Unidad 2:** Kubernetes y Orquestación de Contenedores  
**Estado:** Implementación técnica completada

## 1. Introducción

Este laboratorio implementa mecanismos de configuración externa, administración de información sensible, monitoreo de recursos y escalamiento horizontal automático en una arquitectura de microservicios desplegada sobre Kubernetes.

La implementación utiliza Inventory Service, desarrollado con Java y Quarkus, como componente principal para evaluar el comportamiento dinámico de las aplicaciones ante diferentes niveles de demanda.

## 2. Objetivos

- Externalizar la configuración mediante ConfigMaps.
- Administrar información sensible mediante Secrets.
- Configurar solicitudes y límites de CPU y memoria.
- Implementar Metrics Server.
- Configurar Horizontal Pod Autoscaler (HPA).
- Ejecutar pruebas de carga HTTP.
- Verificar el escalamiento ascendente y descendente.
- Comprobar la disponibilidad final del microservicio.

## 3. Entorno tecnológico

| Tecnología | Versión |
|---|---|
| Sistema operativo | Windows 10 Pro 22H2 |
| Docker Engine | 29.9.3 |
| Docker Desktop | 4.99.0 |
| Kubernetes | 1.37.0 |
| kubectl | 1.36.1 |
| Minikube | 1.39.0 |
| Java Temurin | 25.0.5 LTS |
| Maven | 3.9.16 |
| Quarkus | 3.38.0 |
| Metrics Server | 0.9.0 |
| BusyBox | 1.37 |

## 4. Arquitectura implementada

La infraestructura utiliza un clúster local de Minikube con Docker como controlador.

Componentes principales:

- Catalog Service: dos réplicas.
- Inventory Service: entre dos y seis réplicas administradas por HPA.
- ConfigMap: tres variables de configuración.
- Secret: dos variables sensibles.
- Metrics Server: recopilación de métricas.
- ClusterIP Service: comunicación interna.
- Generador de carga: solicitudes HTTP concurrentes.

El microservicio Inventory utiliza la imagen:

`kevinmoramonje/inventory-service:1.0.0`

El Service expone el puerto interno 80 y redirige las solicitudes al puerto 8080 de los contenedores.

## 5. Estructura del proyecto

    inventory-service/
    ├── src/
    ├── k8s/
    │   ├── 01-deployment.yaml
    │   ├── 02-service.yaml
    │   ├── config-secrets.example.yaml
    │   ├── hpa.yaml
    │   └── load-generator.yaml
    ├── .gitignore
    ├── Dockerfile
    ├── pom.xml
    ├── README.md
    └── README-LAB-2-3.md

El archivo local config-secrets.yaml se excluye del repositorio para evitar la publicación de credenciales.

## 6. Configuración externa

### 6.1. ConfigMap

| Variable | Valor |
|---|---|
| APP_ENVIRONMENT | production-k8s |
| INVENTORY_DB_HOST | db.acme.local |
| LOG_LEVEL | INFO |

### 6.2. Secret

El Secret inventory-secrets contiene las siguientes claves:

- DB_PASSWORD
- API_KEY_EXTERNAL

Los valores sensibles no se publican. Se verificó su presencia dentro de ambas réplicas sin mostrar las credenciales.

La inyección de variables se realizó mediante configMapKeyRef y secretKeyRef.

## 7. Administración de recursos

| Recurso | Request | Limit |
|---|---:|---:|
| CPU | 100m | 500m |
| Memoria | 256Mi | 512Mi |

El Deployment conserva las sondas Startup, Readiness y Liveness para supervisar el estado de los contenedores.

## 8. Configuración del HPA

| Parámetro | Valor |
|---|---|
| Nombre | inventory-hpa |
| API | autoscaling/v2 |
| Deployment objetivo | inventory-service |
| Réplicas mínimas | 2 |
| Réplicas máximas | 6 |
| Métrica | Utilización de CPU |
| Objetivo | 50% |

El HPA utiliza las métricas proporcionadas por Metrics Server para ajustar automáticamente la cantidad de réplicas.

## 9. Reproducción del laboratorio

Los siguientes comandos deben ejecutarse desde el directorio inventory-service en PowerShell.

### 9.1. Iniciar Minikube

    minikube start --driver=docker --cpus=2 --memory=3072
    kubectl get nodes
    minikube status

### 9.2. Preparar la configuración

    Copy-Item .\k8s\config-secrets.example.yaml .\k8s\config-secrets.yaml
    notepad .\k8s\config-secrets.yaml

Sustituir los valores de ejemplo por credenciales de prueba propias antes de aplicar el manifiesto.

### 9.3. Desplegar Inventory Service

    kubectl apply -f .\k8s\config-secrets.yaml
    kubectl apply -f .\k8s\01-deployment.yaml
    kubectl apply -f .\k8s\02-service.yaml
    kubectl rollout status deployment/inventory-service --timeout=300s

### 9.4. Habilitar Metrics Server

    minikube addons enable metrics-server
    kubectl rollout status deployment/metrics-server -n kube-system --timeout=180s
    kubectl top nodes
    kubectl top pods

### 9.5. Implementar HPA

    kubectl apply -f .\k8s\hpa.yaml
    kubectl get hpa inventory-hpa
    kubectl describe hpa inventory-hpa

### 9.6. Ejecutar la prueba de carga

Abrir terminales independientes para monitorear el HPA y los Pods.

    kubectl get hpa inventory-hpa --watch

    kubectl get pods -l app=inventory-service --watch

En otra terminal, ejecutar:

    kubectl create -f .\k8s\load-generator.yaml
    kubectl wait --for=condition=Ready pod/inventory-load-gen --timeout=90s
    kubectl logs -f inventory-load-gen

### 9.7. Verificar los resultados

    kubectl get pod inventory-load-gen
    kubectl logs inventory-load-gen
    kubectl describe hpa inventory-hpa
    kubectl top pods -l app=inventory-service

Esperar la reducción automática hasta dos réplicas antes de realizar la comprobación final.

### 9.8. Limpieza del generador

    kubectl delete pod inventory-load-gen
    kubectl get deployments
    kubectl get services
    kubectl get pods -o wide
    kubectl get hpa

## 10. Resultados experimentales

Se realizaron dos pruebas de carga con diferentes parámetros de concurrencia y tiempo de espera HTTP.

| Indicador | Primera prueba | Segunda prueba |
|---|---:|---:|
| Procesos concurrentes | 20 | 10 |
| Timeout HTTP | 5 segundos | 15 segundos |
| Duración configurada | 180 segundos | 180 segundos |
| Réplicas iniciales | 2 | 2 |
| Máximo de réplicas | 6 | 6 |
| Réplicas finales | 2 | 2 |
| Procesos sin errores | 8 | 10 |
| Procesos con errores | 12 | 0 |
| Peticiones exitosas contabilizadas | 9585 | 15959 |
| Código de salida | 1 | 0 |
| Estado final | Error | Completed |

En la primera prueba, el contador únicamente registró las peticiones de los ocho procesos que finalizaron correctamente. Por ello, los totales de ambas pruebas no son directamente comparables.

La segunda prueba registró 15,959 peticiones exitosas y cero errores, con un rendimiento aproximado de 88.66 peticiones por segundo.

## 11. Escalamiento automático

Secuencia observada:

    2 replicas -> 4 replicas -> 6 replicas -> 2 replicas

El HPA incrementó automáticamente las réplicas cuando la utilización de CPU superó el objetivo configurado.

Al finalizar la carga, el controlador redujo las réplicas después de su periodo de estabilización, respetando el mínimo establecido.

Las seis réplicas alcanzaron el estado Running sin reinicios durante las comprobaciones realizadas.

## 12. Resolución de incidencias

Durante la primera prueba se presentaron errores de tiempo de espera HTTP.

Se realizaron los siguientes ajustes:

- Reducción de concurrencia de 20 a 10 procesos.
- Incremento del timeout de 5 a 15 segundos.
- Contabilización individual de peticiones exitosas y fallidas.
- Continuidad de los procesos ante errores individuales.
- Conservación del código de salida 1 cuando existen errores.

La segunda prueba finalizó correctamente. Debido a que se modificaron varios parámetros simultáneamente, no se determinó de manera aislada la causa original de los errores.

## 13. Seguridad

- Las credenciales locales se excluyen mediante .gitignore.
- Se proporciona un manifiesto de ejemplo con valores sustituibles.
- Las credenciales no se imprimen durante las verificaciones.
- Los registros de ejecución se conservan localmente.
- No se deben publicar archivos con credenciales reales.

Los Secrets de Kubernetes no equivalen por sí solos a cifrado seguro. En producción se requiere complementar su uso con cifrado en reposo, controles RBAC y mecanismos adecuados de gestión de credenciales.

## 14. Limitaciones

El laboratorio se ejecutó en un clúster local de un solo nodo.

Las variables de conexión a base de datos y API externa se utilizaron para demostrar la inyección de configuración, sin establecer conexiones reales con dichos servicios.

Los resultados experimentales no constituyen una garantía de disponibilidad en producción.

## 15. Conclusión

Se implementó satisfactoriamente la configuración externa y el escalamiento horizontal automático de Inventory Service mediante Kubernetes.

El sistema demostró su capacidad de incrementar y reducir dinámicamente las réplicas en función de la utilización de CPU.

La segunda prueba de carga registró 15,959 peticiones exitosas sin errores detectados. Finalmente, el microservicio continuó respondiendo con HTTP 200 OK después de completar las pruebas.

## 16. Repositorio e imagen Docker

GitHub: https://github.com/Kevin-Mor7/laboratorio-alta-disponibilidad

Docker Hub: https://hub.docker.com/r/kevinmoramonje/inventory-service

## 17. Referencias técnicas

- Kubernetes: https://kubernetes.io/docs/
- Horizontal Pod Autoscaler: https://kubernetes.io/docs/tasks/run-application/horizontal-pod-autoscale/
- Minikube: https://minikube.sigs.k8s.io/docs/
- Quarkus: https://quarkus.io/guides/
- Docker: https://docs.docker.com/