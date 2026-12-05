import { format } from 'date-fns'

type ResourceWithId = {
  id?: string
}

export const findById = <T extends ResourceWithId>(
  resources: T[] | null | undefined,
  id: string
): T | null => {
  if (!resources) return null
  return resources.find((r) => r.id === id) ?? null
}

export const upsert = <T extends ResourceWithId>(resource: T[], item: T): void => {
  const index = resource.findIndex((r) => r.id === item.id)
  if (item.id && index !== -1) {
    resource[index] = item
  } else {
    resource.push(item)
  }
}

export const formatDateTime = (date: Date) => {
  return date == undefined ? '' : format(date, 'yyyy-MM-dd HH:mm:ss')
}

export const formatDateToMinute = (date: Date) => {
  return date == undefined ? '' : format(date, 'yyyy-MM-dd HH:mm')
}
