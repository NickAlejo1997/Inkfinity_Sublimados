package com.utp.controller;

import com.utp.util.SeguridadWeb;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet(name = "cerrarSesionServlet", urlPatterns = {"/sesiones/actual", "/sesiones-administrativas/actual"})
public class CerrarSesionServlet extends HttpServlet {
    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!SeguridadWeb.permite(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        request.getSession(false).invalidate();
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
