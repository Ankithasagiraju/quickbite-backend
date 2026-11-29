
$folders = @(
    "MS-API-GATEWAY",
    "MS-AUTH-SERVICE/MS-AUTH-SERVICE",
    "MS-DELIVERY-SERVICE/MS-DELIVERY-SERVICE",
    "MS-EUREKA-SERVER/MS-EUREKA-SERVER",
    "MS-ORDER-SERVICE/MS-ORDER-SERVICE",
    "MS-PAYMENT-SERVICE/MS-PAYMENT-SERVICE",
    "MS-RESTAURANT-SERVICE/MS-RESTAURANT-SERVICE"
)

$dockerfile = @'
FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
'@

foreach ($folder in $folders) {
    $path = Join-Path $PWD $folder

    if (Test-Path (Join-Path $path "pom.xml")) {
        Set-Content -Path (Join-Path $path "Dockerfile") -Value $dockerfile
        Write-Host "Dockerfile created: $folder"
    }
    else {
        Write-Host "pom.xml NOT FOUND: $folder"
    }
}
