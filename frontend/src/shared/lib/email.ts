// Saca los espacios del principio y del final del email mientras se escribe o se pega. Un email copiado con un
// espacio de más (por ejemplo desde un documento) se acepta igual, en lugar de marcarse como formato no válido.
export const recortarEmail = (valor?: string) => valor?.trim();
