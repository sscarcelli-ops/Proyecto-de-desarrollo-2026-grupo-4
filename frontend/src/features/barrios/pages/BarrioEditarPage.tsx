import { Alert, Button, Flex, Form, Skeleton, App as AntdApp } from 'antd';
import { rutaListado } from '../../../shared/hooks/useParametrosUrl';
import { useNavigate, useParams } from 'react-router';
import { marcarErroresDeBarrio, useBarrio, useModificarBarrio, type BarrioRequest } from '../api/barrios';
import { BarrioForm } from '../components/BarrioForm';
import { getErrorMessage } from '../../../shared/lib/apiError';
import { PATHS } from '../../../routes/paths';
import { NotFoundPage } from '../../../routes/NotFoundPage';
import { idDeRuta } from '../../../shared/lib/idDeRuta';
import { PaginaFormulario } from '../../../shared/components/PaginaFormulario';
import { useEnvioUnico } from '../../../shared/hooks/useEnvioUnico';

// US-11: modificar un barrio (Administrador). Edita nombre, provincia y localidad (T-11) y dirección.
// El Operador se asigna por US-45 y se cambia por US-14; el estado, por US-12.
export function BarrioEditarPage() {
  const { id: parametro } = useParams();
  // Un id que no es un número (/barrios/abc/editar) no llega al backend: "página no encontrada"
  const idValido = idDeRuta(parametro);
  const id = idValido === null ? undefined : String(idValido);
  const navigate = useNavigate();
  const { message } = AntdApp.useApp();
  const [form] = Form.useForm();
  const { data: barrio, error, isLoading } = useBarrio(id);
  const modificar = useModificarBarrio(id ?? '');
  const puedeEnviar = useEnvioUnico(modificar.isPending);

  const volver = () => navigate(rutaListado(PATHS.barrios));

  const onFinish = (values: BarrioRequest) => {
    // Doble clic o Enter dos veces: el segundo envío se descarta (ver useEnvioUnico)
    if (!puedeEnviar()) return;
    modificar.mutate(values, {
      onSuccess: () => {
        message.success('Barrio actualizado.');
        volver();
      },
      onError: (err) => {
        if (!marcarErroresDeBarrio(form, err)) {
          message.error(getErrorMessage(err));
        }
      },
    });
  };

  if (idValido === null) {
    return <NotFoundPage />;
  }

  return (
    <PaginaFormulario titulo="Editar Barrio">
      {error && (
        <Flex vertical gap={16} align="center">
          <Alert type="error" showIcon title="No se pudo cargar el barrio" description={getErrorMessage(error)} style={{ width: '100%' }} />
          <Button onClick={volver}>Volver al listado</Button>
        </Flex>
      )}

      {isLoading && <Skeleton active />}

      {barrio && (
        <BarrioForm
          form={form}
          initialValues={{
            nombre: barrio.nombre,
            // T-11: un barrio anterior sin localidad llega sin estos dos y se completan acá
            provinciaId: barrio.provinciaId ?? undefined,
            localidadId: barrio.localidadId ?? undefined,
            direccion: barrio.direccion,
          }}
          loading={modificar.isPending}
          textoGuardar="Confirmar"
          onFinish={onFinish}
          onCancel={volver}
        />
      )}
    </PaginaFormulario>
  );
}
