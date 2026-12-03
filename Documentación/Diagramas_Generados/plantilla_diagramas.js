// Ayudantes para dibujar líneas, flechas, interfaces y cajas 3D sobre el lienzo de 1920 x 1080.
// Las coordenadas se escriben a mano en cada diagrama para que todo quede alineado.
const NS = "http://www.w3.org/2000/svg";
const COLOR = "#1F5E57";

function lienzo(z) {
  const svg = document.createElementNS(NS, "svg");
  svg.setAttribute("class", "capa-lineas");
  svg.style.zIndex = z;
  svg.innerHTML =
    '<defs>' +
    '<marker id="flecha" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="11" markerHeight="11" orient="auto-start-reverse">' +
    '<path d="M1,1.5 L11,6 L1,10.5" fill="none" stroke="' + COLOR + '" stroke-width="1.6"/></marker>' +
    '<marker id="flechaLlena" viewBox="0 0 12 12" refX="11" refY="6" markerWidth="10" markerHeight="10" orient="auto">' +
    '<path d="M1,1 L11,6 L1,11 Z" fill="' + COLOR + '"/></marker>' +
    '</defs>';
  document.body.appendChild(svg);
  return svg;
}

// Línea quebrada: puntos [[x,y],...]; opciones: {punteada, flecha, llena, grosor, color}
function linea(svg, puntos, op = {}) {
  const p = document.createElementNS(NS, "polyline");
  p.setAttribute("points", puntos.map(q => q.join(",")).join(" "));
  p.setAttribute("fill", "none");
  p.setAttribute("stroke", op.color || COLOR);
  p.setAttribute("stroke-width", op.grosor || 1.6);
  if (op.punteada) p.setAttribute("stroke-dasharray", "7 5");
  if (op.flecha !== false) p.setAttribute("marker-end", op.llena ? "url(#flechaLlena)" : "url(#flecha)");
  svg.appendChild(p);
}

// Interfaz provista (círculo "lollipop")
function interfaz(svg, x, y, r = 9) {
  const c = document.createElementNS(NS, "circle");
  c.setAttribute("cx", x); c.setAttribute("cy", y); c.setAttribute("r", r);
  c.setAttribute("fill", "#FFFFFF"); c.setAttribute("stroke", COLOR); c.setAttribute("stroke-width", 1.8);
  svg.appendChild(c);
}

// Icono UML de componente (rectángulo con dos pestañas) dentro de cada .comp
function iconosComponente() {
  document.querySelectorAll(".comp").forEach(el => {
    const i = document.createElementNS(NS, "svg");
    i.setAttribute("class", "icono"); i.setAttribute("width", 20); i.setAttribute("height", 18);
    i.innerHTML = '<rect x="5" y="1.5" width="13.5" height="15" rx="1.5" fill="#FFFFFF" stroke="#2E8B7E" stroke-width="1.3"/>' +
      '<rect x="1.5" y="4.5" width="7" height="3.5" fill="#FFFFFF" stroke="#2E8B7E" stroke-width="1.3"/>' +
      '<rect x="1.5" y="10" width="7" height="3.5" fill="#FFFFFF" stroke="#2E8B7E" stroke-width="1.3"/>';
    el.appendChild(i);
  });
}

// Caras superior y derecha de un nodo 3D (para .nodo con data-p = profundidad)
function nodos3D(svg) {
  document.querySelectorAll(".nodo").forEach(el => {
    const d = +(el.dataset.p || 16);
    const x = el.offsetLeft, y = el.offsetTop, w = el.offsetWidth, h = el.offsetHeight;
    const borde = getComputedStyle(el).borderTopColor, fondo = el.dataset.cara || "#E3F1EC";
    const sup = document.createElementNS(NS, "polygon");
    sup.setAttribute("points", `${x},${y} ${x + d},${y - d} ${x + w + d},${y - d} ${x + w},${y}`);
    const der = document.createElementNS(NS, "polygon");
    der.setAttribute("points", `${x + w},${y} ${x + w + d},${y - d} ${x + w + d},${y + h - d} ${x + w},${y + h}`);
    [sup, der].forEach(f => { f.setAttribute("fill", fondo); f.setAttribute("stroke", borde); f.setAttribute("stroke-width", 1.4); svg.appendChild(f); });
  });
}

// Cilindro de base de datos
function cilindro(svg, x, y, w, h, ry = 14) {
  const g = document.createElementNS(NS, "g");
  g.innerHTML =
    `<path d="M${x},${y + ry} L${x},${y + h - ry} A${w / 2},${ry} 0 0 0 ${x + w},${y + h - ry} L${x + w},${y + ry}" fill="#CDEFE8" stroke="#2E8B7E" stroke-width="1.8"/>` +
    `<ellipse cx="${x + w / 2}" cy="${y + ry}" rx="${w / 2}" ry="${ry}" fill="#E6F7F3" stroke="#2E8B7E" stroke-width="1.8"/>`;
  svg.appendChild(g);
}
