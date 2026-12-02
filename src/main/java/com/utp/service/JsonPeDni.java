package com.utp.service;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Properties;

public final class JsonPeDni {
    private static final URI URL = URI.create("https://api.json.pe/api/dni");
    private static final Gson JSON = new Gson();
    private final HttpClient cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();

    public static String tokenConfigurado() throws IOException {
        Path archivo = Path.of(System.getProperty("inkfinity.jsonpe.config", "jsonpe.local.properties"));
        Properties configuracion = new Properties();
        try (var lector = Files.newBufferedReader(archivo)) {
            configuracion.load(lector);
        } catch (NoSuchFileException e) {
            return System.getenv("JSONPE_TOKEN");
        }
        String token = configuracion.getProperty("JSONPE_TOKEN");
        return token == null || token.isBlank() ? System.getenv("JSONPE_TOKEN") : token;
    }

    public Identidad consultar(String dni, String token) throws IOException, InterruptedException {
        HttpRequest solicitud = HttpRequest.newBuilder(URL)
                .timeout(Duration.ofSeconds(7))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.toJson(Map.of("dni", dni))))
                .build();
        HttpResponse<String> respuesta = cliente.send(solicitud, HttpResponse.BodyHandlers.ofString());
        if (respuesta.statusCode() == 404) return null;
        if (respuesta.statusCode() != 200) throw new IOException("JSON.pe respondió HTTP " + respuesta.statusCode());
        return interpretar(dni, respuesta.body());
    }

    static Identidad interpretar(String dni, String cuerpo) throws IOException {
        try {
            Respuesta respuesta = JSON.fromJson(cuerpo, Respuesta.class);
            if (respuesta == null) throw new IOException("Respuesta vacía");
            if (!respuesta.success()) return null;
            Datos datos = respuesta.data();
            if (datos == null || !dni.equals(datos.numero()) || limpio(datos.nombres()).isEmpty()) {
                throw new IOException("Respuesta de identidad incompleta");
            }
            String apellidos = (limpio(datos.apellido_paterno()) + " " + limpio(datos.apellido_materno())).strip();
            return new Identidad(limpio(datos.nombres()), apellidos);
        } catch (JsonParseException e) {
            throw new IOException("Respuesta de identidad inválida", e);
        }
    }

    private static String limpio(String dato) {
        return dato == null ? "" : dato.strip();
    }

    public record Identidad(String nombres, String apellidos) {}
    private record Respuesta(boolean success, Datos data) {}
    private record Datos(String numero, String nombres, String apellido_paterno, String apellido_materno) {}
}
