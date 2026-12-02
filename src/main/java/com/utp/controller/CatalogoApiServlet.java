package com.utp.controller;

import com.google.gson.Gson;
import com.utp.facade.AdministracionFacade;
import com.utp.util.SeguridadWeb;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet({"/api/variantes-polos/*", "/api/tazas/*", "/api/disenos-polos/*",
        "/api/empaques-tazas/*", "/api/descuentos-polos/*", "/api/impuestos/*",
        "/api/productos-adicionales/*"})
public class CatalogoApiServlet extends HttpServlet {
    private static final Gson JSON = new Gson();
    private final AdministracionFacade facade = new AdministracionFacade();

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setHeader("Cache-Control", "no-store");
        var sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute("administradorSesion") == null) {
            responder(resp, 401, Map.of("mensaje", "error.accionFallida"));
            return;
        }
        String metodo = req.getMethod();
        boolean lectura = "GET".equals(metodo) || "HEAD".equals(metodo);
        if (!lectura && !SeguridadWeb.permite(req)) {
            responder(resp, 403, Map.of("mensaje", "error.accionFallida"));
            return;
        }

        Recurso recurso = recurso(req.getServletPath());
        String ruta = req.getPathInfo();
        boolean coleccion = ruta == null || "/".equals(ruta);
        if (!coleccion && !ruta.matches("/[a-z0-9_-]+")) {
            responder(resp, 404, Map.of("mensaje", "error.recurso"));
            return;
        }
        String id = coleccion ? null : ruta.substring(1);
        String item = recurso.forzarIdFiscal() ? "igv_porcentaje" : id;
        if (!coleccion && recurso.forzarIdFiscal() && !"igv".equals(id)) {
            responder(resp, 404, Map.of("mensaje", "error.recurso"));
            return;
        }
        try {
            Map<String, Object> actual = null;
            if (!coleccion) {
                actual = recurso.lectura().listar().stream()
                        .filter(f -> item.equals(String.valueOf(f.get(recurso.columnaId()))))
                        .findFirst().orElse(null);
            }
            if (lectura) {
                Object cuerpo = coleccion ? recurso.lectura().listar() : actual;
                int estado = cuerpo != null ? 200 : 404;
                if (cuerpo == null) cuerpo = Map.of("mensaje", "error.recurso");
                responder(resp, estado, "HEAD".equals(metodo) ? null : cuerpo);
                return;
            }

            String accion = coleccion && "POST".equals(metodo) ? recurso.alta()
                    : !coleccion && metodo.equals(recurso.metodoEdicion()) ? recurso.edicion()
                    : !coleccion && "DELETE".equals(metodo) ? recurso.baja() : null;
            if (accion == null) {
                String permitidos = "GET, HEAD" + (coleccion
                        ? recurso.alta() == null ? "" : ", POST"
                        : ", " + recurso.metodoEdicion() + (recurso.baja() == null ? "" : ", DELETE"));
                resp.setHeader("Allow", permitidos);
                responder(resp, 405, Map.of("mensaje", "error.accion"));
                return;
            }
            if (!coleccion && actual == null) {
                responder(resp, 404, Map.of("mensaje", "error.recurso"));
                return;
            }

            Map<String, String> datos = "DELETE".equals(metodo) ? new LinkedHashMap<>() : leerFormulario(req);
            if ("PATCH".equals(metodo)) completarCamposSinCambios(datos, actual);
            if (!coleccion) datos.put(recurso.parametroId(), item);
            facade.ejecutarAccion(accion, datos);
            sesion.setAttribute("adminAviso", "aviso.guardado");
            resp.setStatus(coleccion ? 201 : 204);
        } catch (IllegalArgumentException e) {
            responder(resp, 400, Map.of("mensaje", e.getMessage()));
        } catch (SQLIntegrityConstraintViolationException e) {
            responder(resp, 409, Map.of("mensaje", "error.recursoDuplicado"));
        } catch (SQLException e) {
            getServletContext().log("Error en el catálogo administrativo", e);
            responder(resp, 500, Map.of("mensaje", "error.accionFallida"));
        }
    }

    private void completarCamposSinCambios(Map<String, String> datos, Map<String, Object> actual) {
        if (datos.isEmpty()) throw new IllegalArgumentException("error.accion");
        actual.forEach((columna, valor) -> {
            if (valor == null) return;
            String campo = switch (columna) {
                case "media_docena" -> "media";
                case "adicional_unitario" -> "adicional";
                default -> columna;
            };
            String texto = "activo".equals(campo) && valor instanceof Number numero
                    ? Boolean.toString(numero.intValue() != 0) : valor.toString();
            datos.putIfAbsent(campo, texto);
        });
    }

    private Map<String, String> leerFormulario(HttpServletRequest req) throws IOException {
        if (req.getContentType() == null || !req.getContentType().matches("(?i)application/x-www-form-urlencoded(?:;.*)?")) {
            throw new IllegalArgumentException("error.accion");
        }
        byte[] buffer = req.getInputStream().readNBytes(8193);
        if (buffer.length > 8192) throw new IllegalArgumentException("error.accion");
        Map<String, String> datos = new LinkedHashMap<>();
        for (String par : new String(buffer, StandardCharsets.UTF_8).split("&")) {
            if (par.isEmpty()) continue;
            String[] partes = par.split("=", 2);
            String clave = decodificar(partes[0]);
            String valor = partes.length == 2 ? decodificar(partes[1]) : "";
            datos.put(clave, valor);
        }
        return datos;
    }

    private String decodificar(String texto) {
        try {
            return URLDecoder.decode(texto, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("error.accion", e);
        }
    }

    private void responder(HttpServletResponse resp, int estado, Object datos) throws IOException {
        resp.setStatus(estado);
        if (datos != null) {
            resp.setContentType("application/json;charset=UTF-8");
            JSON.toJson(datos, resp.getWriter());
        }
    }

    private Recurso recurso(String ruta) {
        return switch (ruta) {
            case "/api/variantes-polos" -> new Recurso(facade::polos, "id", "id", "agregarPolo", "PATCH", "actualizarPolo", null, false);
            case "/api/tazas" -> new Recurso(facade::tazas, "onzas", "onzas", "agregarTaza", "PATCH", "actualizarTaza", null, false);
            case "/api/disenos-polos" -> new Recurso(facade::disenos, "codigo", "codigo", null, "PATCH", "actualizarDiseno", null, false);
            case "/api/empaques-tazas" -> new Recurso(facade::empaques, "codigo", "codigo", null, "PATCH", "actualizarEmpaque", null, false);
            case "/api/descuentos-polos" -> new Recurso(facade::descuentos, "cantidad_minima", "cantidad", "agregarDescuento", "PATCH", "actualizarDescuento", "eliminarDescuento", false);
            case "/api/impuestos" -> new Recurso(facade::configuracion, "clave", "clave", null, "PATCH", "actualizarIGV", null, true);
            case "/api/productos-adicionales" -> new Recurso(facade::productos, "id", "id", "agregarProducto", "PUT", "actualizarProducto", null, false);
            default -> throw new IllegalStateException("Ruta de catálogo no registrada");
        };
    }

    @FunctionalInterface
    private interface Lectura {
        List<Map<String, Object>> listar() throws SQLException;
    }

    private record Recurso(Lectura lectura, String columnaId, String parametroId, String alta,
                           String metodoEdicion, String edicion, String baja, boolean forzarIdFiscal) {}
}
