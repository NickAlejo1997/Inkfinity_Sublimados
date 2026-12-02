(() => {
    document.addEventListener('submit', async event => {
        const formulario = event.target;
        const metodo = formulario.dataset.httpMethod;
        if (!metodo) return;
        event.preventDefault();
        if (formulario.dataset.enviando) return;

        const boton = event.submitter ?? formulario.querySelector('button');
        const estado = formulario.querySelector('[data-estado-ruta]') ?? document.createElement('p');
        estado.dataset.estadoRuta = '';
        estado.className = 'col-span-full text-sm text-rose-700';
        estado.setAttribute('role', 'status');
        if (!estado.parentElement) formulario.append(estado);
        estado.textContent = '';

        const cuerpo = metodo === 'DELETE' ? undefined : new URLSearchParams(new FormData(formulario));
        const activo = formulario.querySelector('input[name="activo"]');
        if (activo && cuerpo) cuerpo.set('activo', String(activo.checked));
        formulario.dataset.enviando = 'true';
        if (boton) boton.disabled = true;
        try {
            const respuesta = await fetch(formulario.action, {
                method: metodo,
                headers: {'Accept': 'application/json', 'X-CSRF-Token': document.body.dataset.csrfToken},
                body: cuerpo
            });
            if (respuesta.ok) {
                location.assign(formulario.dataset.returnUrl);
                return;
            }
            const datos = await respuesta.json().catch(() => ({}));
            estado.textContent = await window.inkfinityMensaje(datos.mensaje || 'error.accionFallida');
        } catch {
            estado.textContent = await window.inkfinityMensaje('error.accionFallida');
        } finally {
            delete formulario.dataset.enviando;
            if (boton) boton.disabled = false;
        }
    });
})();
