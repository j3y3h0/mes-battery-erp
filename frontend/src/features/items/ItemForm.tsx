import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { apiSend } from '../../api/client'

const itemSchema = z.object({
  code: z.string().trim().min(1, '코드를 입력하세요'),
  name: z.string().trim().min(1, '이름을 입력하세요'),
  itemType: z.enum(['RAW_MATERIAL', 'SEMI_FINISHED', 'FINISHED_GOOD']),
  unit: z.string().trim().min(1, '단위를 입력하세요'),
  safetyStock: z.number().nonnegative(),
  lotManaged: z.boolean(),
  mesManaged: z.boolean(),
})

type ItemFormValues = z.infer<typeof itemSchema>

export function ItemForm() {
  const queryClient = useQueryClient()
  const form = useForm<ItemFormValues>({
    resolver: zodResolver(itemSchema),
    defaultValues: {
      code: '',
      name: '',
      itemType: 'FINISHED_GOOD',
      unit: 'EA',
      safetyStock: 0,
      lotManaged: false,
      mesManaged: true,
    },
  })
  const create = useMutation({
    mutationFn: (values: ItemFormValues) => apiSend<unknown>('POST', '/api/items', values),
    onSuccess: async () => {
      await queryClient.invalidateQueries({ queryKey: ['items'] })
      form.reset()
    },
  })

  return (
    <form className="item-form" onSubmit={form.handleSubmit((values) => create.mutate(values))}>
      <input placeholder="코드" {...form.register('code')} />
      <input placeholder="이름" {...form.register('name')} />
      <select {...form.register('itemType')}>
        <option value="FINISHED_GOOD">완제품</option>
        <option value="SEMI_FINISHED">반제품</option>
        <option value="RAW_MATERIAL">원자재</option>
      </select>
      <input placeholder="단위" {...form.register('unit')} />
      <input type="number" step="0.0001" {...form.register('safetyStock', { valueAsNumber: true })} />
      <label>
        <input type="checkbox" {...form.register('mesManaged')} /> MES
      </label>
      <button type="submit" disabled={create.isPending}>
        등록
      </button>
      {create.error && <p className="error">{create.error.message}</p>}
    </form>
  )
}
