/* ============================================================
   SELECT BUSCABLE — Convierte los <select> en desplegables con
   búsqueda dinámica (escribes y va filtrando las opciones).
   Uso: se aplica solo a los <select class="form-select"> que
   tengan varias opciones. Para excluir uno: data-nosearch.
   ============================================================ */
(function () {
  'use strict';

  var MIN_OPCIONES = 5; // a partir de cuántas opciones conviene buscar

  function quitarTildes(txt) {
    return (txt || '').toString().toLowerCase()
      .normalize('NFD').replace(/[̀-ͯ]/g, '');
  }

  function construir(select) {
    if (select.dataset.buscableListo === '1') return;
    select.dataset.buscableListo = '1';

    // ── Contenedor que reemplaza visualmente al select ──
    var wrap = document.createElement('div');
    wrap.className = 'sb-wrap';
    select.parentNode.insertBefore(wrap, select);
    wrap.appendChild(select);
    select.classList.add('sb-select-oculto'); // se oculta pero sigue enviando el valor

    // Botón visible (muestra la opción elegida)
    var boton = document.createElement('button');
    boton.type = 'button';
    boton.className = 'form-select sb-boton';
    wrap.appendChild(boton);

    // Panel desplegable con buscador + lista
    var panel = document.createElement('div');
    panel.className = 'sb-panel';
    panel.innerHTML =
      '<div class="sb-buscador-box">' +
        '<i class="bi bi-search sb-lupa"></i>' +
        '<input type="text" class="sb-input" placeholder="Escribe para buscar..." autocomplete="off">' +
      '</div>' +
      '<div class="sb-lista"></div>';
    wrap.appendChild(panel);

    var input = panel.querySelector('.sb-input');
    var lista = panel.querySelector('.sb-lista');

    // Mensaje de "campo obligatorio" bajo el control
    var feedback = document.createElement('div');
    feedback.className = 'sb-feedback';
    feedback.textContent = select.getAttribute('data-msg-requerido') || 'Debes seleccionar una opción.';
    wrap.appendChild(feedback);

    // El campo es obligatorio: lo validamos nosotros y quitamos el "required"
    // nativo para que el navegador no intente validar un <select> oculto.
    var obligatorio = select.hasAttribute('required');
    if (obligatorio) select.removeAttribute('required');

    function vacioSel() {
      var op = select.options[select.selectedIndex];
      return !op || op.value === '' || op.disabled;
    }
    function marcarInvalido() { wrap.classList.add('sb-invalido'); }
    function limpiarInvalido() { wrap.classList.remove('sb-invalido'); }
    select._sbValidar = function () {
      if (obligatorio && vacioSel()) { marcarInvalido(); return false; }
      limpiarInvalido();
      return true;
    };

    // Error que ya llegó desde el servidor (th:errorclass="is-invalid"):
    // como el <select> queda oculto, mostramos su mensaje bajo el botón.
    if (select.classList.contains('is-invalid')) {
      var fbServidor = wrap.nextElementSibling;
      if (fbServidor && fbServidor.classList.contains('invalid-feedback') && fbServidor.textContent.trim()) {
        feedback.textContent = fbServidor.textContent.trim();
        fbServidor.style.display = 'none';
      }
      marcarInvalido();
    }

    function textoSeleccionado() {
      var op = select.options[select.selectedIndex];
      return op ? op.textContent.trim() : '';
    }

    function pintarBoton() {
      var op = select.options[select.selectedIndex];
      var txt = textoSeleccionado();
      boton.textContent = txt || 'Seleccionar...';
      boton.classList.toggle('sb-placeholder', !op || op.value === '');
    }

    function render(filtro) {
      var f = quitarTildes(filtro);
      lista.innerHTML = '';
      var hay = false;
      Array.prototype.forEach.call(select.options, function (op, i) {
        var label = op.textContent.trim();
        if (f && quitarTildes(label).indexOf(f) === -1) return;
        hay = true;
        var item = document.createElement('div');
        item.className = 'sb-item' + (i === select.selectedIndex ? ' sb-activo' : '');
        if (op.disabled) item.className += ' sb-deshabilitado';
        item.textContent = label || '—';
        if (!op.disabled) {
          item.addEventListener('click', function () {
            select.selectedIndex = i;
            select.dispatchEvent(new Event('change', { bubbles: true }));
            pintarBoton();
            cerrar();
          });
        }
        lista.appendChild(item);
      });
      if (!hay) {
        var vacio = document.createElement('div');
        vacio.className = 'sb-vacio';
        vacio.textContent = 'Sin resultados';
        lista.appendChild(vacio);
      }
    }

    function abrir() {
      cerrarTodos();
      wrap.classList.add('sb-abierto');
      input.value = '';
      render('');
      setTimeout(function () { input.focus(); }, 10);
    }
    function cerrar() { wrap.classList.remove('sb-abierto'); }

    boton.addEventListener('click', function (e) {
      e.preventDefault();
      wrap.classList.contains('sb-abierto') ? cerrar() : abrir();
    });
    input.addEventListener('input', function () { render(input.value); });
    input.addEventListener('keydown', function (e) {
      if (e.key === 'Escape') { cerrar(); boton.focus(); }
      if (e.key === 'Enter') {
        e.preventDefault();
        var primero = lista.querySelector('.sb-item:not(.sb-deshabilitado)');
        if (primero) primero.click();
      }
    });

    // Si el <select> cambia por otro código (dropdowns dependientes), refrescamos
    select.addEventListener('change', function () { pintarBoton(); if (!vacioSel()) limpiarInvalido(); });

    // Validación al enviar el formulario (una sola vez por formulario)
    var form = select.form;
    if (form && !form.dataset.sbSubmit) {
      form.dataset.sbSubmit = '1';
      form.addEventListener('submit', function (ev) {
        var malos = [];
        form.querySelectorAll('select.sb-select-oculto').forEach(function (s) {
          if (s._sbValidar && !s._sbValidar()) malos.push(s);
        });
        if (malos.length) {
          ev.preventDefault();
          ev.stopPropagation();
          var primero = malos[0].closest('.sb-wrap');
          if (primero) {
            primero.scrollIntoView({ block: 'center', behavior: 'smooth' });
            primero.querySelector('.sb-boton').focus();
          }
        }
      }, true);
    }
    new MutationObserver(function () { pintarBoton(); if (wrap.classList.contains('sb-abierto')) render(input.value); })
      .observe(select, { childList: true });

    pintarBoton();
  }

  function cerrarTodos() {
    document.querySelectorAll('.sb-wrap.sb-abierto').forEach(function (w) { w.classList.remove('sb-abierto'); });
  }

  document.addEventListener('click', function (e) {
    if (!e.target.closest('.sb-wrap')) cerrarTodos();
  });

  function elegible(s) {
    return !(s.multiple || s.hasAttribute('size') || s.hasAttribute('data-nosearch'));
  }

  function init() {
    document.querySelectorAll('select.form-select').forEach(function (s) {
      if (!elegible(s)) return;
      if (s.dataset.buscable === '1' || s.options.length >= MIN_OPCIONES) {
        construir(s);
      } else {
        // Desplegables que se llenan después (dependientes): se activan al crecer
        new MutationObserver(function (m, obs) {
          if (s.options.length >= MIN_OPCIONES) { construir(s); obs.disconnect(); }
        }).observe(s, { childList: true });
      }
    });
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
  else init();
})();
