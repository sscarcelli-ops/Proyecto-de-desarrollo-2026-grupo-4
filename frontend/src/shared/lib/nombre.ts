import type { FormRule } from 'antd';

// Formato del nombre y el apellido de una persona: el mismo que valida el backend (FormatoNombre.java). Letras de
// cualquier idioma (con acentos y ñ), espacios, apóstrofe, punto y guion, con al menos una letra (ej. "María José",
// "O'Connor", "Pérez-Gil"). Vacío pasa: si es obligatorio lo marca la regla required del campo. Los espacios de más
// del medio no se rechazan: el backend los junta en uno al guardar.
export const reglaNombre: FormRule = {
  pattern: /^\s*$|^(?=.*\p{L})[\p{L}\p{M}\s'’.-]+$/u,
  message: 'Usá solo letras, espacios, apóstrofe, punto o guion',
};
