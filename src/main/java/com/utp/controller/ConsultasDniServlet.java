package com.utp.controller;

import com.google.gson.Gson;
import com.utp.service.JsonPeDni;
import com.utp.util.SeguridadWeb;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Map;

@WebServlet("/api/consultas-dni")
public class ConsultasDniServlet extends HttpServlet {
    private static final Gson JSON = new Gson();
    private static final long VENTANA_MS = 60_000;
    private final JsonPeDni proveedor = new JsonPeDni();
    private final Limite global = new Limite(30);

    @Override
    protected void doPost(HttpServletRequest solicitud, HttpServletResponse respuesta) throws IOException {
        respuesta.setHeader("Cache-Control", "no-store");
        if (!SeguridadWeb.permite(solicitud)) {
            responder(respuesta, 403, "dni.error");
            return;
        }
        String dni = solicitud.getParameter("dni");
        if (dni == null || !dni.matches("[0-9]{8}")) {
            responder(respuesta, 400, "dni.formato");
            return;
        }
        String token;
        try {
            token = JsonPeDni.tokenConfigurado();
        } catch (IOException | IllegalArgumentException e) {
            getServletContext().log("No se pudo leer la configuración local de JSON.pe");
            responder(respuesta, 503, "dni.sinConfigurar");
            return;
        }
        if (token == null || token.isBlank()) {
            responder(respuesta, 503, "dni.sinConfigurar");
            return;
        }

        HttpSession sesion = solicitud.getSession(false);
        Limite limite;
        synchronized (sesion) {
            String clave = ConsultasDniServlet.class.getName();
            if (!(sesion.getAttribute(clave) instanceof Limite)) sesion.setAttribute(clave, new Limite(5));
            limite = (Limite) sesion.getAttribute(clave);
        }
        if (!limite.admitir() || !global.admitir()) {
            respuesta.setHeader("Retry-After", "60");
            responder(respuesta, 429, "dni.limite");
            return;
        }
        try {
            JsonPeDni.Identidad identidad = proveedor.consultar(dni, token.strip());
            if (identidad == null) responder(respuesta, 404, "dni.sinResultado");
            else escribir(respuesta, 200, identidad);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            responder(respuesta, 503, "dni.error");
        } catch (IOException | IllegalArgumentException e) {
            responder(respuesta, 502, "dni.error");
        }
    }

    private void responder(HttpServletResponse respuesta, int estado, String clave) throws IOException {
        escribir(respuesta, estado, Map.of("mensaje", clave));
    }

    private void escribir(HttpServletResponse respuesta, int estado, Object datos) throws IOException {
        respuesta.setStatus(estado);
        respuesta.setContentType("application/json;charset=UTF-8");
        JSON.toJson(datos, respuesta.getWriter());
    }

    private static final class Limite {
        private final int maximo;
        private long inicio;
        private int usos;

        Limite(int maximo) {
            this.maximo = maximo;
        }

        synchronized boolean admitir() {
            long ahora = System.currentTimeMillis();
            if (ahora - inicio >= VENTANA_MS) {
                inicio = ahora;
                usos = 0;
            }
            if (usos >= maximo) return false;
            usos++;
            return true;
        }
    }
}
