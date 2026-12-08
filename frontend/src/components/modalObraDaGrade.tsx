import { useId } from 'react'
import { useLocation, useNavigate, useSearchParams } from 'react-router'
import type { ItemGradeObras } from './gradeObras'
import ObraInfo from './obraInfo'
import ObraModal from './obraModal'
import ObraModalHero from './obraModalHero'

export default function ModalObraDaGrade({ itens }: { itens: ItemGradeObras[] }) {
  const tituloId = useId()
  const [parametros, setParametros] = useSearchParams()
  const location = useLocation()
  const navigate = useNavigate()
  const obraId = Number(parametros.get('obra'))
  const obra = itens.find(item => item.obra?.id === obraId)?.obra ?? null

  function fechar() {
    if (location.state?.abertoPelaBusca) navigate(-1)
    else {
      const novos = new URLSearchParams(parametros)
      novos.delete('obra')
      setParametros(novos, { replace: true })
    }
  }

  return <ObraModal aberto={!!obra} onFechar={fechar} tituloId={tituloId}>
    {obra && <><ObraModalHero obra={obra} tituloId={tituloId} /><ObraInfo obra={obra} /></>}
  </ObraModal>
}
