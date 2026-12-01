/**
 * Íconos del Inicio del Administrador, dibujados como los del wireframe: un barrio de casas sobre el terreno,
 * un edificio con engranaje (Empresas y Monotributistas) y una persona con auriculares (Operadores).
 * Usan el color del texto (currentColor); "fondo" tapa lo que queda detrás del engranaje.
 */
const trazo = {
  fill: 'none',
  stroke: 'currentColor',
  strokeWidth: 2.2,
  strokeLinecap: 'round',
  strokeLinejoin: 'round',
} as const;

interface IconoProps {
  size?: number;
  fondo?: string;
}

export function IconoBarrio({ size = 40, fondo = '#fff' }: IconoProps) {
  // Dibujado en una grilla de 720 (como el ícono del wireframe) y de atrás hacia adelante: cada figura se
  // rellena con el fondo para tapar las líneas de la que tiene detrás.
  const relleno = { ...trazo, fill: fondo, strokeWidth: 24 };
  const linea = { ...trazo, strokeWidth: 24 };
  return (
    <svg width={size} height={size} viewBox="20 -40 720 720" aria-hidden="true">
      {/* Torre angosta del fondo */}
      <path {...relleno} d="M206 214 L244 82 L292 214 Z" />
      <path {...relleno} d="M222 214 V362 H300 V214" />
      <path {...linea} d="M250 362 V320 H274 V362" />
      {/* Torre alta del medio */}
      <path {...relleno} d="M282 210 L336 44 L394 210 Z" />
      <path {...relleno} d="M304 210 H388 V362 H304 Z" />
      <rect x="334" y="236" width="16" height="28" fill="currentColor" />
      <rect x="334" y="298" width="16" height="28" fill="currentColor" />
      {/* Casa de la izquierda */}
      <path {...relleno} d="M86 214 L162 100 L238 214 Z" />
      <path {...relleno} d="M106 214 H220 V362 H106 Z" />
      <rect x="140" y="268" width="15" height="24" fill="currentColor" />
      <rect x="170" y="268" width="15" height="24" fill="currentColor" />
      {/* Casa de la derecha, con chimenea */}
      <path {...relleno} d="M580 176 V132 H606 V200" />
      <path {...relleno} d="M398 248 L512 112 L646 248 Z" />
      <path {...relleno} d="M420 248 H624 V366 H420 Z" />
      <path {...linea} d="M490 366 V312 H532 V366" />
      <rect x="566" y="312" width="20" height="26" fill="currentColor" />
      {/* Terreno de piedras */}
      <path {...relleno} d="M70 372 H684 L716 556 Q718 572 702 572 H56 Q40 572 42 556 Z" />
      <path {...linea} d="M150 374 Q156 404 196 414 Q226 420 246 432" />
      <path {...linea} d="M62 430 Q112 424 150 446" />
      <path {...linea} d="M54 480 Q120 470 176 496 Q220 516 250 520" />
      <path {...linea} d="M46 540 Q90 520 120 572" />
      <path {...linea} d="M150 446 Q170 470 176 496" />
      <path {...linea} d="M340 374 Q320 424 296 446 Q262 476 246 516 Q234 546 230 572" />
      <path {...linea} d="M300 572 Q322 520 382 500" />
      <path {...linea} d="M436 376 Q470 412 450 440 Q434 466 470 486 Q530 514 552 572" />
      <path {...linea} d="M452 440 Q520 424 590 452 Q640 474 702 486" />
      <path {...linea} d="M520 374 Q560 402 612 400 Q656 404 690 432" />
      <path {...linea} d="M590 452 Q606 420 612 400" />
      <path {...linea} d="M620 530 Q634 552 640 572" />
    </svg>
  );
}

export function IconoEmpresa({ size = 40, fondo = '#fff' }: IconoProps) {
  const ventanas = [];
  for (let fila = 0; fila < 6; fila++) {
    for (let col = 0; col < 3; col++) {
      ventanas.push(<rect key={`a${fila}${col}`} x={9 + col * 4.5} y={9 + fila * 4.5} width="2" height="2.4" fill="currentColor" stroke="none" />);
    }
  }
  for (let fila = 0; fila < 3; fila++) {
    for (let col = 0; col < 2; col++) {
      ventanas.push(<rect key={`b${fila}${col}`} x={27.5 + col * 4.5} y={18 + fila * 4.5} width="2" height="2.4" fill="currentColor" stroke="none" />);
    }
  }
  return (
    <svg width={size} height={size} viewBox="0 0 48 48" aria-hidden="true" {...trazo}>
      {/* Edificio alto y edificio bajo */}
      <path d="M6 42 V5 H23 V42" />
      <path d="M23 14 H38 V30" />
      <path d="M12 42 V36 H17 V42" />
      <path d="M3 42 H30" />
      {ventanas}
      {/* Engranaje */}
      <circle cx="37" cy="37" r="9.5" fill={fondo} stroke="none" />
      <circle cx="37" cy="37" r="6" strokeWidth="3.2" strokeDasharray="2.4 2.31" strokeLinecap="butt" />
      <circle cx="37" cy="37" r="4.6" />
      <circle cx="37" cy="37" r="1.8" />
    </svg>
  );
}

export function IconoOperador({ size = 40 }: IconoProps) {
  return (
    <svg width={size} height={size} viewBox="0 0 48 48" aria-hidden="true" {...trazo}>
      {/* Cabeza y hombros */}
      <circle cx="24" cy="18" r="8.5" />
      <path d="M8 44 V41 C8 34 14 30 20 30 H28 C34 30 40 34 40 41 V44" />
      {/* Auriculares y micrófono */}
      <path d="M12.5 19 V16 A11.5 11.5 0 0 1 35.5 16 V19" />
      <rect x="10.5" y="16" width="4" height="7" rx="1.5" fill="currentColor" />
      <rect x="33.5" y="16" width="4" height="7" rx="1.5" fill="currentColor" />
      <path d="M35.5 23 C35.5 27 32 28 28 28" />
      <rect x="25" y="26.5" width="3.5" height="3" rx="1.2" fill="currentColor" />
    </svg>
  );
}
