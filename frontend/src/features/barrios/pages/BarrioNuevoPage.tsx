import { Form, App as AntdApp } from 'antd';
import { rutaListado } from '../../../shared/hooks/useParametrosUrl';
import { useNavigate } from 'react-router';
import { marcarErroresDeBarrio, useCrearBarrio, type BarrioRequest } from '../api/barrios';
import { BarrioForm } from '../components/BarrioForm';
import { getErrorMessage } from '../../../shared/lib/apiError';
import { PATHS } from '../../../routes/paths';
import { PaginaFormulario } from '../../../shared/components/PaginaFormulario';
import { useEnvioUnico } from '../../../shared/hooks/useEnvioUnico';

// US-10: alta de barrio (Administrador). Obligatorios: nombre, provincia y localidad (T-11) y dirección.
export function BarrioNuevoPage() {
  const navigate = useNavigate();
  const { message } = AntdApp.useApp();
  const [form] = Form.useForm();
  const crear = useCrearBarrio();
  const puedeEnviar = useEnvioUnico(crear.isPending);

  const onFinish = (values: BarrioRequest) => {
    // Doble clic o Enter dos veces: el segundo envío se descarta (ver useEnvioUnico)
    if (!puedeEnviar()) return;
    crear.mutate(values, {
      onSuccess: () => {
        message.success('Barrio creado. Queda Inactivo hasta que tenga Operador.');
        // Al crear, el listado sin filtros: así se ve el nuevo
        navigate(PATHS.barrios);
      },
      onError: (error) => {
        if (!marcarErroresDeBarrio(form, error)) {
          message.error(getErrorMessage(error));
        }
      },
    });
  };

  return (
    <PaginaFormulario titulo="Nuevo Barrio">
      <BarrioForm
        form={form}
        loading={crear.isPending}
        textoGuardar="Crear Barrio"
        onFinish={onFinish}
        onCancel={() => navigate(rutaListado(PATHS.barrios))}
      />
    </PaginaFormulario>
  );
}
