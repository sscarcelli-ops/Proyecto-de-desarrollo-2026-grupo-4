import type { ReactNode } from 'react';
import { Flex } from 'antd';
import { InboxOutlined, WarningOutlined } from '@ant-design/icons';
import { palette } from '../../app/theme';

/**
 * Lo que muestra un listado sin filas: un ícono y el mensaje de cada pantalla (los textos de los CA no cambian).
 * Se pasa en locale.emptyText de TablaResponsiva. Con error, el ícono es de advertencia.
 *
 *   locale={{ emptyText: <EstadoVacio mensaje="Todavía no hay barrios cargados" /> }}
 */
export function EstadoVacio({ mensaje, error = false }: { mensaje: ReactNode; error?: boolean }) {
  const Icono = error ? WarningOutlined : InboxOutlined;
  return (
    <Flex vertical align="center" gap={12} style={{ padding: '40px 16px' }}>
      <span
        aria-hidden
        style={{
          display: 'inline-flex',
          alignItems: 'center',
          justifyContent: 'center',
          width: 56,
          height: 56,
          borderRadius: 16,
          background: palette.background,
          color: palette.textSecondary,
          fontSize: 26,
        }}
      >
        <Icono />
      </span>
      <span style={{ color: palette.textSecondary, fontSize: 15, textAlign: 'center', maxWidth: 420 }}>{mensaje}</span>
    </Flex>
  );
}
