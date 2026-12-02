(() => {
    const consulta = document.querySelector('[data-consulta-dni]');
    const boton = consulta?.querySelector('[data-buscar-dni]');
    if (!boton) return;

    const formulario = consulta.closest('form');
    const dni = formulario.elements.namedItem('dni');
    const estado = consulta.querySelector('[data-dni-estado]');
    const token = document.body.dataset.csrfToken;
    const cliente = formulario.elements.namedItem('cliente');
    const campos = cliente
        ? [cliente]
        : [formulario.elements.namedItem('nombres'), formulario.elements.namedItem('apellidos')];
    const rellenados = new Map();
    let pendiente;
    let mensaje;

    function mostrar(clave) {
        mensaje = clave;
        estado.textContent = clave ? consulta.querySelector(`[data-i18n="${clave}"]`).textContent : '';
    }

    boton.hidden = false;
    consulta.querySelector('[data-dni-detalles]').hidden = false;
    dni.setAttribute('aria-describedby', 'ayudaDni');
    document.addEventListener('inkfinity:languagechange', () => mostrar(mensaje));

    dni.addEventListener('input', () => {
        pendiente?.abort();
        pendiente = undefined;
        boton.disabled = false;
        mostrar(null);
        for (const [campo, escrito] of rellenados) {
            if (campo.value === escrito) campo.value = '';
        }
        rellenados.clear();
    });

    boton.addEventListener('click', async () => {
        const numero = dni.value;
        if (!/^[0-9]{8}$/.test(numero)) {
            mostrar('dni.formato');
            dni.focus();
            return;
        }

        const controlador = new AbortController();
        pendiente = controlador;
        const iniciales = campos.map(campo => campo.value);
        boton.disabled = true;
        mostrar('dni.cargando');
        try {
            const respuesta = await fetch(consulta.dataset.consultaDni, {
                method: 'POST',
                headers: {'Accept': 'application/json', 'X-CSRF-Token': token},
                body: new URLSearchParams({dni: numero}),
                signal: controlador.signal
            });
            const datos = await respuesta.json();
            if (pendiente !== controlador || dni.value !== numero) return;
            if (!respuesta.ok) {
                const clave = ['dni.sinResultado', 'dni.sinConfigurar', 'dni.limite', 'dni.formato'].includes(datos.mensaje)
                    ? datos.mensaje : 'dni.error';
                mostrar(clave);
                return;
            }

            const valores = cliente
                ? [`${datos.nombres} ${datos.apellidos}`.trim()]
                : [datos.nombres, datos.apellidos];
            if (valores.some((valor, i) => typeof valor !== 'string' || valor.length > campos[i].maxLength)) {
                mostrar('dni.error');
                return;
            }
            let seRelleno = false;
            campos.forEach((campo, i) => {
                if (campo.value !== iniciales[i]) return;
                campo.value = valores[i];
                campo.setCustomValidity('');
                rellenados.set(campo, valores[i]);
                seRelleno = true;
            });
            mostrar(seRelleno ? 'dni.completado' : null);
        } catch {
            if (pendiente === controlador) mostrar('dni.error');
        } finally {
            if (pendiente === controlador) {
                pendiente = undefined;
                boton.disabled = false;
            }
        }
    });
})();
