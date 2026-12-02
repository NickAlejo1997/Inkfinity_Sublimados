package com.utp.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public final class SeguridadWeb {
    private static final String CLAVE = SeguridadWeb.class.getName();
    private static final SecureRandom RANDOM = new SecureRandom();

    private SeguridadWeb() {}

    public static String token(HttpSession sesion) {
        synchronized (sesion) {
            if (sesion.getAttribute(CLAVE) instanceof String token) return token;
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            sesion.setAttribute(CLAVE, token);
            return token;
        }
    }

    public static boolean permite(HttpServletRequest solicitud) {
        HttpSession sesion = solicitud.getSession(false);
        String recibido = solicitud.getHeader("X-CSRF-Token");
        return recibido != null && sesion != null && sesion.getAttribute(CLAVE) instanceof String esperado
                && MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8), recibido.getBytes(StandardCharsets.UTF_8));
    }
}
