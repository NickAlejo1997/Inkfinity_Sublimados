<p align="center">
  <img src="src/main/webapp/assets/logo-inkfinity.png" width="124" alt="Logotipo de Inkfinity Sublimados" />
</p>

# Inkfinity Sublimados

**Cotizador web de polos y tazas personalizadas.** El cliente elige las características del producto y la cantidad, y recibe una cotización con el desglose de precios. Puede cotizar como invitado o registrarse para consultar su historial. El panel administrativo reúne los pedidos y permite gestionar el catálogo, las tarifas y los descuentos.

**Java 21 · Jakarta Faces 3 · Jetty 11 · MySQL · Tailwind CSS**

[Capturas](#capturas) · [Instalación local](#instalación-local) · [Arquitectura](#arquitectura) · [Pruebas](#pruebas-y-empaquetado)

## Capturas

![Inicio de Inkfinity Sublimados, con acceso al cotizador y al catálogo de polos y tazas](docs/capturas/inicio.webp)

| Cotizador | Recibo |
| --- | --- |
| ![Formulario de cotización con opciones de personalización y cantidad](docs/capturas/cotizador.webp) | ![Recibo de un pedido de prueba con folio y desglose de importes](docs/capturas/recibo.webp) |

<details>
<summary>Ver el panel administrativo</summary>

![Panel administrativo con pedidos de prueba y controles del catálogo](docs/capturas/administracion.webp)

</details>

Las capturas muestran una instalación local con datos de demostración.

## Qué puedes hacer

| Área | Funciones |
| --- | --- |
| Cotizaciones | Elegir talla, tejido y diseño para polos, o capacidad y empaque para tazas. El recibo incluye folio, subtotal, descuentos aplicables, IGV y total. |
| Clientes | Registrarse, iniciar sesión y consultar las cotizaciones asociadas a su cuenta. |
| Administración | Consultar los pedidos y gestionar las variantes, precios, empaques, descuentos, IGV y productos adicionales mediante el panel y su API JSON. |
| Idiomas y monedas | Usar la interfaz en español, inglés, francés o japonés. Frankfurter convierte los importes que se muestran a USD, EUR o JPY según el idioma. La base guarda los importes en PEN. |

## Instalación local

Necesitas **Git**, **JDK 21** (o posterior), **Maven 3.9.x** y un servidor **MySQL**. También puedes usar el MariaDB de XAMPP, que se usó para verificar esta guía. Maven inicia Jetty mediante el [plugin declarado en el proyecto](https://jetty.org/docs/jetty/11/programming-guide/maven-jetty/jetty-maven-plugin.html).

### 1. Clona el repositorio

```bash
git clone https://github.com/NickAlejo1997/Inkfinity_Sublimados.git
cd Inkfinity_Sublimados
java -version
mvn -version
```

Comprueba en la salida de `mvn -version` que Maven usa un JDK compatible. Si abres el proyecto en IntelliJ IDEA, importa `pom.xml` como proyecto Maven y selecciona el mismo JDK.

### 2. Importa la base de datos

Inicia MySQL o MariaDB. Desde la raíz del proyecto, importa el script inicial con una cuenta que pueda crear bases de datos. El script crea `inkfinity_sublimados` y carga el catálogo inicial.

```bash
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 -e "source db/inkfinity_sublimados.sql"
```

En XAMPP puedes ejecutarlo desde su consola o importar [`db/inkfinity_sublimados.sql`](db/inkfinity_sublimados.sql) desde phpMyAdmin. Si tu cuenta local tiene contraseña vacía, pulsa **Enter** cuando se solicite. Si ya tienes una base `inkfinity_sublimados` con datos, omite la importación inicial.

### 3. Configura la conexión si tu instalación lo requiere

Por defecto se usa `localhost:3306`, la base `inkfinity_sublimados`, el usuario `root` y una contraseña vacía. Si tu instalación tiene otros valores, define las variables necesarias antes de arrancar Jetty.

| Variable | Qué configurar |
| --- | --- |
| `INKFINITY_DB_URL` | URL JDBC. Por ejemplo, `jdbc:mysql://localhost:3306/inkfinity_sublimados?useSSL=false&serverTimezone=America/Lima&allowPublicKeyRetrieval=true` para una base local. |
| `INKFINITY_DB_USER` | Usuario de la base de datos. |
| `INKFINITY_DB_PASSWORD` | Contraseña del usuario. |

En PowerShell, por ejemplo, puedes configurar las credenciales para la sesión actual de esta forma.

```powershell
$env:INKFINITY_DB_USER = 'mi_usuario'
$env:INKFINITY_DB_PASSWORD = 'mi_contraseña_local'
```

En Bash, usa `export INKFINITY_DB_USER='mi_usuario'` y `export INKFINITY_DB_PASSWORD='mi_contraseña_local'` en esa misma terminal.

### 4. Ejecuta la aplicación

```bash
mvn jetty:run
```

Abre [http://localhost:8080/Inkfinity-Sublimados/](http://localhost:8080/Inkfinity-Sublimados/). Si el puerto `8080` está ocupado, ejecuta `mvn "-Djetty.port=8088" jetty:run` y abre la misma ruta en el puerto `8088`.

| Ruta desde `/Inkfinity-Sublimados` | Pantalla |
| --- | --- |
| `/` | Inicio. |
| `/cotizadores` | Formulario de cotización. Al enviarlo se guarda el pedido y se muestra su recibo. |
| `/acceso.xhtml` y `/registro.xhtml` | Inicio de sesión y registro del cliente. |
| `/clientes/actual/pedidos` | Historial del cliente con sesión iniciada. |
| `/administracion` | Acceso al panel. En una base nueva, la pantalla permite crear el primer administrador y luego iniciar sesión. |

### Integraciones opcionales

**JSON.pe** solo se usa para autocompletar los nombres y apellidos al consultar un DNI. Al intentar una consulta sin token, el formulario muestra un aviso. Puedes escribir los datos manualmente, crear tu cuenta y guardar cotizaciones con el token vacío.

Para activar el autocompletado, copia [`jsonpe.local.properties.example`](jsonpe.local.properties.example) como `jsonpe.local.properties` en la raíz y asigna tu propio token a `JSONPE_TOKEN`. También puedes definir `JSONPE_TOKEN` como variable de entorno antes de iniciar Jetty. Si el archivo local tiene un token, se usa ese valor primero. Git excluye el archivo local. [Documentación de JSON.pe](https://docs.json.pe/)

**Frankfurter** ofrece tasas públicas sin token. La aplicación lo consulta desde el navegador al cambiar de moneda. Si no hay una tasa disponible, los precios se muestran en PEN. [Documentación de Frankfurter](https://frankfurter.dev/)

La API de administración pertenece a la aplicación y usa la sesión del administrador.

Tailwind CSS se carga desde un CDN, por lo que el navegador requiere Internet para mostrar los estilos.

## Arquitectura

Las vistas se componen con **Facelets** y una plantilla común. Los **Servlets** procesan las solicitudes, las **facades** coordinan la lógica de negocio y los **DAO** consultan o guardan datos mediante JDBC. Los textos de la interfaz se cargan desde archivos de recursos por idioma.

| Ubicación | Contenido |
| --- | --- |
| [`src/main/webapp`](src/main/webapp) | Vistas XHTML, plantilla, recursos visuales y JavaScript. |
| [`src/main/java/com/utp`](src/main/java/com/utp) | Controladores, facades, DAO, DTO, servicios y configuración. |
| [`src/main/resources`](src/main/resources) | Traducciones en español, inglés, francés y japonés. |
| [`src/test/java`](src/test/java) | Pruebas de traducciones y de interpretación de respuestas de JSON.pe. |
| [`db/inkfinity_sublimados.sql`](db/inkfinity_sublimados.sql) | Esquema y datos iniciales del catálogo. |

## Pruebas y empaquetado

```bash
mvn test
mvn clean package
```

`mvn test` ejecuta las pruebas unitarias. `mvn clean package` genera `target/Inkfinity-Sublimados.war` para desplegarlo en un contenedor compatible con aplicaciones Jakarta Servlet 5.
