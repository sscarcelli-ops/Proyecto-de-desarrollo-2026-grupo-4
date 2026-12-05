import { Flex, Typography } from 'antd';
import { palette } from '../../../app/theme';
import { EstadoTag, type Estado } from '../../../shared/components/EstadoTag';
import { usePantalla } from '../../../shared/hooks/usePantalla';

/**
 * Recuadro "Estado documental: [etiqueta]" del Monotributista, a la derecha del encabezado.
 * Lo usan Datos personales (US-24) y Barrios habilitados (US-30, CA-4).
 */
export function RecuadroEstadoDocumental({ estado }: { estado: string }) {
  const { esCelular } = usePantalla();
  return (
    <Flex
      align="center"
      justify={esCelular ? 'space-between' : 'flex-end'}
      gap={10}
      style={{
        padding: '8px 16px',
        backgroundColor: palette.surface,
        borderRadius: 8,
        boxShadow: '0 1px 2px 0 rgba(0, 0, 0, 0.03)',
        border: `1px solid ${palette.borderSoft}`,
        whiteSpace: 'nowrap',
        flexShrink: 0,
      }}
    >
      <Typography.Text type="secondary" style={{ fontSize: 13, fontWeight: 500 }}>
        Estado documental:
      </Typography.Text>
      <EstadoTag estado={estado as Estado} />
    </Flex>
  );
}
