import { useRef } from 'react'
import { X } from 'lucide-react'
import Modal from './Modal'
import Boton from './Boton'

export default function DialogoConfirmacion({
  abierto,
  titulo,
  mensaje,
  textoConfirmar,
  iconoConfirmar,
  varianteConfirmar = 'peligro',
  textoCancelar = 'No, conservar',
  textoCargando = 'Procesando…',
  cargando = false,
  error,
  onConfirmar,
  onCancelar,
}) {
  const refCancelar = useRef(null)

  return (
    <Modal
      abierto={abierto}
      onCerrar={cargando ? undefined : onCancelar}
      titulo={titulo}
      rol="alertdialog"
      descripcion={mensaje}
      refFocoInicial={refCancelar}
      anchoMaximo="max-w-lg"
      pie={(
        <>
          <Boton ref={refCancelar} variante="neutro" icono={X} onClick={onCancelar} disabled={cargando} ancho="movil">
            {textoCancelar}
          </Boton>
          <Boton variante={varianteConfirmar} icono={iconoConfirmar} onClick={onConfirmar}
                 cargando={cargando} textoCargando={textoCargando} ancho="movil">
            {textoConfirmar}
          </Boton>
        </>
      )}
    >
      {error && <p role="alert" className="text-base font-bold text-peligro">{error}</p>}
    </Modal>
  )
}
