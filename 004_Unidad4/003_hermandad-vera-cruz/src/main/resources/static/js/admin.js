// ====================================================================
// DESACTIVADO: el proyecto no usa JavaScript (requisito del profesor).
// El código se conserva comentado solo como referencia; no se carga en
// ninguna página (el <script> de fragmentos.html también está comentado).
// ====================================================================
//
// /*
//  * admin.js: comportamiento del header del panel de administración.
//  * - El botón hamburguesa abre y cierra la barra de navegación vertical.
//  *   En escritorio empieza abierta y desplaza el contenido; en móvil empieza cerrada y se superpone.
//  * - El icono de perfil abre y cierra su menú (Perfil).
//  * - Escape o un clic fuera cierran los menús.
//  */
// document.addEventListener('DOMContentLoaded', () => {
//     const body = document.body;
//     const botonMenu = document.getElementById('boton-menu');
//     const capaMenu = document.getElementById('capa-menu');
//     const botonPerfil = document.getElementById('boton-perfil');
//     const menuPerfil = document.getElementById('menu-perfil');
//     const escritorio = window.matchMedia('(min-width: 1024px)');
//
//     if (!botonMenu) {
//         return;
//     }
//
//     function cambiarMenu(abrir) {
//         body.classList.toggle('menu-abierto', abrir);
//         botonMenu.setAttribute('aria-expanded', String(abrir));
//         // La capa oscura solo tiene sentido en móvil, donde el menú tapa el contenido
//         capaMenu.hidden = !(abrir && !escritorio.matches);
//     }
//
//     function cambiarPerfil(abrir) {
//         menuPerfil.hidden = !abrir;
//         botonPerfil.setAttribute('aria-expanded', String(abrir));
//     }
//
//     // Estado inicial según el tamaño de pantalla
//     cambiarMenu(escritorio.matches);
//     escritorio.addEventListener('change', (e) => cambiarMenu(e.matches));
//
//     botonMenu.addEventListener('click', () => cambiarMenu(!body.classList.contains('menu-abierto')));
//     capaMenu.addEventListener('click', () => cambiarMenu(false));
//
//     botonPerfil.addEventListener('click', (e) => {
//         e.stopPropagation();
//         cambiarPerfil(menuPerfil.hidden);
//     });
//
//     document.addEventListener('click', (e) => {
//         if (!menuPerfil.hidden && !menuPerfil.contains(e.target)) {
//             cambiarPerfil(false);
//         }
//     });
//
//     document.addEventListener('keydown', (e) => {
//         if (e.key !== 'Escape') {
//             return;
//         }
//         if (!menuPerfil.hidden) {
//             cambiarPerfil(false);
//             botonPerfil.focus();
//         } else if (!escritorio.matches && body.classList.contains('menu-abierto')) {
//             cambiarMenu(false);
//             botonMenu.focus();
//         }
//     });
// });
