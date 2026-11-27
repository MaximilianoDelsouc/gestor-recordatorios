# Gestor de Recordatorios

Aplicación de escritorio para crear y organizar recordatorios con fecha, hora y avisos anticipados. Está construida con Java 17, JavaFX y Maven.

## Funcionalidades

- Crear, editar, reprogramar, completar y eliminar recordatorios.
- Consultar los recordatorios desde un calendario y filtrar por fecha o estado.
- Recibir avisos de vencimiento y anticipados, con alerta sonora.
- Mostrar notificaciones nativas de Windows mediante el área de notificaciones.
- Guardar los recordatorios localmente, sin necesidad de configurar una base de datos.

## Requisitos

- JDK 17 o posterior.
- Maven 3.9 o posterior.
- En Windows, permitir las notificaciones para que aparezcan los avisos del sistema.

## Ejecutar

Desde la carpeta del proyecto:

```powershell
mvn javafx:run
```

Maven descarga las dependencias de JavaFX especificadas en `pom.xml` durante la primera ejecución.

## Compilar

```powershell
mvn clean package
```

## Almacenamiento

Los datos se guardan en el directorio `.gestor_recordatorios` dentro de la carpeta personal del usuario:

- Windows: `%USERPROFILE%\.gestor_recordatorios\recordatorios.properties`
- macOS/Linux: `~/.gestor_recordatorios/recordatorios.properties`

El registro de eventos se guarda en `recordatorios.log`, dentro del mismo directorio.

## Estructura

| Paquete | Responsabilidad |
| --- | --- |
| `igu` | Interfaz JavaFX y actualización de la vista ante eventos |
| `modelo` | Recordatorios y estados |
| `servicios` | Gestión, vencimientos y alertas sonoras |
| `persistencia` | Lectura y escritura del almacenamiento local |
| `observador` | Eventos y comunicación con observadores |
| `notificaciones` | Avisos del sistema y registro de eventos |

El punto de entrada es `main.Main`. La configuración de Java y JavaFX, así como el comando de ejecución, están definidos en `pom.xml`.

## Contribuir

1. Crea una rama para tu cambio.
2. Mantén separadas las responsabilidades existentes y describe el comportamiento añadido.
3. Ejecuta `mvn clean package` antes de abrir un pull request.
